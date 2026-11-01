package org.coolreader.db;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.ComponentName;
import android.os.Build;
import android.os.IBinder;
import java.util.ArrayList;
import java.util.concurrent.CopyOnWriteArrayList;

import org.coolreader.R;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Scanner;

/**
 * Foreground service for user-visible long operations (database maintenance, dictionary indexing,
 * alias loading). A task keeps running when the activity goes to background, shows a progress
 * notification with a Cancel action, and reports the result back to registered listeners.
 */
public class LongTaskService extends Service {
  private static final Logger log = L.create("lts");
  private static final String CHANNEL_ID = "long_tasks";
  private static final int NOTIFICATION_ID = 0x4C54;

  public static final String ACTION_START = "org.coolreader.LONG_TASK_START";
  public static final String ACTION_CANCEL = "org.coolreader.LONG_TASK_CANCEL";
  public static final String EXTRA_PATHS = "paths";
  public static final String EXTRA_TITLE = "title";

  public interface Listener {
    void onLongTaskFinished(boolean cancelled, long count, String error);
  }

  private static final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();

  public static void addListener(Listener l) {
    if (l != null && !listeners.contains(l)) listeners.add(l);
  }

  public static void removeListener(Listener l) {
    listeners.remove(l);
  }

  private static void notifyFinished(boolean cancelled, long count, String error) {
    for (Listener l : listeners) {
      try {
        l.onLongTaskFinished(cancelled, count, error);
      } catch (Exception e) {
        log.e("listener failed", e);
      }
    }
  }

  public static void startMaintenance(Context context, ArrayList<String> paths) {
    Intent i = new Intent(context, LongTaskService.class);
    i.setAction(ACTION_START);
    i.putStringArrayListExtra(EXTRA_PATHS, paths);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(i);
    else context.startService(i);
  }

  public static void cancel(Context context) {
    Intent i = new Intent(context, LongTaskService.class);
    i.setAction(ACTION_CANCEL);
    context.startService(i);
  }

  private final Scanner.ScanControl control = new Scanner.ScanControl();
  private CRDBService.LocalBinder db;
  private volatile boolean bound;
  private volatile boolean finished;
  private String title = "";

  private final ServiceConnection connection =
      new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
          db = (CRDBService.LocalBinder) service;
          bound = true;
          runMaintenance();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
          bound = false;
        }
      };

  @Override
  public void onCreate() {
    super.onCreate();
    createChannel();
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
    // Must happen immediately: the system kills a foreground service that does not post its
    // notification within a few seconds.
    title = intent.getStringExtra(EXTRA_TITLE);
    startForeground(NOTIFICATION_ID, buildNotification(getString(R.string.long_op), true));
    ArrayList<String> paths = intent.getStringArrayListExtra(EXTRA_PATHS);
    if (paths == null) {
      String[] arr = intent.getStringArrayExtra(EXTRA_PATHS);
      if (arr != null) {
        paths = new ArrayList<>();
        java.util.Collections.addAll(paths, arr);
      }
    }
    pendingPaths = paths;
    if (paths == null || paths.isEmpty()) {
      finish(false, 0, null);
      return START_NOT_STICKY;
    }
    if (!bound) {
      bindService(new Intent(this, CRDBService.class), connection, BIND_AUTO_CREATE);
    } else {
      runMaintenance();
    }
    return START_NOT_STICKY;
  }

  private ArrayList<String> pendingPaths;

  private void runMaintenance() {
    if (finished || db == null) return;
    // paths are stored in the intent; re-read lazily
    if (pendingPaths == null || pendingPaths.isEmpty()) {
      // no paths -> nothing to do
      finish(true, 0, null);
      return;
    }
    final ArrayList<String> paths = pendingPaths;
    db.deleteBookEntries(
        paths,
        control,
        o -> {
          long count = o instanceof Long ? (Long) o : 0L;
          finish(control.isStopped(), count, null);
        });
  }

  private void finish(boolean cancelled, long count, String error) {
    if (finished) return;
    finished = true;
    try {
      unbindService(connection);
    } catch (Exception ignored) {
    }
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    if (nm != null) nm.cancel(NOTIFICATION_ID);
    stopForeground(true);
    stopSelf();
    notifyFinished(cancelled, count, error);
  }

  @Override
  public void onDestroy() {
    control.stop();
    super.onDestroy();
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
    if (cancelable) {
      Intent cancel = new Intent(this, LongTaskService.class);
      cancel.setAction(ACTION_CANCEL);
      int flags = PendingIntent.FLAG_UPDATE_CURRENT;
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
      PendingIntent pi = PendingIntent.getService(this, 1, cancel, flags);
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
        new NotificationChannel(CHANNEL_ID, getString(R.string.long_op), NotificationManager.IMPORTANCE_LOW);
    ch.setSound(null, null);
    nm.createNotificationChannel(ch);
  }
}
