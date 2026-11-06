/*
 * KnownReader - fork of CoolReader.
 * Copyright (C) 2000-2026 Vadim Lopatin (buggins) and CoolReader contributors.
 * Copyright (C) 2018-2026 Yuri Plotnikov and KnownReader contributors.
 *
 * Licensed under the GNU GPL, version 2 or (at your option) any later version.
 * License clarification and contributor permissions:
 * https://github.com/buggins/coolreader/issues/338
 * Related projects: CoolReader, coolreader-ng / crengine-ng, KOReader.
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.coolreader;

import android.content.Intent;
import android.net.Uri;
import java.util.ArrayList;
import org.coolreader.cloud.dropbox.DBXConfig;
import org.coolreader.cloud.dropbox.DBXFinishAuthorization;
import org.coolreader.cloud.yandex.YNDConfig;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.DocConvertDialog;
import org.coolreader.crengine.ErrorDialog;
import org.coolreader.crengine.ExternalDocCameDialog;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.FlavourConstants;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.PictureCameDialog;
import org.coolreader.crengine.ReaderAction;
import org.coolreader.dic.DictsDlg;
import org.coolreader.utils.StrUtils;

/**
 * External intents: viewer/share/translate actions, shortcuts and the cloud-auth redirects, plus
 * dispatch to the external-document dialogs.
 *
 * <p>Phase B7 of the refactoring; CoolReader keeps the public processIntent() delegate and its
 * onNewIntent() lifecycle override.
 */
public class IntentController {

  private static final Logger log = L.create("cr");

  private final CoolReader cr;

  public IntentController(CoolReader cr) {
    this.cr = cr;
  }

  private boolean checkIntentIsYandex(String sUri) {
    if (sUri.contains(YNDConfig.YND_REDIRECT_URL)) {
      String token = "";
      if (sUri.contains("#access_token=")) {
        token = sUri.substring(sUri.indexOf("#access_token="));
        if (token.contains("&")) token = token.split("\\&")[0];
        token = token.replace("#access_token=", "");
      }
      if (!StrUtils.isEmptyStr(token)) {
        YNDConfig.didLogin = true;
        cr.showToast(R.string.ynd_auth_finished_ok);
        if (cr.yndInputTokenDialog != null)
          if (cr.yndInputTokenDialog.isShowing()) {
            cr.yndInputTokenDialog.tokenEdit.setText(token);
            cr.yndInputTokenDialog.saveYNDToken();
            cr.yndInputTokenDialog.onPositiveButtonClick();
          }
      }
      return true;
    }
    return false;
  }

  private boolean checkIntentIsDropbox(Uri uri, String sUri) {
    if (sUri.contains(DBXConfig.DBX_REDIRECT_URL)) {
      final String code = uri.getQueryParameter("code");
      // cr.showToast("code = "+code);
      if (!StrUtils.isEmptyStr(code)) {
        new DBXFinishAuthorization(
                cr,
                uri,
                new DBXFinishAuthorization.Callback() {
                  @Override
                  public void onComplete(boolean result, String accessToken) {
                    DBXConfig.didLogin = result;
                    cr.showToast(R.string.dbx_auth_finished_ok);
                    if (cr.dbxInputTokenDialog != null)
                      if (cr.dbxInputTokenDialog.isShowing()) {
                        cr.dbxInputTokenDialog.saveDBXToken(accessToken);
                        cr.dbxInputTokenDialog.onPositiveButtonClick();
                      }
                  }

                  @Override
                  public void onError(Exception e) {
                    DBXConfig.didLogin = false;
                    cr.showToast(
                        cr.getString(R.string.dbx_auth_finished_error) + ": " + e.getMessage());
                  }
                })
            .execute(code);
      }
      return true;
    }
    return false;
  }

  private void processIntentMultipleImages(ArrayList<Uri> imageUris) {
    cr.showToast("Not implemented yet");
  }

  public void processIntentContent(String stype, Object obj, String fileToOpen) {
    // When the activity was started by this intent there is no frame yet; a dialog over an empty
    // activity window looks like a black frozen screen. Show the root window first.
    if (cr.mCurrentFrame == null) {
      cr.showRootWindow();
      BackgroundThread.instance()
          .postGUI(() -> showContentDialog(stype, obj, fileToOpen), 600);
    } else showContentDialog(stype, obj, fileToOpen);
  }

  private void showContentDialog(String stype, Object obj, String fileToOpen) {
    if (stype.startsWith("image/")) {
      PictureCameDialog dlg = new PictureCameDialog(cr, obj, stype, "");
      dlg.show();
    } else {
      ExternalDocCameDialog dlg = new ExternalDocCameDialog(cr, stype, obj, fileToOpen);
      dlg.show();
    }
  }

  boolean checkIsShortcuts(String fileToOpen) {
    if (fileToOpen.equals(FileInfo.RECENT_DIR_TAG)) {
      cr.showRecentBooks();
      return true;
    }
    if (fileToOpen.equals(FileInfo.STATE_READING_TAG)) {
      final FileInfo dir = new FileInfo();
      dir.isDirectory = true;
      dir.pathname = fileToOpen;
      dir.setFilename(cr.getString(R.string.folder_name_books_by_state_reading));
      dir.isListed = true;
      dir.isScanned = true;
      cr.waitForCRDBService(() -> cr.showDirectory(dir, ""));
      return true;
    }
    if (fileToOpen.equals(FileInfo.STATE_TO_READ_TAG)) {
      final FileInfo dir = new FileInfo();
      dir.isDirectory = true;
      dir.pathname = fileToOpen;
      dir.setFilename(cr.getString(R.string.folder_name_books_by_state_to_read));
      dir.isListed = true;
      dir.isScanned = true;
      cr.waitForCRDBService(() -> cr.showDirectory(dir, ""));
      return true;
    }
    if (fileToOpen.equals(FileInfo.STATE_FINISHED_TAG)) {
      final FileInfo dir = new FileInfo();
      dir.isDirectory = true;
      dir.pathname = fileToOpen;
      dir.setFilename(cr.getString(R.string.folder_name_books_by_state_finished));
      dir.isListed = true;
      dir.isScanned = true;
      cr.waitForCRDBService(() -> cr.showDirectory(dir, ""));
      return true;
    }
    if (fileToOpen.equals(FileInfo.ROOT_WINDOW_TAG)) {
      cr.waitForCRDBService(() -> cr.showRootWindow());
      return true;
    }
    return false;
  }

  private static boolean isLocalPath(String s) {
    if (StrUtils.isEmptyStr(s)) return false;
    String path = s.trim();
    return path.startsWith("/") || path.startsWith("file://");
  }

  /** Path to test for existence: file:// URI without scheme, and archive part for zip@/inner. */
  private static String localPathToCheck(String s) {
    String path = s.trim();
    if (path.startsWith("file://")) {
      Uri u = Uri.parse(path);
      if (u.getPath() != null) path = u.getPath();
    }
    int at = path.indexOf('@');
    if (at > 0) path = path.substring(0, at);
    return path;
  }

  private boolean checkOpenDocumentFormat(String fileToOpen) {
    if (
    // (fileToOpen.toUpperCase().endsWith(".ODT"))||
    (fileToOpen.toUpperCase().endsWith(".ODS")) || (fileToOpen.toUpperCase().endsWith(".ODP"))) {
      DocConvertDialog dlgConv = new DocConvertDialog(cr, fileToOpen);
      dlgConv.show();
      return true;
    }
    return false;
  }

  private boolean checkPictureExtension(String fileToOpen) {
    if ((fileToOpen.toLowerCase().endsWith(".jpg"))
        || (fileToOpen.toLowerCase().endsWith(".jpeg"))
        || (fileToOpen.toLowerCase().endsWith(".png"))) {
      cr.pictureCame(fileToOpen);
      return true;
    }
    return false;
  }

  public boolean processIntent(final Intent intent) {
    log.d("intent=" + intent);
    if (intent == null) return false;
    String fileToOpen = null;
    cr.mFileToOpenFromExt = null;
    Uri uri = null;
    String intentAction = StrUtils.getNonEmptyStr(intent.getAction(), false);

    for (ReaderAction ra : ReaderAction.getAvailActions(true)) {
      String acname = "org.knownreader.cmd." + StrUtils.getNonEmptyStr(ra.id, true);
      if (acname.equals(intentAction)) {
        cr.mReaderView.onCommand(ra.cmd, ra.param, null);
        return true;
      }
    }

    String processText = intent.getStringExtra("PROCESS_TEXT");
    if (intentAction.equals("KnownReader.sendText")) {
      processText = intent.getStringExtra("extraText").replace("\\n", "\n");
      if ((processText.startsWith("\"")) && (processText.endsWith("\""))) {
        processText = processText.substring(1, processText.length() - 1);
      }
    }
    if (Intent.ACTION_TRANSLATE.equals(intentAction)) {
      String sText = StrUtils.getNonEmptyStr(intent.getStringExtra(Intent.EXTRA_TEXT), false);
      DictsDlg dlg = new DictsDlg(cr, cr.getmReaderView(), sText, null, true);
      dlg.show();
      return true;
    }
    if (!StrUtils.isEmptyStr(processText)) {
      boolean allOk = false;
      if (cr.getReaderView() != null)
        if (cr.getReaderView().getBookInfo() != null)
          if (cr.getReaderView().lastSelection != null)
            if (!cr.getReaderView().lastSelection.isEmpty()) {
              allOk = true;
              cr.getReaderView()
                  .showNewBookmarkDialog(
                      cr.getReaderView().lastSelection, Bookmark.TYPE_USER_DIC, processText);
            }
      if (!allOk) cr.showToast(R.string.no_selection);
      return true;
    }
    if (Intent.ACTION_MAIN.equals(intentAction)) intentAction = Intent.ACTION_VIEW; // hack for Onyx
    if (Intent.ACTION_VIEW.equals(intentAction)) {
      uri = intent.getData();
      String stype = StrUtils.getNonEmptyStr(intent.getType(), false);
      if (uri != null) uri.getLastPathSegment();
      intent.setData(null);
      String sUri = "";
      if (uri != null) sUri = StrUtils.getNonEmptyStr(uri.toString(), false);
      if (checkIntentIsYandex(sUri)) return true;
      if (checkIntentIsDropbox(uri, sUri)) return true;
      if (uri != null) fileToOpen = cr.storageAccess().filePathFromUri(uri);
      if ((sUri.startsWith("http")) && (StrUtils.isEmptyStr(fileToOpen))) {
        if (!FlavourConstants.PREMIUM_FEATURES) {
          cr.showToast(R.string.only_in_premium);
          return true;
        }
        processIntentContent("", sUri, "");
        return true;
      }
      if ((sUri.startsWith("content")) && (StrUtils.isEmptyStr(fileToOpen))) {
        processIntentContent(stype, uri, "");
        return true;
      }
    }
    if (Intent.ACTION_SEND_MULTIPLE.equals(intentAction)) {
      if (StrUtils.getNonEmptyStr(intent.getType(), false).startsWith("image/")) {
        ArrayList<Uri> imageUris = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
        if (imageUris != null) processIntentMultipleImages(imageUris);
      }
      return true;
    }
    if (Intent.ACTION_SEND.equals(intentAction)) {
      String sText = StrUtils.getNonEmptyStr(intent.getStringExtra(Intent.EXTRA_TEXT), false);
      String stype = StrUtils.getNonEmptyStr(intent.getType(), false);
      Uri imageUri1 = (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);
      if (sText.toLowerCase().startsWith("http")) {
        // processIntentHttp(sText);
        if (!FlavourConstants.PREMIUM_FEATURES) {
          cr.showToast(R.string.only_in_premium);
          return true;
        }
        processIntentContent("", sText, "");
        return true;
      }
      if (StrUtils.getNonEmptyStr(intent.getType(), false).startsWith("image/")) {
        Uri imageUri = (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if (imageUri != null) {
          PictureCameDialog dlg = new PictureCameDialog(cr, imageUri, intent.getType(), "");
          dlg.show();
          return true;
        }
      } else {
        fileToOpen = StrUtils.getNonEmptyStr(intent.getStringExtra(Intent.EXTRA_SUBJECT), false);
        if (!StrUtils.isEmptyStr(fileToOpen)) {
          if (checkIsShortcuts(fileToOpen)) return true;
          String sText1 = StrUtils.getNonEmptyStr(intent.getStringExtra(Intent.EXTRA_TEXT), false);
          if (StrUtils.isEmptyStr(sText1)) cr.showToast(R.string.warn_empty_file_name);
        }
        return true;
      }
    }
    if (StrUtils.isEmptyStr(fileToOpen) && intent.getExtras() != null) {
      log.d("extras=" + intent.getExtras());
      fileToOpen =
          StrUtils.getNonEmptyStr(intent.getExtras().getString(CoolReader.OPEN_FILE_PARAM), false);
    }
    if (!StrUtils.isEmptyStr(fileToOpen)) {
      cr.mFileToOpenFromExt = fileToOpen;
      log.d("FILE_TO_OPEN = " + fileToOpen);
      if (checkOpenDocumentFormat(fileToOpen)) return true;
      if (checkPictureExtension(fileToOpen)) return true;
      // A local path is a book to open, not an external document to download: sending it to
      // ExternalDocCameDialog made the app try to parse the path as an URL and left a blank dialog.
      if (isLocalPath(fileToOpen)) {
        if (new java.io.File(localPathToCheck(fileToOpen)).exists())
          cr.loadDocumentExt(fileToOpen, "");
        else {
          cr.mFileToOpenFromExt = null;
          cr.showToast(cr.getString(R.string.cant_open_file, fileToOpen));
          // The activity was started by the intent and has no frame yet; give it time to settle
          // before switching to the root window, otherwise it stays on a blank black screen.
          BackgroundThread.instance()
              .postGUI(() -> cr.showRootWindow(), 700);
        }
        return true;
      }
      String stype = StrUtils.getNonEmptyStr(intent.getType(), false);
      processIntentContent(stype, uri, fileToOpen);
      return true;
    } else if (null != uri) {
      log.d("URI_TO_OPEN = " + uri);
      final String uriString = uri.toString();
      cr.mFileToOpenFromExt = uriString;
      cr.loadDocumentFromUri(
          uri,
          null,
          () ->
              BackgroundThread.instance()
                  .postGUI(
                      () -> {
                        // if document not loaded show error & then root window
                        ErrorDialog errDialog =
                            new ErrorDialog(
                                cr,
                                cr.getString(R.string.error),
                                cr.getString(R.string.cant_open_file, uriString));
                        errDialog.setOnDismissListener(dialog -> cr.showRootWindow());
                        errDialog.show();
                      },
                      500));
      return true;
    } else {
      log.d("No file to open");
      return false;
    }
  }
}
