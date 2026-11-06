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
package org.coolreader.eink;

import android.content.Context;
import android.view.View;
import java.util.List;

public class EinkScreenDummy implements EinkScreen {

  private boolean mSelectionActive = false;

  @Override
  public void setupController(
      EinkUpdateMode mode, int updateInterval, View view, boolean noRegal, boolean noResetCount) {}

  @Override
  public void setNeedBypass(int needBypass) {}

  @Override
  public void setDeepUpdateInterval(int deepUpdateInterval) {}

  @Override
  public void setRegal(boolean regal) {}

  @Override
  public void setSelectionActive(boolean selectionActive) {
    mSelectionActive = selectionActive;
  }

  @Override
  public void setExtraDelayFullRefresh(int extraDelayFullRefresh) {}

  @Override
  public void setScreenFullUpdateMethod(int screenFullUpdateMethod) {}

  @Override
  public void prepareController(View view, boolean isPartially) {}

  @Override
  public void updateController(View view, boolean isPartially) {}

  @Override
  public void refreshScreen(View view) {}

  @Override
  public EinkUpdateMode getUpdateMode() {
    return EinkUpdateMode.Unspecified;
  }

  @Override
  public int getUpdateInterval() {
    return 0;
  }

  @Override
  public int getDeepUpdateInterval() {
    return 0;
  }

  @Override
  public int getFrontLightValue(Context context) {
    return 0;
  }

  @Override
  public boolean setFrontLightValue(Context context, int value) {
    return false;
  }

  @Override
  public int getWarmLightValue(Context context) {
    return 0;
  }

  @Override
  public boolean setWarmLightValue(Context context, int value) {
    return false;
  }

  @Override
  public List<Integer> getFrontLightLevels(Context context) {
    return null;
  }

  @Override
  public List<Integer> getWarmLightLevels(Context context) {
    return null;
  }

  @Override
  public boolean isAppOptimizationEnabled() {
    return false;
  }
}
