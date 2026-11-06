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

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.ListView;
import java.io.File;
import java.util.ArrayList;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundTextureInfo;
import org.coolreader.crengine.Engine;
import org.coolreader.crengine.OptionOwner;
import org.coolreader.crengine.Services;
import org.coolreader.crengine.Settings;
import org.coolreader.options.OptionsDialog.Three;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

/**
 * Background texture option: lists available textures/backgrounds, allows deleting custom textures
 * and switching between tiled/fullscreen mode.
 *
 * <p>Extracted from OptionsDialog as a top-level class.
 */
public class TextureOptions extends ListOption {
  private final OptionsDialog od;

  public TextureOptions(OptionOwner owner, String label, String addInfo, String filter) {
    super(owner, label, Settings.PROP_PAGE_BACKGROUND_IMAGE, addInfo, filter);
    this.od = (OptionsDialog) owner;
    setDefaultValue("(NONE)");
    BackgroundTextureInfo[] textures = Services.getEngine().getAvailableTextures();
    for (BackgroundTextureInfo item : textures) add(item.id, item.name, item.id);
  }

  protected void closed() {
    od.textureSampleCache.clear();
  }

  protected int getItemLayoutId() {
    return R.layout.option_value_image;
  }

  @Override
  public Three OnPreClick(Three item) {
    File f = new File(item.value);
    if (f.exists()) return item;
    File f1 = new File(item.value.replace("/textures/", "/backgrounds/"));
    if (f1.exists()) {
      item.value = item.value.replace("/textures/", "/backgrounds/");
      return item;
    }
    File f2 = new File(item.value.replace("/backgrounds/", "/textures/"));
    if (f2.exists()) {
      item.value = item.value.replace("/backgrounds/", "/textures/");
      return item;
    }
    return item;
  }

  @Override
  public String onSelectDismiss(String propValue) {
    File f = new File(propValue);
    if (f.exists()) return propValue;
    File f1 = new File(propValue.replace("/textures/", "/backgrounds/"));
    if (f1.exists()) {
      propValue = propValue.replace("/textures/", "/backgrounds/");
      return propValue;
    }
    File f2 = new File(propValue.replace("/backgrounds/", "/textures/"));
    if (f2.exists()) {
      propValue = propValue.replace("/backgrounds/", "/textures/");
      return propValue;
    }
    return propValue;
  }

  protected void updateItemContents(
      final View layout, final Three item, final ListView listView, final int position) {
    super.updateItemContents(layout, item, listView, position);
    ImageView img = layout.findViewById(R.id.option_value_image);
    ImageView imgT = layout.findViewById(R.id.option_value_type);
    ImageView imgAddInfo = layout.findViewById(R.id.btn_option_add_info);
    ImageView imgDel = layout.findViewById(R.id.option_value_del);
    ImageView cb = layout.findViewById(R.id.option_value_check);
    if (StrUtils.isEmptyStr(item.addInfo)) {
      imgAddInfo.setVisibility(View.INVISIBLE);
      imgDel.setVisibility(View.INVISIBLE);
    } else {
      File f = new File(item.addInfo);
      if (!f.exists()) {
        imgAddInfo.setVisibility(View.INVISIBLE);
        imgDel.setVisibility(View.INVISIBLE);
      } else {
        imgAddInfo.setVisibility(View.VISIBLE);
        imgDel.setVisibility(View.VISIBLE);
      }
    }
    if (cb.getTag().equals("1")) imgDel.setVisibility(View.INVISIBLE);
    imgDel.setOnClickListener(v -> {
      if (cb.getTag().equals("1")) {
        return;
      }
      String sfile = item.addInfo;
      File f = new File(sfile);
      if (!f.exists()) return;
      mActivity.askConfirmation(
          R.string.delete_texture,
          () -> {
            if (f.delete()) {
              mActivity.showToast(R.string.texture_deleted);
              Three forRemove = null;
              for (Three t : list) if (t.addInfo.equals(item.addInfo)) forRemove = t;
              if (forRemove != null) list.remove(forRemove);
              forRemove = null;
              for (Three t : listFiltered) if (t.addInfo.equals(item.addInfo)) forRemove = t;
              if (forRemove != null) listFiltered.remove(forRemove);
              listUpdated("");
            }
          });
    });
    int cl = od.mProperties.getColor(Settings.PROP_BACKGROUND_COLOR, Color.WHITE);
    final BackgroundTextureInfo texture = Services.getEngine().getTextureInfoById(item.value);
    img.setBackgroundColor(cl);
    if (texture.tiled)
      imgT.setImageResource(
          Utils.resolveResourceIdByAttr(
              od.mActivity, R.attr.attr_icons8_texture, R.drawable.icons8_texture));
    else
      imgT.setImageResource(
          Utils.resolveResourceIdByAttr(
              od.mActivity, R.attr.attr_icons8_fullscreen, R.drawable.icons8_fullscreen));
    od.mActivity.tintViewIcons(imgT, true);
    if (imgAddInfo != null) od.mActivity.tintViewIcons(imgAddInfo, true);
    if (imgDel != null) od.mActivity.tintViewIcons(imgDel, true);
    imgT.setOnClickListener(v -> {
      final BackgroundTextureInfo texture1 = Services.getEngine().getTextureInfoById(item.value);
      if ((texture1.resourceId == 0)
          && (!texture1.id.equals(BackgroundTextureInfo.NO_TEXTURE_ID))) {
        od.mActivity.askConfirmation(
            R.string.texture_switch_mode,
            () -> {
              ArrayList<String> tDirs =
                  Engine.getDataDirsExt(Engine.DataDirType.TexturesDirs, true);
              tDirs = Engine.getDataDirsExt(Engine.DataDirType.BackgroundsDirs, true);
              File f = new File(texture1.id);
              String sNewName = texture1.id;
              if (texture1.id.contains("/textures/"))
                sNewName = sNewName.replace("/textures/", "/backgrounds/");
              else sNewName = sNewName.replace("/backgrounds/", "/textures/");
              File fTo = new File(sNewName);
              if (!f.renameTo(fTo))
                od.mActivity.showToast(od.mActivity.getString(R.string.pic_problem));
              else {
                BackgroundTextureInfo[] textures = Services.getEngine().getAvailableTextures();
                ArrayList<Three> listTemp = new ArrayList<Three>();
                for (Three th : list) {
                  if (th.value.equals(texture1.id)) th.value = sNewName;
                  listTemp.add(th);
                }
                list = listTemp;
                listTemp = new ArrayList<Three>();
                for (Three th : listFiltered) {
                  if (th.value.equals(texture1.id)) th.value = sNewName;
                  listTemp.add(th);
                }
                listFiltered = listTemp;
                if (!texture1.tiled)
                  ((ImageView) v)
                      .setImageResource(
                          Utils.resolveResourceIdByAttr(
                              od.mActivity, R.attr.attr_icons8_texture, R.drawable.icons8_texture));
                else
                  ((ImageView) v)
                      .setImageResource(
                          Utils.resolveResourceIdByAttr(
                              od.mActivity,
                              R.attr.attr_icons8_fullscreen,
                              R.drawable.icons8_fullscreen));
                mActivity.tintViewIcons(v);
                listAdapter.notifyDataSetChanged();
                listAdapter.notifyDataSetInvalidated();
              }
            });
      }
    });
    if (texture.resourceId != 0) {
      Drawable drawable = od.textureSampleCache.getImage(texture.resourceId);
      if (drawable != null) {
        img.setImageResource(0);
        img.setImageDrawable(drawable);
        img.setBackgroundColor(Color.TRANSPARENT);
      } else {
        img.setBackgroundColor(cl);
        img.setImageResource(0);
        img.setImageDrawable(null);
      }
    } else {
      // load image from file
      Drawable drawable = od.textureSampleCache.getImage(texture.id);
      if (drawable != null) {
        img.setImageResource(0);
        img.setImageDrawable(drawable);
        img.setBackgroundColor(Color.TRANSPARENT);
      } else {
        img.setBackgroundColor(cl);
        img.setImageResource(0);
        img.setImageDrawable(null);
      }
    }
  }
}
