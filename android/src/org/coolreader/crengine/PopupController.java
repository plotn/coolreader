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
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Display;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import java.util.HashMap;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.readerview.ReaderView;
import org.coolreader.utils.Utils;

/**
 * Center popups/toasts shown over the reader: brightness/status popups and the two-line font-size
 * popup, with a single reusable PopupWindow and a debounce.
 *
 * <p>Phase BA2 of the refactoring; BaseActivity keeps thin delegates.
 */
public class PopupController {

  private final CoolReader cr;

  private PopupWindow windowCenterPopup = null;
  private boolean simplePopup = false;
  private long lastPopupTime = System.currentTimeMillis();
  private int lastHidePopupTaskId = 0;

  public PopupController(CoolReader cr) {
    this.cr = cr;
  }

  boolean isCenterPopupShowing() {
    return windowCenterPopup != null && windowCenterPopup.isShowing();
  }

  public void showCenterPopup(View surface, String val, boolean forceRecreate) {
    showPopup(surface, val, 1000, forceRecreate, true, false);
  }

  public void showPopup(
      View surface,
      String val,
      int millis,
      boolean forceRecreate,
      boolean bCenter,
      boolean bBrightness) {
    long lastPopupT = lastPopupTime;
    long thisPopupTime = System.currentTimeMillis();
    if ((DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink()))
        && (thisPopupTime - lastPopupT < 500)) return;
    lastPopupTime = thisPopupTime;
    boolean isEInk = DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink());
    HashMap<Integer, Integer> themeColors = Utils.getThemeColors(cr, isEInk);
    BackgroundThread.instance()
        .executeGUI(() -> {
          boolean useExisting = (windowCenterPopup != null);
          useExisting = useExisting && simplePopup;
          useExisting = useExisting && (!forceRecreate) && (thisPopupTime - lastPopupT < 1000);
          int colorGrayC = themeColors.get(R.attr.colorThemeGray2Contrast);
          int colorGray = themeColors.get(R.attr.colorThemeGray2);
          int colorIcon = themeColors.get(R.attr.colorIcon);
          int fontSize = 24;
          if (useExisting) {
            if (millis >= 0) scheduleHideWindowCenterPopup(millis);
            simplePopup = true;
            TextView tv = windowCenterPopup.getContentView().findViewById(R.id.toast_wrap);
            tv.setTextColor(cr.getTextColor(colorIcon));
            tv.setTextSize(
                fontSize); // Integer.valueOf(Services.getSettings().getInt(ReaderView.PROP_FONT_SIZE, 20) ) );
            tv.setText(val);
            return;
          }
          if (windowCenterPopup == null) windowCenterPopup = new PopupWindow(surface.getContext());
          windowCenterPopup.setWidth(WindowManager.LayoutParams.FILL_PARENT);
          windowCenterPopup.setHeight(WindowManager.LayoutParams.WRAP_CONTENT);
          windowCenterPopup.setTouchable(true);
          windowCenterPopup.setFocusable(false);
          windowCenterPopup.setOutsideTouchable(true);
          windowCenterPopup.setBackgroundDrawable(null);
          windowCenterPopup.setTouchInterceptor((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_OUTSIDE) {
              windowCenterPopup.dismiss();
              if (cr.getmReaderView() != null) cr.getmReaderView().disableTouch = true;
              return true;
            }
            return false;
          });
          LayoutInflater inflater =
              (LayoutInflater)
                  surface.getContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE);
          if ((DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink())) || (!bBrightness))
            windowCenterPopup.setContentView(
                inflater.inflate(R.layout.custom_toast_wrap, null, true));
          else
            windowCenterPopup.setContentView(
                inflater.inflate(R.layout.custom_toast_brightness, null, true));
          View v1 = windowCenterPopup.getContentView().findViewById(R.id.sepRow);
          View v2 = windowCenterPopup.getContentView().findViewById(R.id.sepRow2);
          if (v1 != null) v1.setBackgroundColor(cr.getTextColor(themeColors.get(R.attr.colorIcon)));
          if (v2 != null) v2.setBackgroundColor(cr.getTextColor(themeColors.get(R.attr.colorIcon)));
          LinearLayout toast_ll =
              windowCenterPopup.getContentView().findViewById(R.id.toast_ll_wrap);
          if (DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink()))
            toast_ll.setBackgroundColor(
                Color.argb(
                    100, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC)));
          else {
            toast_ll.setBackgroundColor(colorGrayC);
            Button toast_btn = windowCenterPopup.getContentView().findViewById(R.id.toast_btn);
            final ReaderView rv = cr.getReaderView();
            if (toast_btn != null) {
              toast_btn.setBackgroundColor(colorGray);
              cr.tintViewIcons(toast_ll, true);
              toast_btn.setPadding(6, 6, 6, 6);
              toast_btn.setOnClickListener(v -> {
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_BACKLIGHT, "-1"); // system default backlight level
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_WARM_BACKLIGHT, "-1"); // and dont forget the warm one
                windowCenterPopup.dismiss();
              });
            }
            Button save_1 = windowCenterPopup.getContentView().findViewById(R.id.save_brightness_1);
            if (save_1 != null) {
              save_1.setBackgroundColor(colorGray);
              save_1.setOnClickListener(v -> {
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_BACKLIGHT1,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_BACKLIGHT,
                                -1)); // system default backlight level
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_WARM_BACKLIGHT1,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_WARM_BACKLIGHT,
                                -1)); // and dont forget the warm one
                windowCenterPopup.dismiss();
              });
            }
            Button save_2 = windowCenterPopup.getContentView().findViewById(R.id.save_brightness_2);
            if (save_2 != null) {
              save_2.setBackgroundColor(colorGray);
              save_2.setOnClickListener(v -> {
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_BACKLIGHT2,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_BACKLIGHT,
                                -1)); // system default backlight level
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_WARM_BACKLIGHT2,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_WARM_BACKLIGHT,
                                -1)); // and dont forget the warm one
                windowCenterPopup.dismiss();
              });
            }
            Button save_3 = windowCenterPopup.getContentView().findViewById(R.id.save_brightness_3);
            if (save_3 != null) {
              save_3.setBackgroundColor(colorGray);
              save_3.setOnClickListener(v -> {
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_BACKLIGHT3,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_BACKLIGHT,
                                -1)); // system default backlight level
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_WARM_BACKLIGHT3,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_WARM_BACKLIGHT,
                                -1)); // and dont forget the warm one
                windowCenterPopup.dismiss();
              });
            }
            Button load_1 = windowCenterPopup.getContentView().findViewById(R.id.load_brightness_1);
            if (load_1 != null) {
              int vl = cr.settings().getInt(ReaderView.PROP_APP_SCREEN_BACKLIGHT1, -1);
              String sVl = String.valueOf(vl);
              if (vl == -1) sVl = "?";
              load_1.setText(sVl);
              load_1.setBackgroundColor(colorGray);
              load_1.setOnClickListener(v -> {
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_BACKLIGHT,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_BACKLIGHT1,
                                -1)); // system default backlight level
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_WARM_BACKLIGHT,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_WARM_BACKLIGHT1,
                                -1)); // and dont forget the warm one
                windowCenterPopup.dismiss();
              });
            }
            Button load_2 = windowCenterPopup.getContentView().findViewById(R.id.load_brightness_2);
            if (load_2 != null) {
              int vl = cr.settings().getInt(ReaderView.PROP_APP_SCREEN_BACKLIGHT2, -1);
              String sVl = String.valueOf(vl);
              if (vl == -1) sVl = "?";
              load_2.setText(sVl);
              load_2.setBackgroundColor(colorGray);
              load_2.setOnClickListener(v -> {
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_BACKLIGHT,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_BACKLIGHT2,
                                -1)); // system default backlight level
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_WARM_BACKLIGHT,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_WARM_BACKLIGHT2,
                                -1)); // and dont forget the warm one
                windowCenterPopup.dismiss();
              });
            }
            Button load_3 = windowCenterPopup.getContentView().findViewById(R.id.load_brightness_3);
            if (load_3 != null) {
              int vl = cr.settings().getInt(ReaderView.PROP_APP_SCREEN_BACKLIGHT3, -1);
              String sVl = String.valueOf(vl);
              if (vl == -1) sVl = "?";
              load_3.setText(sVl);
              load_3.setBackgroundColor(colorGray);
              load_3.setOnClickListener(v -> {
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_BACKLIGHT,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_BACKLIGHT3,
                                -1)); // system default backlight level
                rv.skipFallbackWarning = true;
                rv.setSetting(
                    Settings.PROP_APP_SCREEN_WARM_BACKLIGHT,
                    ""
                        + cr.settings()
                            .getInt(
                                ReaderView.PROP_APP_SCREEN_WARM_BACKLIGHT3,
                                -1)); // and dont forget the warm one
                windowCenterPopup.dismiss();
              });
            }
          }
          TextView tv = windowCenterPopup.getContentView().findViewById(R.id.toast_wrap);
          tv.setOnClickListener(v -> {
            if (cr.getmReaderView() != null) cr.getmReaderView().disableTouch = true;
            windowCenterPopup.dismiss();
          });
          tv.setTextColor(cr.getTextColor(colorIcon));
          tv.setTextSize(
              fontSize); // Integer.valueOf(Services.getSettings().getInt(ReaderView.PROP_FONT_SIZE,
                         // 20) ) );
          tv.setText(val);
          Display d = cr.getWindowManager().getDefaultDisplay();
          DisplayMetrics m = new DisplayMetrics();
          d.getMetrics(m);
          int screenHeight = m.heightPixels;
          int screenWidth = m.widthPixels;
          // windowCenterPopup.showAtLocation(surface, Gravity.TOP | Gravity.CENTER_HORIZONTAL,
          // surface.getWidth() / 2, surface.getHeight() / 2);
          if (bCenter)
            windowCenterPopup.showAtLocation(
                surface,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                screenWidth / 2,
                screenHeight / 2);
          else {
            int[] location = new int[2];
            surface.getLocationOnScreen(location);
            int popupY = location[1] + surface.getHeight() - toast_ll.getHeight();
            windowCenterPopup.showAtLocation(
                surface, Gravity.TOP | Gravity.CENTER_HORIZONTAL, location[0], popupY);
          }
          simplePopup = true;
          if (millis >= 0) scheduleHideWindowCenterPopup(millis);
        });
  }

  public void showCenterPopupFont(View surface, String val, String val2, int fontSize) {
    BackgroundThread.instance()
        .executeGUI(() -> {
          boolean useExisting = (windowCenterPopup != null);
          useExisting = useExisting && (!simplePopup);
          simplePopup = false;
          TypedArray a =
              cr.getTheme()
                  .obtainStyledAttributes(
                      new int[] {
                        R.attr.colorThemeGray2, R.attr.colorThemeGray2Contrast, R.attr.colorIcon
                      });
          int colorGrayC = a.getColor(1, Color.GRAY);
          int colorIcon = a.getColor(2, Color.GRAY);
          a.recycle();
          if (windowCenterPopup == null) windowCenterPopup = new PopupWindow(surface.getContext());
          if (!useExisting) {
            windowCenterPopup.setWidth(WindowManager.LayoutParams.FILL_PARENT);
            windowCenterPopup.setHeight(WindowManager.LayoutParams.WRAP_CONTENT);
            windowCenterPopup.setTouchable(false);
            windowCenterPopup.setFocusable(false);
            windowCenterPopup.setOutsideTouchable(true);
            windowCenterPopup.setBackgroundDrawable(null);
            LayoutInflater inflater =
                (LayoutInflater)
                    surface.getContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE);
            windowCenterPopup.setContentView(
                inflater.inflate(R.layout.custom_toast_wrap_2line, null, true));
            View v1 = windowCenterPopup.getContentView().findViewById(R.id.sepRow);
            View v2 = windowCenterPopup.getContentView().findViewById(R.id.sepRow2);
            if (v1 != null) v1.setBackgroundColor(cr.getTextColor(colorIcon));
            if (v2 != null) v2.setBackgroundColor(cr.getTextColor(colorIcon));
          }
          LinearLayout toast_ll =
              windowCenterPopup.getContentView().findViewById(R.id.toast_ll_wrap);
          toast_ll.setBackgroundColor(colorGrayC);
          TextView tv = windowCenterPopup.getContentView().findViewById(R.id.toast_wrap);
          tv.setTextColor(cr.getTextColor(colorIcon));
          tv.setTextSize(
              24); // Integer.valueOf(Services.getSettings().getInt(ReaderView.PROP_FONT_SIZE, 20) )
                   // );
          tv.setText(val);
          TextView tv2 = windowCenterPopup.getContentView().findViewById(R.id.toast_2nd_line);
          tv2.setTextColor(cr.getTextColor(colorIcon));
          tv2.setTextSize(TypedValue.COMPLEX_UNIT_PX, fontSize);
          tv2.setText(val2);
          Typeface tf = cr.getReaderFont();
          if (tf != null) tv2.setTypeface(tf);
          if (!useExisting)
            windowCenterPopup.showAtLocation(
                surface,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                surface.getWidth() / 2,
                surface.getHeight() / 2);
          scheduleHideWindowCenterPopup(500);
        });
  }

  public void scheduleHideWindowCenterPopup(final int delayMillis) {
    // GUI thread required
    BackgroundThread.instance()
        .executeGUI(() -> {
          final int mylastHidePopupTaskId = ++lastHidePopupTaskId;
          if (delayMillis <= 1) {
            if (windowCenterPopup != null) {
              windowCenterPopup.dismiss();
              windowCenterPopup = null;
            }
          } else {
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      if (mylastHidePopupTaskId == lastHidePopupTaskId) {
                        if (windowCenterPopup != null) {
                          windowCenterPopup.dismiss();
                          windowCenterPopup = null;
                        }
                      }
                    },
                    delayMillis);
          }
        });
  }
}
