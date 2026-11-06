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
package org.coolreader.crengine;

import android.graphics.Rect;
import android.view.View;
import de.telekom.epub.utils.ScreenHelper;
import org.coolreader.eink.EinkScreen;

public class TolinoEpdController {
  private static final String LOG_TAG = TolinoEpdController.class.getSimpleName();

  public static boolean partialRefresh(View view, int mode, int waveform) {
    Rect r = new Rect();
    view.getGlobalVisibleRect(r);
    return partialRefresh(r.left, r.top, r.right, r.bottom, mode, waveform);
  }

  public static boolean partialRefresh(
      int left, int top, int right, int bottom, int mode, int waveform) {
    if ((right - left > 1) && (bottom - top > 1)) {
      return ScreenHelper.RegionalRefresh(left, top, right, bottom, mode, waveform) == 1;
    }
    return false;
  }

  public static void setMode(View view, EinkScreen.EinkUpdateMode mode) {
    switch (mode) {
      case Normal:
        ScreenHelper.FullRefresh();
        break;
      case FastQuality:
        partialRefresh(
            view, ScreenHelper.NATIVE_UPDATE_MODE_FULL, ScreenHelper.NATIVE_WAVEFORM_MODE_GC16);
        break;
      case Active:
        partialRefresh(
            view, ScreenHelper.NATIVE_UPDATE_MODE_FULL, ScreenHelper.NATIVE_WAVEFORM_MODE_A2);
        break;
    }
  }
}
