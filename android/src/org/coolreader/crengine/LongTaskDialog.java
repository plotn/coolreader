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
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import org.coolreader.R;

/** Determinate progress dialog with a Cancel button styled like the other app buttons. */
public class LongTaskDialog extends AlertDialog {
  private ProgressBar bar;
  private TextView messageView;
  private String baseMessage = "";
  private final Runnable onCancel;

  private LongTaskDialog(Context context, String title, String message, Runnable onCancel) {
    super(context);
    this.onCancel = onCancel;
    this.baseMessage = message;
    setTitle(title);
    LinearLayout ll = new LinearLayout(context);
    ll.setOrientation(LinearLayout.VERTICAL);
    int pad = Math.round(16 * context.getResources().getDisplayMetrics().density);
    ll.setPadding(pad, pad, pad, pad);
    bar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    bar.setIndeterminate(false);
    ll.addView(
        bar,
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    messageView = new TextView(context);
    messageView.setText(message);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.topMargin = pad / 2;
    ll.addView(messageView, lp);
    setView(ll);
    setCancelable(true);
    setButton(
        DialogInterface.BUTTON_NEGATIVE,
        context.getString(R.string.dlg_button_cancel),
        (dialog, which) -> {
          if (onCancel != null) onCancel.run();
        });
  }

  public static LongTaskDialog show(
      BaseActivity activity, String title, String message, Runnable onCancel) {
    LongTaskDialog d = new LongTaskDialog(activity, title, message, onCancel);
    d.show();
    Button neg = d.getButton(DialogInterface.BUTTON_NEGATIVE);
    if (neg != null) styleButton(activity, neg);
    return d;
  }

  private static void styleButton(Context context, Button btn) {
    try {
      TypedArray a =
          context
              .getTheme()
              .obtainStyledAttributes(
                  new int[] {R.attr.colorThemeGray2Contrast, R.attr.colorIcon});
      int bg = a.getColor(0, Color.GRAY);
      int fg = a.getColor(1, Color.WHITE);
      a.recycle();
      btn.setBackgroundColor(bg);
      btn.setTextColor(fg);
      btn.setAllCaps(false);
    } catch (Exception ignored) {
    }
  }

  public void setPercent(int percent) {
    setPercent(percent, baseMessage);
  }

  public void setPercent(int percent, String base) {
    if (base != null) baseMessage = base;
    if (bar != null) bar.setProgress(percent);
    if (messageView != null) messageView.setText(baseMessage + " " + percent + "%");
  }
}
