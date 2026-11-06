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
package org.coolreader.dic;

import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.TextView;
import java.util.HashMap;
import org.coolreader.R;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.utils.Utils;

/**
 * "Searching in dictionary" plate. Uses the same custom toast layout as the settings hints and the
 * user-dictionary popup (custom_toast.xml): darker bar with lines on top and bottom, placed slightly
 * above the bottom edge.
 */
public class DictionarySearchIndicator {

  private static final Logger log = L.create("ba");

  private static final long SHOW_DELAY = 400;
  private static final long SAFETY_TIMEOUT = 10000;

  private final BaseActivity activity;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private PopupWindow window;
  private Runnable showTask;
  private Runnable hideTask;

  public DictionarySearchIndicator(BaseActivity activity) {
    this.activity = activity;
  }

  public void show() {
    if (activity.isEInk) return;
    cancelTasks();
    showTask =
        () -> {
          showTask = null;
          showWindow();
        };
    handler.postDelayed(showTask, SHOW_DELAY);
    hideTask =
        () -> {
          hideTask = null;
          hide();
        };
    handler.postDelayed(hideTask, SAFETY_TIMEOUT);
  }

  public void hide() {
    cancelTasks();
    if (window != null) {
      try {
        window.dismiss();
      } catch (Exception e) {
        log.e("hideDicSearchIndicator", e);
      }
      window = null;
    }
  }

  private void cancelTasks() {
    if (showTask != null) {
      handler.removeCallbacks(showTask);
      showTask = null;
    }
    if (hideTask != null) {
      handler.removeCallbacks(hideTask);
      hideTask = null;
    }
  }

  private void showWindow() {
    if (window != null || activity.isFinishing() || activity.isDestroyed()) return;
    try {
      ViewGroup root = activity.findViewById(android.R.id.content);
      if (root == null) return;
      HashMap<Integer, Integer> colors =
          Utils.getThemeColors(activity.asCoolReader(), activity.isEInk);
      LayoutInflater inflater = LayoutInflater.from(activity);
      View content = inflater.inflate(R.layout.custom_toast, null, false);
      View bar = content.findViewById(R.id.toast_ll);
      bar.setBackgroundColor(colors.get(R.attr.colorThemeGray2Contrast));
      TextView tv = content.findViewById(R.id.toast);
      tv.setText(R.string.dic_search_in_progress);
      tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14);
      tv.setTextColor(activity.getTextColor(colors.get(R.attr.colorIcon)));
      tv.setGravity(Gravity.CENTER);
      tv.setOnClickListener(null);
      bar.setOnClickListener(null);
      window = new PopupWindow(content, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      window.setTouchable(false);
      window.setFocusable(false);
      window.setOutsideTouchable(true);
      window.setBackgroundDrawable(null);
      window.showAtLocation(root, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 50);
    } catch (Exception e) {
      log.e("addDicSearchIndicatorView", e);
    }
  }
}
