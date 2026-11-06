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

import android.graphics.Rect;
import org.coolreader.crengine.ReaderAction;
import org.coolreader.crengine.Settings;

/**
 * Tap-zone geometry and action resolution: which of the nine zones a point belongs to, which
 * ReaderAction a zone maps to for each tap type, and the zone-related settings (highlight on tap,
 * secondary tap action).
 *
 * <p>Phase C6 of the refactoring; TapHandler keeps the gesture state machine and calls this
 * controller directly, while ReaderView keeps the highlight rendering (it draws on the page
 * bitmap).
 */
public class TapZoneController {

  private final ReaderView rv;

  private int secondaryTapActionType = Settings.TAP_ACTION_TYPE_LONGPRESS;
  private boolean hiliteTapZoneOnTap = false;

  public TapZoneController(ReaderView rv) {
    this.rv = rv;
  }

  boolean applySetting(String key, String value) {
    boolean flg = "1".equals(value);
    if (key.equals(Settings.PROP_APP_TAP_ZONE_HILIGHT)) {
      hiliteTapZoneOnTap = flg;
      return true;
    }
    if (key.equals(Settings.PROP_APP_SECONDARY_TAP_ACTION_TYPE)) {
      secondaryTapActionType =
          flg ? Settings.TAP_ACTION_TYPE_DOUBLE : Settings.TAP_ACTION_TYPE_LONGPRESS;
      return true;
    }
    return false;
  }

  boolean isHiliteTapZoneOnTap() {
    return hiliteTapZoneOnTap;
  }

  public int getTapZone(int x, int y, int dx, int dy) {
    int nonSensL = rv.getActivity().settings().getInt(Settings.PROP_APP_TAP_ZONE_NON_SENS_LEFT, 0);
    nonSensL = nonSensL * dx / 2000;
    int nonSensR = rv.getActivity().settings().getInt(Settings.PROP_APP_TAP_ZONE_NON_SENS_RIGHT, 0);
    nonSensR = nonSensR * dx / 2000;
    if (x < nonSensL) return 0;
    if (x > (dx - nonSensR)) return 0;
    int x1 = (dx - nonSensL - nonSensR) / 3;
    int x2 = (dx - nonSensL - nonSensR) * 2 / 3;
    int y1 = dy / 3;
    int y2 = dy * 2 / 3;
    int zone = 0;
    if (y < y1) {
      if (x < x1 + nonSensL) zone = 1;
      else if (x < x2 + nonSensL) zone = 2;
      else zone = 3;
    } else if (y < y2) {
      if (x < x1 + nonSensL) zone = 4;
      else if (x < x2 + nonSensL) zone = 5;
      else zone = 6;
    } else {
      if (x < x1 + nonSensL) zone = 7;
      else if (x < x2 + nonSensL) zone = 8;
      else zone = 9;
    }
    return zone;
  }

  public ReaderAction findTapZoneAction(int zone, int tapActionType) {
    ReaderAction action = ReaderAction.NONE;
    boolean isSecondaryAction = (secondaryTapActionType == tapActionType);
    if (tapActionType == Settings.TAP_ACTION_TYPE_SHORT) {
      action = ReaderAction.findForTap(zone, rv.getSettings());
    } else {
      if (isSecondaryAction) action = ReaderAction.findForLongTap(zone, rv.getSettings());
      else if (rv.doubleTapSelectionEnabled || tapActionType == Settings.TAP_ACTION_TYPE_LONGPRESS)
        action = ReaderAction.START_SELECTION;
    }
    return action;
  }

  Rect tapZoneBounds(int startX, int startY, int maxX, int maxY) {
    if (startX < 0) startX = 0;
    if (startY < 0) startY = 0;
    if (startX > maxX) startX = maxX;
    if (startY > maxY) startY = maxY;
    int dx = (maxX + 2) / 3;
    int dy = (maxY + 2) / 3;
    int x0 = startX / dx * dx;
    int y0 = startY / dy * dy;
    return new Rect(x0, y0, x0 + dx, y0 + dy);
  }
}
