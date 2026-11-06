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

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import org.coolreader.R;

public class ProgressPopup {
  private BaseActivity context;
  private View parent;
  private PopupWindow popup;

  public ProgressPopup(BaseActivity context, View parent) {
    this.context = context;
    this.parent = parent;
  }

  public void show() {
    if (popup == null) {
      L.d("showing progress indicator");
      LayoutInflater inflater = LayoutInflater.from(context);
      View content = inflater.inflate(R.layout.network_access_progress, null);
      content.measure(
          LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
      popup = new PopupWindow(content, content.getMeasuredWidth(), content.getMeasuredHeight());
      // popup.setContentView(content);
      popup.setBackgroundDrawable(null);
      popup.setOutsideTouchable(true);
      popup.showAtLocation(parent, Gravity.CENTER, 0, 0);
      popup.setTouchable(true);
      popup.setTouchInterceptor((v, event) -> {
        // process & ignore all touch events
        return true;
      });
      popup.setOnDismissListener(() -> popup = null);
    }
  }

  public void hide() {
    if (popup != null) {
      L.d("hiding progress indicator");
      popup.dismiss();
      popup = null;
    }
  }

  public boolean isShown() {
    return popup != null && popup.isShowing();
  }
}
