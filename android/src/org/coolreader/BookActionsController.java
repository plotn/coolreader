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

import android.annotation.TargetApi;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import androidx.documentfile.provider.DocumentFile;
import java.io.File;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.FileBrowser;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.FileInfoOperationListener;
import org.coolreader.crengine.Services;
import org.coolreader.crengine.Settings;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

/**
 * Book and folder actions: delete, move to the books folder and shortcut creation, including the
 * SAF fallback when a file cannot be deleted with plain Java I/O.
 *
 * <p>Phase B8 of the refactoring; CoolReader keeps public delegates for the methods called from
 * FileBrowser and the book dialogs.
 */
public class BookActionsController {

  private final CoolReader cr;

  private int mFolderDeleteRetryCount = 0;

  public BookActionsController(CoolReader cr) {
    this.cr = cr;
  }

  public void askDeleteBook(final FileInfo item, FileBrowser.FileInfoCallbackExt cb) {
    cr.askConfirmation(
        R.string.win_title_confirm_book_delete,
        () -> {
          cr.closeBookIfOpened(item);
          FileInfo file = Services.getScanner().findFileInTree(item);
          if (file == null) file = item;
          final FileInfo finalFile = file;
          if (file.deleteFile()) {
            cr.waitForCRDBService(() -> {
              Services.getHistory().removeBookInfo(cr.getDB(), finalFile, true, true);
              BackgroundThread.instance()
                  .postGUI(
                      () -> {
                        if (cb != null) cb.onComplete(finalFile);
                        else cr.directoryUpdated(finalFile.parent, null);
                      },
                      500);
            });
          } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
              DocumentFile documentFile = null;
              Uri sdCardUri = cr.getExtSDURIByFileInfo(file);
              if (sdCardUri != null) documentFile = Utils.getDocumentFile(file, cr, sdCardUri);
              if (null != documentFile) {
                if (documentFile.delete()) {
                  cr.waitForCRDBService(() -> {
                    Services.getHistory().removeBookInfo(cr.getDB(), finalFile, true, true);
                    BackgroundThread.instance()
                        .postGUI(
                            () -> {
                              if (cb != null) cb.onComplete(finalFile);
                              else cr.directoryUpdated(finalFile.parent);
                            },
                            500);
                  });
                } else {
                  cr.showToast(R.string.could_not_delete_file, file);
                }
              } else {
                cr.showToast(R.string.choose_root_sd);
                cr.mOpenDocumentTreeArg = file;
                cr.mOpenDocumentTreeCommand = CoolReader.ODT_CMD_DEL_FILE;
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                cr.startActivityForResult(intent, CoolReader.REQUEST_CODE_OPEN_DOCUMENT_TREE);
              }
            } else {
              if (cb != null) cb.onError(item, null);
              cr.showToast(R.string.could_not_delete_file, file);
            }
          }
        });
  }

  public void askMoveBook(final FileInfo item, FileBrowser.FileInfoCallbackExt cb) {
    cr.askConfirmation(
        R.string.move_to_books,
        () -> {
          cr.closeBookIfOpened(item);
          FileInfo downloadDir = Services.getScanner().getDownloadDirectory();
          String subdir = null;
          if (!StrUtils.isEmptyStr(item.getAuthors())) {
            int naming = cr.settings().getInt(Settings.PROP_APP_CLOUD_SAVE_FOLDER_NAMING, 0);
            subdir = Utils.transcribeFileName(item.getAuthors(), naming);
            if (subdir.length() > FileBrowser.MAX_SUBDIR_LEN)
              subdir = subdir.substring(0, FileBrowser.MAX_SUBDIR_LEN);
          } else {
            subdir = "NoAuthor";
          }
          File resultDir = new File(downloadDir.getPathName());
          resultDir = new File(resultDir, subdir);
          resultDir.mkdirs();
          String bookFolder = resultDir.getAbsolutePath();
          cr.waitForCRDBService(() -> {
            cr.getDB()
                .moveBookToFolder(
                    item,
                    bookFolder,
                    false,
                    o -> {
                      if ((boolean) o)
                        BackgroundThread.instance()
                            .postGUI(
                                () -> {
                                  cr.showToast(R.string.moved_to_books);
                                  {
                                    if (cb != null) cb.onComplete(item);
                                    else cr.directoryUpdated(item.parent);
                                  }
                                },
                                500);
                      else
                        BackgroundThread.instance()
                            .postGUI(
                                () -> {
                                  cr.showToast(R.string.cannot_move_to_books);
                                  {
                                    if (cb != null) cb.onError(item, null);
                                    else cr.directoryUpdated(item.parent);
                                  }
                                },
                                500);
                    });
          });
        });
  }

  public void askDeleteFolder(final FileInfo item) {
    cr.askConfirmation(
        R.string.win_title_confirm_folder_delete,
        () -> {
          mFolderDeleteRetryCount = 0;
          deleteFolder(item);
        });
  }

  void deleteFolder(final FileInfo item) {
    if (mFolderDeleteRetryCount > 3) return;
    if (item != null && item.isDirectory && !item.isOPDSDir() && !item.isOnlineCatalogPluginDir()) {
      FileInfoOperationListener bookDeleteCallback =
          (fileInfo, errorStatus) -> {
            if (0 == errorStatus && null != fileInfo.format) {
              BackgroundThread.instance()
                  .executeGUI(() -> {
                    cr.waitForCRDBService(() ->
                        Services.getHistory().removeBookInfo(cr.getDB(), fileInfo, true, true));
                  });
            }
          };
      BackgroundThread.instance()
          .postBackground(() ->
              Utils.deleteFolder(
                  item,
                  bookDeleteCallback,
                  (fileInfo, errorStatus) -> {
                    if (0 == errorStatus) {
                      BackgroundThread.instance()
                          .executeGUI(() -> cr.directoryUpdated(fileInfo.parent));
                    } else {
                      // Can't be deleted using standard Java I/O,
                      // Try DocumentFile interface...
                      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        Uri sdCardUri = cr.getExtSDURIByFileInfo(item);
                        if (null != sdCardUri) {
                          Utils.deleteFolderDocTree(
                              item,
                              cr,
                              sdCardUri,
                              bookDeleteCallback,
                              (fileInfo2, errorStatus2) -> {
                                BackgroundThread.instance()
                                    .executeGUI(() -> {
                                      if (0 == errorStatus2) {
                                        cr.directoryUpdated(fileInfo2.parent);
                                      } else {
                                        cr.showToast(R.string.choose_root_sd);
                                        mFolderDeleteRetryCount++;
                                        cr.mOpenDocumentTreeCommand = CoolReader.ODT_CMD_DEL_FOLDER;
                                        cr.mOpenDocumentTreeArg = item;
                                        Intent intent =
                                            new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                                        cr.startActivityForResult(
                                            intent, CoolReader.REQUEST_CODE_OPEN_DOCUMENT_TREE);
                                      }
                                    });
                              });
                        } else {
                          BackgroundThread.instance()
                              .executeGUI(() -> {
                                cr.showToast(R.string.choose_root_sd);
                                mFolderDeleteRetryCount++;
                                cr.mOpenDocumentTreeCommand = CoolReader.ODT_CMD_DEL_FOLDER;
                                cr.mOpenDocumentTreeArg = item;
                                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                                cr.startActivityForResult(
                                    intent, CoolReader.REQUEST_CODE_OPEN_DOCUMENT_TREE);
                              });
                        }
                      }
                    }
                  }));
    }
  }

  @TargetApi(23)
  public boolean createBookShortcut(FileInfo item, Bitmap bmp) {

    if (DeviceInfo.getSDKLevel() < 26) {
      cr.showToast("Shortcut creation cannot be guaranteed on systems below API26 (Android 8.0)");
    }
    final String sPathName = item.pathname;
    final String sPathName2 =
        item.isArchive && item.arcname != null ? new File(item.arcname).getPath() : null;
    String sPathNameF = sPathName2 == null ? sPathName : sPathName2;
    Intent shortcutIntent;

    if (DeviceInfo.getSDKLevel() >= 26) {
      shortcutIntent = new Intent(cr.getApplicationContext(), CoolReader.class);
    } else {
      shortcutIntent = new Intent();
      shortcutIntent.setClassName(cr, cr.getLocalClassName());
    }
    shortcutIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    shortcutIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
    shortcutIntent.setAction(Intent.ACTION_VIEW);

    if (DeviceInfo.getSDKLevel() >= 19) {
      shortcutIntent.setData(Uri.parse("coolreader://" + sPathNameF));
    } else {
      shortcutIntent.setData(Uri.parse("file://" + sPathNameF));
    }

    Intent addIntent = new Intent();
    addIntent.putExtra(Intent.EXTRA_SHORTCUT_INTENT, shortcutIntent);
    addIntent.putExtra(Intent.EXTRA_SHORTCUT_NAME, item.title);

    addIntent.putExtra(
        Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
        Intent.ShortcutIconResource.fromContext(
            cr.getApplicationContext(),
            Utils.resolveResourceIdByAttr(cr, R.attr.attr_icons8_book, R.drawable.icons8_book)
            //		R.drawable.cr3_browser_book_hc
            ));

    if (DeviceInfo.getSDKLevel() >= 26) {
      Icon icon =
          Icon.createWithResource(
              cr.getApplicationContext(),
              Utils.resolveResourceIdByAttr(cr, R.attr.attr_icons8_book, R.drawable.icons8_book)
              // R.drawable.cr3_browser_book_hc
              );
      if (bmp != null) icon = Icon.createWithBitmap(bmp);
      String shTitle =
          (StrUtils.isEmptyStr(item.title) ? item.getFilename().trim() : item.title.trim());
      boolean res = CoolReader.addShortCut(cr, shortcutIntent, icon, shTitle);
      if (res) cr.showToast(R.string.shortcut_created);
      return res;
    } else {
      addIntent.setAction("com.android.launcher.action.INSTALL_SHORTCUT");
      cr.sendBroadcast(addIntent);
      return true;
    }
  }
}
