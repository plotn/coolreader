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
package org.coolreader.crengine;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import org.coolreader.R;
import org.coolreader.tts.TTSControlService;

/**
 * Notification permission (Android 13+) asked deliberately before Read aloud.
 *
 * <p>Phase A6 of the refactoring: this used to live in CoolReader. BaseActivity owns an instance
 * and exposes runWithNotificationPermission(); the activity's onRequestPermissionsResult() passes
 * the result here.
 */
public class NotificationPermissionHelper {

  public static final int REQUEST_CODE = 4;
  private static final String PROP_ASKED = "app.notification.permission.asked";

  private static final Logger log = L.create("ba");

  private final BaseActivity activity;
  private Runnable pendingAction;
  private boolean asked;

  public NotificationPermissionHelper(BaseActivity activity) {
    this.activity = activity;
  }

  /**
   * Runs action immediately, or explains why notifications are needed and asks for the permission
   * first (Android 13+). If the user declines, the action is still executed - Read aloud works
   * without the notification, it is only less convenient.
   */
  public void runWithPermission(Runnable action) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        || activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED) {
      action.run();
      return;
    }
    if (asked || activity.settings().getBool(PROP_ASKED, false)) {
      action.run();
      return;
    }
    asked = true;
    activity.setSetting(PROP_ASKED, "1", false);
    // Apps targeting Android 13+ can request the permission directly.
    // Older apps (this build targets API 30) cannot: Android shows its own
    // permission dialog when the app creates its first notification channel
    // (done by the TTS service), so after our explanation we simply continue.
    final boolean runtimeRequest =
        activity.getApplicationInfo().targetSdkVersion >= Build.VERSION_CODES.TIRAMISU;
    pendingAction = action;
    activity.askConfirmation(
        activity.getString(R.string.notifications_permission_title),
        activity.getString(R.string.notifications_permission_text),
        () -> {
          if (runtimeRequest) {
            activity.requestPermissions(
                new String[] {Manifest.permission.POST_NOTIFICATIONS}, REQUEST_CODE);
          } else {
            // Legacy target SDK: the system permission dialog appears
            // when the app creates its first notification channel.
            // Create it now so the dialog is shown while the user has
            // just read our explanation, not later during playback.
            ensureTtsNotificationChannel();
            runPending();
          }
        },
        () -> {
          // user declined notifications - start the TTS session anyway:
          // playback works without the notification, it is only less handy
          runPending();
        });
  }

  /**
   * @return true if the result was handled by this helper.
   */
  public boolean onRequestPermissionsResult(int requestCode, int[] grantResults) {
    if (requestCode != REQUEST_CODE) return false;
    boolean granted =
        grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
    log.i("POST_NOTIFICATIONS permission " + (granted ? "GRANTED" : "DENIED"));
    runPending();
    return true;
  }

  private void runPending() {
    Runnable pending = pendingAction;
    pendingAction = null;
    if (pending != null) pending.run();
  }

  private void ensureTtsNotificationChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
    try {
      NotificationManager nm =
          (NotificationManager) activity.getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm == null) return;
      NotificationChannel channel =
          new NotificationChannel(
              TTSControlService.NOTIFICATION_CHANNEL_ID,
              activity.getString(R.string.read_aloud),
              NotificationManager.IMPORTANCE_DEFAULT);
      channel.setDescription(activity.getString(R.string.read_aloud));
      channel.setSound(null, null);
      nm.createNotificationChannel(channel);
    } catch (Exception e) {
      log.e("cannot create TTS notification channel", e);
    }
  }
}
