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

import org.coolreader.crengine.OptionOwner;

public class IconsBoolOption extends BoolOption {

  final OptionsDialog mOptionsDialog;

  public IconsBoolOption(
      OptionsDialog od,
      OptionOwner owner,
      String label,
      String property,
      String addInfo,
      String filter) {
    super(owner, label, property, addInfo, filter, false);
    mOptionsDialog = od;
  }

  public void onSelect() {
    if (!enabled) return;
    mProperties.setProperty(property, "1".equals(mProperties.getProperty(property)) ? "0" : "1");
    if (null != onChangeHandler) onChangeHandler.run();
    mOptionsDialog.showIcons = mProperties.getBool(property, true);
    refreshList();
    mOptionsDialog.mOptionsStyles.refresh();
    mOptionsDialog.mOptionsCSS.refresh();
    mOptionsDialog.mOptionsPage.refresh();
    mOptionsDialog.mOptionsApplication.refresh();
    mOptionsDialog.mOptionsControls.refresh();
    if (null != mOptionsDialog.mOptionsCloudSync) {
      mOptionsDialog.mOptionsCloudSync.refresh();
    }
  }
}
