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
package org.coolreader.plugins;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;
import org.coolreader.crengine.FileInfo;
import org.coolreader.plugins.litres.LitresPlugin;

public class OnlineStorePluginManager {
  private static Map<String, OnlineStoreWrapper> pluginMap = new HashMap<>();

  public static OnlineStoreWrapper getPlugin(Activity activity, String path) {
    if (!path.startsWith(FileInfo.ONLINE_CATALOG_PLUGIN_PREFIX))
      path = FileInfo.ONLINE_CATALOG_PLUGIN_PREFIX + path;
    int pos = path.indexOf(":");
    String packageName = path.substring(pos + 1);
    OnlineStoreWrapper wrapper = pluginMap.get(packageName);
    if (wrapper == null) {
      SharedPreferences preferences = null;
      if (activity != null)
        preferences =
            activity.getSharedPreferences(
                FileInfo.ONLINE_CATALOG_PLUGIN_PREFIX, Context.MODE_PRIVATE);
      if (LitresPlugin.PACKAGE_NAME.equals(packageName))
        wrapper = new OnlineStoreWrapper(new LitresPlugin(activity, preferences));
      if (wrapper != null) pluginMap.put(packageName, wrapper);
    }
    return wrapper;
  }

  public static final String PLUGIN_PKG_LITRES = "org.coolreader.plugins.litres";
}
