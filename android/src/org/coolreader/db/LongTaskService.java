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

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import java.util.ArrayList;
import java.util.concurrent.CopyOnWriteArrayList;

import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Scanner;
import org.coolreader.library.AuthorAlias;

/**
 * Foreground service for user-visible long operations (database maintenance, dictionary indexing,
 * author aliases loading). Keeps running when the activity goes to background, shows a progress
 * notification with a Cancel action and reports the result back to registered listeners.
 */
public class LongTaskService extends Service {
  private static final Logger log = L.create("lts");
  private static final String CHANNEL_ID = "long_tasks";
  private static final int NOTIFICATION_ID = 0x4C54;

  public static final String ACTION_START = "org.coolreader.LONG_TASK_START";
  public static final String ACTION_CANCEL = "org.coolreader.LONG_TASK_CANCEL";
  public static final String EXTRA_TYPE = "type";
  public static final String EXTRA_PATHS = "paths";
  public static final String EXTRA_DIC_PATH = "dic_path";
  public static final String EXTRA_DIC_NAME = "dic_name";
  public static final String EXTRA_TITLE = "title";

  public static final String TYPE_MAINTENANCE = "maintenance";
  public static final String TYPE_DICT = "dict";
  public static final String TYPE_DSL = "dsl";
  public static final String TYPE_ALIASES = "aliases";

  private static final String PREFS = "long_tasks";
  private static final String KEY_RUNNING = "running_type";

  public interface ProgressCallback {
    void onProgress(int percent);
  }

  public interface Listener {
    void onLongTaskFinished(
        String type, boolean cancelled, long count, String result, String error);

    default void onLongTaskProgress(String type, int percent) {}
  }

  private static final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();

  public static void addListener(Listener l) {
    if (l != null && !listeners.contains(l)) listeners.add(l);
  }

  public static void removeListener(Listener l) {
    listeners.remove(l);
  }

  private static void notifyFinished(
      String type, boolean cancelled, long count, String result, String error) {
    for (Listener l : listeners) {
      try {
        l.onLongTaskFinished(type, cancelled, count, result, error);
      } catch (Exception e) {
        log.e("listener failed", e);
      }
    }
  }

  private static void start(Context context, Intent i) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(i);
    else context.startService(i);
  }

  public static void startMaintenance(Context context, ArrayList<String> paths) {
    Intent i = new Intent(context, LongTaskService.class);
    i.setAction(ACTION_START);
    i.putExtra(EXTRA_TYPE, TYPE_MAINTENANCE);
    i.putStringArrayListExtra(EXTRA_PATHS, paths);
    start(context, i);
  }

  public static void startDictConvert(Context context, String dicPath, String dicName) {
    Intent i = new Intent(context, LongTaskService.class);
    i.setAction(ACTION_START);
    i.putExtra(EXTRA_TYPE, TYPE_DICT);
    i.putExtra(EXTRA_DIC_PATH, dicPath);
    i.putExtra(EXTRA_DIC_NAME, dicName);
    start(context, i);
  }

  public static void startDslConvert(Context context, String dicPath, String dicName) {
    Intent i = new Intent(context, LongTaskService.class);
    i.setAction(ACTION_START);
    i.putExtra(EXTRA_TYPE, TYPE_DSL);
    i.putExtra(EXTRA_DIC_PATH, dicPath);
    i.putExtra(EXTRA_DIC_NAME, dicName);
    start(context, i);
  }

  public static void startAliasesLoad(Context context) {
    Intent i = new Intent(context, LongTaskService.class);
    i.setAction(ACTION_START);
    i.putExtra(EXTRA_TYPE, TYPE_ALIASES);
    start(context, i);
  }

  /** Returns the type of a task that was running when the process died, and clears the mark. */
  public static String takeInterruptedTask(Context context) {
    android.content.SharedPreferences p = context.getSharedPreferences(PREFS, MODE_PRIVATE);
    String type = p.getString(KEY_RUNNING, null);
    if (type != null) p.edit().remove(KEY_RUNNING).apply();
    return type;
  }

  public static void cancel(Context context) {
    Intent i = new Intent(context, LongTaskService.class);
    i.setAction(ACTION_CANCEL);
    try {
      context.startService(i);
    } catch (Exception e) {
      log.e("cannot send cancel", e);
    }
  }

  private static volatile LongTaskService instance;
  private long lastProgressAt = 0L;
  private final Scanner.ScanControl control = new Scanner.ScanControl();
  private final Handler handler = new Handler(Looper.getMainLooper());
  private CRDBService.LocalBinder db;
  private boolean bound;
  private boolean finished;

  private String type = "";
  private String title = "";
  private String dicPath;
  private String dicName;
  private ArrayList<String> paths;

  private final ServiceConnection connection =
      new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
          db = (CRDBService.LocalBinder) service;
          bound = true;
          runTask();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
          bound = false;
        }
      };

  @Override
  public void onCreate() {
    super.onCreate();
    instance = this;
    createChannel();
  }

  private static void setProgress(int percent) {
    LongTaskService s = instance;
    if (s == null) return;
    long now = System.currentTimeMillis();
    if (now - s.lastProgressAt < 300) return;
    s.lastProgressAt = now;
    NotificationManager nm = (NotificationManager) s.getSystemService(NOTIFICATION_SERVICE);
    if (nm != null) nm.notify(NOTIFICATION_ID, s.buildProgressNotification(percent));
    for (Listener l : listeners) {
      try {
        l.onLongTaskProgress(s.type, percent);
      } catch (Exception e) {
        log.e("progress listener failed", e);
      }
    }
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent == null) {
      stopSelf();
      return START_NOT_STICKY;
    }
    if (ACTION_CANCEL.equals(intent.getAction())) {
      control.stop();
      return START_NOT_STICKY;
    }
    // Post the foreground notification immediately, before any argument parsing.
    title = intent.getStringExtra(EXTRA_TITLE);
    type = intent.getStringExtra(EXTRA_TYPE);
    if (type == null) type = TYPE_MAINTENANCE;
    startForeground(NOTIFICATION_ID, buildNotification(getString(R.string.long_op), true));
    getSharedPreferences(PREFS, MODE_PRIVATE)
        .edit()
        .putString(KEY_RUNNING, type)
        .apply();

    dicPath = intent.getStringExtra(EXTRA_DIC_PATH);
    dicName = intent.getStringExtra(EXTRA_DIC_NAME);
    paths = intent.getStringArrayListExtra(EXTRA_PATHS);
    if (paths == null) {
      String[] arr = intent.getStringArrayExtra(EXTRA_PATHS);
      if (arr != null) {
        paths = new ArrayList<>();
        java.util.Collections.addAll(paths, arr);
      }
    }
    if (TYPE_MAINTENANCE.equals(type) && (paths == null || paths.isEmpty())) {
      finish(type, false, 0, null, null);
      return START_NOT_STICKY;
    }
    if (!bound) {
      bindService(new Intent(this, CRDBService.class), connection, BIND_AUTO_CREATE);
    } else {
      runTask();
    }
    return START_NOT_STICKY;
  }

  private void runTask() {
    if (finished || db == null) return;
    if (TYPE_MAINTENANCE.equals(type)) {
      db.deleteBookEntries(
          paths,
          control,
          LongTaskService::setProgress,
          o -> finish(type, control.isStopped(), o instanceof Long ? (Long) o : 0L, null, null));
    } else if (TYPE_DICT.equals(type)) {
      db.convertStartDictDic(
          dicPath,
          dicName,
          control,
          null,
          LongTaskService::setProgress,
          o ->
              finish(
                  type,
                  control.isStopped(),
                  0,
                  o == null ? null : String.valueOf(o),
                  null));
    } else if (TYPE_DSL.equals(type)) {
      BackgroundThread.instance()
          .postBackground(
              () -> {
                if (control.isStopped()) {
                  finish(TYPE_DSL, true, 0, null, null);
                  return;
                }
                setProgress(10);
                try {
                  java.io.File dsl = new java.io.File(dicPath + "/" + dicName + ".dsl");
                  java.io.File src =
                      dsl.isFile() ? dsl : new java.io.File(dicPath + "/" + dicName + ".dsl.dz");
                  tokyo.northside.dsl4j.DslDictionary.loadDictionary(
                      java.nio.file.Paths.get(src.getAbsolutePath()),
                      java.nio.file.Paths.get(dicPath + "/" + dicName + ".idx"));
                  if (control.isStopped()) {
                    java.io.File idx = new java.io.File(dicPath + "/" + dicName + ".idx");
                    if (idx.exists()) idx.delete();
                    finish(TYPE_DSL, true, 0, null, null);
                    return;
                  }
                  setProgress(100);
                  finish(TYPE_DSL, false, 0, null, null);
                } catch (Exception e) {
                  finish(TYPE_DSL, false, 0, null, e.getMessage());
                }
              });
    } else if (TYPE_ALIASES.equals(type)) {
      BackgroundThread.instance()
          .postBackground(
              () -> {
                try {
                  log.i("aliases task: start");
                  AuthorAlias.initAliasesList(
                      getApplicationContext(), p -> setProgress(p * 40 / 100));
                  log.i("aliases task: parsed " + AuthorAlias.AUTHOR_ALIASES.size());
                  final ArrayList<AuthorAlias> list =
                      new ArrayList<>(AuthorAlias.AUTHOR_ALIASES);
                  db.saveAuthorsAliasesInfo(
                      list,
                      new CRDBService.AuthorsAliasesLoadingCallback() {
                        @Override
                        public void onAuthorsAliasesLoaded(int cnt) {
                          log.i("aliases saved: " + cnt);
                          finish(TYPE_ALIASES, false, cnt, AuthorAlias.LAST_SOURCE, null);
                        }

                        @Override
                        public void onAuthorsAliasesLoadProgress(int percent) {
                          setProgress(40 + percent * 60 / 100);
                        }
                      });
                } catch (Exception e) {
                  finish(TYPE_ALIASES, false, 0, null, e.getMessage());
                }
              });
    } else {
      finish(type, false, 0, null, "unknown task");
    }
  }

  private void finish(
      String taskType, boolean cancelled, long count, String result, String error) {
    log.i(
        "finish: "
            + taskType
            + " count="
            + count
            + " cancelled="
            + cancelled
            + " result="
            + result
            + " error="
            + error);
    if (finished) return;
    finished = true;
    handler.post(
        () -> {
          try {
            if (bound) unbindService(connection);
          } catch (Exception ignored) {
          }
          getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove(KEY_RUNNING).apply();
          NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
          if (nm != null) nm.cancel(NOTIFICATION_ID);
          stopForeground(true);
          stopSelf();
          notifyFinished(taskType, cancelled, count, result, error);
        });
  }

  @Override
  public void onDestroy() {
    instance = null;
    control.stop();
    super.onDestroy();
  }

  private Notification buildProgressNotification(int percent) {
    Notification.Builder b =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(this, CHANNEL_ID)
            : new Notification.Builder(this);
    b.setSmallIcon(R.drawable.icons8_book)
        .setContentTitle(title != null && !title.isEmpty() ? title : "KnownReader")
        .setContentText(getString(R.string.long_op) + " " + percent + "%")
        .setProgress(100, percent, false)
        .setOngoing(true);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      Intent cancel = new Intent(this, LongTaskService.class);
      cancel.setAction(ACTION_CANCEL);
      PendingIntent pi =
          PendingIntent.getService(
              this, 1, cancel, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      b.addAction(
          new Notification.Action.Builder(
                  android.graphics.drawable.Icon.createWithResource(this, R.drawable.icons8_book),
                  getString(R.string.dlg_button_cancel),
                  pi)
              .build());
    }
    return b.build();
  }

  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  private Notification buildNotification(String text, boolean cancelable) {
    Notification.Builder b =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(this, CHANNEL_ID)
            : new Notification.Builder(this);
    b.setSmallIcon(R.drawable.icons8_book)
        .setContentTitle(title != null && !title.isEmpty() ? title : "KnownReader")
        .setContentText(text)
        .setOngoing(true);
    if (cancelable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      Intent cancel = new Intent(this, LongTaskService.class);
      cancel.setAction(ACTION_CANCEL);
      PendingIntent pi =
          PendingIntent.getService(
              this, 1, cancel, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      b.addAction(
          new Notification.Action.Builder(
                  android.graphics.drawable.Icon.createWithResource(this, R.drawable.icons8_book),
                  getString(R.string.dlg_button_cancel),
                  pi)
              .build());
    }
    return b.build();
  }

  private void createChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    if (nm == null) return;
    NotificationChannel ch =
        new NotificationChannel(
            CHANNEL_ID, getString(R.string.long_op), NotificationManager.IMPORTANCE_LOW);
    ch.setSound(null, null);
    nm.createNotificationChannel(ch);
  }
}
