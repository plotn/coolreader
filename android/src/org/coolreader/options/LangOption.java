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

import java.util.Locale;
import org.coolreader.R;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.OptionOwner;
import org.coolreader.crengine.Settings;

public class LangOption extends ListOption {

  final BaseActivity mActivity;

  public LangOption(BaseActivity activity, OptionOwner owner, String filter) {
    super(
        owner,
        activity.getString(R.string.options_app_locale),
        Settings.PROP_APP_LOCALE,
        activity.getString(R.string.options_app_locale_add_info),
        filter);
    mActivity = activity;
    for (Settings.Lang lang : Settings.Lang.values()) {
      Locale l = lang.getLocale();
      String s = "";
      if (l != null) s = lang.getLocale().getDisplayName();
      add(lang.code, mActivity.getString(lang.nameId), s);
    }
    if (mProperties.getProperty(property) == null)
      mProperties.setProperty(property, Settings.Lang.DEFAULT.code);
    this.updateFilteredMark(Settings.Lang.DEFAULT.code);
  }
}
