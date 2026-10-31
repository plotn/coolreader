package org.coolreader;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.sync2.SyncService;
import org.coolreader.sync2.SyncServiceAccessor;
import org.coolreader.sync2.Synchronizer;

/**
 * Google Drive / cloud sync triggers: init the sync service and start
 * background sync-to/sync-from work.
 *
 * Phase B3a of the refactoring; CoolReader keeps thin delegates. The
 * synchronizer construction and its status listener still live in
 * CoolReader (they are tightly coupled to its UI).
 */
public class CloudSyncController {

	private static final Logger log = L.create("cr");

	private final CoolReader cr;

	public CloudSyncController(CoolReader cr) {
		this.cr = cr;
	}

	public void checkInitSyncService() {
		if (null == cr.syncServiceAccessor) {
			cr.syncServiceAccessor = new SyncServiceAccessor(cr);
		}
		// If the sync service is destroyed for any reason,
		//  we must assign the synchronizer object & status listener again.
		cr.syncServiceAccessor.bind(sync -> {
			sync.setSynchronizer(cr.mGoogleDriveSync);
			sync.setOnSyncStatusListener(cr.mGoogleDriveSyncStatusListener);
		});
	}

	public void forceSyncToGoogleDrive() {
		if (!BuildConfig.GSUITE_AVAILABLE)
			return;
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
			if (null == cr.mGoogleDriveSync)
				cr.buildGoogleDriveSynchronizer();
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
				cr.buildGoogleDriveSynchronizer();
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
}
