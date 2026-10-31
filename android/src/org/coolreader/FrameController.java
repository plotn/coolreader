package org.coolreader;

import org.coolreader.crengine.AskSomeValuesDialog;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;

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
		cr.syncBookmarksOnHome();
	}
}
