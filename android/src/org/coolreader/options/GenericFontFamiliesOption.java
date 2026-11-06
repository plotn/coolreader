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
import org.coolreader.R;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.BaseDialog;
import org.coolreader.crengine.OptionOwner;
import org.coolreader.crengine.Settings;

// Font faces used for CSS generic font families (font-family: serif, sans-serif, etc.)
public class GenericFontFamiliesOption extends SubmenuOption {

  static final String[] mProps =
      new String[] {
        Settings.PROP_GENERIC_SERIF_FONT_FACE,
        Settings.PROP_GENERIC_SANS_SERIF_FONT_FACE,
        Settings.PROP_GENERIC_MONOSPACE_FONT_FACE,
        Settings.PROP_GENERIC_CURSIVE_FONT_FACE,
        Settings.PROP_GENERIC_FANTASY_FONT_FACE
      };
  static final int[] mTitles =
      new int[] {
        R.string.options_generic_font_serif,
        R.string.options_generic_font_sans_serif,
        R.string.options_generic_font_monospace,
        R.string.options_generic_font_cursive,
        R.string.options_generic_font_fantasy
      };

  final BaseActivity mActivity;
  final Context mContext;

  public GenericFontFamiliesOption(
      BaseActivity activity,
      Context context,
      OptionOwner owner,
      String label,
      String addInfo,
      String filter) {
    super(owner, label, Settings.PROP_GENERIC_FONTS_TITLE, addInfo, filter);
    mActivity = activity;
    mContext = context;
  }

  public void onSelect() {
    if (!enabled) return;
    BaseDialog dlg = new BaseDialog("GenericFontFamiliesOption", mActivity, label, false, false);
    OptionsListView listView = new OptionsListView(mContext, this);
    for (int i = 0; i < mProps.length; i++) {
      listView.add(
          new FontSelectOption(
                  mOwner,
                  mActivity.getString(mTitles[i]),
                  mProps[i],
                  mActivity.getString(R.string.options_generic_font_families_add_info),
                  false,
                  this.lastFilteredValue)
              .addNotSet(mActivity.getString(R.string.options_generic_font_not_set))
              .setIconIdByAttr(
                  R.attr.cr3_option_font_face_drawable, R.drawable.cr3_option_font_face));
    }
    dlg.setView(listView);
    dlg.show();
  }

  public boolean updateFilterEnd() {
    for (int i = 0; i < mProps.length; i++)
      this.updateFilteredMark(
          mActivity.getString(mTitles[i]),
          mProps[i],
          mActivity.getString(R.string.options_generic_font_families_add_info));
    this.updateFilteredMark(mActivity.getString(R.string.options_generic_font_not_set));
    return this.lastFiltered;
  }

  public String getValueLabel() {
    return ">";
  }
}
