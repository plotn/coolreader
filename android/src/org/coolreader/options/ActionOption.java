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

import android.annotation.SuppressLint;
import android.view.View;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Toast;
import java.util.List;
import org.coolreader.R;
import org.coolreader.crengine.OptionOwner;
import org.coolreader.crengine.ReaderAction;
import org.coolreader.utils.Utils;

public class ActionOption extends ListOption {

  public ActionOption(
      OptionOwner owner,
      String label,
      String property,
      boolean isTap,
      boolean allowRepeat,
      String addInfo,
      String filter) {
    super(owner, label, property, addInfo, filter);
    List<ReaderAction> actions = ReaderAction.getAvailActions(true);
    for (ReaderAction a : actions)
      if (!isTap || a.mayAssignOnTap())
        add(a.id, a.getNameText(mActivity), mActivity.getString(a.addInfoR));
    if (allowRepeat)
      add(
          ReaderAction.REPEAT.id,
          ReaderAction.REPEAT.getNameText(mActivity),
          mActivity.getString(ReaderAction.REPEAT.addInfoR));
    if (mProperties.getProperty(property) == null)
      mProperties.setProperty(property, ReaderAction.NONE.id);
  }

  protected int getItemLayoutId() {
    return R.layout.option_value;
  }

  @SuppressLint("UseCompatLoadingForDrawables")
  protected void updateItemContents(
      final View layout,
      final OptionsDialog.Three item,
      final ListView listView,
      final int position) {
    super.updateItemContents(layout, item, listView, position);
    ImageView img = (ImageView) layout.findViewById(R.id.option_value_icon);
    ImageView imgAddInfo = (ImageView) layout.findViewById(R.id.btn_option_add_info);
    List<ReaderAction> actions = ReaderAction.getAvailActions(true);
    for (ReaderAction a : actions)
      if (item.value.equals(a.id)) {
        if (a.getIconId() != 0) {
          img.setImageDrawable(mActivity.getResources().getDrawable(a.getIconId()));
          mActivity.tintViewIcons(img, true);
        }
        final String addInfo = mActivity.getString(a.addInfoR);
        if (!addInfo.equals("")) {
          imgAddInfo.setImageDrawable(
              mActivity
                  .getResources()
                  .getDrawable(
                      Utils.resolveResourceIdByAttr(
                          mActivity,
                          R.attr.attr_icons8_option_info,
                          R.drawable.icons8_ask_question)));
          mActivity.tintViewIcons(imgAddInfo);
          imgAddInfo.setVisibility(View.VISIBLE);
          imgAddInfo.setOnClickListener(
              v -> mActivity.showToast(addInfo, Toast.LENGTH_LONG, layout, true, 0));
        }
      }
  }
}
