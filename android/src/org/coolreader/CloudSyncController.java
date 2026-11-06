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
package org.coolreader;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.Timer;
import java.util.TimerTask;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BookInfo;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Properties;
import org.coolreader.crengine.Services;
import org.coolreader.crengine.Settings;
import org.coolreader.sync2.OnSyncStatusListener;
import org.coolreader.sync2.SyncOptions;
import org.coolreader.sync2.SyncService;
import org.coolreader.sync2.SyncServiceAccessor;
import org.coolreader.sync2.Synchronizer;
import org.coolreader.sync2.googledrive.GoogleDriveRemoteAccess;
import org.coolreader.utils.Utils;

/**
 * Google Drive / cloud sync: owns the synchronizer and its options, builds it with its status
 * listener, runs the sync service and background sync-to/ sync-from work, keeps the autosave timer
 * in sync with the options, handles the lifecycle and settings triggers and unbinds the service on
 * destroy.
 *
 * <p>Phase B3f of the refactoring; CoolReader keeps thin delegates. The controller lives in the
 * same package as CoolReader, so the frame triggers and the settings dispatch need no getters.
 */
public class CloudSyncController {

  private static final Logger log = L.create("cr");

  private static final int REQUEST_CODE_GOOGLE_DRIVE_SIGN_IN = 3;

  private final CoolReader cr;

  private OnSyncStatusListener mSyncStatusListener = null;
  private final SyncOptions mGoogleDriveSyncOpts = new SyncOptions();
  private boolean mSyncGoogleDriveEnabledPrev = false;
  private int mSyncGoogleDriveErrorsCount = 0;
  private Synchronizer mGoogleDriveSync = null;
  private boolean mSuppressSettingsCopyToCloud;
  private SyncServiceAccessor syncServiceAccessor = null;
  private Timer mGoogleDriveAutoSaveTimer = null;

  public CloudSyncController(CoolReader cr) {
    this.cr = cr;
  }

  public void buildGoogleDriveSynchronizer() {
    if (!BuildConfig.GSUITE_AVAILABLE) return;
    if (null != mGoogleDriveSync) return;
    // build synchronizer instance
    // DeviceInfo.getSDKLevel() not applicable here -> compile error about Android API compatibility
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      GoogleDriveRemoteAccess googleDriveRemoteAccess = new GoogleDriveRemoteAccess(cr, 30);
      mGoogleDriveSync =
          new Synchronizer(
              cr,
              googleDriveRemoteAccess,
              cr.getString(R.string.app_name),
              REQUEST_CODE_GOOGLE_DRIVE_SIGN_IN);
      mSyncStatusListener =
          new OnSyncStatusListener() {
            @Override
            public void onSyncStarted(
                Synchronizer.SyncDirection direction, boolean showProgress, boolean interactively) {
              if (Synchronizer.SyncDirection.SyncFrom == direction) {
                log.d("Starting synchronization from Google Drive");
              } else if (Synchronizer.SyncDirection.SyncTo == direction) {
                log.d("Starting synchronization to Google Drive");
              }
              if (null != cr.mReaderView) {
                if (showProgress) {
                  cr.mReaderView.showCloudSyncProgress(100);
                }
              }
            }

            @Override
            public void OnSyncProgress(
                Synchronizer.SyncDirection direction,
                boolean showProgress,
                int current,
                int total,
                boolean interactively) {
              log.v("sync progress: current=" + current + "; total=" + total);
              if (null != cr.mReaderView) {
                if (showProgress) {
                  int total_ = total;
                  if (current > total_) total_ = current;
                  cr.mReaderView.showCloudSyncProgress(10000 * current / total_);
                }
              }
            }

            @Override
            public void onSyncCompleted(
                Synchronizer.SyncDirection direction, boolean showProgress, boolean interactively) {
              if (Synchronizer.SyncDirection.SyncFrom == direction) {
                log.d("Google Drive SyncFrom successfully completed");
              } else if (Synchronizer.SyncDirection.SyncTo == direction) {
                log.d("Google Drive SyncTo successfully completed");
              }
              if (interactively) cr.showToast(R.string.googledrive_sync_completed);
              if (showProgress) {
                if (null != cr.mReaderView) {
                  // Hide sync indicator
                  cr.mReaderView.hideCloudSyncProgress();
                }
              }
              if (mGoogleDriveSyncOpts.Enabled) mSyncGoogleDriveErrorsCount = 0;
            }

            @Override
            public void onSyncError(Synchronizer.SyncDirection direction, String errorString) {
              // Hide sync indicator
              if (null != cr.mReaderView) {
                cr.mReaderView.hideCloudSyncProgress();
              }
              if (null != errorString)
                cr.showToast(R.string.googledrive_sync_failed_with, errorString);
              else cr.showToast(R.string.googledrive_sync_failed);
              if (mGoogleDriveSyncOpts.Enabled) {
                mSyncGoogleDriveErrorsCount++;
                if (mSyncGoogleDriveErrorsCount >= 3) {
                  cr.showToast(R.string.googledrive_sync_failed_disabled);
                  log.e("More than 3 sync failures in a row, auto sync disabled.");
                  mGoogleDriveSyncOpts.Enabled = false;
                }
              }
            }

            @Override
            public void onAborted(Synchronizer.SyncDirection direction) {
              // Hide sync indicator
              if (null != cr.mReaderView) {
                cr.mReaderView.hideCloudSyncProgress();
              }
              cr.showToast(R.string.googledrive_sync_aborted);
            }

            @Override
            public void onSettingsLoaded(Properties settings, boolean interactively) {
              // Apply downloaded (filtered) settings
              mSuppressSettingsCopyToCloud = true;
              cr.mergeSettings(settings, true);
            }

            @Override
            public void onBookmarksLoaded(BookInfo bookInfo, boolean interactively) {
              cr.waitForCRDBService(() -> {
                // TODO: ask the user whether to import new bookmarks.
                BookInfo currentBook = null;
                int currentPos = -1;
                if (null != cr.mReaderView) {
                  currentBook = cr.mReaderView.getBookInfo();
                  if (null != currentBook) {
                    Bookmark lastPos = currentBook.getLastPosition();
                    if (null != lastPos) currentPos = lastPos.getPercent();
                  }
                }
                Services.getHistory().updateBookInfo(bookInfo);
                cr.getDB().saveBookInfo(bookInfo);
                if (null != currentBook) {
                  FileInfo currentFileInfo = currentBook.getFileInfo();
                  if (null != currentFileInfo) {
                    if (currentFileInfo.baseEquals((bookInfo.getFileInfo()))) {
                      // if the book indicated by the bookInfo is currently open.
                      Bookmark lastPos = bookInfo.getLastPosition();
                      if (null != lastPos) {
                        if (!interactively) {
                          cr.mReaderView.goToBookmark(lastPos);
                        } else {
                          if (Math.abs(currentPos - lastPos.getPercent()) > 10) { // 0.1%
                            cr.askQuestion(
                                R.string.cloud_synchronization_from_,
                                R.string.sync_confirmation_new_reading_position,
                                () -> cr.mReaderView.goToBookmark(lastPos),
                                null);
                          }
                        }
                      }
                    }
                  }
                }
              });
            }

            @Override
            public void onCurrentBookInfoLoaded(FileInfo fileInfo, boolean interactively) {
              FileInfo current = null;
              if (null != cr.mReaderView) {
                BookInfo bookInfo = cr.mReaderView.getBookInfo();
                if (null != bookInfo) current = bookInfo.getFileInfo();
              }
              if (!fileInfo.baseEquals(current)) {
                if (!interactively) {
                  cr.loadDocument(fileInfo, false);
                } else {
                  String shortBookInfo = "";
                  if (null != fileInfo.authors && !fileInfo.authors.isEmpty())
                    shortBookInfo = "\"" + fileInfo.authors + ", ";
                  else shortBookInfo = "\"";
                  shortBookInfo += fileInfo.title + "\"";
                  String question =
                      cr.getString(R.string.sync_confirmation_other_book, shortBookInfo);
                  cr.askQuestion(
                      cr.getString(R.string.cloud_synchronization_from_),
                      question,
                      () -> cr.loadDocument(fileInfo, false),
                      null);
                }
              }
            }

            @Override
            public void onFileNotFound(FileInfo fileInfo) {
              if (null == fileInfo) return;
              String docInfo = "Unknown";
              if (null != fileInfo.title && !fileInfo.authors.isEmpty()) docInfo = fileInfo.title;
              if (null != fileInfo.authors && !fileInfo.authors.isEmpty())
                docInfo = fileInfo.authors + ", " + docInfo;
              if (null != fileInfo.getFilename() && !fileInfo.getFilename().isEmpty())
                docInfo += " (" + fileInfo.getFilename() + ")";
              cr.showToast(R.string.sync_info_no_such_document, docInfo);
            }
          };
    }
  }

  public void updateGoogleDriveSynchronizer() {
    if (!BuildConfig.GSUITE_AVAILABLE) return;
    // DeviceInfo.getSDKLevel() not applicable here -> lint error about Android API compatibility
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      if (mGoogleDriveSyncOpts.Enabled) {
        if (null == mGoogleDriveSync) {
          log.d("Google Drive sync is enabled.");
          buildGoogleDriveSynchronizer();
        }
        mGoogleDriveSync.setTarget(
            Synchronizer.SyncTarget.SETTINGS, mGoogleDriveSyncOpts.SyncSettings);
        mGoogleDriveSync.setTarget(
            Synchronizer.SyncTarget.BOOKMARKS, mGoogleDriveSyncOpts.SyncBookmarks);
        mGoogleDriveSync.setTarget(
            Synchronizer.SyncTarget.CURRENTBOOKINFO, mGoogleDriveSyncOpts.SyncCurrentBookInfo);
        mGoogleDriveSync.setTarget(
            Synchronizer.SyncTarget.CURRENTBOOKBODY, mGoogleDriveSyncOpts.SyncCurrentBookBody);
        mGoogleDriveSync.setBookmarksKeepAlive(mGoogleDriveSyncOpts.DataKeepAlive);
        if (null != mGoogleDriveAutoSaveTimer) {
          mGoogleDriveAutoSaveTimer.cancel();
          mGoogleDriveAutoSaveTimer = null;
        }
        if (mGoogleDriveSyncOpts.AutoSavePeriod > 0) {
          mGoogleDriveAutoSaveTimer = new Timer();
          mGoogleDriveAutoSaveTimer.schedule(
              new TimerTask() {
                @Override
                public void run() {
                  if (cr.activityIsRunning && null != mGoogleDriveSync) {
                    // mGoogleDriveSync.startSyncTo(cr.getCurrentBookInfo(),
                    // Synchronizer.SYNC_FLAG_QUIETLY);
                    checkInitSyncService();
                    Intent syncIntent =
                        new Intent(
                            SyncService.SYNC_ACTION_SYNCTO, Uri.EMPTY, cr, SyncService.class);
                    Bundle data = new Bundle();
                    data.putParcelable("bookInfo", cr.getCurrentBookInfo());
                    data.putInt("flags", Synchronizer.SYNC_FLAG_QUIETLY);
                    syncIntent.putExtras(data);
                    cr.startService(syncIntent);
                  }
                }
              },
              mGoogleDriveSyncOpts.AutoSavePeriod * 60000L,
              mGoogleDriveSyncOpts.AutoSavePeriod * 60000L);
        }
      } else {
        if (null != mGoogleDriveAutoSaveTimer) {
          mGoogleDriveAutoSaveTimer.cancel();
          mGoogleDriveAutoSaveTimer = null;
        }
        if (mSyncGoogleDriveEnabledPrev && null != mGoogleDriveSync) {
          log.d("Google Drive autosync is disabled.");
          if (false) {
            // TODO: Don't remove authorization on Google Account here, move this into OptionsDialog
            // ask user: cleanup & sign out
            cr.askConfirmation(
                R.string.googledrive_disabled_cleanup_question,
                () -> {
                  if (null != mGoogleDriveSync) {
                    mGoogleDriveSync.abort(() -> {
                      if (null != mGoogleDriveSync) {
                        mGoogleDriveSync.cleanupAndSignOut();
                        mGoogleDriveSync = null;
                      }
                    });
                  }
                },
                () -> {
                  if (null != mGoogleDriveSync) {
                    mGoogleDriveSync.abort(() -> {
                      if (null != mGoogleDriveSync) {
                        mGoogleDriveSync.signOut();
                        mGoogleDriveSync = null;
                      }
                    });
                  }
                });
          }
        }
      }
    }
  }

  public boolean applySetting(String key, String value) {
    boolean flg = "1".equals(value);
    if (key.equals(Settings.PROP_APP_CLOUDSYNC_GOOGLEDRIVE_ENABLED)) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
        mSyncGoogleDriveEnabledPrev = mGoogleDriveSyncOpts.Enabled;
        mGoogleDriveSyncOpts.Enabled = flg;
        updateGoogleDriveSynchronizer();
      }
      return true;
    }
    if (key.equals(Settings.PROP_APP_CLOUDSYNC_CONFIRMATIONS)) {
      mGoogleDriveSyncOpts.AskConfirmations = flg;
      return true;
    }
    if (key.equals(Settings.PROP_APP_CLOUDSYNC_GOOGLEDRIVE_SETTINGS)) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
        mGoogleDriveSyncOpts.SyncSettings = flg;
        updateGoogleDriveSynchronizer();
      }
      return true;
    }
    if (key.equals(Settings.PROP_APP_CLOUDSYNC_GOOGLEDRIVE_BOOKMARKS)) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
        mGoogleDriveSyncOpts.SyncBookmarks = flg;
        updateGoogleDriveSynchronizer();
      }
      return true;
    }
    if (key.equals(Settings.PROP_APP_CLOUDSYNC_GOOGLEDRIVE_CURRENTBOOK_INFO)) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
        mGoogleDriveSyncOpts.SyncCurrentBookInfo = flg;
        updateGoogleDriveSynchronizer();
      }
      return true;
    }
    if (key.equals(Settings.PROP_APP_CLOUDSYNC_GOOGLEDRIVE_CURRENTBOOK_BODY)) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
        mGoogleDriveSyncOpts.SyncCurrentBookBody = flg;
        updateGoogleDriveSynchronizer();
      }
      return true;
    }
    if (key.equals(Settings.PROP_APP_CLOUDSYNC_GOOGLEDRIVE_AUTOSAVEPERIOD)) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
        mGoogleDriveSyncOpts.AutoSavePeriod = Utils.parseInt(value, 0, 0, 30);
        updateGoogleDriveSynchronizer();
      }
      return true;
    }
    if (key.equals(Settings.PROP_APP_CLOUDSYNC_DATA_KEEPALIVE)) {
      mGoogleDriveSyncOpts.DataKeepAlive = Utils.parseInt(value, 14, 0, 365);
      updateGoogleDriveSynchronizer();
      return true;
    }
    return false;
  }

  public void syncFromOnResume() {
    if (BuildConfig.GSUITE_AVAILABLE
        && Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      if (mGoogleDriveSyncOpts.Enabled && mGoogleDriveSync != null) {
        // when the program starts, the local settings file is already updated, so the local file is
        // always newer than the remote one
        // Therefore, the synchronization mode is quiet, i.e. without comparing modification times
        // and without prompting the user for action.
        // If the file is opened from an external file manager, we must disable the "currently
        // reading book" sync operation with google drive.
        if (null == cr.mFileToOpenFromExt) {
          // mGoogleDriveSync.startSyncFrom(Synchronizer.SYNC_FLAG_SHOW_SIGN_IN |
          // Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS |
          // (mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0));
          checkInitSyncService();
          Intent syncIntent =
              new Intent(SyncService.SYNC_ACTION_SYNCFROM, Uri.EMPTY, cr, SyncService.class);
          Bundle data = new Bundle();
          data.putInt(
              "flags",
              Synchronizer.SYNC_FLAG_SHOW_SIGN_IN
                  | Synchronizer.SYNC_FLAG_QUIETLY
                  | Synchronizer.SYNC_FLAG_SHOW_PROGRESS
                  | (mGoogleDriveSyncOpts.AskConfirmations
                      ? Synchronizer.SYNC_FLAG_ASK_CHANGED
                      : 0));
          syncIntent.putExtras(data);
          cr.startService(syncIntent);
        } else {
          // mGoogleDriveSync.startSyncFromOnly(Synchronizer.SYNC_FLAG_SHOW_SIGN_IN |
          // Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS |
          // (mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0),
          // Synchronizer.SyncTarget.SETTINGS, Synchronizer.SyncTarget.BOOKMARKS);
          checkInitSyncService();
          Intent syncIntent =
              new Intent(SyncService.SYNC_ACTION_SYNCFROM_ONLY, Uri.EMPTY, cr, SyncService.class);
          Bundle data = new Bundle();
          data.putInt(
              "flags",
              Synchronizer.SYNC_FLAG_SHOW_SIGN_IN
                  | Synchronizer.SYNC_FLAG_QUIETLY
                  | Synchronizer.SYNC_FLAG_SHOW_PROGRESS
                  | (mGoogleDriveSyncOpts.AskConfirmations
                      ? Synchronizer.SYNC_FLAG_ASK_CHANGED
                      : 0));
          data.putIntArray(
              "targets",
              new int[] {
                Synchronizer.SyncTarget.SETTINGS.ordinal(),
                Synchronizer.SyncTarget.BOOKMARKS.ordinal()
              });
          syncIntent.putExtras(data);
          cr.startService(syncIntent);
        }
      }
    }
  }

  public void syncToOnPause() {
    if (BuildConfig.GSUITE_AVAILABLE
        && Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      if (mGoogleDriveSyncOpts.Enabled && mGoogleDriveSync != null) {
        // mGoogleDriveSync.startSyncTo(cr.getCurrentBookInfo(), Synchronizer.SYNC_FLAG_QUIETLY |
        // Synchronizer.SYNC_FLAG_SHOW_PROGRESS);
        checkInitSyncService();
        Intent syncIntent =
            new Intent(SyncService.SYNC_ACTION_SYNCTO, Uri.EMPTY, cr, SyncService.class);
        Bundle data = new Bundle();
        data.putParcelable("bookInfo", cr.getCurrentBookInfo());
        data.putInt("flags", Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS);
        syncIntent.putExtras(data);
        cr.startService(syncIntent);
      }
    }
  }

  public void handleActivityResult(int requestCode, int resultCode, Intent intent) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      if (null != mGoogleDriveSync) {
        mGoogleDriveSync.onActivityResultHandler(requestCode, resultCode, intent);
      }
    }
    if (requestCode == REQUEST_CODE_GOOGLE_DRIVE_SIGN_IN) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
        if (null != mGoogleDriveSync) {
          mGoogleDriveSync.onActivityResultHandler(requestCode, resultCode, intent);
        }
      }
    }
  }

  public boolean handleSettingsChanged(Properties changedProps) {
    if (!BuildConfig.GSUITE_AVAILABLE
        || Build.VERSION.SDK_INT < Build.VERSION_CODES.ICE_CREAM_SANDWICH) return false;
    if (mGoogleDriveSyncOpts.Enabled && !mSyncGoogleDriveEnabledPrev && null != mGoogleDriveSync) {
      // if cloud sync has just been enabled in options dialog
      // mGoogleDriveSync.startSyncFrom(Synchronizer.SYNC_FLAG_SHOW_SIGN_IN |
      // Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS |
      // (mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0) );
      checkInitSyncService();
      Intent syncIntent =
          new Intent(SyncService.SYNC_ACTION_SYNCFROM, Uri.EMPTY, cr, SyncService.class);
      Bundle data = new Bundle();
      data.putInt(
          "flags",
          Synchronizer.SYNC_FLAG_SHOW_SIGN_IN
              | Synchronizer.SYNC_FLAG_QUIETLY
              | Synchronizer.SYNC_FLAG_SHOW_PROGRESS
              | (mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0));
      syncIntent.putExtras(data);
      cr.startService(syncIntent);
      mSyncGoogleDriveEnabledPrev = mGoogleDriveSyncOpts.Enabled;
      return true;
    }
    if (changedProps.size() > 0) {
      // After options dialog is closed, sync new settings to the cloud with delay
      BackgroundThread.instance()
          .postGUI(
              () -> {
                if (mGoogleDriveSyncOpts.Enabled
                    && mGoogleDriveSyncOpts.SyncSettings
                    && null != mGoogleDriveSync) {
                  if (mSuppressSettingsCopyToCloud) {
                    // Immediately after downloading settings from Google Drive
                    // prevent uploading settings file
                    mSuppressSettingsCopyToCloud = false;
                  } else {
                    // After setting changed in OptionsDialog
                    log.d("Some settings is changed, uploading to cloud...");
                    // mGoogleDriveSync.startSyncToOnly(null, Synchronizer.SYNC_FLAG_SHOW_SIGN_IN |
                    // Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS,
                    // Synchronizer.SyncTarget.SETTINGS);
                    checkInitSyncService();
                    Intent syncIntent =
                        new Intent(
                            SyncService.SYNC_ACTION_SYNCTO_ONLY, Uri.EMPTY, cr, SyncService.class);
                    Bundle data = new Bundle();
                    data.putParcelable("bookInfo", null);
                    data.putInt(
                        "flags",
                        Synchronizer.SYNC_FLAG_SHOW_SIGN_IN
                            | Synchronizer.SYNC_FLAG_QUIETLY
                            | Synchronizer.SYNC_FLAG_SHOW_PROGRESS);
                    data.putIntArray(
                        "targets", new int[] {Synchronizer.SyncTarget.SETTINGS.ordinal()});
                    syncIntent.putExtras(data);
                    cr.startService(syncIntent);
                  }
                }
              },
              500);
    }
    return false;
  }

  public void saveCurrentBookToCloud() {
    if (BuildConfig.GSUITE_AVAILABLE
        && Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      // Save last opened document on cloud
      if (mGoogleDriveSyncOpts.Enabled && null != mGoogleDriveSync) {
        ArrayList<Synchronizer.SyncTarget> targets = new ArrayList<Synchronizer.SyncTarget>();
        if (mGoogleDriveSyncOpts.SyncCurrentBookInfo)
          targets.add(Synchronizer.SyncTarget.CURRENTBOOKINFO);
        if (mGoogleDriveSyncOpts.SyncCurrentBookBody)
          targets.add(Synchronizer.SyncTarget.CURRENTBOOKBODY);
        if (!targets.isEmpty()) {
          // mGoogleDriveSync.startSyncToOnly(cr.getCurrentBookInfo(),
          // Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY |
          // Synchronizer.SYNC_FLAG_SHOW_PROGRESS, targets.toArray(new Synchronizer.SyncTarget[0]));
          checkInitSyncService();
          Intent syncIntent =
              new Intent(SyncService.SYNC_ACTION_SYNCTO_ONLY, Uri.EMPTY, cr, SyncService.class);
          Bundle data = new Bundle();
          data.putParcelable("bookInfo", cr.getCurrentBookInfo());
          data.putInt(
              "flags",
              Synchronizer.SYNC_FLAG_SHOW_SIGN_IN
                  | Synchronizer.SYNC_FLAG_QUIETLY
                  | Synchronizer.SYNC_FLAG_SHOW_PROGRESS);
          int[] targets_int = new int[targets.size()];
          int i = 0;
          for (Synchronizer.SyncTarget target : targets) {
            targets_int[i] = target.ordinal();
            i++;
          }
          data.putIntArray("targets", targets_int);
          syncIntent.putExtras(data);
          cr.startService(syncIntent);
        }
      }
    }
  }

  public void syncBookmarksOnHome() {
    if (cr.isInterfaceCreated) {
      if (BuildConfig.GSUITE_AVAILABLE
          && Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
        // Save bookmarks and current reading position on the cloud
        if (mGoogleDriveSyncOpts.Enabled && null != mGoogleDriveSync) {
          checkInitSyncService();
          Intent syncIntent =
              new Intent(SyncService.SYNC_ACTION_SYNCTO_ONLY, Uri.EMPTY, cr, SyncService.class);
          Bundle data = new Bundle();
          data.putParcelable("bookInfo", cr.getCurrentBookInfo());
          data.putInt("flags", Synchronizer.SYNC_FLAG_QUIETLY);
          data.putIntArray("targets", new int[] {Synchronizer.SyncTarget.BOOKMARKS.ordinal()});
          syncIntent.putExtras(data);
          cr.startService(syncIntent);
        }
      }
    }
  }

  public void checkInitSyncService() {
    if (null == syncServiceAccessor) {
      syncServiceAccessor = new SyncServiceAccessor(cr);
    }
    // If the sync service is destroyed for any reason,
    //  we must assign the synchronizer object & status listener again.
    syncServiceAccessor.bind(sync -> {
      sync.setSynchronizer(mGoogleDriveSync);
      sync.setOnSyncStatusListener(mSyncStatusListener);
    });
  }

  public void forceSyncToGoogleDrive() {
    if (!BuildConfig.GSUITE_AVAILABLE) return;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      if (null == mGoogleDriveSync) buildGoogleDriveSynchronizer();
      mGoogleDriveSync.setBookmarksKeepAlive(mGoogleDriveSyncOpts.DataKeepAlive);
      // mGoogleDriveSync.startSyncTo(cr.getCurrentBookInfo(), Synchronizer.SYNC_FLAG_SHOW_SIGN_IN |
      // Synchronizer.SYNC_FLAG_FORCE | Synchronizer.SYNC_FLAG_SHOW_PROGRESS |
      // Synchronizer.SYNC_FLAG_ASK_CHANGED);
      this.checkInitSyncService();
      Intent syncIntent =
          new Intent(SyncService.SYNC_ACTION_SYNCTO, Uri.EMPTY, cr, SyncService.class);
      Bundle data = new Bundle();
      data.putParcelable("bookInfo", cr.getCurrentBookInfo());
      data.putInt(
          "flags",
          Synchronizer.SYNC_FLAG_SHOW_SIGN_IN
              | Synchronizer.SYNC_FLAG_FORCE
              | Synchronizer.SYNC_FLAG_SHOW_PROGRESS
              | Synchronizer.SYNC_FLAG_ASK_CHANGED);
      syncIntent.putExtras(data);
      cr.startService(syncIntent);
    }
  }

  public void forceSyncFromGoogleDrive() {
    if (!BuildConfig.GSUITE_AVAILABLE) return;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      if (null == mGoogleDriveSync) buildGoogleDriveSynchronizer();
      mGoogleDriveSync.setBookmarksKeepAlive(mGoogleDriveSyncOpts.DataKeepAlive);
      // mGoogleDriveSync.startSyncFrom(Synchronizer.SYNC_FLAG_SHOW_SIGN_IN |
      // Synchronizer.SYNC_FLAG_FORCE | Synchronizer.SYNC_FLAG_SHOW_PROGRESS |
      // Synchronizer.SYNC_FLAG_ASK_CHANGED);
      this.checkInitSyncService();
      Intent syncIntent =
          new Intent(SyncService.SYNC_ACTION_SYNCFROM, Uri.EMPTY, cr, SyncService.class);
      Bundle data = new Bundle();
      data.putInt(
          "flags",
          Synchronizer.SYNC_FLAG_SHOW_SIGN_IN
              | Synchronizer.SYNC_FLAG_FORCE
              | Synchronizer.SYNC_FLAG_SHOW_PROGRESS
              | Synchronizer.SYNC_FLAG_ASK_CHANGED);
      syncIntent.putExtras(data);
      cr.startService(syncIntent);
    }
  }

  public void unbindSyncService() {
    if (null != syncServiceAccessor) {
      syncServiceAccessor.unbind();
      syncServiceAccessor = null;
    }
  }
}
