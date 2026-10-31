package org.coolreader.readerview;

import androidx.documentfile.provider.DocumentFile;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BookInfo;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.ExternalDocCameDialog;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.ReaderCommand;
import org.coolreader.crengine.Services;
import org.coolreader.crengine.Settings;
import org.coolreader.crengine.SomeButtonsToolbarDlg;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

import java.io.File;
import java.util.ArrayList;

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
	private final CoolReader mActivity;

	public DocLoadController(ReaderView rv) {
		this.rv = rv;
		this.mActivity = rv.getActivity();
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
	void postLoadTask(final FileInfo fileInfo, final Runnable doneHandler, final Runnable errorHandler) {
		Bookmark bmk = new Bookmark();
		bmk.bookFile = StrUtils.getNonEmptyStr(fileInfo.getFilename(),true);
		bmk.bookPath = StrUtils.getNonEmptyStr(fileInfo.getPathName(),true);
		bmk.bookFileArc = StrUtils.getNonEmptyStr(fileInfo.getArchiveName(),true);
		Gson gson = new GsonBuilder().setPrettyPrinting().create();
		final String prettyJson = gson.toJson(bmk);
		mActivity.saveCurPosFile(true, prettyJson);
		Services.getHistory().getOrCreateBookInfo(mActivity.getDB(), fileInfo, bookInfo -> {
			log.v("posting LoadDocument task to background thread");
			BackgroundThread.instance().postBackground(() -> {
				log.v("posting LoadDocument task to GUI thread");
				BackgroundThread.instance().postGUI(() -> {
					log.v("synced posting LoadDocument task to GUI thread");
					rv.post(new LoadDocumentTask(rv, bookInfo, null, doneHandler, errorHandler));
				});
			});
		});
	}

	public boolean loadDocument(final FileInfo fileInfo, final Runnable doneHandler, final Runnable errorHandler) {
		log.v("loadDocument(" + fileInfo.getPathName() + ")");
		if (fileInfo.documentFile != null) {
			ExternalDocCameDialog dlg = new ExternalDocCameDialog(mActivity,
				fileInfo.documentFile.getType(), fileInfo.documentFile.getUri(), "");
			dlg.show();
			return true;
		}
		if (rv.mBookInfo != null && rv.mBookInfo.getFileInfo().pathname.equals(fileInfo.pathname) && rv.mOpened) {
			log.d("trying to load already opened document");
			mActivity.showReader();
			if (null != doneHandler)
				doneHandler.run();
			rv.lastCachedBitmap = null;
			rv.drawPage();
			return false;
		}
		boolean needAsk = false;
		Bookmark bmk = mActivity.readCurPosFile(true);
		if (bmk != null) {
			if (
					StrUtils.getNonEmptyStr(bmk.bookFile,true).equals(
							StrUtils.getNonEmptyStr(fileInfo.getFilename(),true)) &&
							StrUtils.getNonEmptyStr(bmk.bookPath,true).equals(
									StrUtils.getNonEmptyStr(fileInfo.getPathName(),true)) &&
							StrUtils.getNonEmptyStr(bmk.bookFileArc,true).equals(
									StrUtils.getNonEmptyStr(fileInfo.getArchiveName(),true))
			) {
				needAsk = true;
			}
		}
		if ((needAsk) && (!mActivity.settings().getBool(Settings.PROP_APP_DISABLE_SAFE_MODE, false))) {
			BackgroundThread.instance().postGUI(() -> {
				ArrayList<String> sButtons = new ArrayList<String>();
				sButtons.add("*"+mActivity.getString(R.string.warn_hang)+" "+bmk.bookFile);
				sButtons.add(mActivity.getString(R.string.str_yes));
				sButtons.add(mActivity.getString(R.string.safe_mode_clear_cache));
				sButtons.add(mActivity.getString(R.string.str_no));
				SomeButtonsToolbarDlg.showDialog(mActivity, mActivity.getReaderView().getSurface(), 10, true,
						mActivity.getString(R.string.options_app_safe_mode),
						sButtons, null, (o22, btnPressed) -> {
							if (
									(btnPressed.equals(mActivity.getString(R.string.str_yes))) ||
											(btnPressed.equals("{{timeout}}"))
							) {
								postLoadTask(fileInfo, doneHandler, errorHandler);
							} else
							if (btnPressed.equals(mActivity.getString(R.string.safe_mode_clear_cache))) {
								File fSett = mActivity.getSettingsFileF(0);
								File fCR3E = fSett.getParentFile();
								if (fCR3E != null) {
									File[] allContents = fCR3E.listFiles();
									for (File file : allContents) {
										if ((file.getName().equals("cache")) && (file.isDirectory())) Utils.deleteDirectory(file);
									}
								}
								postLoadTask(fileInfo, doneHandler, errorHandler);
							} else {
								mActivity.showRootWindow();
								if (rv.doc != null) {
									String sFile = mActivity.getSettingsFileF(0).getParent() + "/cur_pos0.json";
									File f = new File(sFile);
									if (f.exists()) f.delete();
								}
							}
						});
			}, 200);
		} else postLoadTask(fileInfo, doneHandler, errorHandler);
		return true;
	}
}
