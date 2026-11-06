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

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.cloud.CloudAction;
import org.coolreader.cloud.CloudSync;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BookInfo;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.DocView;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.ReaderCommand;
import org.coolreader.crengine.Services;
import org.coolreader.crengine.Settings;
import org.coolreader.db.CRDBService;
import org.coolreader.eink.sony.android.ebookdownloader.SonyBookSelector;
import org.coolreader.userdic.UserDicDlg;
import org.coolreader.utils.FileUtils;
import org.coolreader.utils.StrUtils;

public class LoadDocumentTask extends Task {
  String filename;
  String path;
  byte[] docBuffer;
  Runnable doneHandler;
  Runnable errorHandler;
  String pos;
  int profileNumber;
  boolean disableInternalStyles;
  boolean disableTextAutoformat;

  final ReaderView mReaderView;
  final CoolReader mActivity;

  LoadDocumentTask(
      ReaderView rv,
      BookInfo bookInfo,
      byte[] docBuffer,
      Runnable doneHandler,
      Runnable errorHandler) {
    mReaderView = rv;
    mActivity = rv.getActivity();
    BackgroundThread.ensureGUI();
    mReaderView.mBookInfo = bookInfo;
    mReaderView.skipFallbackWarning = false;
    FileInfo fileInfo = bookInfo.getFileInfo();
    log.v("LoadDocumentTask for " + fileInfo);
    if (fileInfo.getTitle() == null && docBuffer == null) {
      // As a book 'should' have a title, no title means we should
      // retrieve the book metadata from the engine to get the
      // book language.
      // Is it OK to do this here???  Should we use isScanned?
      // Should we use another fileInfo flag or a new flag?
      try {
        mReaderView.mEngine.scanBookProperties(fileInfo);
        if (StrUtils.isEmptyStr(fileInfo.getAuthors()))
          fileInfo =
              FileUtils.getFileProps(
                  fileInfo,
                  new File(fileInfo.getBasePath()),
                  new FileInfo(new File(fileInfo.getBasePath()).getParent()),
                  true);
        if (StrUtils.isEmptyStr(fileInfo.getAuthors()))
          Services.getEngine().scanBookProperties(fileInfo);
      } catch (Exception e) {
        log.v("Error scanning file properties");
      }
    }
    String language = fileInfo.getLanguage();
    log.v("update hyphenation language: " + language + " for " + fileInfo.getTitle());
    this.filename = fileInfo.getPathName();
    this.path = fileInfo.getBasePath();
    this.docBuffer = docBuffer;
    this.doneHandler = doneHandler;
    this.errorHandler = errorHandler;
    // FileInfo fileInfo = new FileInfo(filename);
    disableInternalStyles =
        mReaderView.mBookInfo.getFileInfo().getFlag(FileInfo.DONT_USE_DOCUMENT_STYLES_FLAG);
    // Apply the default only the first time the book is opened. (flags == 0 was used
    // before as "first time", but it is also the value of a book with internal styles
    // enabled, which then got the default re-applied on each opening.)
    FileInfo bookFileInfo = mReaderView.mBookInfo.getFileInfo();
    if (!bookFileInfo.getFlag(FileInfo.DOC_FLAGS_INITIALIZED_FLAG)) {
      if (bookFileInfo.getFlags() == 0) {
        boolean embed = mReaderView.mSettings.getBool(Settings.PROP_EMBEDDED_STYLES_DEF, false);
        disableInternalStyles = !embed;
        bookFileInfo.setFlag(FileInfo.DONT_USE_DOCUMENT_STYLES_FLAG, disableInternalStyles);
      }
      bookFileInfo.setFlag(FileInfo.DOC_FLAGS_INITIALIZED_FLAG, true);
    }
    disableTextAutoformat =
        mReaderView.mBookInfo.getFileInfo().getFlag(FileInfo.DONT_REFLOW_TXT_FILES_FLAG);
    profileNumber = mReaderView.mBookInfo.getFileInfo().getProfileId();
    // Properties oldSettings = new Properties(mSettings);
    // it was decided, than there should not be profile switching, depending on book
    // https://github.com/plotn/coolreader/issues/589
    //		int curProf = mActivity.getCurrentProfile();
    //		if (curProf != profileNumber) {
    //			mReaderView.showCenterPopup(mActivity.getString(R.string.settings_profile) + ":"
    // +profileNumber, -1, false);
    //		}
    //		mActivity.setCurrentProfile(profileNumber);
    //		if (profileNumber == 0) { // if there is no book profile, then set it to current
    //			if (mActivity.getCurrentProfile() != 0)
    //				if (mReaderView.mBookInfo != null && mReaderView.mBookInfo.getFileInfo() != null) {
    //					mReaderView.mBookInfo.getFileInfo().setProfileId(mActivity.getCurrentProfile());
    //					mActivity.getDB().saveBookInfo(mReaderView.mBookInfo);
    //				}
    //		}
    //		log.v("BookProfileNumber : "+ profileNumber);
    Bookmark lastPos = null;
    if (mReaderView.mBookInfo != null) lastPos = mReaderView.mBookInfo.getLastPosition();
    if (lastPos != null) pos = lastPos.getStartPos();
    log.v("LoadDocumentTask : book info " + mReaderView.mBookInfo);
    log.v("LoadDocumentTask : last position = " + pos);
    if (lastPos != null) mReaderView.setTimeElapsed(lastPos.getTimeElapsed());
    // mBitmap = null;
    // showProgress(1000, R.string.progress_loading);
    // draw();
    BackgroundThread.instance().postGUI(() -> mReaderView.bookView.draw(false));
    // init();
    // close existing document
    log.v("LoadDocumentTask : closing current book");
    mReaderView.close();
    // it was decided, than there should not be profile switching, depending on book
    //		final Properties currSettings = new Properties(mReaderView.mSettings);
    //		BackgroundThread.instance().postBackground(() -> {
    //			log.v("LoadDocumentTask : switching current profile");
    //			mReaderView.applySettings(currSettings); //enforce settings reload
    //			log.i("Switching done");
    //		});
  }

  @Override
  public void work() throws IOException {
    BackgroundThread.ensureBackground();
    // Apply the stored settings (page margins, font, etc.) before loading the document: the view
    // may have been created before the settings were read, and settings changes only re-applied
    // them later.
    try {
      mReaderView.applySettings(mActivity.settings());
    } catch (Exception e) {
      log.e("Cannot apply settings before loading document", e);
    }
    // Onyx - to prevent flicker
    mReaderView.toggleScreenUpdateModeMode(true);
    mReaderView.coverPageBytes = null;
    log.i("Loading document " + filename);
    mReaderView.doc.doCommand(
        ReaderCommand.DCMD_SET_INTERNAL_STYLES.nativeId, disableInternalStyles ? 0 : 1);
    mReaderView.doc.doCommand(
        ReaderCommand.DCMD_SET_TEXT_FORMAT.nativeId, disableTextAutoformat ? 0 : 1);
    mReaderView.doc.doCommand(
        ReaderCommand.DCMD_SET_REQUESTED_DOM_VERSION.nativeId,
        mReaderView.mBookInfo.getFileInfo().domVersion);
    if (0 == mReaderView.mBookInfo.getFileInfo().domVersion) {
      mReaderView.doc.doCommand(ReaderCommand.DCMD_SET_RENDER_BLOCK_RENDERING_FLAGS.nativeId, 0);
    } else {
      mReaderView.doc.doCommand(
          ReaderCommand.DCMD_SET_RENDER_BLOCK_RENDERING_FLAGS.nativeId,
          mReaderView.mBookInfo.getFileInfo().blockRenderingFlags);
    }
    boolean success;
    if (null != docBuffer) success = mReaderView.doc.loadDocumentFromBuffer(docBuffer, filename);
    else success = mReaderView.doc.loadDocument(filename);
    if (success) {
      log.v("loadDocumentInternal completed successfully");

      if (mReaderView.surface != null) {
        int sw = mReaderView.surface.getWidth();
        int sh = mReaderView.surface.getHeight();
        if (sw > 300 && sh > 300) {
          mReaderView.internalDX = sw;
          mReaderView.internalDY = sh;
          mReaderView.doc.resize(mReaderView, sw, sh);
        }
      }
      try {
        int total = mReaderView.doc.getPageCount();
        org.coolreader.onyx.OnyxStatistics.onOpen(
            mActivity,
            mReaderView.mBookInfo.getFileInfo(),
            org.coolreader.onyx.OnyxStatistics.pageFromBookmark(
                mReaderView.getCurrentPositionBookmark(), total),
            total);
      } catch (Exception ignored) {
      }
      mReaderView.doc.requestRender();

      // Cover extraction can wait until the first page is drawn: it is only needed
      // for the Nook cover DB and must not delay the initial render.
      log.v("requesting page image, to render");
      if (mReaderView.internalDX == 0 || mReaderView.internalDY == 0) {
        mReaderView.internalDX = mReaderView.surface.getWidth();
        mReaderView.internalDY = mReaderView.surface.getHeight();
        log.d(
            "RESIZE: (1) LoadDocument task: no size defined, resizing using widget size: "
                + mReaderView.internalDX
                + ","
                + mReaderView.internalDY);
        mReaderView.doc.resize(mReaderView, mReaderView.internalDX, mReaderView.internalDY);
        if ((mReaderView.internalDX == 100) && (mReaderView.internalDY == 100))
          BackgroundThread.instance()
              .postGUI(
                  () -> {
                    if (DocView.wasIdleUpdate)
                      if (mReaderView.surface != null)
                        if ((mReaderView.surface.getWidth() != 100)
                            || (mReaderView.surface.getHeight() != 100)) {
                          if (mReaderView.internalDX == 100)
                            mReaderView.internalDX = mReaderView.surface.getWidth();
                          if (mReaderView.internalDY == 100)
                            mReaderView.internalDY = mReaderView.surface.getHeight();
                          mReaderView.doc.resize(
                              mReaderView,
                              mReaderView.surface.getWidth(),
                              mReaderView.surface.getHeight());
                          log.d(
                              "RESIZE (7): additionally resized ("
                                  + mReaderView.internalDX
                                  + ","
                                  + mReaderView.internalDY
                                  + ")");
                        }
                  },
                  1000);
      }
      mReaderView.preparePageImage(0);
      log.v("updating loaded book info");
      mReaderView.updateLoadedBookInfo(null != docBuffer);
      log.i("Document " + filename + " is loaded successfully");
      // A stream-loaded PDF has its last position in the database; the cur_pos file is only the
      // "currently open book" marker written just before loading, so it must not be reported as a
      // recovered position on every open.
      org.coolreader.crengine.FileInfo curFi = mReaderView.mBookInfo.getFileInfo();
      String curName = curFi.getFilename() != null ? curFi.getFilename().toLowerCase() : "";
      String curPath = curFi.pathname != null ? curFi.pathname.toLowerCase() : "";
      boolean skipRecoveryFile =
          (docBuffer != null)
              && ((curFi.format == org.coolreader.crengine.DocumentFormat.PDF)
                  || curName.endsWith(".pdf")
                  || curPath.endsWith(".pdf"));
      if (pos == null && !skipRecoveryFile) {
        Bookmark bmk = mActivity.readCurPosFile(false);
        if (bmk != null) {
          boolean bSameBook = true;
          if (!bmk.bookFile.equals(mReaderView.mBookInfo.getFileInfo().getFilename()))
            bSameBook = false;
          if (!bmk.bookPath.equals(mReaderView.mBookInfo.getFileInfo().pathname)) bSameBook = false;
          if (!StrUtils.isEmptyStr(bmk.bookFileArc))
            if (!bmk.bookFileArc.equals(mReaderView.mBookInfo.getFileInfo().arcname))
              bSameBook = false;
          if (bSameBook) {
            pos = bmk.getStartPos();
            boolean samePage = false;
            try {
              if (mReaderView.doc != null) {
                Bookmark current = mReaderView.doc.getCurrentPageBookmark();
                samePage =
                    current != null
                        && current.getStartPos() != null
                        && current.getStartPos().equals(bmk.getStartPos());
              }
            } catch (Exception ignored) {
            }
            if (!samePage) mActivity.showToast(mActivity.getString(R.string.pos_recovered));
            // Persist the recovered position so the next open finds it in the database and does
            // not show the recovery toast again.
            if (mReaderView.mBookInfo != null) {
              mReaderView.mBookInfo.setLastPosition(bmk);
              final BookInfo recoveredInfo = new BookInfo(mReaderView.mBookInfo);
              mActivity.waitForCRDBService(() -> mActivity.getDB().saveBookInfo(recoveredInfo));
            }
          }
        }
      }
      if (null == docBuffer) {
        // Opened existing file
        log.i("Document " + filename + " is loaded successfully");
        if (pos != null) {
          log.i("Restoring position : " + pos);
          mReaderView.restorePositionBackground(pos, false);
        }
      } else {
        // Opened from memory buffer
        log.i("Stream " + filename + " loaded successfully");
        // restore the last read position and other tasks are
        // performed in the done () function, since we must
        // receive data from the database through callbacks
        // and cannot control the completion of the operation.
      }
      if (pos == null) mReaderView.checkOpenBookStyles(false, true);
      CoolReader.dumpHeapAllocation();
    } else {
      log.e("Error occurred while trying to load document " + filename);
      throw new IOException("Cannot read document");
    }
  }

  @Override
  public void done() {
    BackgroundThread.ensureGUI();
    log.d("LoadDocumentTask, GUI thread is finished successfully");
    if (!Services.isStopped()) {
      if (null == docBuffer) {
        // Opened from existing file
        final BookInfo finalBookInfo = new BookInfo(mReaderView.mBookInfo);
        final long accessElapsed = mReaderView.getTimeElapsed();
        // History and library book info updates do not need the GUI thread.
        BackgroundThread.instance()
            .executeBackground(
                () -> {
                  Services.getHistory().updateBookAccess(finalBookInfo, accessElapsed);
                  mActivity.waitForCRDBService(
                      () -> mActivity.getDB().saveBookInfo(finalBookInfo));
                });
        // Cover page extraction is only needed for the Nook cover database and can be
        // deferred until after the first page has been drawn.
        BackgroundThread.instance()
            .postGUI(
                () -> {
                  if (Services.isStopped()) return;
                  mReaderView.findCoverPage();
                  if (mReaderView.coverPageBytes != null
                      && mReaderView.mBookInfo.getFileInfo() != null
                      && DeviceInfo.EINK_NOOK)
                    mReaderView.updateNookTouchCoverpage(
                        mReaderView.mBookInfo.getFileInfo().getPathName(),
                        mReaderView.coverPageBytes);
                },
                500);
        if (DeviceInfo.EINK_SONY) {
          SonyBookSelector selector = new SonyBookSelector(mActivity);
          long l = selector.getContentId(path);
          if (l != 0) {
            selector.setReadingTime(l);
            selector.requestBookSelection(l);
          }
        }
        mActivity.setLastBook(filename);
      } else {
        // Opened from memory buffer
        // After stream successfully opened, find corresponding file it in DB
        // Now mBookInfo already contains updated data
        if (0 != mReaderView.mBookInfo.getFileInfo().crc32) {
          ArrayList<String> fingerprints = new ArrayList<String>(1);
          String fingerprint = Long.toString(mReaderView.mBookInfo.getFileInfo().crc32);
          fingerprints.add(fingerprint);
          mActivity.waitForCRDBService(() ->
              mActivity
                  .getDB()
                  .findByFingerprints(
                      10,
                      fingerprints,
                      new CRDBService.BookSearchCallback() {

                        @Override
                        public void onBooksSearchBegin() {}

                        @Override
                        public void onBooksFound(ArrayList<FileInfo> fileList) {
                          FileInfo result = null;
                          // TODO: select more recent file
                          //  or may be file with maximum read pos
                          for (FileInfo f : fileList) {
                            if (f.exists()) {
                              result = f;
                              break;
                            }
                          }
                          if (null == result) {
                            // Tier 1, not found or not exist: save stream as file in app private
                            // directory,
                            // At this point, the inputStream has already been fully read to the end
                            // and cannot be reset to its original position.
                            // So, we create a new input stream from docBuffer.
                            ByteArrayInputStream inputStream = new ByteArrayInputStream(docBuffer);
                            BookInfo bi =
                                Services.getDocumentCache()
                                    .saveStream(mReaderView.mBookInfo.getFileInfo(), inputStream);
                            if (null != bi) {
                              mReaderView.mBookInfo = new BookInfo(bi);
                              Services.getHistory()
                                  .updateBookAccess(
                                      mReaderView.mBookInfo, mReaderView.getTimeElapsed());
                              final BookInfo finalBookInfo = new BookInfo(mReaderView.mBookInfo);
                              mActivity.waitForCRDBService(
                                  () -> mActivity.getDB().saveBookInfo(finalBookInfo));
                              mActivity.setLastBook(finalBookInfo.getFileInfo().getPathName());
                            } else {
                              log.e("Failed to save document memory buffer to file!");
                              // Show error? Or something other action?
                              // We cannot throw an exception here so that the fail() function
                              // is called later, since we are in the done() function, not work().
                              // And we cannot move this block of code to the work() function,
                              // since we use callback functions to get information from the
                              // database,
                              // i.e. this block of code is not continuously executing.
                              // Therefore, we leave this exception unhandled.
                              mActivity.showToast(R.string.failed_to_save_memory_stream);
                            }
                            if (inputStream != null) {
                              try {
                                inputStream.close();
                              } catch (IOException e) {
                              }
                            }
                          } else {
                            // Tier 2, found: update mBookInfo, fileInfo, filename, pos
                            mActivity
                                .getDB()
                                .loadBookInfo(
                                    result,
                                    bookInfo -> {
                                      if (null != bookInfo) {
                                        // ok, bookmarks is loaded
                                        mReaderView.mBookInfo = new BookInfo(bookInfo);
                                        FileInfo fileInfo = mReaderView.mBookInfo.getFileInfo();
                                        filename = fileInfo.getPathName();
                                        path =
                                            fileInfo.arcname != null
                                                ? fileInfo.arcname
                                                : fileInfo.pathname;
                                        if (mReaderView.mBookInfo.getLastPosition() != null)
                                          pos =
                                              mReaderView.mBookInfo.getLastPosition().getStartPos();
                                        if (pos != null) {
                                          final String finalPos = pos;
                                          BackgroundThread.instance()
                                              .executeBackground(() -> {
                                                log.i("Restoring position : " + finalPos);
                                                mReaderView.restorePositionBackground(
                                                    finalPos, false);
                                              });
                                        }
                                        Services.getHistory()
                                            .updateBookAccess(
                                                mReaderView.mBookInfo,
                                                mReaderView.getTimeElapsed());
                                        final BookInfo finalBookInfo =
                                            new BookInfo(mReaderView.mBookInfo);
                                        mActivity.waitForCRDBService(
                                            () -> mActivity.getDB().saveBookInfo(finalBookInfo));
                                        mActivity.setLastBook(filename);
                                        if (null != doneHandler) doneHandler.run();
                                      } else {
                                        // Logic error: not found by pathname, but found by
                                        // fingerprint
                                        log.e(
                                            "Failed to load bookmarks for book with fingerprint: "
                                                + fingerprint);
                                        if (null != errorHandler) errorHandler.run();
                                      }
                                    });
                          }
                        }
                      }));
        } else {
          log.e("Invalid CRC32 (0)");
          // See comment above...
        }
      }
      mReaderView.hideProgress();

      mReaderView.selectionModeActive = false;
      mReaderView.selectionModeWasActive = false;
      mReaderView.inspectorModeActive = false;
      // mReaderView.toggleScreenUpdateModeMode(false);

      // mReaderView.drawPage(); //plotn - possibly it is unnesessary - due to new progress. But
      // maybe not - page was empty last time

      mActivity.showReader();
      if (null != doneHandler) doneHandler.run();
      final String booknameF = mReaderView.getBookInfo().getFileInfo().getFilename();

      BackgroundThread.instance()
          .postGUI(
              () -> {
                String bookname = mReaderView.getBookInfo().getFileInfo().getFilename();
                if (bookname.equals(booknameF)) {
                  log.i("Load last rpos from CLOUD");
                  int iSyncVariant3 =
                      mReaderView.mSettings.getInt(Settings.PROP_CLOUD_SYNC_VARIANT, 0);
                  if (iSyncVariant3 != 0) {
                    if (mActivity.mCurrentFrame == mActivity.getmReaderFrame())
                      CloudSync.loadFromJsonInfoFileList(
                          ((CoolReader) mActivity),
                          CloudSync.CLOUD_SAVE_READING_POS,
                          true,
                          iSyncVariant3 == 1,
                          CloudAction.FINDING_LAST_POS,
                          true);
                  }
                }
              },
              5000);

      UserDicDlg.updDicSearchHistoryAll(mActivity);
      mReaderView.mOpened = true;
      // Refresh the user-dictionary panel after the document is loaded: it also highlights the
      // dictionary words on the current page, which was skipped for the first page.
      BackgroundThread.instance()
          .postGUI(
              () -> {
                if (mActivity.getmReaderFrame() != null
                    && mActivity.getmReaderFrame().getUserDicPanel() != null)
                  mActivity.getmReaderFrame().getUserDicPanel().updateUserDicWords();
              },
              1500);
      mReaderView.highlightBookmarks(true);
      mReaderView.saveCurrentBookToOnyxLib();
      // Onyx - to prevent flicker
      mReaderView.drawPage();
      // The bookmarks are highlighted on the engine thread; repaint once more after it has
      // finished, otherwise the first page stays without the stored highlights.
      BackgroundThread.instance().postGUI(mReaderView::drawPage, 1200);
      mReaderView.toggleScreenUpdateModeMode(false);
      // OnyxCover.setCoverPage(mActivity, mReaderView.mBookInfo.getFileInfo());
    }
  }

  public void fail(Exception e) {
    BackgroundThread.ensureGUI();
    mReaderView.close();
    log.v("LoadDocumentTask failed for " + mReaderView.mBookInfo, e);
    final FileInfo finalFileInfo = new FileInfo(mReaderView.mBookInfo.getFileInfo());

    mActivity.waitForCRDBService(() -> {
      if (!Services.isStopped())
        Services.getHistory().removeBookInfo(mActivity.getDB(), finalFileInfo, true, false);
    });
    mReaderView.mBookInfo = null;
    log.d("LoadDocumentTask is finished with exception " + e.getMessage());
    mReaderView.mOpened = false;
    BackgroundThread.instance()
        .executeBackground(() -> {
          mReaderView.doc.createDefaultDocument(
              mActivity.getString(R.string.error),
              mActivity.getString(R.string.error_while_opening, filename));
          mReaderView.doc.requestRender();
          mReaderView.preparePageImage(0);
          mReaderView.drawPage();
        });
    mReaderView.hideProgress();
    mActivity.showToast("Error while loading document");
    if (errorHandler != null) {
      log.e("LoadDocumentTask: Calling error handler");
      errorHandler.run();
    }
    // Onyx - to prevent flicker
    mReaderView.toggleScreenUpdateModeMode(false);
  }
}
