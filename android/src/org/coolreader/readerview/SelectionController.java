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
package org.coolreader.readerview;

import android.app.SearchManager;
import android.content.Intent;
import android.text.ClipboardManager;
import java.util.regex.Pattern;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.BookmarkEditDialog;
import org.coolreader.crengine.FlavourConstants;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Selection;
import org.coolreader.crengine.SelectionToolbarDlg;
import org.coolreader.crengine.Settings;
import org.coolreader.dic.DicToastView;
import org.coolreader.dic.Dictionaries;
import org.coolreader.dic.DictsDlg;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

/**
 * Selection results: action dispatch (toolbar, copy, dictionary, bookmarks, search, TTS), clipboard
 * helpers and the selection mode toggle.
 *
 * <p>Phase C1 of the refactoring; ReaderView keeps updateSelection() and the public clipboard/mode
 * delegates used by the selection toolbar and dialogs.
 */
public class SelectionController {

  private static final Logger log = L.create("cr");

  private final ReaderView rv;
  private final CoolReader mActivity;

  public SelectionController(ReaderView rv) {
    this.rv = rv;
    this.mActivity = rv.getActivity();
  }

  public static boolean isMultiSelection(Selection sel) {
    String str = sel.text;
    if (str != null) {
      for (int i = 0; i < str.length(); i++) {
        if (Character.isWhitespace(str.charAt(i))) {
          return true;
        }
      }
    }
    return false;
  }

  private void showDic(
      Selection sel, boolean fullScreen, boolean bSkipDic, Dictionaries.DictInfo dict) {
    rv.getActivity().mDictionaries.setAdHocDict(dict);
    if ((!isMultiSelection(sel)) && (mActivity.ismDictWordCorrrection())) {
      if (!bSkipDic)
        mActivity.findInDictionary(StrUtils.dictWordCorrection(sel.text), fullScreen, null);
    } else {
      if (((!isMultiSelection(sel)) && (!bSkipDic)) || (isMultiSelection(sel)))
        mActivity.findInDictionary(sel.text, fullScreen, null);
    }
    if (!rv.getSettings().getBool(Settings.PROP_APP_SELECTION_PERSIST, false)) rv.clearSelection();
  }

  void onSelectionComplete(Selection sel, boolean fullScreen, boolean selMode) {
    // mActivity.showToast("startPos: "+sel.startPos+"; endPos: "+sel.endPos+
    //		"startX: "+sel.startX+"; startY: "+sel.startY+"; chapter: "+sel.chapter);
    boolean bSkipDic = mActivity.skipFindInDic;
    mActivity.skipFindInDic = false;
    rv.lastSelection = sel;
    int shortAction = rv.mSelectionAction;
    if ((rv.selectionModeWasActive || selMode)
        && (rv.mSelection2Action != Settings.SELECTION_ACTION_SAME_AS_COMMON))
      shortAction = rv.mSelection2Action;
    if ((rv.inspectorModeActive)
        && (rv.mSelection3Action != Settings.SELECTION_ACTION_SAME_AS_COMMON))
      shortAction = rv.mSelection3Action;
    int longAction = rv.mSelectionActionLong;
    if ((rv.selectionModeWasActive || selMode)
        && (rv.mSelection2ActionLong != Settings.SELECTION_ACTION_SAME_AS_COMMON))
      longAction = rv.mSelection2ActionLong;
    if ((rv.inspectorModeActive)
        && (rv.mSelection3ActionLong != Settings.SELECTION_ACTION_SAME_AS_COMMON))
      longAction = rv.mSelection3ActionLong;
    int multiAction = rv.mMultiSelectionAction;
    if ((rv.selectionModeWasActive || selMode)
        && (rv.mMultiSelection2Action != Settings.SELECTION_ACTION_SAME_AS_COMMON))
      multiAction = rv.mMultiSelection2Action;
    if ((rv.inspectorModeActive)
        && (rv.mMultiSelection3Action != Settings.SELECTION_ACTION_SAME_AS_COMMON))
      multiAction = rv.mMultiSelection3Action;
    int iSelectionAction;
    int iSelectionAction1 =
        (rv.lastDuration > rv.getDoubleClickInterval()) ? longAction : shortAction;
    iSelectionAction = isMultiSelection(sel) ? multiAction : iSelectionAction1;
    // if (selMode) iSelectionAction = rv.mMultiSelectionAction;
    switch (iSelectionAction) {
      case Settings.SELECTION_ACTION_TOOLBAR:
        SelectionToolbarDlg.showDialog(mActivity, rv, sel);
        break;
      case Settings.SELECTION_ACTION_TOOLBAR_SHORT:
        SelectionToolbarDlg.showDialogShort(mActivity, rv, sel);
        break;
      case Settings.SELECTION_ACTION_COPY:
        copyToClipboardAndToast(sel.text);
        rv.clearSelection();
        break;
      case Settings.SELECTION_ACTION_COPY_WITH_PUNCT:
        copyToClipboardWithPunctAndToast(sel.text);
        rv.clearSelection();
        break;
      case Settings.SELECTION_ACTION_DICTIONARY:
        if ((!isMultiSelection(sel)) && (mActivity.ismDictWordCorrrection())) {
          if (!bSkipDic)
            mActivity.findInDictionary(StrUtils.dictWordCorrection(sel.text), fullScreen, null);
        } else {
          if (((!isMultiSelection(sel)) && (!bSkipDic)) || (isMultiSelection(sel)))
            mActivity.findInDictionary(sel.text, fullScreen, null);
        }
        if (!rv.getSettings().getBool(Settings.PROP_APP_SELECTION_PERSIST, false))
          rv.clearSelection();
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_1:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary);
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_2:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary2);
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_3:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary3);
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_4:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary4);
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_5:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary5);
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_6:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary6);
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_7:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary7);
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_8:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary8);
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_9:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary9);
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_10:
        showDic(sel, fullScreen, bSkipDic, rv.getActivity().mDictionaries.currentDictionary10);
        break;
      case Settings.SELECTION_ACTION_BOOKMARK:
        rv.clearSelection();
        rv.showNewBookmarkDialog(sel, Bookmark.TYPE_COMMENT, "");
        break;
      case Settings.SELECTION_ACTION_BOOKMARK_QUICK:
        if (sel != null) {
          rv.clearSelection();
          Bookmark bmk = new Bookmark();
          bmk.setType(Bookmark.TYPE_COMMENT);
          bmk.setPosText(sel.text);
          bmk.setStartPos(sel.startPos);
          bmk.setEndPos(sel.endPos);
          bmk.setPercent(sel.percent);
          bmk.setTitleText(sel.chapter);
          bmk.setIsCustomColor(0);
          bmk.setCustomColor(Utils.colorToHex(0));
          bmk.setShortContext(BookmarkEditDialog.getContextText(mActivity, sel.text));
          bmk.setFullContext(BookmarkEditDialog.getFullContextText(mActivity));
          rv.addBookmark(bmk);
        }
        break;
      case Settings.SELECTION_ACTION_FIND:
        rv.clearSelection();
        rv.showSearchDialog(sel.text);
        break;
      case Settings.SELECTION_ACTION_SEARCH_WEB:
        final Intent emailIntent = new Intent(Intent.ACTION_WEB_SEARCH);
        emailIntent.putExtra(SearchManager.QUERY, sel.text.trim());
        mActivity.startActivity(emailIntent);
        break;
      case Settings.SELECTION_ACTION_SEND_TO:
        rv.sendQuotationInEmail(sel);
        break;
      case Settings.SELECTION_ACTION_USER_DIC:
        if ((!FlavourConstants.PRO_FEATURES) && (!FlavourConstants.PREMIUM_FEATURES)) {
          mActivity.showToast(R.string.only_in_pro);
          break;
        }
        rv.showNewBookmarkDialog(sel, Bookmark.TYPE_USER_DIC, "");
        break;
      case Settings.SELECTION_ACTION_CITATION:
        if ((!FlavourConstants.PRO_FEATURES) && (!FlavourConstants.PREMIUM_FEATURES)) {
          mActivity.showToast(R.string.only_in_pro);
          break;
        }
        rv.showNewBookmarkDialog(sel, Bookmark.TYPE_CITATION, "");
        break;
      case Settings.SELECTION_ACTION_DICTIONARY_LIST:
        DictsDlg dlg = new DictsDlg(mActivity, rv, sel.text, null, false);
        dlg.show();
        // Keep the highlight while the chooser is open; DictsDlg clears it only
        // after an actual dictionary selection.
        break;
      case Settings.SELECTION_ACTION_COMBO:
        if (!FlavourConstants.PREMIUM_FEATURES) {
          mActivity.showToast(R.string.only_in_premium);
          return;
        }
        Dictionaries.DictInfo di = mActivity.getCurOrFirstOnlineDic();
        if (di != null) {
          if (!StrUtils.isEmptyStr(sel.text)) {
            mActivity.mDictionaries.setAdHocDict(di);
            mActivity.findInDictionary(
                sel.text,
                fullScreen,
                null,
                new CoolReader.DictionaryCallback() {

                  @Override
                  public boolean showDicToast() {
                    return true;
                  }

                  @Override
                  public boolean saveToHist() {
                    return false;
                  }

                  @Override
                  public void done(String result, String dslStruct) {
                    SelectionToolbarDlg.saveUserDic(false, result, sel, mActivity, rv, dslStruct);
                  }

                  @Override
                  public void fail(Exception e, String msg) {
                    mActivity.showToast(msg);
                  }
                });
          }
        }
        break;
      case Settings.SELECTION_ACTION_SUPER_COMBO:
        if (!FlavourConstants.PREMIUM_FEATURES) {
          mActivity.showToast(R.string.only_in_premium);
          return;
        }
        di = mActivity.getCurOrFirstOnlineDic();
        if (di != null) {
          if (!StrUtils.isEmptyStr(sel.text)) {
            mActivity.mDictionaries.setAdHocDict(di);
            mActivity.findInDictionary(
                sel.text,
                false,
                null,
                new CoolReader.DictionaryCallback() {

                  @Override
                  public boolean showDicToast() {
                    return false;
                  }

                  @Override
                  public boolean saveToHist() {
                    return false;
                  }

                  @Override
                  public void done(String result, String dslStruct) {
                    SelectionToolbarDlg.saveUserDic(false, result, sel, mActivity, rv, dslStruct);
                    SelectionToolbarDlg.sendTo2(result, sel, mActivity);
                  }

                  @Override
                  public void fail(Exception e, String msg) {
                    mActivity.showToast(msg);
                  }
                });
          }
        }
        break;

      case Settings.SELECTION_ACTION_SPEAK_SELECTION:
        if (sel != null)
          if (!StrUtils.isEmptyStr(sel.text)) DicToastView.sayTTS(mActivity, sel.text, null);
        break;

      default:
        rv.clearSelection();
        break;
    }
  }

  public void copyToClipboard(String text) {
    if (text != null && text.length() > 0) {
      ClipboardManager cm = mActivity.getClipboardmanager();
      cm.setText(text);
      log.i("Setting clipboard text: " + text);
      // mActivity.showToast(mActivity.getString(R.string.copied_to_cb));
    }
  }

  public void copyToClipboardAndToast(String text) {
    if (text != null && text.length() > 0) {
      ClipboardManager cm = mActivity.getClipboardmanager();
      cm.setText(text);
      log.i("Setting clipboard text: " + text);
      mActivity.showToast(mActivity.getString(R.string.copied_to_cb));
    }
  }

  public void copyToClipboardWithPunctAndToast(String text) {
    if (text != null && text.length() > 0) {
      String text2 = StrUtils.getNonEmptyStr(text, false);
      int curPage = mActivity.getReaderView().getDoc().getCurPage();
      String sPageText =
          StrUtils.getNonEmptyStr(mActivity.getReaderView().getPageTextFromEngine(curPage), false);
      String textSrink = text2;
      boolean found = false;
      if (sPageText.contains(textSrink)) {
        int ind = sPageText.indexOf(textSrink);
        if (sPageText.length() > ind + textSrink.length() + 1) {
          String next = sPageText.substring(ind + textSrink.length(), ind + textSrink.length() + 1);
          found = true;
          if (Pattern.matches("\\p{Punct}", next)) text2 = text2 + next;
        }
      }
      // if the text spans more than one page
      while ((!found) && (textSrink.length() > 0)) {
        textSrink = textSrink.substring(1); // reduce by 1 sym
        if (sPageText.startsWith(textSrink)) {
          String next = sPageText.substring(textSrink.length(), textSrink.length() + 1);
          found = true;
          if (Pattern.matches("\\p{Punct}", next)) text2 = text2 + next;
        }
      }
      ClipboardManager cm = mActivity.getClipboardmanager();
      cm.setText(text2);
      log.i("Setting clipboard text: " + text2);
      mActivity.showToast(mActivity.getString(R.string.copied_to_cb));
    }
  }

  public void toggleSelectionMode() {
    rv.selectionModeActive = !rv.selectionModeActive;
    rv.inspectorModeActive = false;
    rv.toggleScreenUpdateModeMode(false);
    mActivity.updateSavingMark(
        mActivity.getString(
            rv.selectionModeActive
                ? R.string.action_toggle_selection_mode_on
                : R.string.action_toggle_selection_mode_off));
    rv.bookView.draw(false);
  }
}
