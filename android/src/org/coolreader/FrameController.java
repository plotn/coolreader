package org.coolreader;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import org.coolreader.crengine.AskSomeValuesDialog;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.sync2.SyncService;
import org.coolreader.sync2.Synchronizer;

import java.util.ArrayList;

/**
 * Switching between the home screen, the reader and the file browser.
 *
 * Phase B4 of the refactoring; CoolReader keeps thin delegates. Lives in the
 * same package as CoolReader, so frame state is shared without getters.
 */
public class FrameController {

	private static final Logger log = L.create("cr");

	private final CoolReader cr;

	public FrameController(CoolReader cr) {
		this.cr = cr;
	}

	public void showReader() {
		cr.runInReader(() -> {
			// do nothing
		});
	}

	public void showRootWindow() {
		showRootWindow(true);
	}

	public void showRootWindow(boolean setFrame) {
		if (null != cr.mBrowser)
			cr.mBrowser.stopCurrentScan();
		if ((cr.mCurrentFrame != cr.mReaderFrame) || (cr.mReaderFrame == null) ||
				(DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink())) || (!setFrame)) {
			if (setFrame) {
				cr.setCurrentFrame(cr.mHomeFrame);
			}
		} else {
			// this hack (with empty window) was needed for some phone - root window was black
			ArrayList<String[]> vl = new ArrayList<String[]>();
			final AskSomeValuesDialog dlgA = new AskSomeValuesDialog(
					cr,
					"",
					"",
					vl, results -> {
			});
			dlgA.show();
			BackgroundThread.instance().postGUI(() -> {
				if (dlgA != null)
					if (dlgA.isShowing()) {
						dlgA.dismiss();
					}
				if (setFrame) {
					cr.setCurrentFrame(cr.mHomeFrame);
				}
			}, 200);
		}
		if (cr.isInterfaceCreated) {
			if (BuildConfig.GSUITE_AVAILABLE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
				// Save bookmarks and current reading position on the cloud
				if (cr.mGoogleDriveSyncOpts.Enabled && null != cr.mGoogleDriveSync) {
					cr.checkNinitSyncService();
					Intent syncIntent = new Intent(SyncService.SYNC_ACTION_SYNCTO_ONLY, Uri.EMPTY, cr, SyncService.class);
					Bundle data = new Bundle();
					data.putParcelable("bookInfo", cr.getCurrentBookInfo());
					data.putInt("flags", Synchronizer.SYNC_FLAG_QUIETLY);
					data.putIntArray("targets", new int[]{ Synchronizer.SyncTarget.BOOKMARKS.ordinal() });
					syncIntent.putExtras(data);
					cr.startService(syncIntent);
				}
			}
		}
	}
}
