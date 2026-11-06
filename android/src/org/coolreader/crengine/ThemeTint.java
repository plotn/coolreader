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

import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.ArrayList;
import org.coolreader.R;
import org.coolreader.utils.StrUtils;

/**
 * Icon/text tinting helpers.
 *
 * <p>Moved out of BaseActivity (phase A3 of the refactoring); BaseActivity keeps thin delegate
 * methods, so the 315 call sites are unchanged.
 */
public class ThemeTint {

  public static ArrayList<View> getAllChildren(View v) {
    if (!(v instanceof ViewGroup)) {
      ArrayList<View> viewArrayList = new ArrayList<View>();
      viewArrayList.add(v);
      return viewArrayList;
    }
    ArrayList<View> result = new ArrayList<View>();
    ViewGroup vg = (ViewGroup) v;
    for (int i = 0; i < vg.getChildCount(); i++) {
      View child = vg.getChildAt(i);
      ArrayList<View> viewArrayList = new ArrayList<View>();
      viewArrayList.add(v);
      viewArrayList.addAll(getAllChildren(child));
      result.addAll(viewArrayList);
    }
    return result;
  }

  public static int getTextColor(BaseActivity activity, int setColor) {
    Boolean custIcons = activity.settings().getBool(Settings.PROP_APP_ICONS_IS_CUSTOM_COLOR, false);
    if (DeviceInfo.isForceHCTheme(BaseActivity.getScreenTypeForce())) custIcons = false;
    int custColor = activity.settings().getColor(Settings.PROP_APP_ICONS_CUSTOM_COLOR, 0x000000);
    TypedArray a =
        activity
            .getTheme()
            .obtainStyledAttributes(new int[] {R.attr.isTintedIcons, R.attr.colorIcon});
    int isTintedIcons = a.getInt(0, 0);
    int colorIcon = a.getColor(1, Color.argb(255, 128, 128, 128));
    a.recycle();
    if (custIcons) return custColor;
    return setColor;
  }

  public static void tintViewIcons(
      BaseActivity activity,
      Object o,
      PorterDuff.Mode mode,
      boolean forceTint,
      boolean doSetColor,
      int setColor,
      boolean nightEInk) {
    if (o == null) return;
    Boolean custIcons = activity.settings().getBool(Settings.PROP_APP_ICONS_IS_CUSTOM_COLOR, false);
    if (DeviceInfo.isForceHCTheme(BaseActivity.getScreenTypeForce())) custIcons = false;
    int custColor = activity.settings().getColor(Settings.PROP_APP_ICONS_CUSTOM_COLOR, 0x000000);
    if (nightEInk) {
      custIcons = true;
      custColor = Color.WHITE;
    }
    TypedArray a =
        activity
            .getTheme()
            .obtainStyledAttributes(new int[] {R.attr.isTintedIcons, R.attr.colorIcon});
    int isTintedIcons = a.getInt(0, 0);
    int colorIcon = a.getColor(1, Color.argb(255, 128, 128, 128));
    if (custIcons) colorIcon = custColor;
    if (doSetColor) colorIcon = setColor;
    a.recycle();
    if (isTintedIcons == 1) {
      if (o instanceof View) {
        View v = (View) o;
        ArrayList<View> ch = getAllChildren(v);
        for (View vc : ch) {
          Object tag = vc.getTag();
          String stag = "";
          if (tag != null) stag = tag.toString();
          if ((stag.contains("tint")) || forceTint) {
            if (vc instanceof ImageView) ((ImageView) vc).setColorFilter(colorIcon);
            if (vc instanceof ImageButton) ((ImageButton) vc).setColorFilter(colorIcon);
            if (vc instanceof Button) {
              for (Drawable d : ((Button) vc).getCompoundDrawables()) {
                if (d instanceof BitmapDrawable)
                  ((BitmapDrawable) d).setColorFilter(colorIcon, mode);
              }
            }
          }
          // we'll paint texts always
          if (vc instanceof TextView) {
            TextView tv = ((TextView) vc);
            String ttag = "";
            if (tv.getTag() != null) ttag = StrUtils.getNonEmptyStr(tv.getTag().toString(), true);
            if (!ttag.contains("notint")) tv.setTextColor(getTextColor(activity, colorIcon));
          }
          if (vc instanceof Button) {
            Button b = ((Button) vc);
            String ttag = "";
            if (b.getTag() != null) ttag = StrUtils.getNonEmptyStr(b.getTag().toString(), true);
            if (!ttag.contains("notint")) b.setTextColor(getTextColor(activity, colorIcon));
          }
        }
      }
      if (o instanceof Drawable) {
        Drawable d = (Drawable) o;
        if (forceTint) {
          d.setColorFilter(colorIcon, PorterDuff.Mode.SRC_ATOP);
        }
      }
    }
  }
}
