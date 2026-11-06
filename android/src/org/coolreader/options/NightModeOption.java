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

public class NightModeOption extends BoolOption {
  public NightModeOption(
      OptionOwner owner, String label, String property, String addInfo, String filter) {
    super(owner, label, property, addInfo, filter, false);
    this.updateFilteredMark("night");
  }

  public void onSelect() {
    if (!enabled) return;
    OptionsDialog.toggleDayNightMode(mProperties);
    refreshList();
  }
}
