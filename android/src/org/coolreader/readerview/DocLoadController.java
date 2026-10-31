package org.coolreader.readerview;

import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.ReaderCommand;

/**
 * Document lifecycle: closing the current document and releasing its page
 * images.
 *
 * Phase C5a of the refactoring; ReaderView keeps thin close()/closeIfOpened()
 * delegates because CoolReader, BookActionsController and LoadDocumentTask
 * call them directly. Loading itself (LoadDocumentTask/safe mode/streams)
 * stays in ReaderView for now.
 */
public class DocLoadController {

	private static final Logger log = L.create("cr");

	private final ReaderView rv;

	public DocLoadController(ReaderView rv) {
		this.rv = rv;
	}

	public void close() {
		BackgroundThread.ensureGUI();
		log.i("ReaderView.close() is called");
		if (!rv.mOpened)
			return;
		rv.cancelSwapTask();
		rv.stopImageViewer();
		rv.save();
		//scheduleSaveCurrentPositionBookmark(0);
		//rv.save();
		rv.post( new Task() {
			public void work() {
				BackgroundThread.ensureBackground();
				if (rv.mOpened) {
					rv.mOpened = false;
					log.i("ReaderView().close() : closing current document");
					rv.doc.doCommand(ReaderCommand.DCMD_CLOSE_BOOK.nativeId, 0);
				}
			}
			public void done() {
				BackgroundThread.ensureGUI();
				if (rv.currentAnimation == null) {
					if (rv.mCurrentPageInfo != null) {
						rv.mCurrentPageInfo.recycle();
						rv.mCurrentPageInfo = null;
					}
					if (rv.mNextPageInfo != null) {
						rv.mNextPageInfo.recycle();
						rv.mNextPageInfo = null;
					}
				} else
					rv.invalidImages = true;
				rv.factory.compact();
				rv.mCurrentPageInfo = null;
			}
		});
	}

	public void closeIfOpened(final FileInfo fileInfo) {
		if (rv.mBookInfo != null && rv.mBookInfo.getFileInfo().pathname.equals(fileInfo.pathname) && rv.mOpened) {
			close();
		}
	}
}
