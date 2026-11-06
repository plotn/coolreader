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
package org.coolreader.sync2;

import android.os.Binder;

/**
 * SyncService is used only by the local application and does not need to work across processes. So
 * just extending android.os.Binder class to work with service.
 * https://developer.android.com/guide/components/bound-services#Binder
 */
public class SyncServiceBinder extends Binder {

  public interface Callback {
    void run(SyncServiceBinder binder);
  }

  private final SyncService mService;

  public SyncServiceBinder(SyncService service) {
    mService = service;
  }

  public void setSynchronizer(Synchronizer synchronizer) {
    mService.setSynchronizer(synchronizer);
  }

  public void setOnSyncStatusListener(OnSyncStatusListener listener) {
    mService.setOnSyncStatusListener(listener);
  }
}
