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

import android.content.Context;
import org.coolreader.R;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.BaseDialog;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.OptionOwner;
import org.coolreader.crengine.Settings;
import org.coolreader.plugins.OnlineStorePluginManager;

public class PluginsOption extends SubmenuOption {

  // This is legacy and isnt used for time

  final BaseActivity mActivity;
  final Context mContext;

  public PluginsOption(
      BaseActivity activity,
      Context context,
      OptionOwner owner,
      String label,
      String addInfo,
      String filter) {
    super(owner, label, Settings.PROP_APP_PLUGIN_ENABLED, addInfo, filter);
    mActivity = activity;
    mContext = context;
  }

  public void onSelect() {
    if (!enabled) return;
    BaseDialog dlg = new BaseDialog("PluginsDialog", mActivity, label, false, false);
    OptionsListView listView = new OptionsListView(mContext, this);
    boolean defEnableLitres =
        mActivity.getCurrentLanguage().toLowerCase().startsWith("ru") && !DeviceInfo.POCKETBOOK;
    listView.add(
        new BoolOption(
                mOwner,
                "LitRes",
                Settings.PROP_APP_PLUGIN_ENABLED + "." + OnlineStorePluginManager.PLUGIN_PKG_LITRES,
                mActivity.getString(R.string.option_add_info_empty_text),
                this.lastFilteredValue,
                false)
            .setDefaultValue(defEnableLitres ? "1" : "0"));
    dlg.setView(listView);
    dlg.show();
  }

  public String getValueLabel() {
    return ">";
  }
}
