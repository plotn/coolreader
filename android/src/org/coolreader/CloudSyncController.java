package org.coolreader;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BookInfo;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Properties;
import org.coolreader.crengine.Services;
import org.coolreader.sync2.OnSyncStatusListener;
import org.coolreader.sync2.SyncService;
import org.coolreader.sync2.SyncServiceAccessor;
import org.coolreader.sync2.Synchronizer;
import org.coolreader.sync2.googledrive.GoogleDriveRemoteAccess;

import java.util.ArrayList;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Google Drive / cloud sync: build the synchronizer with its status listener,
 * init the sync service, start background sync-to/sync-from work, keep the
 * autosave timer in sync with the sync options, run the lifecycle and settings
 * triggers (resume/pause, settings changed, opened book, sign-in result) and
 * unbind the sync service on destroy.
 *
 * Phase B3e of the refactoring; CoolReader keeps thin delegates. The
 * controller lives in the same package as CoolReader, so the synchronizer,
 * its options and the sync listener state are shared without getters.
 */
public class CloudSyncController {

	private static final Logger log = L.create("cr");

	private static final int REQUEST_CODE_GOOGLE_DRIVE_SIGN_IN = 3;

	private final CoolReader cr;

	private OnSyncStatusListener mSyncStatusListener = null;
	private SyncServiceAccessor syncServiceAccessor = null;
	private Timer mGoogleDriveAutoSaveTimer = null;

	public CloudSyncController(CoolReader cr) {
		this.cr = cr;
	}

	public void buildGoogleDriveSynchronizer() {
		if (!BuildConfig.GSUITE_AVAILABLE)
			return;
		if (null != cr.mGoogleDriveSync)
			return;
		// build synchronizer instance
		// DeviceInfo.getSDKLevel() not applicable here -> compile error about Android API compatibility
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
			GoogleDriveRemoteAccess googleDriveRemoteAccess = new GoogleDriveRemoteAccess(cr, 30);
			cr.mGoogleDriveSync = new Synchronizer(cr, googleDriveRemoteAccess, cr.getString(R.string.app_name), REQUEST_CODE_GOOGLE_DRIVE_SIGN_IN);
			mSyncStatusListener = new OnSyncStatusListener() {
				@Override
				public void onSyncStarted(Synchronizer.SyncDirection direction, boolean showProgress, boolean interactively) {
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
				public void OnSyncProgress(Synchronizer.SyncDirection direction, boolean showProgress, int current, int total, boolean interactively) {
					log.v("sync progress: current=" + current + "; total=" + total);
					if (null != cr.mReaderView) {
						if (showProgress) {
							int total_ = total;
							if (current > total_)
								total_ = current;
							cr.mReaderView.showCloudSyncProgress(10000 * current / total_);
						}
					}
				}

				@Override
				public void onSyncCompleted(Synchronizer.SyncDirection direction, boolean showProgress, boolean interactively) {
					if (Synchronizer.SyncDirection.SyncFrom == direction) {
						log.d("Google Drive SyncFrom successfully completed");
					} else if (Synchronizer.SyncDirection.SyncTo == direction) {
						log.d("Google Drive SyncTo successfully completed");
					}
					if (interactively)
						cr.showToast(R.string.googledrive_sync_completed);
					if (showProgress) {
						if (null != cr.mReaderView) {
							// Hide sync indicator
							cr.mReaderView.hideCloudSyncProgress();
						}
					}
					if (cr.mGoogleDriveSyncOpts.Enabled)
						cr.mSyncGoogleDriveErrorsCount = 0;
				}

				@Override
				public void onSyncError(Synchronizer.SyncDirection direction, String errorString) {
					// Hide sync indicator
					if (null != cr.mReaderView) {
						cr.mReaderView.hideCloudSyncProgress();
					}
					if (null != errorString)
						cr.showToast(R.string.googledrive_sync_failed_with, errorString);
					else
						cr.showToast(R.string.googledrive_sync_failed);
					if (cr.mGoogleDriveSyncOpts.Enabled) {
						cr.mSyncGoogleDriveErrorsCount++;
						if (cr.mSyncGoogleDriveErrorsCount >= 3) {
							cr.showToast(R.string.googledrive_sync_failed_disabled);
							log.e("More than 3 sync failures in a row, auto sync disabled.");
							cr.mGoogleDriveSyncOpts.Enabled = false;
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
					cr.mSuppressSettingsCopyToCloud = true;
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
								if (null != lastPos)
									currentPos = lastPos.getPercent();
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
											if (Math.abs(currentPos - lastPos.getPercent()) > 10) {		// 0.1%
												cr.askQuestion(R.string.cloud_synchronization_from_, R.string.sync_confirmation_new_reading_position,
														() -> cr.mReaderView.goToBookmark(lastPos), null);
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
						if (null != bookInfo)
							current = bookInfo.getFileInfo();
					}
					if (!fileInfo.baseEquals(current)) {
						if (!interactively) {
							cr.loadDocument(fileInfo, false);
						} else {
							String shortBookInfo = "";
							if (null != fileInfo.authors && !fileInfo.authors.isEmpty())
								shortBookInfo = "\"" + fileInfo.authors + ", ";
							else
								shortBookInfo = "\"";
							shortBookInfo += fileInfo.title + "\"";
							String question = cr.getString(R.string.sync_confirmation_other_book, shortBookInfo);
							cr.askQuestion(cr.getString(R.string.cloud_synchronization_from_), question, () -> cr.loadDocument(fileInfo, false), null);
						}
					}
				}

				@Override
				public void onFileNotFound(FileInfo fileInfo) {
					if (null == fileInfo)
						return;
					String docInfo = "Unknown";
					if (null != fileInfo.title && !fileInfo.authors.isEmpty())
						docInfo = fileInfo.title;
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
		if (!BuildConfig.GSUITE_AVAILABLE)
			return;
		// DeviceInfo.getSDKLevel() not applicable here -> lint error about Android API compatibility
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
			if (cr.mGoogleDriveSyncOpts.Enabled) {
				if (null == cr.mGoogleDriveSync) {
					log.d("Google Drive sync is enabled.");
					buildGoogleDriveSynchronizer();
				}
				cr.mGoogleDriveSync.setTarget(Synchronizer.SyncTarget.SETTINGS, cr.mGoogleDriveSyncOpts.SyncSettings);
				cr.mGoogleDriveSync.setTarget(Synchronizer.SyncTarget.BOOKMARKS, cr.mGoogleDriveSyncOpts.SyncBookmarks);
				cr.mGoogleDriveSync.setTarget(Synchronizer.SyncTarget.CURRENTBOOKINFO, cr.mGoogleDriveSyncOpts.SyncCurrentBookInfo);
				cr.mGoogleDriveSync.setTarget(Synchronizer.SyncTarget.CURRENTBOOKBODY, cr.mGoogleDriveSyncOpts.SyncCurrentBookBody);
				cr.mGoogleDriveSync.setBookmarksKeepAlive(cr.mGoogleDriveSyncOpts.DataKeepAlive);
				if (null != mGoogleDriveAutoSaveTimer) {
					mGoogleDriveAutoSaveTimer.cancel();
					mGoogleDriveAutoSaveTimer = null;
				}
				if (cr.mGoogleDriveSyncOpts.AutoSavePeriod > 0) {
					mGoogleDriveAutoSaveTimer = new Timer();
					mGoogleDriveAutoSaveTimer.schedule(new TimerTask() {
						@Override
						public void run() {
							if (cr.activityIsRunning && null != cr.mGoogleDriveSync) {
								//cr.mGoogleDriveSync.startSyncTo(cr.getCurrentBookInfo(), Synchronizer.SYNC_FLAG_QUIETLY);
								checkInitSyncService();
								Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCTO, Uri.EMPTY, cr, SyncService.class);
								Bundle data = new Bundle();
								data.putParcelable("bookInfo", cr.getCurrentBookInfo());
								data.putInt("flags", Synchronizer.SYNC_FLAG_QUIETLY);
								syncIntent.putExtras(data);
								cr.startService(syncIntent);
							}
						}
					}, cr.mGoogleDriveSyncOpts.AutoSavePeriod * 60000L, cr.mGoogleDriveSyncOpts.AutoSavePeriod * 60000L);
				}
			} else {
				if (null != mGoogleDriveAutoSaveTimer) {
					mGoogleDriveAutoSaveTimer.cancel();
					mGoogleDriveAutoSaveTimer = null;
				}
				if (cr.mSyncGoogleDriveEnabledPrev && null != cr.mGoogleDriveSync) {
					log.d("Google Drive autosync is disabled.");
					if (false) {
						// TODO: Don't remove authorization on Google Account here, move this into OptionsDialog
						// ask user: cleanup & sign out
						cr.askConfirmation(R.string.googledrive_disabled_cleanup_question,
								() -> {
									if (null != cr.mGoogleDriveSync) {
										cr.mGoogleDriveSync.abort(() -> {
											if (null != cr.mGoogleDriveSync) {
												cr.mGoogleDriveSync.cleanupAndSignOut();
												cr.mGoogleDriveSync = null;
											}
										});
									}
								},
								() -> {
									if (null != cr.mGoogleDriveSync) {
										cr.mGoogleDriveSync.abort(() -> {
											if (null != cr.mGoogleDriveSync) {
												cr.mGoogleDriveSync.signOut();
												cr.mGoogleDriveSync = null;
											}
										});
									}
								}
						);
					}
				}
			}
		}
	}

	public void syncFromOnResume() {
		if (BuildConfig.GSUITE_AVAILABLE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
			if (cr.mGoogleDriveSyncOpts.Enabled && cr.mGoogleDriveSync != null) {
				// when the program starts, the local settings file is already updated, so the local file is always newer than the remote one
				// Therefore, the synchronization mode is quiet, i.e. without comparing modification times and without prompting the user for action.
				// If the file is opened from an external file manager, we must disable the "currently reading book" sync operation with google drive.
				if (null == cr.mFileToOpenFromExt) {
					//cr.mGoogleDriveSync.startSyncFrom(Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | (cr.mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0));
					checkInitSyncService();
					Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCFROM, Uri.EMPTY, cr, SyncService.class);
					Bundle data = new Bundle();
					data.putInt("flags", Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | (cr.mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0));
					syncIntent.putExtras(data);
					cr.startService(syncIntent);
				} else {
					//cr.mGoogleDriveSync.startSyncFromOnly(Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | (cr.mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0), Synchronizer.SyncTarget.SETTINGS, Synchronizer.SyncTarget.BOOKMARKS);
					checkInitSyncService();
					Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCFROM_ONLY, Uri.EMPTY, cr, SyncService.class);
					Bundle data = new Bundle();
					data.putInt("flags", Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | (cr.mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0));
					data.putIntArray("targets", new int[]{ Synchronizer.SyncTarget.SETTINGS.ordinal(), Synchronizer.SyncTarget.BOOKMARKS.ordinal() });
					syncIntent.putExtras(data);
					cr.startService(syncIntent);
				}
			}
		}
	}

	public void syncToOnPause() {
		if (BuildConfig.GSUITE_AVAILABLE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
			if (cr.mGoogleDriveSyncOpts.Enabled && cr.mGoogleDriveSync != null) {
				//cr.mGoogleDriveSync.startSyncTo(cr.getCurrentBookInfo(), Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS);
				checkInitSyncService();
				Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCTO, Uri.EMPTY, cr, SyncService.class);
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
			if (null != cr.mGoogleDriveSync) {
				cr.mGoogleDriveSync.onActivityResultHandler(requestCode, resultCode, intent);
			}
		}
		if (requestCode == REQUEST_CODE_GOOGLE_DRIVE_SIGN_IN) {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
				if (null != cr.mGoogleDriveSync) {
					cr.mGoogleDriveSync.onActivityResultHandler(requestCode, resultCode, intent);
				}
			}
		}
	}

	public boolean handleSettingsChanged(Properties changedProps) {
		if (!BuildConfig.GSUITE_AVAILABLE || Build.VERSION.SDK_INT < Build.VERSION_CODES.ICE_CREAM_SANDWICH)
			return false;
		if (cr.mGoogleDriveSyncOpts.Enabled && !cr.mSyncGoogleDriveEnabledPrev && null != cr.mGoogleDriveSync) {
			// if cloud sync has just been enabled in options dialog
			//cr.mGoogleDriveSync.startSyncFrom(Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | (cr.mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0) );
			checkInitSyncService();
			Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCFROM, Uri.EMPTY, cr, SyncService.class);
			Bundle data = new Bundle();
			data.putInt("flags", Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | (cr.mGoogleDriveSyncOpts.AskConfirmations ? Synchronizer.SYNC_FLAG_ASK_CHANGED : 0));
			syncIntent.putExtras(data);
			cr.startService(syncIntent);
			cr.mSyncGoogleDriveEnabledPrev = cr.mGoogleDriveSyncOpts.Enabled;
			return true;
		}
		if (changedProps.size() > 0) {
			// After options dialog is closed, sync new settings to the cloud with delay
			BackgroundThread.instance().postGUI(() -> {
				if (cr.mGoogleDriveSyncOpts.Enabled && cr.mGoogleDriveSyncOpts.SyncSettings && null != cr.mGoogleDriveSync) {
					if (cr.mSuppressSettingsCopyToCloud) {
						// Immediately after downloading settings from Google Drive
						// prevent uploading settings file
						cr.mSuppressSettingsCopyToCloud = false;
					} else {
						// After setting changed in OptionsDialog
						log.d("Some settings is changed, uploading to cloud...");
						//cr.mGoogleDriveSync.startSyncToOnly(null, Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS, Synchronizer.SyncTarget.SETTINGS);
						checkInitSyncService();
						Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCTO_ONLY, Uri.EMPTY, cr, SyncService.class);
						Bundle data = new Bundle();
						data.putParcelable("bookInfo", null);
						data.putInt("flags", Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS);
						data.putIntArray("targets", new int[]{ Synchronizer.SyncTarget.SETTINGS.ordinal() });
						syncIntent.putExtras(data);
						cr.startService(syncIntent);
					}
				}
			}, 500);
		}
		return false;
	}

	public void saveCurrentBookToCloud() {
		if (BuildConfig.GSUITE_AVAILABLE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
			// Save last opened document on cloud
			if (cr.mGoogleDriveSyncOpts.Enabled && null != cr.mGoogleDriveSync) {
				ArrayList<Synchronizer.SyncTarget> targets = new ArrayList<Synchronizer.SyncTarget>();
				if (cr.mGoogleDriveSyncOpts.SyncCurrentBookInfo)
					targets.add(Synchronizer.SyncTarget.CURRENTBOOKINFO);
				if (cr.mGoogleDriveSyncOpts.SyncCurrentBookBody)
					targets.add(Synchronizer.SyncTarget.CURRENTBOOKBODY);
				if (!targets.isEmpty()) {
					//cr.mGoogleDriveSync.startSyncToOnly(cr.getCurrentBookInfo(), Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS, targets.toArray(new Synchronizer.SyncTarget[0]));
					checkInitSyncService();
					Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCTO_ONLY, Uri.EMPTY, cr, SyncService.class);
					Bundle data = new Bundle();
					data.putParcelable("bookInfo", cr.getCurrentBookInfo());
					data.putInt("flags", Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_QUIETLY | Synchronizer.SYNC_FLAG_SHOW_PROGRESS);
					int [] targets_int = new int[targets.size()];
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

	public void checkInitSyncService() {
		if (null == syncServiceAccessor) {
			syncServiceAccessor = new SyncServiceAccessor(cr);
		}
		// If the sync service is destroyed for any reason,
		//  we must assign the synchronizer object & status listener again.
		syncServiceAccessor.bind(sync -> {
			sync.setSynchronizer(cr.mGoogleDriveSync);
			sync.setOnSyncStatusListener(mSyncStatusListener);
		});
	}

	public void forceSyncToGoogleDrive() {
		if (!BuildConfig.GSUITE_AVAILABLE)
			return;
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
			if (null == cr.mGoogleDriveSync)
				buildGoogleDriveSynchronizer();
			cr.mGoogleDriveSync.setBookmarksKeepAlive(cr.mGoogleDriveSyncOpts.DataKeepAlive);
			//cr.mGoogleDriveSync.startSyncTo(cr.getCurrentBookInfo(), Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_FORCE | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | Synchronizer.SYNC_FLAG_ASK_CHANGED);
			this.checkInitSyncService();
			Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCTO, Uri.EMPTY, cr, SyncService.class);
			Bundle data = new Bundle();
			data.putParcelable("bookInfo", cr.getCurrentBookInfo());
			data.putInt("flags", Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_FORCE | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | Synchronizer.SYNC_FLAG_ASK_CHANGED);
			syncIntent.putExtras(data);
			cr.startService(syncIntent);
		}
	}

	public void forceSyncFromGoogleDrive() {
		if (!BuildConfig.GSUITE_AVAILABLE)
			return;
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
			if (null == cr.mGoogleDriveSync)
				buildGoogleDriveSynchronizer();
			cr.mGoogleDriveSync.setBookmarksKeepAlive(cr.mGoogleDriveSyncOpts.DataKeepAlive);
			//cr.mGoogleDriveSync.startSyncFrom(Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_FORCE | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | Synchronizer.SYNC_FLAG_ASK_CHANGED);
			this.checkInitSyncService();
			Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCFROM, Uri.EMPTY, cr, SyncService.class);
			Bundle data = new Bundle();
			data.putInt("flags", Synchronizer.SYNC_FLAG_SHOW_SIGN_IN | Synchronizer.SYNC_FLAG_FORCE | Synchronizer.SYNC_FLAG_SHOW_PROGRESS | Synchronizer.SYNC_FLAG_ASK_CHANGED);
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
