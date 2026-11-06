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
package org.coolreader;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import org.coolreader.utils.StrUtils;

public class ProcessTextAct extends Activity {

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    String selectedText = "";
    if (getIntent() != null) {
      if (getIntent().getAction() == Intent.ACTION_PROCESS_TEXT) {
        selectedText =
            StrUtils.getNonEmptyStr(getIntent().getStringExtra(Intent.EXTRA_PROCESS_TEXT), true);
      }
    }
    setContentView(R.layout.activity_process_text);
    Intent intent = new Intent(this, CoolReader.class);
    intent.putExtra("PROCESS_TEXT", selectedText);
    startActivity(intent);
    setResult(Activity.RESULT_OK);
  }
}
