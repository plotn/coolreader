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

import android.app.AlertDialog;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import org.coolreader.R;

/**
 * Tints AlertDialog views with the current interface theme.
 *
 * <p>Phase BA4 of the refactoring; BaseActivity keeps a thin delegate.
 */
public class DialogTintController {

  public static void tintAlertDialog(BaseActivity activity, AlertDialog adlg) {
    int colorGrayC;
    int colorGray;
    int colorIcon;
    TypedArray a =
        activity
            .getTheme()
            .obtainStyledAttributes(
                new int[] {
                  R.attr.colorThemeGray2Contrast, R.attr.colorThemeGray2, R.attr.colorIcon
                });
    colorGrayC = a.getColor(0, Color.GRAY);
    colorGray = a.getColor(1, Color.GRAY);
    colorIcon = a.getColor(2, Color.BLACK);
    int colorGrayCT =
        Color.argb(30, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    int colorGrayCT2 =
        Color.argb(200, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    a.recycle();
    Button btn0 = adlg.getButton(AlertDialog.BUTTON_POSITIVE);
    Button btn1 = adlg.getButton(AlertDialog.BUTTON_NEGATIVE);
    Button btn2 = adlg.getButton(AlertDialog.BUTTON_NEUTRAL);
    TextView tv = adlg.findViewById(R.id.message);
    if (tv != null) {
      tv.setTextColor(activity.getTextColor(colorIcon));
      tv.setMaxLines(10);
    }
    if (btn0 != null) {
      btn0.setTextColor(activity.getTextColor(colorIcon));
      btn0.setBackgroundColor(colorGrayCT2);
      ViewGroup vg = (ViewGroup) btn0.getParent();
      if (vg != null) {
        vg.setBackgroundColor(colorGrayCT);
        ViewGroup vg2 = (ViewGroup) vg.getParent();
        if (vg2 != null) {
          vg2.setBackgroundColor(colorGrayCT);
          ViewGroup buttonBarStyle = (ViewGroup) vg2.getParent();
          if (buttonBarStyle != null) {
            buttonBarStyle.setBackgroundColor(colorGrayCT);
            //						ViewGroup buttonPanel = (ViewGroup) buttonBarStyle.getParent();
            //						if (buttonPanel != null) {
            //							buttonPanel.setBackgroundColor(colorGrayCT);
            //							ViewGroup parentPanel  = (ViewGroup) buttonPanel.getParent();
            //							if (parentPanel != null) {
            //								for (int i = 0; i < parentPanel.getChildCount(); i++) {
            //									View child = parentPanel.getChildAt(i);
            //									child.setBackgroundColor(colorGrayCT);
            //								}
            //							}
            //						}
          }
        }
      }
    }
    if (btn1 != null) {
      btn1.setTextColor(activity.getTextColor(colorIcon));
      btn1.setBackgroundColor(colorGrayCT2);
    }
    if (btn2 != null) {
      btn2.setTextColor(activity.getTextColor(colorIcon));
      btn2.setBackgroundColor(colorGrayCT2);
    }
  }
}
