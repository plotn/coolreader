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

import android.view.View;
import org.coolreader.R;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.BaseDialog;
import org.coolreader.crengine.OptionOwner;

public class DeviceTurnOption extends SubmenuOption {

  final BaseActivity mActivity;

  public DeviceTurnOption(
      BaseActivity activity,
      OptionOwner owner,
      String label,
      String property,
      String addInfo,
      String filter) {
    super(owner, label, property, addInfo, filter);
    mActivity = activity;
    this.mProperties = owner.getProperties();
  }

  View grid;

  public String getValueLabel() {
    return ">";
  }

  public void onSelect() {
    if (!enabled) return;
    grid = mInflater.inflate(R.layout.device_turn_options, null);
    BaseDialog dlg =
        new DeviceTurnDialog("DeviceTurnDialog", mActivity, mProperties, label, grid, false, false);
    dlg.setView(grid);
    dlg.show();
  }
}
