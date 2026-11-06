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
package org.coolreader.readerview;

import androidx.documentfile.provider.DocumentFile;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BookInfo;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.DocumentFormat;
import org.coolreader.crengine.ExternalDocCameDialog;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.HelpFileGenerator;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.ReaderCallback;
import org.coolreader.crengine.ReaderCommand;
import org.coolreader.crengine.Services;
import org.coolreader.crengine.Settings;
import org.coolreader.crengine.SomeButtonsToolbarDlg;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

/**
 * Document lifecycle: closing the current document and releasing its page images.
 *
 * <p>Phase C5a of the refactoring; ReaderView keeps thin close()/closeIfOpened() delegates because
 * CoolReader, BookActionsController and LoadDocumentTask call them directly. Loading itself
 * (LoadDocumentTask/safe mode/streams) stays in ReaderView for now.
 */
public class DocLoadController {

  private static final Logger log = L.create("cr");

  private final ReaderView rv;
  private final CoolReader mActivity;

  private boolean enable_progress_callback = true;
  private final ReaderCallback readerCallback =
      new ReaderCallback() {

        public boolean OnExportProgress(int percent) {
          log.d("readerCallback.OnExportProgress " + percent);
          return true;
        }

        public void OnExternalLink(String url, String nodeXPath) {}

        public void OnFormatEnd() {
          log.d("readerCallback.OnFormatEnd");
          // mEngine.hideProgress();
          // arrAllPages = null;
          rv.hideProgress();
          rv.nowFormatting = false;
          rv.drawPage();
          rv.scheduleSwapTask();
        }

        public boolean OnFormatProgress(final int percent) {
          if (enable_progress_callback) {
            log.d("readerCallback.OnFormatProgress " + percent);
            rv.showProgress(percent * 4 / 10 + 5000, R.string.progress_formatting);
          }
          //			executeSync( new Callable<Object>() {
          //				public Object call() {
          //					BackgroundThread.ensureGUI();
          //			    	log.d("readerCallback.OnFormatProgress " + percent);
          //			    	rv.showProgress( percent*4/10 + 5000, R.string.progress_formatting);
          //			    	return null;
          //				}
          //			});
          return true;
        }

        public void OnFormatStart() {
          log.d("readerCallback.OnFormatStart");
          rv.nowFormatting = true;
          // arrAllPages = null;
        }

        public void OnLoadFileEnd() {
          rv.onLoadFileEndResize();
        }

        public void OnLoadFileError(String message) {
          log.d("readerCallback.OnLoadFileError(" + message + ")");
          rv.docIsLoading = false;
          // arrAllPages = null;
        }

        public void OnLoadFileFirstPagesReady() {
          log.d("readerCallback.OnLoadFileFirstPagesReady");
        }

        public String OnLoadFileFormatDetected(final DocumentFormat fileFormat) {
          log.i("readerCallback.OnLoadFileFormatDetected " + fileFormat);
          if (fileFormat != null) {
            return rv.getCSSForFormat(fileFormat);
          }
          return null;
          //
          //			String res = executeSync( new Callable<String>() {
          //				public String call() {
          //					BackgroundThread.ensureGUI();
          //					log.i("readerCallback.OnLoadFileFormatDetected " + fileFormat);
          //					if (fileFormat != null) {
          //						String s = rv.getCSSForFormat(fileFormat);
          //						log.i("setting .css for file format " + fileFormat + " from resource " +
          // fileFormat.getCssName());
          //						return s;
          //					}
          //			    	return null;
          //				}
          //			});
          ////			int internalStyles =
          // mBookInfo.getFileInfo().getFlag(FileInfo.DONT_USE_DOCUMENT_STYLES_FLAG) ? 0 : 1;
          ////			int txtReflow =
          // mBookInfo.getFileInfo().getFlag(FileInfo.DONT_REFLOW_TXT_FILES_FLAG) ? 0 : 2;
          ////			log.d("internalStyles: " + internalStyles);
          ////			doc.doCommand(ReaderCommand.DCMD_SET_INTERNAL_STYLES.nativeId, internalStyles |
          // txtReflow);
          //			return res;
        }

        public boolean OnLoadFileProgress(final int percent) {
          BackgroundThread.ensureBackground();
          if (enable_progress_callback) {
            log.d("readerCallback.OnLoadFileProgress " + percent);
            rv.showProgress(percent * 4 / 10 + 1000, R.string.progress_loading);
          }
          //			executeSync( new Callable<Object>() {
          //				public Object call() {
          //					BackgroundThread.ensureGUI();
          //			    	log.d("readerCallback.OnLoadFileProgress " + percent);
          //			    	rv.showProgress( percent*4/10 + 1000, R.string.progress_loading);
          //			    	return null;
          //				}
          //			});
          return true;
        }

        public void OnLoadFileStart(String filename) {
          rv.docIsLoading = true;
          rv.cancelSwapTask();
          BackgroundThread.ensureBackground();
          log.d("readerCallback.OnLoadFileStart " + filename);
          if (enable_progress_callback) {
            rv.showProgress(1000, R.string.progress_loading);
          }
          // arrAllPages = null;
        }

        /// Override to handle external links
        public void OnImageCacheClear() {
          // log.d("readerCallback.OnImageCacheClear");
          rv.clearImageCache();
        }

        public boolean OnRequestReload() {
          // reloadDocument();
          return true;
        }
      };

  public DocLoadController(ReaderView rv) {
    this.rv = rv;
    this.mActivity = rv.getActivity();
  }

  public void close() {
    BackgroundThread.ensureGUI();
    log.i("ReaderView.close() is called");
    if (!rv.mOpened) return;
    rv.cancelSwapTask();
    rv.stopImageViewer();
    rv.save();
    // scheduleSaveCurrentPositionBookmark(0);
    // rv.save();
    rv.post(
        new Task() {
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
            } else rv.invalidImages = true;
            rv.factory.compact();
            rv.mCurrentPageInfo = null;
          }
        });
  }

  public void closeIfOpened(final FileInfo fileInfo) {
    if (rv.mBookInfo != null
        && rv.mBookInfo.getFileInfo().pathname.equals(fileInfo.pathname)
        && rv.mOpened) {
      close();
    }
  }

  void postLoadTask(
      final FileInfo fileInfo, final Runnable doneHandler, final Runnable errorHandler) {
    Bookmark bmk = new Bookmark();
    bmk.bookFile = StrUtils.getNonEmptyStr(fileInfo.getFilename(), true);
    bmk.bookPath = StrUtils.getNonEmptyStr(fileInfo.getPathName(), true);
    bmk.bookFileArc = StrUtils.getNonEmptyStr(fileInfo.getArchiveName(), true);
    Gson gson = new GsonBuilder().setPrettyPrinting().create();
    final String prettyJson = gson.toJson(bmk);
    mActivity.saveCurPosFile(true, prettyJson);
    Services.getHistory()
        .getOrCreateBookInfo(
            mActivity.getDB(),
            fileInfo,
            bookInfo -> {
              log.v("posting LoadDocument task to background thread");
              BackgroundThread.instance()
                  .postBackground(() -> {
                    log.v("posting LoadDocument task to GUI thread");
                    BackgroundThread.instance()
                        .postGUI(() -> {
                          log.v("synced posting LoadDocument task to GUI thread");
                          rv.post(
                              new LoadDocumentTask(rv, bookInfo, null, doneHandler, errorHandler));
                        });
                  });
            });
  }

  public boolean loadDocument(
      final FileInfo fileInfo, final Runnable doneHandler, final Runnable errorHandler) {
    log.v("loadDocument(" + fileInfo.getPathName() + ")");
    if (fileInfo.documentFile != null) {
      ExternalDocCameDialog dlg =
          new ExternalDocCameDialog(
              mActivity, fileInfo.documentFile.getType(), fileInfo.documentFile.getUri(), "");
      dlg.show();
      return true;
    }
    if (rv.mBookInfo != null
        && rv.mBookInfo.getFileInfo().pathname.equals(fileInfo.pathname)
        && rv.mOpened) {
      log.d("trying to load already opened document");
      mActivity.showReader();
      if (null != doneHandler) doneHandler.run();
      rv.lastCachedBitmap = null;
      rv.drawPage();
      return false;
    }
    // Do not keep the previous book on screen while this one is being prepared.
    rv.clearPageForLoading();
    boolean needAsk = false;
    Bookmark bmk = mActivity.readCurPosFile(true);
    if (bmk != null) {
      if (StrUtils.getNonEmptyStr(bmk.bookFile, true)
              .equals(StrUtils.getNonEmptyStr(fileInfo.getFilename(), true))
          && StrUtils.getNonEmptyStr(bmk.bookPath, true)
              .equals(StrUtils.getNonEmptyStr(fileInfo.getPathName(), true))
          && StrUtils.getNonEmptyStr(bmk.bookFileArc, true)
              .equals(StrUtils.getNonEmptyStr(fileInfo.getArchiveName(), true))) {
        needAsk = true;
      }
    }
    if ((needAsk)
        && fileInfo.format != org.coolreader.crengine.DocumentFormat.PDF
        && (!mActivity.settings().getBool(Settings.PROP_APP_DISABLE_SAFE_MODE, false))) {
      BackgroundThread.instance()
          .postGUI(
              () -> {
                ArrayList<String> sButtons = new ArrayList<String>();
                sButtons.add("*" + mActivity.getString(R.string.warn_hang) + " " + bmk.bookFile);
                sButtons.add(mActivity.getString(R.string.str_yes));
                sButtons.add(mActivity.getString(R.string.safe_mode_clear_cache));
                sButtons.add(mActivity.getString(R.string.str_no));
                SomeButtonsToolbarDlg.showDialog(
                    mActivity,
                    mActivity.getReaderView().getSurface(),
                    10,
                    true,
                    mActivity.getString(R.string.options_app_safe_mode),
                    sButtons,
                    null,
                    (o22, btnPressed) -> {
                      if ((btnPressed.equals(mActivity.getString(R.string.str_yes)))
                          || (btnPressed.equals("{{timeout}}"))) {
                        postLoadTask(fileInfo, doneHandler, errorHandler);
                      } else if (btnPressed.equals(
                          mActivity.getString(R.string.safe_mode_clear_cache))) {
                        File fSett = mActivity.getSettingsFileF(0);
                        File fCR3E = fSett.getParentFile();
                        if (fCR3E != null) {
                          File[] allContents = fCR3E.listFiles();
                          for (File file : allContents) {
                            if ((file.getName().equals("cache")) && (file.isDirectory()))
                              Utils.deleteDirectory(file);
                          }
                        }
                        postLoadTask(fileInfo, doneHandler, errorHandler);
                      } else {
                        mActivity.showRootWindow();
                        if (rv.doc != null) {
                          String sFile =
                              mActivity.getSettingsFileF(0).getParent() + "/cur_pos0.json";
                          File f = new File(sFile);
                          if (f.exists()) f.delete();
                        }
                      }
                    });
              },
              200);
    } else postLoadTask(fileInfo, doneHandler, errorHandler);
    return true;
  }

  private File generateManual() {
    HelpFileGenerator generator =
        new HelpFileGenerator(
            mActivity, rv.mEngine, rv.getSettings(), mActivity.getCurrentLanguage());
    FileInfo downloadDir = Services.getScanner().getDownloadDirectory();
    File bookDir;
    if (downloadDir != null)
      bookDir = new File(Services.getScanner().getDownloadDirectory().getPathName());
    else {
      log.e("cannot download directory file name!");
      bookDir = new File("/tmp/");
    }
    int settingsHash = generator.getSettingsHash();
    String helpFileContentId =
        mActivity.getCurrentLanguage() + settingsHash + "v" + mActivity.getVersion();
    String lastHelpFileContentId = mActivity.getLastGeneratedHelpFileSignature();
    File manual = generator.getHelpFileName(bookDir);
    if ((!manual.exists())
        || (lastHelpFileContentId == null)
        || (!lastHelpFileContentId.equals(helpFileContentId))) {
      log.d("Generating help file " + manual.getAbsolutePath());
      mActivity.setLastGeneratedHelpFileSignature(helpFileContentId);
      manual = generator.generateHelpFile(bookDir);
    }
    return manual;
  }

  private void postLoadTaskStream(
      final ByteArrayOutputStream outputStream,
      final FileInfo fileInfo,
      final Runnable doneHandler,
      final Runnable errorHandler) {
    Bookmark bmk = new Bookmark();
    // Keep the real document identity (for PDF it is the original PDF path), so that safe-mode
    // detection and the recent list never expose the engine's internal "stream" or bookCache copy.
    bmk.bookFile = StrUtils.getNonEmptyStr(fileInfo.getFilename(), true);
    bmk.bookPath = StrUtils.getNonEmptyStr(fileInfo.getPathName(), true);
    bmk.bookFileArc = StrUtils.getNonEmptyStr(fileInfo.getArchiveName(), true);
    Gson gson = new GsonBuilder().setPrettyPrinting().create();
    final String prettyJson = gson.toJson(bmk);
    mActivity.saveCurPosFile(true, prettyJson);
    byte[] docBuffer = outputStream.toByteArray();
    // Take the last reading position from the database for this identity (for PDF it is the
    // original PDF path). Without this a stream-loaded document always looked like it had no saved
    // position, fell back to the cur_pos recovery file and reported a bogus "position recovered".
    Services.getHistory()
        .getOrCreateBookInfo(
            mActivity.getDB(),
            fileInfo,
            bookInfo -> {
              log.v("posting LoadDocument task to background thread");
              BackgroundThread.instance()
                  .postBackground(() -> {
                    log.v("posting LoadDocument task to GUI thread");
                    BackgroundThread.instance()
                        .postGUI(() -> {
                          log.v("synced posting LoadDocument task to GUI thread");
                          rv.post(
                              new LoadDocumentTask(
                                  rv, bookInfo, docBuffer, doneHandler, errorHandler));
                        });
                  });
            });
  }

  public boolean loadDocumentFromStream(
      final InputStream inputStream,
      final FileInfo fileInfo,
      final Runnable doneHandler,
      final Runnable errorHandler) {
    log.v("loadDocumentFromStream(" + fileInfo.getPathName() + ")");
    // When the document is opened from the stream at this moment,
    // we do not know the real path to the file, since it will be
    // changed after the successful opening of the document,
    // so here we cannot compare the path to the document currently
    // open with the fileinfo argument.

    // Copy data from input stream to byte array
    ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    boolean copyOk = false;
    try {
      byte[] buf = new byte[4096];
      int readBytes;
      while (true) {
        readBytes = inputStream.read(buf);
        if (readBytes > 0) outputStream.write(buf, 0, readBytes);
        else break;
      }
      copyOk = true;
    } catch (IOException e1) {
      log.e("I/O error while copying content from input stream to buffer. Interrupted.");
    } catch (OutOfMemoryError e2) {
      log.e("Out of memory while copying content from input stream to buffer. Interrupted.");
    }
    boolean needAsk = false;
    Bookmark bmk = mActivity.readCurPosFile(true);
    if (bmk != null) {
      String bf = StrUtils.getNonEmptyStr(bmk.bookFile, true);
      String bp = StrUtils.getNonEmptyStr(bmk.bookPath, true);
      String ba = StrUtils.getNonEmptyStr(bmk.bookFileArc, true);
      boolean sameFile =
          bf.equals(StrUtils.getNonEmptyStr(fileInfo.getFilename(), true))
              && bp.equals(StrUtils.getNonEmptyStr(fileInfo.getPathName(), true));
      boolean legacyStream = bf.equals("stream") && bp.equals("stream") && ba.equals("stream");
      if (sameFile || legacyStream) needAsk = true;
    }
    if (copyOk) {
      if ((needAsk)
          && fileInfo.format != org.coolreader.crengine.DocumentFormat.PDF
          && (!mActivity.settings().getBool(Settings.PROP_APP_DISABLE_SAFE_MODE, false))) {
        BackgroundThread.instance()
            .postGUI(
                () -> {
                  ArrayList<String> sButtons = new ArrayList<String>();
                  sButtons.add("*" + mActivity.getString(R.string.warn_hang) + " (stream)");
                  sButtons.add(mActivity.getString(R.string.str_yes));
                  sButtons.add(mActivity.getString(R.string.safe_mode_clear_cache));
                  sButtons.add(mActivity.getString(R.string.str_no));
                  SomeButtonsToolbarDlg.showDialog(
                      mActivity,
                      mActivity.getReaderView().getSurface(),
                      10,
                      true,
                      mActivity.getString(R.string.options_app_safe_mode),
                      sButtons,
                      null,
                      (o22, btnPressed) -> {
                        if ((btnPressed.equals(mActivity.getString(R.string.str_yes)))
                            || (btnPressed.equals("{{timeout}}"))) {
                          postLoadTaskStream(outputStream, fileInfo, doneHandler, errorHandler);
                        } else if (btnPressed.equals(
                            mActivity.getString(R.string.safe_mode_clear_cache))) {
                          File fSett = mActivity.getSettingsFileF(0);
                          File fCR3E = fSett.getParentFile();
                          if (fCR3E != null) {
                            File[] allContents = fCR3E.listFiles();
                            for (File file : allContents) {
                              if ((file.getName().equals("cache")) && (file.isDirectory()))
                                Utils.deleteDirectory(file);
                            }
                          }
                          postLoadTask(fileInfo, doneHandler, errorHandler);
                        } else {
                          mActivity.showRootWindow();
                          if (rv.doc != null) {
                            String sFile =
                                mActivity.getSettingsFileF(0).getParent() + "/cur_pos0.json";
                            File f = new File(sFile);
                            if (f.exists()) f.delete();
                          }
                        }
                      });
                },
                200);
      } else postLoadTaskStream(outputStream, fileInfo, doneHandler, errorHandler);
      return true;
    }
    return false;
  }

  public boolean loadDocument(
      String fileName, Object fileLink, final Runnable doneHandler, final Runnable errorHandler) {
    rv.lastSelection = null;
    rv.hyplinkBookmark = null;
    rv.lastSavedToGdBookmark = null;
    rv.skipFallbackWarning = false;
    BackgroundThread.ensureGUI();
    rv.save();
    log.i("loadDocument(" + fileName + ")");
    if (fileName == null) {
      log.v("loadDocument() : no filename specified");
      if (errorHandler != null) errorHandler.run();
      return false;
    }
    if ("@manual".equals(fileName)) {
      fileName = rv.getManualFileName();
      log.i("Manual document: " + fileName);
    }
    String normalized = rv.mEngine.getPathCorrector().normalizeIfPossible(fileName);
    if (normalized == null) {
      log.e("Trying to load book from non-standard path " + fileName);
      // mActivity.showSToast("Trying to load book from non-standard path " + fileName); // this
      // cause Onyx Darwin 5 to shutdown CR
      // this cause not to try to load book
      // hideProgress();
      // if (errorHandler != null)
      //	errorHandler.run();
      // return false;
    } else if (!normalized.equals(fileName)) {
      log.w("Filename normalized to " + normalized);
      fileName = normalized;
    }
    if (fileName.equals(rv.getManualFileName())) {
      // ensure manual file is up to date
      if (generateManual() == null) {
        log.v("loadDocument() : no filename specified");
        if (errorHandler != null) errorHandler.run();
        return false;
      }
    }
    BookInfo book = Services.getHistory().getBookInfo(fileName);
    if (book != null) log.v("loadDocument() : found book in history : " + book);
    FileInfo fi;
    if (book == null) {
      log.v("loadDocument() : book not found in history, looking for location directory");
      FileInfo dir =
          Services.getScanner().findParent(new FileInfo(fileName), Services.getScanner().getRoot());
      if (dir != null) log.v("loadDocument() : parent dir is: " + dir.pathname);
      if (dir == null) log.v("loadDocument() : parent dir is NULL");
      if (dir != null) {
        log.v("loadDocument() : document location found : " + dir);
        fi = dir.findItemByPathName(fileName);
        log.v("loadDocument() : item inside location : " + fi);
      } else {
        /*File tfile = new File(fileName);
        if (tfile.exists())
        */
        log.v("loadDocument() : dir == null, BUT : " + fileName);
        fi = new FileInfo(fileName);
      }
      if (fi == null) {
        log.v("loadDocument() : no file item " + fileName + " found inside " + dir);
        if (errorHandler != null) errorHandler.run();
        return false;
      }
      if (fi.isDirectory) {
        log.v("loadDocument() : is a directory, opening browser");
        mActivity.showBrowser(fi, "");
        return true;
      }
    } else {
      fi = book.getFileInfo();
      log.v("loadDocument() : item from history : " + fi);
    }
    // We'll save the "content" link
    if (fileLink != null) {
      if (fileLink instanceof String)
        if (!StrUtils.isEmptyStr((String) fileLink)) {
          fi.opdsLink = (String) fileLink;
          mActivity.getDB().saveBookInfo(new BookInfo(fi));
          mActivity.getDB().flush();
        }
      if (fileLink instanceof DocumentFile) {
        fi.opdsLink = ((DocumentFile) fileLink).getUri().toString();
        fi.documentFile = (DocumentFile) fileLink;
        mActivity.getDB().saveBookInfo(new BookInfo(fi));
        mActivity.getDB().flush();
      }
    }
    return loadDocument(fi, doneHandler, errorHandler);
  }

  public boolean loadDocumentFromStream(
      InputStream inputStream,
      String contentPath,
      final Runnable doneHandler,
      final Runnable errorHandler) {
    rv.lastSelection = null;
    rv.hyplinkBookmark = null;
    rv.lastSavedToGdBookmark = null;
    rv.skipFallbackWarning = false;
    BackgroundThread.ensureGUI();
    rv.save();
    log.i("loadDocument(" + contentPath + ")");
    if (contentPath == null || inputStream == null) {
      log.v("loadDocument() : no filename or stream specified");
      if (errorHandler != null) errorHandler.run();
      return false;
    }
    FileInfo fi = new FileInfo(contentPath);
    return loadDocumentFromStream(inputStream, fi, doneHandler, errorHandler);
  }

  ReaderCallback readerCallback() {
    return readerCallback;
  }
}
