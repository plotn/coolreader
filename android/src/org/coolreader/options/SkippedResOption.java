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
package org.coolreader.options;

import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import org.coolreader.R;
import org.coolreader.crengine.BaseDialog;
import org.coolreader.crengine.OptionOwner;
import org.coolreader.crengine.ResizeHistory;
import org.coolreader.crengine.Settings;
import org.coolreader.utils.Utils;

public class SkippedResOption extends SubmenuOption {

  final Context mContext;

  public SkippedResOption(
      Context context, OptionOwner owner, String label, String addInfo, String filter) {
    super(owner, label, Settings.PROP_SKIPPED_RES, addInfo, filter);
    mContext = context;
  }

  public void onSelect() {
    if (!enabled) return;
    BaseDialog dlg = new BaseDialog("SkippedResDialog", mActivity, label, false, false);
    View view = mInflater.inflate(R.layout.searchable_listview, null);
    LinearLayout viewList = view.findViewById(R.id.lv_list);
    final EditText tvSearchText = view.findViewById(R.id.search_text);
    ImageButton ibSearch = view.findViewById(R.id.btn_search);
    final OptionsListView listView = new OptionsListView(mContext, this);
    tvSearchText.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void onTextChanged(CharSequence cs, int arg1, int arg2, int arg3) {
            listView.listUpdated(cs.toString());
          }

          @Override
          public void beforeTextChanged(CharSequence arg0, int arg1, int arg2, int arg3) {}

          @Override
          public void afterTextChanged(Editable arg0) {}
        });

    int colorGrayC = themeColors.get(R.attr.colorThemeGray2Contrast);
    int colorGrayCT =
        Color.argb(128, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    tvSearchText.setBackgroundColor(colorGrayCT);
    int colorIcon = themeColors.get(R.attr.colorIcon);
    tvSearchText.setTextColor(mActivity.getTextColor(colorIcon));
    int colorIcon128 =
        Color.argb(128, Color.red(colorIcon), Color.green(colorIcon), Color.blue(colorIcon));
    tvSearchText.setHintTextColor(colorIcon128);
    if (isEInk) Utils.setSolidEditEink(tvSearchText);

    (mActivity).readResizeHistory();
    for (ResizeHistory rh : mActivity.getResizeHist()) {
      String sProp = rh.X + "." + rh.Y;
      String sText =
          rh.X
              + " x "
              + rh.Y
              + " ("
              + Utils.formatDate2(mActivity, rh.lastSet)
              + " "
              + Utils.formatTime(mActivity, rh.lastSet)
              + ")";
      listView.add(
          new BoolOption(
                  mOwner,
                  sText,
                  Settings.PROP_SKIPPED_RES + "." + sProp,
                  "",
                  this.lastFilteredValue,
                  false)
              .setDefaultValue("0")
              .setIconId(0));
    }
    viewList.addView(listView);
    ibSearch.setOnClickListener(v -> {
      tvSearchText.setText("");
      listView.listUpdated("");
    });
    dlg.setView(view);
    ibSearch.requestFocus();
    dlg.show();
  }

  public boolean updateFilterEnd() {
    for (ResizeHistory rh : mActivity.getResizeHist()) {
      String sProp = rh.X + "." + rh.Y;
      String sText =
          rh.X
              + " x "
              + rh.Y
              + " ("
              + Utils.formatDate2(mActivity, rh.lastSet)
              + " "
              + Utils.formatTime(mActivity, rh.lastSet)
              + ")";
      this.updateFilteredMark(sText);
      this.updateFilteredMark(Settings.PROP_SKIPPED_RES + "." + sProp);
    }
    return this.lastFiltered;
  }

  public String getValueLabel() {
    return ">";
  }
}
