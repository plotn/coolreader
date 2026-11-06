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

import android.app.Activity;
import android.content.Context;
import android.view.Window;
import android.view.WindowManager;
import java.lang.reflect.Field;
import org.coolreader.eink.EinkScreen;

/**
 * Screen backlight control: brightness level, warm (natural) light, key backlight hack, wake lock
 * and the "dim before sleep" timer.
 *
 * <p>Extracted from BaseActivity (phase A4b of the refactoring). BaseActivity implements the Host
 * interface (it owns the activity window and the overridable dimming/allowLowBrightness hooks) and
 * keeps thin delegate methods, so the rest of the code is unchanged.
 */
public class BacklightController {

  public interface Host {
    Context getContext();

    Properties settings();

    boolean isStarted();

    boolean isEinkScreen();

    boolean allowLowBrightness();

    void setDimmingAlpha(int alpha);

    EinkScreen getEinkScreen();

    boolean isKeyBacklightOff();

    void turnOffKeyBacklight();

    void turnOnKeyBacklight();
  }

  private static final Logger log = L.create("ba");

  private static final int MIN_BACKLIGHT_LEVEL_PERCENT = DeviceInfo.MIN_SCREEN_BRIGHTNESS_VALUE;
  private static final int MIN_BRIGHTNESS_IN_BROWSER = 12;
  public static final int DEF_SCREEN_BACKLIGHT_TIMER_INTERVAL = 3 * 60 * 1000;

  private final Host host;
  private final ScreenBacklightControl screenControl;

  private int screenBacklightBrightness = -1; // use default
  private int screenWarmBacklightBrightness = -1; // use default
  private boolean brightnessHackError = DeviceInfo.SAMSUNG_BUTTONS_HIGHLIGHT_PATCH;
  private int screenBacklightDuration = DEF_SCREEN_BACKLIGHT_TIMER_INTERVAL;

  public BacklightController(Host host) {
    this.host = host;
    this.screenControl =
        new ScreenBacklightControl(
            new ScreenBacklightControl.Host() {
              public Context getContext() {
                return BacklightController.this.host.getContext();
              }

              public boolean isWakeLockEnabled() {
                return BacklightController.this.isWakeLockEnabled();
              }

              public boolean isStarted() {
                return BacklightController.this.host.isStarted();
              }

              public int getScreenBacklightDuration() {
                return BacklightController.this.screenBacklightDuration;
              }

              public void dimBacklight(float factor) {
                BacklightController.this.updateBacklightBrightness(factor);
              }
            });
  }

  public void release() {
    screenControl.release();
  }

  public boolean isWakeLockEnabled() {
    return screenBacklightDuration > 0;
  }

  /**
   * @param backlightDurationMinutes 0 = system default, 1 == 3 minutes, 2..5 == 2..5 minutes
   */
  public void setScreenBacklightDuration(int backlightDurationMinutes) {
    if (backlightDurationMinutes == 1) backlightDurationMinutes = 3;
    if (screenBacklightDuration != backlightDurationMinutes * 60 * 1000) {
      screenBacklightDuration = backlightDurationMinutes * 60 * 1000;
      if (screenBacklightDuration == 0) screenControl.release();
      else screenControl.onUserActivity();
    }
  }

  public int getMaxScreenBrightnessValue() {
    int maxVal = DeviceInfo.MAX_SCREEN_BRIGHTNESS_VALUE;
    if (host.settings() != null)
      if (!host.settings().getBool("PROP_APP_USE_EINK_FRONTLIGHT", false))
        maxVal = DeviceInfo.MAX_SCREEN_BRIGHTNESS_VALUE_100;
    return maxVal;
  }

  public int getMaxScreenBrightnessValue100() {
    return DeviceInfo.MAX_SCREEN_BRIGHTNESS_VALUE_100;
  }

  public int getScreenBacklightLevel() {
    if (!host.isEinkScreen()) return screenBacklightBrightness;
    else if (DeviceInfo.EINK_HAVE_FRONTLIGHT) {
      EinkScreen einkScreen = host.getEinkScreen();
      if (einkScreen != null) return einkScreen.getFrontLightValue(host.getContext());
    }
    return 0;
  }

  public int getWarmBacklightLevel() {
    if (!host.isEinkScreen()) return screenWarmBacklightBrightness;
    else if (DeviceInfo.EINK_HAVE_NATURAL_BACKLIGHT) {
      EinkScreen einkScreen = host.getEinkScreen();
      if (einkScreen != null) return einkScreen.getWarmLightValue(host.getContext());
    }
    return 0;
  }

  public void setScreenBacklightLevel(int value) {
    if (value < -1) value = -1;
    else if (value > DeviceInfo.MAX_SCREEN_BRIGHTNESS_VALUE) value = -1;
    screenBacklightBrightness = value;
    if (!host.isEinkScreen()) onUserActivity();
    else if (null != host.getEinkScreen())
      host.getEinkScreen().setFrontLightValue(host.getContext(), value);
  }

  public void setScreenWarmBacklightLevel(int value) {
    if (value < -1) value = -1;
    else if (value > DeviceInfo.MAX_SCREEN_BRIGHTNESS_WARM_VALUE) value = -1;
    EinkScreen einkScreen = host.getEinkScreen();
    if (null != einkScreen) {
      if (einkScreen.setWarmLightValue(host.getContext(), value))
        screenWarmBacklightBrightness = value;
    }
  }

  public void onUserActivity() {
    if (screenControl != null) screenControl.onUserActivity();
    BackgroundThread.instance()
        .executeGUI(() -> {
          try {
            float b;
            int dimmingAlpha = 255;
            // screenBacklightBrightness is 0..100
            if (screenBacklightBrightness >= 0) {
              int percent = screenBacklightBrightness;
              if (!host.allowLowBrightness() && percent < MIN_BRIGHTNESS_IN_BROWSER)
                percent = MIN_BRIGHTNESS_IN_BROWSER;
              float minb = MIN_BACKLIGHT_LEVEL_PERCENT / 100.0f;
              if (percent >= 10) {
                // real brightness control, no colors dimming
                b = (percent - 10) / (100.0f - 10.0f); // 0..1
                b = minb + b * (1 - minb); // minb..1
                if (b < minb) // BRIGHTNESS_OVERRIDE_OFF
                b = minb;
                else if (b > 1.0f) b = 1.0f; // BRIGHTNESS_OVERRIDE_FULL
              } else {
                // minimal brightness with colors dimming
                b = minb;
                dimmingAlpha = 255 - (11 - percent) * 180 / 10;
              }
            } else {
              // system
              b = -1.0f; // BRIGHTNESS_OVERRIDE_NONE
            }
            if (!host.isEinkScreen()) host.setDimmingAlpha(dimmingAlpha);
            updateBacklightBrightness(b);
            updateButtonsBrightness(host.isKeyBacklightOff() ? 0.0f : -1.0f);
          } catch (Exception e) {
            // ignore
          }
        });
  }

  private void updateBacklightBrightness(float b) {
    Window wnd = getWindow();
    if (wnd != null) {
      WindowManager.LayoutParams attrs = wnd.getAttributes();
      boolean changed = false;
      if (b < 0 && b > -0.99999f) {
        b = -b * attrs.screenBrightness;
        if (b < 0.15) return;
      }
      float delta = attrs.screenBrightness - b;
      if (delta < 0) delta = -delta;
      if (delta > 0.01) {
        attrs.screenBrightness = b;
        changed = true;
      }
      if (changed) {
        log.d("Window attribute changed: " + attrs);
        wnd.setAttributes(attrs);
      }
    }
  }

  private void updateButtonsBrightness(float buttonBrightness) {
    Window wnd = getWindow();
    if (wnd != null) {
      WindowManager.LayoutParams attrs = wnd.getAttributes();
      boolean changed = false;
      // hack to set buttonBrightness field
      if (!brightnessHackError)
        try {
          Field bb = attrs.getClass().getField("buttonBrightness");
          if (bb != null) {
            Float oldValue = (Float) bb.get(attrs);
            if (oldValue == null || oldValue.floatValue() != buttonBrightness) {
              bb.set(attrs, buttonBrightness);
              changed = true;
            }
          }
        } catch (Exception e) {
          log.e(
              "WindowManager.LayoutParams.buttonBrightness field is not found, cannot turn buttons backlight off");
          brightnessHackError = true;
        }
      if (changed) {
        log.d("Window attribute changed: " + attrs);
        wnd.setAttributes(attrs);
      }
      if (host.isKeyBacklightOff()) host.turnOffKeyBacklight();
      else host.turnOnKeyBacklight();
    }
  }

  private Window getWindow() {
    if (host.getContext() instanceof Activity) return ((Activity) host.getContext()).getWindow();
    return null;
  }
}
