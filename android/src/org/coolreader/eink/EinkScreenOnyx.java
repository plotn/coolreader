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
import android.util.Log;
import android.view.View;
import com.onyx.android.sdk.api.device.FrontLightController;
import com.onyx.android.sdk.api.device.epd.EpdController;
import com.onyx.android.sdk.api.device.epd.UpdateMode;
import com.onyx.android.sdk.api.device.epd.UpdateOption;
import java.util.Arrays;
import java.util.List;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.readerview.ReaderView;
import org.coolreader.utils.Utils;

public class EinkScreenOnyx implements EinkScreen {

  public static final Logger log = L.create("onyx", Log.VERBOSE);

  private EinkUpdateMode mUpdateMode = EinkUpdateMode.Unspecified;
  private int mUpdateInterval;
  private int mDeepUpdateInterval;
  private int mRefreshNumber = -1;
  private int mDeepRefreshNumber = -1;
  private boolean mInFastMode = false;
  private boolean mInA2Mode = false;
  // Front light levels
  private List<Integer> mFrontLineLevels = null;
  // Newer Onyx firmware does not route the SDK light calls to the hardware any more: the lights
  // are plain world-writable sysfs files.
  private static final String SYSFS_COLD_VALUE = "/sys/class/backlight/onyx_bl_br/brightness";
  private static final String SYSFS_COLD_MAX = "/sys/class/backlight/onyx_bl_br/max_brightness";
  private static final String SYSFS_WARM_VALUE = "/sys/class/backlight/onyx_bl_ct/brightness";
  private static final String SYSFS_WARM_MAX = "/sys/class/backlight/onyx_bl_ct/max_brightness";
  private List<Integer> mWarmLightLevels = null;
  private UpdateOption mOnyxUpdateOption = UpdateOption.NORMAL;
  private int mExtraDelayFullRefresh = 0;
  private int mScreenFullUpdateMethod = 0;
  private boolean mIsAppOptimizationEnabled = false;
  private boolean mNeedCallByPass = false;
  private boolean mRegal = true;
  private boolean mSelectionActive = false;

  private com.onyx.android.sdk.device.BaseDevice curDev;

  /** True when the firmware exposes the lights as sysfs files (Android 10 Onyx devices). */
  public static boolean hasSysfsFrontLight() {
    return new java.io.File(SYSFS_COLD_VALUE).exists();
  }

  public static boolean hasSysfsWarmLight() {
    return new java.io.File(SYSFS_WARM_VALUE).exists();
  }

  /** How the light of a channel is controlled on this device. */
  private enum LightMethod {
    UNKNOWN,
    /** Write the world-writable sysfs node directly (older firmware, e.g. Poke3). */
    SYSFS,
    /** Call the vendor service, which applies the raw 0..max value itself (e.g. NovaAirC). */
    VENDOR
  }

  private LightMethod coldMethod = LightMethod.UNKNOWN;
  private LightMethod warmMethod = LightMethod.UNKNOWN;

  private static final int VENDOR_TYPE_COLD = 1;
  private static final int VENDOR_TYPE_WARM = 2;

  private static int vendorGetLightValue(int type) {
    try {
      Class<?> dc = Class.forName("android.onyx.hardware.DeviceController");
      java.lang.reflect.Method m = dc.getMethod("getLightValue", int.class);
      Object res = m.invoke(null, type);
      if (res instanceof Integer) return (Integer) res;
    } catch (Throwable ignored) {
    }
    return -1;
  }

  private static boolean vendorSetLightValue(int type, int value) {
    try {
      Class<?> dc = Class.forName("android.onyx.hardware.DeviceController");
      java.lang.reflect.Method m = dc.getMethod("setLightValue", int.class, int.class);
      m.invoke(null, type, value);
      return true;
    } catch (Throwable ignored) {
      return false;
    }
  }

  /**
   * Picks the control method for one channel: first the direct sysfs write (Poke3), then the
   * vendor service (NovaAirC). The sysfs method is only accepted when a probe value can be read
   * back, otherwise the vendor call is used.
   */
  private LightMethod detectLightMethod(Context context, boolean cold) {
    String path = cold ? SYSFS_COLD_VALUE : SYSFS_WARM_VALUE;
    int vendorType = cold ? VENDOR_TYPE_COLD : VENDOR_TYPE_WARM;
    if (!new java.io.File(path).exists()) return LightMethod.VENDOR;
    int max = cold ? sysfsColdLightMax() : sysfsWarmLightMax();
    int current = readIntFromFile(path, -1);
    if (current < 0) current = vendorGetLightValue(vendorType);
    if (current < 0) current = Math.max(1, max / 2);
    int probe = (current >= max) ? current - 1 : current + 1;
    probe = Math.max(0, Math.min(max, probe));
    if (writeIntToFile(path, probe)) {
      int readBack = readIntFromFile(path, -1);
      if (readBack < 0) readBack = vendorGetLightValue(vendorType);
      if (readBack == probe) {
        writeIntToFile(path, current);
        return LightMethod.SYSFS;
      }
      writeIntToFile(path, current);
    }
    log.d("using the vendor light API for " + (cold ? "cold" : "warm") + " light");
    return LightMethod.VENDOR;
  }

  public static int sysfsColdLightMax() {
    return readIntFromFile(SYSFS_COLD_MAX, 100);
  }

  public static int sysfsWarmLightMax() {
    return readIntFromFile(SYSFS_WARM_MAX, 100);
  }

  private static int readIntFromFile(String path, int defaultValue) {
    try (java.io.BufferedReader reader =
        new java.io.BufferedReader(new java.io.FileReader(path))) {
      String line = reader.readLine();
      if (line != null) return Integer.parseInt(line.trim());
    } catch (Exception ignored) {
    }
    return defaultValue;
  }

  private static boolean writeIntToFile(String path, int value) {
    try (java.io.FileWriter writer = new java.io.FileWriter(path)) {
      writer.write(String.valueOf(value));
      return true;
    } catch (Exception e) {
      log.w("cannot write " + path, e);
      return false;
    }
  }

  private static List<Integer> levelRange(int max) {
    List<Integer> levels = new java.util.ArrayList<>();
    for (int i = 0; i <= max; i++) levels.add(i);
    return levels;
  }

  private boolean onyxD_enableScreenUpdate(View view, boolean enable) {
    return curDev.enableScreenUpdate(view, enable);
  }

  private boolean onyxD_isAppOptimizationEnabled() {
    return org.eink_onyx_reflections.OnyxDevice.currentDevice().isAppOptimizationEnabled();
  }

  private boolean onyxD_setViewDefaultUpdateMode(View view, UpdateMode mode) {
    // curDev.setEpdMode(view, EPDMode.TEXT);
    return curDev.setViewDefaultUpdateMode(view, mode);
  }

  private void onyxD_byPass(int count) {
    curDev.byPass(count);
  }

  private int onyxD_getWarmLightConfigValue(Context context) {
    return FrontLightController.getWarmLightConfigValue(context);
  }

  private int onyxD_getColdLightConfigValue(Context context) {
    return FrontLightController.getColdLightConfigValue(context);
  }

  private int onyxD_getFrontLightDeviceValue(Context context) {
    return curDev.getFrontLightDeviceValue(context);
  }

  private boolean onyxD_setWarmLightDeviceValue(Context context, int value) {
    try {
      boolean res = FrontLightController.setWarmLightDeviceValue(context, value);
      log.d("setWarmLightDeviceValue(" + value + ") -> " + res);
      return res;
    } catch (Throwable t) {
      log.e("setWarmLightDeviceValue(" + value + ") failed: " + t);
      return false;
    }
  }

  private boolean onyxD_setColdLightDeviceValue(Context context, int value) {
    try {
      boolean res = FrontLightController.setColdLightDeviceValue(context, value);
      log.d("setColdLightDeviceValue(" + value + ") -> " + res);
      return res;
    } catch (Throwable t) {
      log.e("setColdLightDeviceValue(" + value + ") failed: " + t);
      return false;
    }
  }

  private boolean onyxD_setFrontLightDeviceValue(Context context, int value) {
    return curDev.setFrontLightDeviceValue(context, value);
  }

  private boolean onyxD_setFrontLightConfigValue(Context context, int value) {
    return curDev.setFrontLightConfigValue(context, value);
  }

  private List<Integer> onyxD_getFrontLightValueList(Context context) {
    return curDev.getFrontLightValueList(context);
  }

  private List<Integer> onyxD_getColdLightValues(Context context) {
    Integer[] list = curDev.getColdLightValues(context);
    if (list.length > 1) return Arrays.asList(list);
    return null;
  }

  private List<Integer> onyxD_getWarmLightValues(Context context) {
    Integer[] list = curDev.getWarmLightValues(context);
    if (list.length > 1) return Arrays.asList(list);
    return null;
  }

  @Override
  public void setupController(
      EinkUpdateMode mode, int updateInterval, View view, boolean noRegal, boolean noResetCount) {
    curDev = com.onyx.android.sdk.device.Device.currentDevice();
    switch (curDev.getSystemRefreshMode()) {
      case NORMAL:
        mUpdateMode = EinkUpdateMode.Normal;
        break;
      case FAST_QUALITY:
        mUpdateMode = EinkUpdateMode.FastQuality;
        break;
      case FAST:
        mUpdateMode = EinkUpdateMode.FastA2;
        break;
      case FAST_X:
        mUpdateMode = EinkUpdateMode.FastX;
        break;
      default:
        mUpdateMode = EinkUpdateMode.Unspecified;
        break;
    }
    mIsAppOptimizationEnabled = onyxD_isAppOptimizationEnabled();
    if (mIsAppOptimizationEnabled) {
      log.i("ONYX App Optimization is enabled");
    } else {
      log.i("ONYX App Optimization is disabled");
    }
    mUpdateInterval = updateInterval;
    //		if (mUpdateMode.equals(mode))
    //			return;
    log.d("EinkScreenOnyx.setupController(): mode=" + mode);
    onyxD_enableScreenUpdate(view, true);
    if (!noResetCount) {
      mRefreshNumber = 0;
      mDeepRefreshNumber = 0;
    }
    switch (com.onyx.android.sdk.device.Device.currentDeviceIndex()) {
      case Rk32xx:
      case Rk33xx:
      case SDM:
        mNeedCallByPass = !mIsAppOptimizationEnabled;
        break;
    }
    switch (com.onyx.android.sdk.device.Device.currentDeviceIndex()) {
      // TODO: check other ONYX devices & platforms
      case SDM:
        // Hack, use additional delay before full screen update
        mExtraDelayFullRefresh = 40;
        break;
    }
    curDev.enableRegal(mRegal && (!noRegal));
    switch (mode) {
      case Normal: // Quality
        curDev.setSystemRefreshMode(UpdateOption.NORMAL);
        mOnyxUpdateOption = UpdateOption.NORMAL;
        break;
      case FastQuality: // Fast
        curDev.setSystemRefreshMode(UpdateOption.FAST_QUALITY);
        mOnyxUpdateOption = UpdateOption.FAST_QUALITY;
        break;
      case FastA2: // A2 mode
        curDev.setSystemRefreshMode(UpdateOption.FAST);
        mOnyxUpdateOption = UpdateOption.FAST;
        break;
      case FastX: // X mode
        curDev.setSystemRefreshMode(UpdateOption.FAST_X);
        mOnyxUpdateOption = UpdateOption.FAST_X;
        break;
      default:
        curDev.setSystemRefreshMode(UpdateOption.NORMAL);
        mOnyxUpdateOption = UpdateOption.NORMAL;
    }
    if (null != view) {
      onyxD_setViewDefaultUpdateMode(
          view, (mRegal && (!noRegal)) ? UpdateMode.REGAL : UpdateMode.GU);
      BackgroundThread.instance().executeGUI(view::invalidate);
    }
    mUpdateMode = mode;
  }

  @Override
  public void setNeedBypass(int needBypass) {
    if (needBypass == 1) mNeedCallByPass = true;
    if (needBypass == 2) mNeedCallByPass = false;
  }

  @Override
  public void setDeepUpdateInterval(int deepUpdateInterval) {
    mDeepUpdateInterval = deepUpdateInterval;
  }

  @Override
  public void setRegal(boolean regal) {
    mRegal = regal;
  }

  @Override
  public void setSelectionActive(boolean selectionActive) {
    mSelectionActive = selectionActive;
  }

  @Override
  public void setExtraDelayFullRefresh(int extraDelayFullRefresh) {
    if (extraDelayFullRefresh >= 0) mExtraDelayFullRefresh = extraDelayFullRefresh;
  }

  @Override
  public void setScreenFullUpdateMethod(int screenFullUpdateMethod) {
    mScreenFullUpdateMethod = screenFullUpdateMethod;
  }

  @Override
  public void prepareController(View view, boolean isPartially) {
    Log.i("einkonyx", "prepareController");
    if (mIsAppOptimizationEnabled) return;
    // if (mSelectionActive) onyxEnableA2Mode(view, true);
    if (isPartially) return;
    boolean refreshed = false;
    if (mDeepRefreshNumber == -1) {
      mDeepRefreshNumber = 0;
      refreshed = true;
      onyxRepaintEveryThing(view, false, false);
      return;
    }
    if (mRefreshNumber == -1) {
      mRefreshNumber = 0;
      if (!refreshed) onyxRepaintEveryThing(view, false, false);
      return;
    }
    if ((mUpdateInterval > 0) && (mUpdateInterval != 999)) {
      mRefreshNumber++;
      if (mRefreshNumber >= mUpdateInterval) {
        mRefreshNumber = 0;
        boolean needDeep = false;
        if (mDeepUpdateInterval > 0) {
          mDeepRefreshNumber++;
          if (mDeepRefreshNumber >= mDeepUpdateInterval) {
            mDeepRefreshNumber = 0;
            needDeep = true;
          }
        }
        // next will be full update so set it to GC or DEEP_GC
        if (mScreenFullUpdateMethod == 1)
          onyxD_setViewDefaultUpdateMode(view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.GC);
        return;
      }
    }
    if (mRefreshNumber > 0 || mUpdateInterval == 0) {
      onyxD_setViewDefaultUpdateMode(view, mRegal ? UpdateMode.REGAL : UpdateMode.GU);
      if (mNeedCallByPass) {
        // Hack, without it, Regal NOT work (if app optimization is disabled).
        // But if app optimization is enabled this cause flickering: after screen drawn - screen
        // cleared and then image restored
        // Also, without it, on rk3288 with firmware 2.1 & 3.0 the image will not updated.
        onyxD_byPass(0);
      }
    }
  }

  @Override
  public void updateController(View view, boolean isPartially) {
    Log.i("einkonyx", "updateController");
    if (mIsAppOptimizationEnabled) return;
    if (isPartially) return;
    if (mScreenFullUpdateMethod == 1) return;
    if (0 == mRefreshNumber && mUpdateInterval > 0) {
      boolean needDeep = false;
      if (0 == mDeepRefreshNumber && mDeepUpdateInterval > 0) needDeep = true;
      if (mExtraDelayFullRefresh > 0) {
        // Hack, on ONYX devices with SDM platform without this delay full screen refresh runs too
        // early
        // (before new page appears on screen)
        // This functions called after android.view.SurfaceHolder.unlockCanvasAndPost()
        //   See
        // https://developer.android.com/reference/android/view/SurfaceHolder#unlockCanvasAndPost(android.graphics.Canvas)
        // which guarantees that by this time the new image will be on the screen
        // But in fact on com.onyx.android.sdk.device.Device.DeviceIndex.SDM need extra delay.
        try {
          Thread.sleep(mExtraDelayFullRefresh);
        } catch (InterruptedException ignored) {
        }
        boolean finalNeedDeep = needDeep;
        // BackgroundThread.instance().postGUI(() -> onyxRepaintEveryThing(view, true,
        // finalNeedDeep),  mExtraDelayFullRefresh);
        onyxRepaintEveryThing(view, true, finalNeedDeep);
      } else onyxRepaintEveryThing(view, true, needDeep);
    }
  }

  @Override
  public void refreshScreen(View view) {
    Log.i("einkonyx", "refreshScreen");
    onyxRepaintEveryThing(view, true, false);
    mRefreshNumber = 0;
  }

  @Override
  public EinkUpdateMode getUpdateMode() {
    return mUpdateMode;
  }

  @Override
  public int getUpdateInterval() {
    return mUpdateInterval;
  }

  @Override
  public int getDeepUpdateInterval() {
    return mDeepUpdateInterval;
  }

  @Override
  public int getFrontLightValue(Context context) {
    if (coldMethod == LightMethod.UNKNOWN) coldMethod = detectLightMethod(context, true);
    if (coldMethod == LightMethod.SYSFS) {
      int value = readIntFromFile(SYSFS_COLD_VALUE, -1);
      if (value >= 0) return value;
    } else {
      int value = vendorGetLightValue(VENDOR_TYPE_COLD);
      if (value >= 0) return value;
    }
    int res = 0;
    try {
      if (DeviceInfo.ONYX_HAVE_NATURAL_BACKLIGHT) {
        res = onyxD_getColdLightConfigValue(context);
      } else {
        res = onyxD_getFrontLightDeviceValue(context);
      }
    } catch (Exception ignored) {
    }
    return res;
  }

  @Override
  public boolean setFrontLightValue(Context context, int value) {
    if (coldMethod == LightMethod.UNKNOWN) coldMethod = detectLightMethod(context, true);
    if (coldMethod == LightMethod.SYSFS) {
      int max = sysfsColdLightMax();
      if (writeIntToFile(SYSFS_COLD_VALUE, Math.max(0, Math.min(max, value)))) return true;
      coldMethod = LightMethod.VENDOR;
    }
    boolean res = false;
    if (DeviceInfo.ONYX_HAVE_FRONTLIGHT) {
      if (value >= 0) {
        Integer alignedValue = Utils.findNearestValue(getFrontLightLevels(context), value);
        if (null != alignedValue) {
          if (DeviceInfo.ONYX_HAVE_NATURAL_BACKLIGHT) {
            int raw = alignedValue;
            List<Integer> levels = getFrontLightLevels(context);
            if ((levels != null) && (levels.size() > 0)) {
              int levelMax = levels.get(levels.size() - 1);
              if (levelMax > 32) raw = Math.round(alignedValue * 32f / levelMax);
            }
            res = onyxD_setColdLightDeviceValue(context, raw);
          } else {
            if (onyxD_setFrontLightDeviceValue(context, alignedValue))
              res = onyxD_setFrontLightConfigValue(context, alignedValue);
          }
        }
      } else {
        // system default, just ignore
      }
    }
    return res;
  }

  @Override
  public int getWarmLightValue(Context context) {
    if (warmMethod == LightMethod.UNKNOWN) warmMethod = detectLightMethod(context, false);
    if (warmMethod == LightMethod.SYSFS) {
      int value = readIntFromFile(SYSFS_WARM_VALUE, -1);
      if (value >= 0) return value;
    } else {
      int value = vendorGetLightValue(VENDOR_TYPE_WARM);
      if (value >= 0) return value;
    }
    int res = 0;
    try {
      if (DeviceInfo.ONYX_HAVE_NATURAL_BACKLIGHT) {
        res = onyxD_getWarmLightConfigValue(context);
      }
    } catch (Exception ignored) {
    }
    return res;
  }

  @Override
  public boolean setWarmLightValue(Context context, int value) {
    if (warmMethod == LightMethod.UNKNOWN) warmMethod = detectLightMethod(context, false);
    if (warmMethod == LightMethod.SYSFS) {
      int max = sysfsWarmLightMax();
      if (writeIntToFile(SYSFS_WARM_VALUE, Math.max(0, Math.min(max, value)))) return true;
      warmMethod = LightMethod.VENDOR;
    }
    boolean res = false;
    if (DeviceInfo.ONYX_HAVE_NATURAL_BACKLIGHT) {
      if (value >= 0) {
        List<Integer> levels = getWarmLightLevels(context);
        Integer alignedValue = Utils.findNearestValue(levels, value);
        if (null != alignedValue) {
          // The CTM level list is 0..255 while the vendor call takes the raw 0..32 scale.
          int raw = alignedValue;
          if ((levels != null) && (levels.size() > 0)) {
            int levelMax = levels.get(levels.size() - 1);
            if (levelMax > 32) raw = Math.round(alignedValue * 32f / levelMax);
          }
          res = onyxD_setWarmLightDeviceValue(context, raw);
        }
      } else {
        // system default, just ignore
      }
    }
    return res;
  }

  @Override
  public List<Integer> getFrontLightLevels(Context context) {
    if (hasSysfsFrontLight()) {
      // The node defines the hardware scale (e.g. 0..32) even when the app cannot write it and
      // has to go through the vendor API, which uses the same raw values.
      if (mFrontLineLevels == null) mFrontLineLevels = levelRange(sysfsColdLightMax());
      return mFrontLineLevels;
    }
    if (DeviceInfo.ONYX_HAVE_FRONTLIGHT || DeviceInfo.ONYX_HAVE_NATURAL_BACKLIGHT) {
      if (null == mFrontLineLevels) {
        try {
          mFrontLineLevels = onyxD_getFrontLightValueList(context);
        } catch (Exception ignored) {
        }
        if (null == mFrontLineLevels || mFrontLineLevels.size() == 0) {
          mFrontLineLevels = onyxD_getColdLightValues(context);
        }
      }
    }
    return mFrontLineLevels;
  }

  @Override
  public List<Integer> getWarmLightLevels(Context context) {
    if (hasSysfsWarmLight()) {
      if (mWarmLightLevels == null) mWarmLightLevels = levelRange(sysfsWarmLightMax());
      return mWarmLightLevels;
    }
    if (DeviceInfo.EINK_HAVE_NATURAL_BACKLIGHT) {
      if (null == mWarmLightLevels) {
        if (DeviceInfo.ONYX_HAVE_NATURAL_BACKLIGHT) {
          mWarmLightLevels = onyxD_getWarmLightValues(context);
        }
      }
    }
    return mWarmLightLevels;
  }

  @Override
  public boolean isAppOptimizationEnabled() {
    return mIsAppOptimizationEnabled;
  }

  private void onyxRepaintEveryThing(View view, boolean invalidate, boolean needDeep) {
    Log.i(
        "einkonyx",
        "onyxRepaintEveryThing, millis = "
            + (System.currentTimeMillis() - ReaderView.lastResumeTime));
    //		if (System.currentTimeMillis() - ReaderView.lastResumeTime < 5000) {
    //			Log.i("einkonyx", "skipping repaint");
    //			return;
    //		}
    switch (com.onyx.android.sdk.device.Device.currentDeviceIndex()) {
      case Rk31xx:
      case Rk32xx:
      case Rk33xx:
      case SDM:
        if (mScreenFullUpdateMethod == 1) {
          curDev.enableRegal(false);
          curDev.setViewDefaultUpdateMode(view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.GC);
          curDev.enableRegal(mRegal);
          break;
        } else if (mScreenFullUpdateMethod == 3) {
          if (null != view) {
            curDev.enableRegal(false);
            if (mNeedCallByPass) onyxD_byPass(1);
            curDev.setViewDefaultUpdateMode(view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.GCC);
            curDev.invalidate(view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.GCC);
            curDev.invalidate(view, UpdateMode.DU_QUALITY);
            curDev.enableRegal(mRegal);
          }
          break;
        } else if (mScreenFullUpdateMethod == 6) {
          if (null != view) {
            curDev.enableRegal(false);
            if (mNeedCallByPass) onyxD_byPass(1);
            curDev.setViewDefaultUpdateMode(view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.GC);
            curDev.invalidate(view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.GC);
            curDev.invalidate(view, UpdateMode.DU_QUALITY);
            curDev.enableRegal(mRegal);
          }
          break;
        } else if (mScreenFullUpdateMethod == 5) {
          if (null != view) {
            curDev.enableRegal(false);
            if (mNeedCallByPass) onyxD_byPass(1);
            curDev.setViewDefaultUpdateMode(
                view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.DU_QUALITY);
            curDev.invalidate(view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.DU_QUALITY);
            curDev.enableRegal(mRegal);
          }
          break;
        } else if (mScreenFullUpdateMethod == 4) {
          if (null != view) {
            curDev.enableRegal(false);
            if (mNeedCallByPass) onyxD_byPass(1);
            curDev.setViewDefaultUpdateMode(view, UpdateMode.GU);
            EpdController.repaintEveryThing(needDeep ? UpdateMode.DEEP_GC : UpdateMode.GC);
            curDev.enableRegal(mRegal);
          }
          break;
        } else {
          if (null != view) {
            curDev.enableRegal(false);
            if (invalidate) if (mNeedCallByPass) onyxD_byPass(1);
            curDev.setViewDefaultUpdateMode(view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.GC);
            if (invalidate) view.postInvalidate();
            curDev.enableRegal(mRegal);
          }
          break;
        }
      default:
        if (null != view) {
          curDev.setViewDefaultUpdateMode(view, needDeep ? UpdateMode.DEEP_GC : UpdateMode.GC);
          if (invalidate) view.postInvalidate();
        }
        break;
    }
  }
}
