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

import android.view.View;
import android.widget.Toast;
import org.coolreader.geo.GeoToastView;
import org.coolreader.geo.MetroStation;
import org.coolreader.geo.TransportStop;
import org.coolreader.readerview.ReaderView;

/**
 * Toast helpers used by BaseActivity and the rest of the app.
 *
 * <p>Moved out of BaseActivity (phase A2 of the refactoring) to keep that class smaller;
 * BaseActivity keeps thin delegate methods with the usual names, so call sites are unchanged.
 */
public class Toasts {

  private static final Logger log = L.create("ba");

  public static void showToast(BaseActivity activity, String msg, int duration) {
    log.v("showing toast: " + msg);
    if (DeviceInfo.isUseCustomToast(BaseActivity.getScreenForceEink())) {
      ToastView.showToast(
          activity,
          activity.getContentView(),
          msg,
          Toast.LENGTH_LONG,
          activity.settings().getInt(ReaderView.PROP_FONT_SIZE, 20),
          "");
    } else {
      // classic Toast
      Toast toast = Toast.makeText(activity, msg, duration);
      toast.show();
    }
  }

  public static void showClassicToast(BaseActivity activity, String msg, int duration) {
    log.v("showing classic toast: " + msg);
    // classic Toast
    Toast toast = Toast.makeText(activity, msg, duration);
    toast.show();
  }

  public static void showToast(BaseActivity activity, String msg, int duration, View view) {
    log.v("showing toast: " + msg);
    if (DeviceInfo.isUseCustomToast(BaseActivity.getScreenForceEink())) {
      ToastView.showToast(
          activity,
          view,
          msg,
          Toast.LENGTH_LONG,
          activity.settings().getInt(ReaderView.PROP_FONT_SIZE, 20),
          "");
    } else {
      // classic Toast
      Toast toast = Toast.makeText(activity, msg, duration);
      toast.show();
    }
  }

  public static void showToast(
      BaseActivity activity,
      String msg,
      int duration,
      View view,
      boolean forceCustom,
      int textSize,
      String word) {
    log.v("showing toast: " + msg);
    View view1 = view;
    if (view1 == null) view1 = activity.getContentView();
    int textSize1 = textSize;
    if (textSize == 0) textSize1 = 16;
    if (DeviceInfo.isUseCustomToast(BaseActivity.getScreenForceEink()) || forceCustom) {
      ToastView.showToast(activity, view1, msg, Toast.LENGTH_LONG, textSize1, word);
    } else {
      // classic Toast
      Toast toast = Toast.makeText(activity, msg, duration);
      toast.show();
    }
  }

  public static void showGeoToast(
      BaseActivity activity,
      String msg,
      int duration,
      View view,
      int textSize,
      MetroStation ms,
      TransportStop ts,
      Double msDist,
      Double tsDist,
      MetroStation msBefore,
      boolean bSameStation,
      boolean bSameStop) {
    log.v("showing toast: " + msg);
    View view1 = view;
    if (view1 == null) view1 = activity.getContentView();
    int textSize1 = textSize;
    if (textSize == 0) textSize1 = 16;
    GeoToastView.showToast(
        activity,
        view1,
        msg,
        Toast.LENGTH_LONG,
        textSize1,
        ms,
        ts,
        msDist,
        tsDist,
        msBefore,
        bSameStation,
        bSameStop);
  }
}
