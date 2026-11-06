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
package org.coolreader;

import org.coolreader.crengine.ReaderCommand;
import org.coolreader.crengine.Settings;
import org.coolreader.utils.Utils;

/**
 * Accelerometer-based page turning: detects the configured device "turn" positions (respecting
 * precision) and issues PAGEUP/PAGEDOWN commands when the device enters them, with a one-second
 * debounce.
 *
 * <p>Phase B15 of the refactoring; CoolReader keeps the PROP_APP_DEVICE_TURN* settings dispatch and
 * passes sensor events here.
 */
public class PageTurnDetector {

  private final CoolReader cr;

  private long lastTurn = 0;
  private boolean inTurnPosNow = false;
  private boolean inTurnBackPosNow = false;

  private boolean deviceTurnEnabled = false;
  private double coord1Fix = 999.0;
  private double coord2Fix = 999.0;
  private double coord3Fix = 999.0;
  private double coord1FixBack = 999.0;
  private double coord2FixBack = 999.0;
  private double coord3FixBack = 999.0;
  private boolean fixTurnCoord1 = false;
  private boolean fixTurnCoord2 = false;
  private boolean fixTurnCoord3 = false;
  private boolean fixTurnBackCoord1 = false;
  private boolean fixTurnBackCoord2 = false;
  private boolean fixTurnBackCoord3 = false;
  private double seekPrecision = 10.0;

  public PageTurnDetector(CoolReader cr) {
    this.cr = cr;
  }

  public boolean applySetting(String key, String value) {
    if (!key.startsWith(Settings.PROP_APP_DEVICE_TURN)) return false;
    if (key.equals(Settings.PROP_APP_DEVICE_TURN_ENABLE))
      deviceTurnEnabled = Utils.parseInt(value, 0) == 1 ? true : false;
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".coord_1"))
      coord1Fix = Utils.parseInt(value, 999);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".coord_2"))
      coord2Fix = Utils.parseInt(value, 999);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".coord_3"))
      coord3Fix = Utils.parseInt(value, 999);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".back_coord_1"))
      coord1FixBack = Utils.parseInt(value, 999);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".back_coord_2"))
      coord2FixBack = Utils.parseInt(value, 999);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".back_coord_3"))
      coord3FixBack = Utils.parseInt(value, 999);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".fix_turn_coord_1"))
      fixTurnCoord1 = "1".equals(value);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".fix_turn_coord_2"))
      fixTurnCoord2 = "1".equals(value);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".fix_turn_coord_3"))
      fixTurnCoord3 = "1".equals(value);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".fix_turn_back_coord_1"))
      fixTurnBackCoord1 = "1".equals(value);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".fix_turn_back_coord_2"))
      fixTurnBackCoord2 = "1".equals(value);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".fix_turn_back_coord_3"))
      fixTurnBackCoord3 = "1".equals(value);
    if (key.equals(Settings.PROP_APP_DEVICE_TURN + ".precision"))
      seekPrecision = Utils.parseInt(value, 10);
    return true;
  }

  public void check(float[] gravity) {
    if (!deviceTurnEnabled) return;
    // log.i("CPGTRN: enabled");
    double dCoord1 = gravity[0] * 100;
    double dCoord2 = gravity[1] * 100;
    double dCoord3 = gravity[2] * 100;
    // will we check turn
    if (!fixTurnCoord1) dCoord1 = 999;
    if (!fixTurnCoord2) dCoord2 = 999;
    if (!fixTurnCoord3) dCoord3 = 999;
    // log.i("CPGTRN: fixes = " + fixTurnCoord1 + ", " +
    //		fixTurnCoord2 + ", " + fixTurnCoord3);
    boolean inTurn = false;
    boolean inTurnBack = false;
    double gap = 0.0;
    if ((dCoord1 < 998.0) || (dCoord2 < 998.0) || (dCoord3 < 998.0)) {
      //	log.i("CPGTRN: in fix");
      inTurn = true;
      if ((dCoord1 < 998.0) && (coord1Fix < 998.0)) {
        gap = seekPrecision * 10.0;
        if ((coord1Fix < dCoord1 - gap) || (coord1Fix > dCoord1 + gap)) inTurn = false;
      }
      if (inTurn) {
        if ((dCoord2 < 998.0) && (coord2Fix < 998.0)) {
          gap = Math.abs(dCoord2) * seekPrecision / 100.0;
          if ((coord2Fix < dCoord2 - gap) || (coord2Fix > dCoord2 + gap)) inTurn = false;
        }
      }
      if (inTurn) {
        if ((dCoord3 < 998.0) && (coord3Fix < 998.0)) {
          gap = Math.abs(dCoord3) * seekPrecision / 100.0;
          if ((coord3Fix < dCoord3 - gap) || (coord3Fix > dCoord3 + gap)) inTurn = false;
        }
      }
      // log.i("CPGTRN: in turn = " + inTurn);
    }
    long thisTime = System.currentTimeMillis();
    if ((!inTurnPosNow)
        && (inTurn)
        && (thisTime - lastTurn > 1000)) { // we were not in turn, but we are now - so turn
      // log.i("CPGTRN: turned");
      inTurnPosNow = true;
      inTurnBackPosNow = false;
      lastTurn = System.currentTimeMillis();
      if (cr.mReaderView != null)
        if (cr.mCurrentFrame == cr.getmReaderFrame())
          cr.mReaderView.onCommand(ReaderCommand.DCMD_PAGEDOWN, 1, null);
      // tvTestArea.setText( "" + (Utils.parseInt(tvTestArea.getText().toString(), 1000) + 1));
    }
    if (!inTurn) inTurnPosNow = false;
    if (!inTurn) { // if we are not in turn now - so check back turn
      // log.i("CPGTRN: check back turn");
      dCoord1 = gravity[0] * 100;
      dCoord2 = gravity[1] * 100;
      dCoord3 = gravity[2] * 100;
      // log.i("CPGTRN: fixes back = " + fixTurnBackCoord1 + ", " +
      //		fixTurnBackCoord2 + ", " + fixTurnBackCoord3);
      if (!fixTurnBackCoord1) dCoord1 = 999;
      if (!fixTurnBackCoord2) dCoord2 = 999;
      if (!fixTurnBackCoord3) dCoord3 = 999;
      if ((dCoord1 < 998.0) || (dCoord2 < 998.0) || (dCoord3 < 998.0)) {
        // log.i("CPGTRN: in fix back");
        inTurnBack = true;
        if ((dCoord1 < 998.0) && (coord1FixBack < 998.0)) {
          gap = seekPrecision * 10.0;
          if ((coord1FixBack < dCoord1 - gap) || (coord1FixBack > dCoord1 + gap))
            inTurnBack = false;
        }
        if (inTurnBack) {
          if ((dCoord2 < 998.0) && (coord2FixBack < 998.0)) {
            gap = Math.abs(dCoord2) * seekPrecision / 100.0;
            if ((coord2FixBack < dCoord2 - gap) || (coord2FixBack > dCoord2 + gap))
              inTurnBack = false;
          }
        }
        if (inTurnBack) {
          if ((dCoord3 < 998.0) && (coord3FixBack < 998.0)) {
            gap = Math.abs(dCoord3) * seekPrecision / 100.0;
            if ((coord3FixBack < dCoord3 - gap) || (coord3FixBack > dCoord3 + gap))
              inTurnBack = false;
          }
        }
        // log.i("CPGTRN: in turn back = " + inTurnBack);
      }
      thisTime = System.currentTimeMillis();
      if ((!inTurnBackPosNow)
          && (inTurnBack)
          && (thisTime - lastTurn > 1000)) { // we were not in turn, but we are now - so turn
        // log.i("CPGTRN: turned back");
        inTurnPosNow = false;
        inTurnBackPosNow = true;
        lastTurn = System.currentTimeMillis();
        if (cr.mReaderView != null)
          if (cr.mCurrentFrame == cr.getmReaderFrame())
            cr.mReaderView.onCommand(ReaderCommand.DCMD_PAGEUP, 1, null);
      }
      if (!inTurnBack) inTurnBackPosNow = false;
    }
  }
}
