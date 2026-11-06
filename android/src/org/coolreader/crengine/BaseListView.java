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
import android.graphics.Rect;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ListView;
import org.coolreader.readerview.ReaderView;

public class BaseListView extends ListView {
  public BaseListView(Context context, boolean fastScrollEnabled) {
    super(context);
    setFocusable(true);
    setFocusableInTouchMode(true);
    setFastScrollEnabled(fastScrollEnabled);
  }

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    int dir = 0;
    if (keyCode == 0) keyCode = event.getScanCode();
    // if (DeviceInfo.SONY_NAVIGATION_KEYS) {
    if (keyCode == ReaderView.SONY_DPAD_RIGHT_SCANCODE
        || keyCode == ReaderView.SONY_DPAD_DOWN_SCANCODE
        || keyCode == KeyEvent.KEYCODE_DPAD_DOWN
        || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) dir = 1;
    else if (keyCode == ReaderView.SONY_DPAD_LEFT_SCANCODE
        || keyCode == ReaderView.SONY_DPAD_UP_SCANCODE
        || keyCode == KeyEvent.KEYCODE_DPAD_UP
        || keyCode == KeyEvent.KEYCODE_DPAD_LEFT) dir = -1;
    // } else {
    else if (keyCode == KeyEvent.KEYCODE_8
        || keyCode == ReaderView.NOOK_KEY_NEXT_RIGHT
        || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
        || keyCode == ReaderView.NOOK_KEY_SHIFT_DOWN) dir = 1;
    else if (keyCode == KeyEvent.KEYCODE_2
        || keyCode == ReaderView.NOOK_KEY_PREV_RIGHT
        || keyCode == KeyEvent.KEYCODE_DPAD_LEFT
        || keyCode == ReaderView.NOOK_KEY_SHIFT_UP) dir = -1;
    // }
    if (dir != 0) {
      int firstPos = getFirstVisiblePosition();
      int lastPos = getLastVisiblePosition();
      int count = getCount();

      int delta = 1;
      if (dir < 0) {
        View v = getChildAt(0);
        if (v != null) {
          int fh = v.getHeight();
          Rect r = new Rect(0, 0, v.getWidth(), fh);
          getChildVisibleRect(v, r, null);
          delta = (r.height() < fh) ? 1 : 0;
        }
      }

      int nextPos =
          (dir > 0)
              ? Math.min(lastPos + 1, count - 1)
              : Math.max(0, firstPos - (lastPos - firstPos) + delta);

      setSelection(nextPos);
      clearFocus();

      return true;
    }
    return super.onKeyDown(keyCode, event);
  }
}
