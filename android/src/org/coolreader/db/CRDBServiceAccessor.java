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
package org.coolreader.db;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.util.Log;
import java.util.ArrayList;
import org.coolreader.crengine.MountPathCorrector;

public class CRDBServiceAccessor {
  private static final String TAG = "cr3db";
  private final Activity mActivity;
  private volatile CRDBService.LocalBinder mService;
  private volatile boolean mServiceBound;
  private volatile boolean bindIsCalled;
  private final ArrayList<Runnable> onConnectCallbacks = new ArrayList<Runnable>();
  private MountPathCorrector pathCorrector;

  public CRDBService.LocalBinder get() {
    if (mService == null) throw new RuntimeException("no service");
    return mService;
  }

  public CRDBServiceAccessor(Activity activity, MountPathCorrector pathCorrector) {
    mActivity = activity;
    this.pathCorrector = pathCorrector;
  }

  public synchronized void setPathCorrector(MountPathCorrector pathCorrector) {
    this.pathCorrector = pathCorrector;
    if (mService != null && pathCorrector != null) mService.setPathCorrector(pathCorrector);
  }

  public void bind(final Runnable boundCallback) {
    synchronized (this) {
      if (mService != null) {
        Log.v(TAG, "CRDBService is already bound");
        if (boundCallback != null) boundCallback.run();
        return;
      }
    }
    // Log.v(TAG, "binding CRDBService");
    if (boundCallback != null) {
      synchronized (onConnectCallbacks) {
        onConnectCallbacks.add(boundCallback);
      }
    }
    if (!bindIsCalled) {
      bindIsCalled = true;
      if (mActivity.bindService(
          new Intent(mActivity, CRDBService.class), mServiceConnection, Context.BIND_AUTO_CREATE)) {
        mServiceBound = true;
        Log.v(TAG, "binding CRDBService in progress...");
      } else {
        Log.e(TAG, "cannot bind CRDBService");
      }
    }
  }

  public void unbind() {
    Log.v(TAG, "unbinding CRDBService");
    if (mServiceBound) {
      // Detach our existing connection.
      mActivity.unbindService(mServiceConnection);
      mServiceBound = false;
      bindIsCalled = false;
      mService = null;
    }
  }

  private ServiceConnection mServiceConnection =
      new ServiceConnection() {
        public void onServiceConnected(ComponentName className, IBinder service) {
          synchronized (CRDBServiceAccessor.this) {
            mService = ((CRDBService.LocalBinder) service);
            Log.i(TAG, "connected to CRDBService");
            if (pathCorrector != null) mService.setPathCorrector(pathCorrector);
          }
          synchronized (onConnectCallbacks) {
            if (onConnectCallbacks.size() != 0) {
              // run once
              for (Runnable callback : onConnectCallbacks) callback.run();
              onConnectCallbacks.clear();
            }
          }
        }

        public void onServiceDisconnected(ComponentName className) {
          synchronized (CRDBServiceAccessor.this) {
            mServiceBound = false;
            bindIsCalled = false;
            mService = null;
          }
          Log.i(TAG, "disconnected from CRDBService");
        }
      };
}
