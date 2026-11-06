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
package org.coolreader.accessibility;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.FingerprintGestureController;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;
import androidx.annotation.RequiresApi;

public class KRAccessibilityService extends AccessibilityService {

  private static final String TAG = KRAccessibilityService.class.getSimpleName();

  @RequiresApi(api = Build.VERSION_CODES.O)
  @Override
  public void onCreate() {
    Log.d(TAG, "KRA: - onCreate");
  }

  @Override
  public void onAccessibilityEvent(AccessibilityEvent accessibilityEvent) {
    Log.d(TAG, "KRA:onAccessibilityEvent");
    Log.d(TAG, "KRA:onAccessibilityEvent " + accessibilityEvent.getEventType());
    Log.d(TAG, "KRA:onAccessibilityEvent " + accessibilityEvent.getAction());
    Log.d(TAG, "KRA:onAccessibilityEvent " + accessibilityEvent.getAction());
  }

  @Override
  public void onInterrupt() {
    Log.d(TAG, "KRA:onInterrupt");
  }

  @Override
  protected boolean onGesture(int gestureId) {
    Log.d(TAG, "KRA: onGesture " + gestureId);
    return super.onGesture(gestureId);
  }

  @Override
  protected boolean onKeyEvent(KeyEvent event) {
    Log.d(TAG, "KRA:onKeyEvent " + event.getKeyCode());
    return super.onKeyEvent(event);
  }

  @Override
  public void onDestroy() {
    Toast.makeText(getApplicationContext(), "KRA:onDestroy", Toast.LENGTH_SHORT).show();
    super.onDestroy();
  }

  @RequiresApi(api = Build.VERSION_CODES.M)
  @Override
  protected void onServiceConnected() {
    super.onServiceConnected();
    Log.d(TAG, "KRA:onServiceConnected - KRA");

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

      FingerprintGestureController gestureController = getFingerprintGestureController();

      Toast.makeText(
              getApplicationContext(),
              "KRA:Is available: " + gestureController.isGestureDetectionAvailable(),
              Toast.LENGTH_LONG)
          .show();
      Log.e(TAG, "KRA:Is available: " + gestureController.isGestureDetectionAvailable());

      FingerprintGestureController.FingerprintGestureCallback callback =
          new FingerprintGestureController.FingerprintGestureCallback() {
            @Override
            public void onGestureDetectionAvailabilityChanged(boolean available) {
              super.onGestureDetectionAvailabilityChanged(available);
              Toast.makeText(
                      getApplicationContext(),
                      "KRA:Gesture available change to: " + available,
                      Toast.LENGTH_SHORT)
                  .show();
              Log.d(TAG, "KRA:onGestureDetectionAvailabilityChanged " + available);
            }

            @Override
            public void onGestureDetected(int gesture) {
              super.onGestureDetected(gesture);
              Toast.makeText(getApplicationContext(), "KRA:Gesture: " + gesture, Toast.LENGTH_SHORT)
                  .show();
              Log.d(TAG, "KRA:onGestureDetected " + gesture);
            }
          };

      gestureController.registerFingerprintGestureCallback(callback, new Handler());
    }
  }

  @Override
  public boolean onUnbind(Intent intent) {
    Log.d(TAG, "KRA:onUnbind ");
    return super.onUnbind(intent);
  }
}
