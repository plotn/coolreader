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

import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;
import org.coolreader.R;

public class ErrorDialog extends BaseDialog {
  public ErrorDialog(BaseActivity activity, final String title, final String message) {
    super(activity, title, false, true);
    // TODO: improve this dialog
    LayoutInflater mInflater = LayoutInflater.from(getContext());
    ViewGroup layout = (ViewGroup) mInflater.inflate(R.layout.error_msg_dlg, null);
    TextView msgTextView = (TextView) layout.findViewById(R.id.msg_textview);
    if (msgTextView != null) {
      msgTextView.setText(message);
    }
    setView(layout);
  }
}
