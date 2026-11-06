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
package org.coolreader.options;

import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.Properties;
import org.coolreader.crengine.Settings;
import org.coolreader.dic.Dictionaries;
import org.coolreader.dic.Dictionaries.DictInfo;
import org.coolreader.utils.StrUtils;

/**
 * Dictionary action values: decorating selection-action labels with the chosen dictionary and
 * resolving them back to a DictInfo.
 *
 * <p>Phase OD2 of the OptionsDialog refactoring; OptionsDialog keeps static delegates for existing
 * callers (ReaderSurface, dialogs, ListOptionAction).
 */
public class DictionaryOptions {

  public static String updDicValue(
      String value, Properties mProperties, CoolReader mActivity, boolean isShort) {
    String sfind = mActivity.getString(R.string.options_selection_action_dictionary);
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_1))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_2))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY_2, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_3))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY_3, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_4))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY_4, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_5))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY_5, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_6))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY_6, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_7))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY_7, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_8))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY_8, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_9))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY_9, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_10))) {
      String val = mProperties.getProperty(Settings.PROP_APP_DICTIONARY_10, "");
      if (!StrUtils.isEmptyStr(val)) value = value + ": " + val;
      DictInfo di = Dictionaries.findById(val, mActivity);
      if (di != null) {
        String sAdd = di.getAddText(mActivity);
        if (!StrUtils.isEmptyStr(sAdd)) value = value + " (" + sAdd + ")";
      }
    }
    if (isShort) value = StrUtils.getNonEmptyStr(value, true).replace(sfind + ":", "").trim();
    if (isShort) value = StrUtils.getNonEmptyStr(value, true).replace(sfind, "").trim();
    return value;
  }

  public static DictInfo getDicValue(String value, Properties mProperties, CoolReader mActivity) {
    String sfind = mActivity.getString(R.string.options_selection_action_dictionary);
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary))) {
      return mActivity.mDictionaries.currentDictionary;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_1))) {
      return mActivity.mDictionaries.currentDictionary;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_2))) {
      return mActivity.mDictionaries.currentDictionary2;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_3))) {
      return mActivity.mDictionaries.currentDictionary3;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_4))) {
      return mActivity.mDictionaries.currentDictionary4;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_5))) {
      return mActivity.mDictionaries.currentDictionary5;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_6))) {
      return mActivity.mDictionaries.currentDictionary6;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_7))) {
      return mActivity.mDictionaries.currentDictionary7;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_8))) {
      return mActivity.mDictionaries.currentDictionary8;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_9))) {
      return mActivity.mDictionaries.currentDictionary9;
    }
    if (StrUtils.getNonEmptyStr(value, false)
        .equals(mActivity.getString(R.string.options_selection_action_dictionary_10))) {
      return mActivity.mDictionaries.currentDictionary10;
    }
    return null;
  }
}
