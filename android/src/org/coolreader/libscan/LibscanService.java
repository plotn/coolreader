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
package org.coolreader.libscan;

import android.content.Intent;
import android.os.IBinder;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.db.BaseService;

public class LibscanService extends BaseService {

  public static final Logger log = L.create("libscansvc");
  private final LibscanBinder mBinder = new LibscanBinder(this);

  public LibscanService() {
    super("libscan");
  }

  @Override
  public IBinder onBind(Intent intent) {
    log.i("onBind(): " + intent);
    return mBinder;
  }

  @Override
  public void onCreate() {
    log.d("onCreate");
    super.onCreate();
  }

  @Override
  public void onStart(Intent intent, int startId) {
    // do nothing
  }
}
