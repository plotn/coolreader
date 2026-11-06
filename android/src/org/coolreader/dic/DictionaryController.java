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
package org.coolreader.dic;

import android.view.View;
import com.google.gson.Gson;
import java.util.HashMap;
import org.coolreader.CoolReader;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Settings;
import org.coolreader.dic.Dictionaries.DictionaryException;
import org.coolreader.dic.struct.DicStruct;
import org.coolreader.options.OptionsDialog;
import org.coolreader.crengine.DicSearchHistoryEntry;
import org.coolreader.userdic.UserDicDlg;
import org.coolreader.userdic.UserDicEntry;
import org.coolreader.utils.StrUtils;

/**
 * Dictionary lookup entry point.
 *
 * <p>Extracted from CoolReader (phase B1 of the refactoring): word trimming, the "searching in
 * dictionary" indicator, dispatching to the current dictionary and the dictionary selection
 * setters. CoolReader keeps the public methods as thin delegates, so all call sites are unchanged.
 */
public class DictionaryController {

  private static final Logger log = L.create("cr");

  private final CoolReader cr;
  private final Dictionaries dictionaries;

  public DictionaryController(CoolReader cr, Dictionaries dictionaries) {
    this.cr = cr;
    this.dictionaries = dictionaries;
  }

  public void findInDictionary(String s, boolean fullScreen, View view) {
    findInDictionary(s, fullScreen, view, null, true);
  }

  public void findInDictionary(
      String s, boolean fullScreen, View view, CoolReader.DictionaryCallback dcb) {
    findInDictionary(s, fullScreen, view, dcb, true);
  }

  /** useUserDicPriority=false is used after an explicit dictionary choice in DictsDlg. */
  public void findInDictionary(
      String s,
      boolean fullScreen,
      View view,
      CoolReader.DictionaryCallback dcb,
      boolean useUserDicPriority) {
    if (s != null && s.length() != 0) {
      int start, end;

      // Skip over non-letter characters at the beginning and end of the search string
      for (start = 0; start < s.length(); start++)
        if (Character.isLetterOrDigit(s.charAt(start))) break;
      for (end = s.length() - 1; end >= start; end--)
        if (Character.isLetterOrDigit(s.charAt(end))) break;

      if (end > start) {
        final String pattern = s.substring(start, end + 1);

        // a plate at the bottom of the screen, so the user sees that the
        // lookup is in progress (online and slow dictionaries)
        cr.showDicSearchIndicator();
        BackgroundThread.instance()
            .postBackground(() ->
                BackgroundThread.instance()
                    .postGUI(
                        () ->
                            findInDictionaryInternal(
                                pattern, fullScreen, view, dcb, useUserDicPriority),
                        100));
      }
    }
  }

  /** Show a saved user-dictionary card instead of searching dictionaries, if enabled. */
  private boolean tryShowUserDicCard(String word) {
    if (!cr.settings().getBool(Settings.PROP_APP_USER_DIC_PRIORITY, true)) return false;
    HashMap<String, UserDicEntry> map = cr.getmUserDic();
    if (map == null || StrUtils.isEmptyStr(word)) return false;
    String w = word.replace("\u200A", "").trim();
    if (w.isEmpty()) return false;
    UserDicEntry found = null;
    Object direct = map.get("0" + w.toLowerCase());
    if (direct instanceof UserDicEntry) found = (UserDicEntry) direct;
    if (found == null) {
      for (UserDicEntry ude : map.values()) {
        String key = ude.getDic_word();
        if (key == null) continue;
        for (String variant : key.split("~")) {
          if (variant.replace("|", "").trim().equalsIgnoreCase(w)) {
            found = ude;
            break;
          }
        }
        if (found != null) break;
      }
    }
    String transl = null;
    String dslJson = null;
    DicSearchHistoryEntry historyEntry = null;
    if (found != null) {
      transl = StrUtils.getNonEmptyStr(found.getDic_word_translate(), false);
      dslJson = found.getDslStruct();
    } else {
      // Words shown on the user-dictionary panel may come from the translation history.
      for (DicSearchHistoryEntry dshe : UserDicDlg.mDicSearchHistoryAll) {
        String key = dshe.getSearch_text();
        if (key == null) continue;
        boolean matches = false;
        for (String variant : key.split("~")) {
          if (variant.replace("|", "").trim().equalsIgnoreCase(w)) {
            matches = true;
            break;
          }
        }
        if (!matches) continue;
        transl = StrUtils.getNonEmptyStr(dshe.getText_translate(), false);
        dslJson = dshe.getDslStruct();
        historyEntry = dshe;
        break;
      }
    }
    if (transl == null || transl.isEmpty()
        || transl.startsWith("#~#~") || transl.startsWith("#~!#~")) return false;
    DicStruct dsl = null;
    if (!StrUtils.isEmptyStr(dslJson)) {
      try {
        dsl = new Gson().fromJson(dslJson, DicStruct.class);
      } catch (Exception e) {
        dsl = null;
      }
    }
    cr.hideDicSearchIndicator();
    if (dsl != null)
      cr.showDicToastExt(
          w, StrUtils.updateText(transl, true), DicToastView.IS_USERDIC, "", null, dsl, false);
    else cr.showSToast("*" + StrUtils.updateText(transl, true), w);
    if (found != null) {
      cr.getDB().saveUserDic(found, UserDicEntry.ACTION_UPDATE_CNT);
      found.setSeen_count(found.getSeen_count() + 1);
      found.setLast_access_time(System.currentTimeMillis());
    } else if (historyEntry != null) {
      historyEntry.setLast_access_time(System.currentTimeMillis());
      historyEntry.setSeen_count(
          historyEntry.getSeen_count() == null ? 1 : historyEntry.getSeen_count() + 1);
      cr.getDB().updateDicSearchHistory(historyEntry, DicSearchHistoryEntry.ACTION_SAVE, cr);
    }
    // The live selection replaces the page word highlighting; restore the panel highlights.
    BackgroundThread.instance().postGUI(() -> cr.updateUserDicWords(), 300);
    return true;
  }

  private void findInDictionaryInternal(
      String s,
      boolean fullScreen,
      View view,
      CoolReader.DictionaryCallback dcb,
      boolean useUserDicPriority) {
    log.d("lookup in dictionary: " + s);
    if (useUserDicPriority
        && cr.settings().getBool(Settings.PROP_APP_USER_DIC_PRIORITY, true)
        && (cr.getmUserDic() == null || !cr.isDicHistoryLoaded())) {
      cr.ensureUserDicLoaded(
          () -> findInDictionaryInternal(s, fullScreen, view, dcb, useUserDicPriority));
      return;
    }
    if (useUserDicPriority && tryShowUserDicCard(s)) return;
    // hide the "searching" plate as soon as the result is delivered
    final CoolReader.DictionaryCallback callback =
        dcb == null
            ? null
            : new CoolReader.DictionaryCallback() {
              public boolean showDicToast() {
                return dcb.showDicToast();
              }

              public boolean saveToHist() {
                return dcb.saveToHist();
              }

              public void done(String result, String dslStruct) {
                cr.hideDicSearchIndicator();
                dcb.done(result, dslStruct);
              }

              public void fail(Exception e, String msg) {
                cr.hideDicSearchIndicator();
                dcb.fail(e, msg);
              }
            };
    try {
      dictionaries.findInDictionary(s, fullScreen, view, false, callback);
    } catch (DictionaryException e) {
      if (e.getMessage().contains("is not installed")) {
        cr.optionsFilter = "";
        cr.showOptionsDialogExt(OptionsDialog.Mode.READER, Settings.PROP_DICTIONARY_TITLE);
      }
      cr.hideDicSearchIndicator();
      cr.showToast(e.getMessage());
    }
  }

  public Dictionaries.DictInfo getCurOrFirstOnlineDic() {
    Dictionaries.DictInfo di1 = dictionaries.getCurDict();
    if (di1 != null) if (di1.isOnline()) return di1;
    for (final Dictionaries.DictInfo di : dictionaries.getAddDicts()) {
      if (di.isOnline()) return di;
    }
    return null;
  }

  public void showDictionary(boolean fullScreen) {
    findInDictionaryInternal(null, fullScreen, null, null, true);
  }

  public void setDict(String id) {
    dictionaries.setDict(id, cr);
  }

  public void setDict2(String id) {
    dictionaries.setDict2(id, cr);
  }

  public void setDict3(String id) {
    dictionaries.setDict3(id, cr);
  }

  public void setDict4(String id) {
    dictionaries.setDict4(id, cr);
  }

  public void setDict5(String id) {
    dictionaries.setDict5(id, cr);
  }

  public void setDict6(String id) {
    dictionaries.setDict6(id, cr);
  }

  public void setDict7(String id) {
    dictionaries.setDict7(id, cr);
  }

  public void setDict8(String id) {
    dictionaries.setDict8(id, cr);
  }

  public void setDict9(String id) {
    dictionaries.setDict9(id, cr);
  }
}
