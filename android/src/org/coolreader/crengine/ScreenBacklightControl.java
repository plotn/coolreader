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

import android.content.Context;
import android.os.PowerManager;
import org.coolreader.utils.Utils;

/**
 * Keeps the screen awake while the user is active and dims the backlight shortly before the sleep
 * timeout expires.
 *
 * <p>Extracted from BaseActivity (phase A4 of the refactoring); BaseActivity provides the host
 * callbacks and still owns the public API.
 */
public class ScreenBacklightControl {

  public interface Host {
    Context getContext();

    boolean isWakeLockEnabled();

    boolean isStarted();

    int getScreenBacklightDuration();

    void dimBacklight(float factor);
  }

  private static final Logger log = L.create("ba");

  private static long lastUserActivityTime;

  private final Host host;
  private PowerManager.WakeLock wl = null;
  private Runnable backlightTimerTask = null;
  private long lastUpdateTimeStamp;

  public ScreenBacklightControl(Host host) {
    this.host = host;
  }

  public void onUserActivity() {
    lastUserActivityTime = Utils.timeStamp();
    if (Utils.timeInterval(lastUpdateTimeStamp) < 5000) return;
    lastUpdateTimeStamp = android.os.SystemClock.uptimeMillis();
    if (!host.isWakeLockEnabled()) return;
    if (wl == null) {
      PowerManager pm = (PowerManager) host.getContext().getSystemService(Context.POWER_SERVICE);
      wl =
          pm.newWakeLock(
              PowerManager.SCREEN_BRIGHT_WAKE_LOCK
              /* | PowerManager.ON_AFTER_RELEASE */ ,
              "cr3:wakelock");
      log.d("ScreenBacklightControl: WakeLock created");
    }
    if (!host.isStarted()) {
      log.d("ScreenBacklightControl: user activity while not started");
      release();
      return;
    }

    if (!isHeld()) {
      log.d("ScreenBacklightControl: acquiring WakeLock");
      wl.acquire();
    }

    if (backlightTimerTask == null) {
      log.v("ScreenBacklightControl: timer task started");
      backlightTimerTask = new BacklightTimerTask();
      BackgroundThread.instance()
          .postGUI(backlightTimerTask, host.getScreenBacklightDuration() / 10);
    }
  }

  public boolean isHeld() {
    return wl != null && wl.isHeld();
  }

  public void release() {
    if (wl != null && wl.isHeld()) {
      log.d("ScreenBacklightControl: wl.release()");
      wl.release();
    }
    backlightTimerTask = null;
    lastUpdateTimeStamp = 0;
  }

  private class BacklightTimerTask implements Runnable {

    @Override
    public void run() {
      if (backlightTimerTask == null) return;
      long interval = Utils.timeInterval(lastUserActivityTime);
      int duration = host.getScreenBacklightDuration();
      int nextTimerInterval = duration / 20;
      boolean dim = false;
      if (interval > duration * 8 / 10) {
        nextTimerInterval = nextTimerInterval / 8;
        dim = true;
      }
      if (interval > duration) {
        log.v("ScreenBacklightControl: interval is expired");
        release();
      } else {
        BackgroundThread.instance().postGUI(backlightTimerTask, nextTimerInterval);
        if (dim) {
          host.dimBacklight(-0.9f); // reduce by 9%
        }
      }
    }
  }
}
