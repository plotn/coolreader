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

import android.os.Build;
import android.view.View;
import java.util.List;
import org.coolreader.CoolReader;
import org.coolreader.options.BacklightOption;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Settings;
import org.coolreader.eink.EinkScreen;
import org.coolreader.options.OptionsDialog;
import org.coolreader.utils.Utils;

/**
 * Handles the vertical swipe along the left or right screen edge that changes the screen
 * brightness: the e-ink front light (cold and/or warm) or the system backlight on ordinary devices.
 *
 * <p>All calculations are done in <em>levels</em>, not raw values: every device exposes its own list
 * of allowed brightness values (Onyx firmware reads it from sysfs, other devices use {@link
 * BacklightOption#mBacklightLevels}). A swipe over the whole screen height moves through the whole
 * list, so the gesture works the same on every device and with every brightness scale.
 */
class BrightnessSwipeController {

  public static final Logger log = L.create("rv");

  /** Swipe along the left edge. */
  static final int SIDE_LEFT = 0;
  /** Swipe along the right edge. */
  static final int SIDE_RIGHT = 1;
  /** Action: change the cold light value only. */
  static final int COLD_VALUE = 2;
  /** Action: change the warm light value only. */
  static final int WARM_VALUE = 3;

  /** Value to start from when the system brightness is selected instead of a fixed level. */
  private static final int SYSTEM_LEVEL_MIDDLE = 50;

  private final ReaderView rv;
  private final CoolReader activity;
  private final View surface;
  private final EinkScreen einkScreen;

  // State in level indexes. -1 means "the swipe is not active".
  private int prevY = -1;
  private int coldIndex = -1;
  private int coldValue = -1;
  private int warmIndex = -1;
  private int warmValue = -1;
  private int systemIndex = -1;
  private int systemValue = -1;

  BrightnessSwipeController(ReaderView rv) {
    this.rv = rv;
    this.activity = rv.getActivity();
    this.surface = rv.surface;
    this.einkScreen = rv.mEinkScreen;
  }

  private boolean isOnyxEink() {
    return DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink()) && DeviceInfo.EINK_ONYX;
  }

  private boolean isEink() {
    return DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink());
  }

  /** Reads the current brightness of the device into the level indexes. */
  void start(int startX, int startY, int type) {
    log.d("brightness swipe started, type=" + type);
    if (!isOnyxEink()) {
      systemValue = activity.getScreenBacklightLevel();
      systemIndex = OptionsDialog.findBacklightSettingIndex(systemValue);
      if (systemIndex == 0) {
        // "System default" cannot be adjusted relatively: start from the middle of the app scale so
        // the user can move both ways.
        systemValue = SYSTEM_LEVEL_MIDDLE;
        systemIndex = OptionsDialog.findBacklightSettingIndex(systemValue);
      }
      coldValue = warmValue = systemValue;
      coldIndex = warmIndex = systemIndex;
    } else {
      if (DeviceInfo.EINK_HAVE_FRONTLIGHT) {
        int value = einkScreen.getFrontLightValue(activity);
        coldValue = value != -1 ? value : activity.getScreenBacklightLevel();
        coldIndex = Utils.findNearestIndex(einkScreen.getFrontLightLevels(activity), coldValue);
      }
      if (DeviceInfo.EINK_HAVE_NATURAL_BACKLIGHT) {
        int value = einkScreen.getWarmLightValue(activity);
        warmValue = value != -1 ? value : activity.getScreenBacklightLevel();
        warmIndex = Utils.findNearestIndex(einkScreen.getWarmLightLevels(activity), warmValue);
      }
    }
    prevY = startY;
    update(startY, type);
  }

  /** Applies a new finger position; the vertical distance is converted into a level change. */
  void update(int y, int type) {
    if ((coldIndex < 0) && (warmIndex < 0) && (systemIndex < 0)) return;
    int height = surface.getHeight();
    if (height <= 0) return;

    LightPanel panel = detectLightPanel();
    boolean leftCold = rv.getBacklightEnabled(rv.isBacklightControlFlick, true, true);
    boolean rightCold = rv.getBacklightEnabled(rv.isBacklightControlFlick, false, true);
    boolean leftWarm = rv.getBacklightEnabled(rv.isBacklightControlFlick, true, false);
    boolean rightWarm = rv.getBacklightEnabled(rv.isBacklightControlFlick, false, false);

    int diffCold = swipeDelta(panel.coldCount, prevY - y, height);
    int diffWarm = swipeDelta(panel.warmCount, prevY - y, height);
    if ((diffCold == 0) && (diffWarm == 0)) return;

    boolean changeCold;
    boolean changeWarm;
    switch (type) {
      case SIDE_LEFT:
        changeCold = leftCold;
        changeWarm = leftWarm;
        break;
      case SIDE_RIGHT:
        changeCold = rightCold;
        changeWarm = rightWarm;
        break;
      case COLD_VALUE:
        changeCold = true;
        changeWarm = false;
        break;
      case WARM_VALUE:
        changeCold = false;
        changeWarm = true;
        break;
      default:
        return;
    }

    int newCold = changeCold ? coldIndex + diffCold : coldIndex;
    int newWarm = changeWarm ? warmIndex + diffWarm : warmIndex;
    if (changeCold && changeWarm && rv.backlightFixDelta) {
      // Keep both lights at the same relative position: shift them together instead of clipping one
      // of them at the end of its range.
      int shift = Math.min(newCold, newWarm);
      if (shift < 0) {
        newCold -= shift;
        newWarm -= shift;
      }
      int overflow =
          Math.max(newCold - (panel.coldCount - 1), newWarm - (panel.warmCount - 1));
      if (overflow > 0) {
        newCold -= overflow;
        newWarm -= overflow;
      }
    }
    // The system backlight list starts with -1 ("Default"), which must not be reached by a swipe:
    // it is a special value, not a brightness level. Keep the swipe at 1% or above.
    int minIndex = isOnyxEink() ? 0 : 1;
    newCold = clamp(newCold, panel.coldCount, minIndex);
    newWarm = clamp(newWarm, panel.warmCount, minIndex);

    if (changeCold && newCold != coldIndex) {
      coldIndex = newCold;
      coldValue = levelValue(panel.coldLevels, coldIndex);
      systemIndex = coldIndex;
      systemValue = coldValue;
      activity.setScreenBacklightLevel(coldValue);
    }
    if (changeWarm && newWarm != warmIndex) {
      warmIndex = newWarm;
      warmValue = levelValue(panel.warmLevels, warmIndex);
      activity.setScreenWarmBacklightLevel(warmValue);
    }
    prevY = y;

    if ((!panel.coldLight) && (!panel.warmLight) && (!isEink())) {
      if ((type != COLD_VALUE) && (type != WARM_VALUE))
        rv.showCenterPopup(systemValue + "%", 2000, true);
    }
  }

  /** Finishes the swipe: stores the new brightness in the settings. */
  void stop(int x, int y, int type) {
    if ((systemIndex < 0) && (coldIndex < 0) && (warmIndex < 0)) return;
    if ((x >= 0) && (y >= 0)) update(y, type);
    if (systemIndex >= 0)
      rv.mSettings.setInt(Settings.PROP_APP_SCREEN_BACKLIGHT, systemValue);
    if (coldIndex >= 0) rv.mSettings.setInt(Settings.PROP_APP_SCREEN_BACKLIGHT, coldValue);
    if (warmIndex >= 0)
      rv.mSettings.setInt(Settings.PROP_APP_SCREEN_WARM_BACKLIGHT, warmValue);
    // On e-ink the front light is restored by the device itself, no need to write the settings.
    if (!DeviceInfo.EINK_SCREEN) rv.saveSettings(rv.mSettings);

    prevY = -1;
    coldIndex = -1;
    coldValue = -1;
    warmIndex = -1;
    warmValue = -1;
    systemIndex = -1;
    systemValue = -1;
  }

  private int swipeDelta(int levelCount, int distance, int height) {
    if (levelCount <= 0) return 0;
    return (int) (swipeSpeed() * levelCount * distance / height);
  }

  /** How fast the levels change; 1.0 means "the whole list per full screen height". */
  private float swipeSpeed() {
    float speed;
    switch (rv.mSettings.getInt(Settings.PROP_APP_BACKLIGHT_SWIPE_SENSIVITY, 0)) {
      case 1:
        speed = 1.0f;
        break;
      case 2:
        speed = 1.2f;
        break;
      case 3:
        speed = 1.7f;
        break;
      default:
        speed = 1.4f;
        break;
    }
    // Newer Onyx firmware (Android 11, e.g. NovaAirC) exposes a much finer light scale, so the
    // same finger travel changes the visible brightness far slower than on Android 10 devices.
    if (Build.VERSION.SDK_INT >= 30) speed *= 2f;
    return speed;
  }

  private static int clamp(int index, int count) {
    return clamp(index, count, 0);
  }

  private static int clamp(int index, int count, int minIndex) {
    if (count <= 0) return 0;
    return Math.max(minIndex, Math.min(count - 1, index));
  }

  private static int levelValue(List<Integer> levels, int index) {
    if (levels == null) return BacklightOption.mBacklightLevels[index];
    return levels.get(index);
  }

  private static final class LightPanel {
    int coldCount;
    int warmCount;
    List<Integer> coldLevels;
    List<Integer> warmLevels;
    boolean coldLight;
    boolean warmLight;
  }

  private LightPanel detectLightPanel() {
    LightPanel panel = new LightPanel();
    if (!isOnyxEink()) {
      panel.coldCount = BacklightOption.mBacklightLevels.length;
      return panel;
    }
    if (DeviceInfo.EINK_HAVE_FRONTLIGHT) {
      panel.coldLight = true;
      panel.coldLevels = einkScreen.getFrontLightLevels(activity);
      panel.coldCount = panel.coldLevels != null ? panel.coldLevels.size() : 0;
    }
    if (DeviceInfo.EINK_HAVE_NATURAL_BACKLIGHT) {
      panel.warmLight = true;
      panel.warmLevels = einkScreen.getWarmLightLevels(activity);
      panel.warmCount = panel.warmLevels != null ? panel.warmLevels.size() : 0;
    }
    return panel;
  }
}
