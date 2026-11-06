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

import android.graphics.Color;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.ReaderCommand;
import org.coolreader.crengine.Settings;

/**
 * Autoscroll: start/stop toggling, the simple per-second tick, the animated variant, speed changes
 * and the speed/progress notifications.
 *
 * <p>Phase C3 of the refactoring; the autoscroll state (speed, type, current animation, simple-seek
 * counters) stays in ReaderView because AutoScrollAnimation and ReaderSurface read it directly;
 * ReaderView keeps public delegates for them and for CoolReader.onAppPause().
 */
public class AutoscrollController {

  private static final Logger log = L.create("cr");

  private final ReaderView rv;
  private final CoolReader mActivity;

  private int autoScrollNotificationId = 0;
  private boolean autoscrollSpeedNotificationEnabled = true;
  private boolean autoscrollProgressNotificationEnabled = true;

  public AutoscrollController(ReaderView rv) {
    this.rv = rv;
    this.mActivity = rv.getActivity();
  }

  public boolean isAutoScrollActive() {
    return (rv.currentAutoScrollAnimation != null) || rv.currentSimpleAutoScrollActive;
  }

  public void stopAutoScroll() {
    if (!isAutoScrollActive()) return;
    mActivity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    rv.surface.setKeepScreenOn(false);
    log.d("stopAutoScroll()");
    notifyAutoscroll(mActivity.getString(R.string.autoscroll_stopped), true);
    BackgroundThread.instance()
        .postGUI(
            () -> {
              mActivity.updateSavingMark("#");
              mActivity.clearRVBottomSepView();
            },
            200);

    if (rv.currentAutoScrollAnimation != null) rv.currentAutoScrollAnimation.stop();
    rv.currentSimpleAutoScrollActive = false;
    if (!DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink())) rv.bookView.draw(true);
  }

  private void einkIndicatorBlink(boolean off) {
    final LinearLayout ll = mActivity.getRVBottomView();
    if (ll != null) {
      View separator = mActivity.getRVBottomSepView();
      if (separator != null) {
        log.v("einkIndicatorBlink");
        separator.setBackgroundColor(Color.BLACK);
        if (off) {
          separator.setVisibility(View.INVISIBLE);
        } else {
          if (separator.getVisibility() == View.VISIBLE) separator.setVisibility(View.INVISIBLE);
          else separator.setVisibility(View.VISIBLE);
        }
        ll.invalidate();
      }
    }
  }

  public void currentSimpleAutoScrollTick() {
    log.v(
        "currentSimpleAutoScrollTick(), "
            + rv.currentSimpleAutoScrollActive
            + ", "
            + ReaderView.currentSimpleAutoScrollSecCnt
            + ", "
            + ReaderView.currentSimpleAutoScrollSecTotal);
    if (rv.currentSimpleAutoScrollActive) {
      ReaderView.currentSimpleAutoScrollSecCnt--;
      if (!DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink())) {
        if (autoscrollProgressNotificationEnabled) rv.bookView.draw(true);
      } else {
        BackgroundThread.instance()
            .postGUI(
                () -> {
                  einkIndicatorBlink(false);
                },
                500);
        BackgroundThread.instance()
            .postGUI(
                () -> {
                  einkIndicatorBlink(false);
                },
                2000);
      }
      if ((autoscrollProgressNotificationEnabled)
          && (DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink())))
        mActivity.updateSavingMark("# " + ReaderView.currentSimpleAutoScrollSecCnt);
      if (ReaderView.currentSimpleAutoScrollSecCnt <= 0) {
        ReaderView.currentSimpleAutoScrollSecCnt = ReaderView.currentSimpleAutoScrollSecTotal;
        rv.onCommand(
            ReaderCommand.DCMD_PAGEDOWN,
            1,
            null,
            () -> {
              BackgroundThread.instance()
                  .postGUI(
                      () -> {
                        mActivity.onUserActivity();
                        currentSimpleAutoScrollTick();
                      },
                      1000);
            });
      } else {
        BackgroundThread.instance()
            .postGUI(
                () -> {
                  mActivity.onUserActivity();
                  currentSimpleAutoScrollTick();
                },
                1000);
      }
    }
  }

  public void startAutoScroll(boolean isSimple) {
    if (isAutoScrollActive()) return;
    log.d("startAutoScroll()");
    mActivity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    rv.surface.setKeepScreenOn(true);
    if (!isSimple) {
      rv.currentAutoScrollAnimation =
          new AutoScrollAnimation(
              rv, ReaderView.AUTOSCROLL_START_ANIMATION_PERCENT * 100, isSimple);
      rv.nextHiliteId++;
      rv.hiliteRect = null;
    } else {
      ReaderView.currentSimpleAutoScrollSecCnt = ReaderView.currentSimpleAutoScrollSecTotal;
      rv.currentSimpleAutoScrollActive = true;
      // rv.currentAutoScrollAnimation = new AutoScrollAnimation(rv,
      // ReaderView.AUTOSCROLL_START_ANIMATION_PERCENT * 100, isSimple);
      BackgroundThread.instance()
          .postGUI(
              () -> {
                mActivity.onUserActivity();
                currentSimpleAutoScrollTick();
              },
              1000);
    }
  }

  public void toggleAutoScroll(boolean isSimple) {
    if (isAutoScrollActive()) stopAutoScroll();
    else startAutoScroll(isSimple);
  }

  public void setSpeedNotificationEnabled(boolean enabled) {
    autoscrollSpeedNotificationEnabled = enabled;
  }

  public void setProgressNotificationEnabled(boolean enabled) {
    autoscrollProgressNotificationEnabled = enabled;
  }

  private void notifyAutoscroll(final String msg, boolean isFinished) {
    log.d("notifyAutoscroll()");
    if (isFinished) { // notify when autocroll is stopped always
      mActivity.showSToast(msg);
      return;
    }
    //		if (DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink()))
    //			return; // disable toast for eink // moved to settings
    if (autoscrollSpeedNotificationEnabled) {
      final int myId = ++autoScrollNotificationId;
      BackgroundThread.instance()
          .postGUI(
              () -> {
                if (myId == autoScrollNotificationId) mActivity.showSToast(msg);
              },
              1000);
    }
  }

  private void notifyAutoscrollSpeed() {
    if (!rv.currentSimpleAutoScrollActive) {
      final String msg =
          mActivity
              .getString(R.string.lbl_autoscroll_speed)
              .replace("$1", String.valueOf(rv.autoScrollSpeed));
      notifyAutoscroll(msg, false);
    } else {
      final String msg =
          mActivity
              .getString(R.string.lbl_autoscroll_speed_simple)
              .replace("$1", String.valueOf(ReaderView.currentSimpleAutoScrollSecTotal));
      notifyAutoscroll(msg, false);
    }
  }

  public void changeAutoScrollSpeed(int delta) {
    if (rv.currentSimpleAutoScrollActive) {
      if (ReaderView.currentSimpleAutoScrollSecTotal - delta >= 1)
        ReaderView.currentSimpleAutoScrollSecTotal -= delta;
      if (ReaderView.currentSimpleAutoScrollSecCnt - delta >= 1)
        ReaderView.currentSimpleAutoScrollSecCnt -= delta;
      rv.setSetting(
          Settings.PROP_APP_VIEW_AUTOSCROLL_SIMPLE_SPEED,
          String.valueOf(ReaderView.currentSimpleAutoScrollSecTotal),
          false,
          true,
          false);
      notifyAutoscrollSpeed();
    } else {
      if (rv.autoScrollSpeed < 300) delta *= 10;
      else if (rv.autoScrollSpeed < 500) delta *= 20;
      else if (rv.autoScrollSpeed < 1000) delta *= 40;
      else if (rv.autoScrollSpeed < 2000) delta *= 80;
      else if (rv.autoScrollSpeed < 5000) delta *= 200;
      else delta *= 300;
      rv.autoScrollSpeed += delta;
      if (rv.autoScrollSpeed < 200) rv.autoScrollSpeed = 200;
      if (rv.autoScrollSpeed > 10000) rv.autoScrollSpeed = 10000;
      rv.setSetting(
          Settings.PROP_APP_VIEW_AUTOSCROLL_SPEED,
          String.valueOf(rv.autoScrollSpeed),
          false,
          true,
          false);
      notifyAutoscrollSpeed();
    }
  }
}
