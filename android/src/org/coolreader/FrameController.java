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

import android.view.LayoutInflater;
import java.util.ArrayList;
import org.coolreader.crengine.AskSomeValuesDialog;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.BrowserViewLayout;
import org.coolreader.crengine.CRToolBar;
import org.coolreader.crengine.CRToolBar.OnActionHandler;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.FileBrowser;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.ReaderAction;
import org.coolreader.crengine.Services;
import org.coolreader.crengine.Settings;
import org.coolreader.readerview.ReaderView;

/**
 * Switching between the home screen, the reader and the file browser.
 *
 * <p>Phase B4 of the refactoring; CoolReader keeps thin delegates. Lives in the same package as
 * CoolReader, so frame state is shared without getters.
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
    if (null != cr.mBrowser) cr.mBrowser.stopCurrentScan();
    if ((cr.mCurrentFrame != cr.mReaderFrame)
        || (cr.mReaderFrame == null)
        || (DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink()))
        || (!setFrame)) {
      if (setFrame) {
        cr.setCurrentFrame(cr.mHomeFrame);
      }
    } else {
      // this hack (with empty window) was needed for some phone - root window was black
      ArrayList<String[]> vl = new ArrayList<String[]>();
      final AskSomeValuesDialog dlgA = new AskSomeValuesDialog(cr, "", "", vl, results -> {});
      dlgA.show();
      BackgroundThread.instance()
          .postGUI(
              () -> {
                if (dlgA != null)
                  if (dlgA.isShowing()) {
                    dlgA.dismiss();
                  }
                if (setFrame) {
                  cr.setCurrentFrame(cr.mHomeFrame);
                }
              },
              200);
    }
    cr.syncBookmarksOnHome();
  }

  public void runInBrowser(final Runnable task, final boolean dontShowBrowser) {
    cr.waitForCRDBService(() -> {
      if (cr.mBrowserFrame == null) {
        cr.mBrowser =
            new FileBrowser(
                cr,
                Services.getEngine(),
                Services.getScanner(),
                Services.getHistory(),
                cr.settings().getBool(Settings.PROP_APP_FILE_BROWSER_HIDE_EMPTY_GENRES, false));
        cr.mBrowser.setCoverPagesEnabled(
            cr.settings().getBool(ReaderView.PROP_APP_SHOW_COVERPAGES, true));
        cr.mBrowser.setCoverPageFontFace(
            cr.settings().getProperty(ReaderView.PROP_FONT_FACE, DeviceInfo.DEF_FONT_FACE));
        cr.mBrowser.setCoverPageSizeOption(
            cr.settings().getInt(ReaderView.PROP_APP_COVERPAGE_SIZE, 1));
        cr.mBrowser.setSortOrder(cr.settings().getProperty(ReaderView.PROP_APP_BOOK_SORT_ORDER));
        cr.mBrowser.setFileBrowserModeSelected(
            cr.settings().getInt(ReaderView.PROP_APP_FILE_BROWSER_ITEM_TYPE, 1));
        cr.mBrowser.init();

        LayoutInflater inflater = LayoutInflater.from(cr); // activity.getLayoutInflater();

        cr.mBrowserTitleBar = inflater.inflate(R.layout.browser_status_bar, null);
        cr.setBrowserTitle("KnownReader browser window", null);

        cr.mBrowserToolBar =
            new CRToolBar(
                cr,
                ReaderAction.createList(
                    ReaderAction.FILE_BROWSER_UP,
                    ReaderAction.CURRENT_BOOK,
                    ReaderAction.OPTIONS,
                    ReaderAction.FILE_BROWSER_ROOT,
                    ReaderAction.RECENT_BOOKS,
                    ReaderAction.CURRENT_BOOK_DIRECTORY,
                    ReaderAction.OPDS_CATALOGS,
                    ReaderAction.SEARCH,
                    ReaderAction.SCAN_DIRECTORY_RECURSIVE,
                    ReaderAction.FILE_BROWSER_SORT_ORDER,
                    ReaderAction.SAVE_LOGCAT,
                    ReaderAction.EXIT),
                false,
                false,
                true,
                true);
        cr.mBrowserToolBar.setBackgroundResource(R.drawable.ui_status_background_browser_dark);
        cr.mBrowserToolBar.setOnActionHandler(
            new OnActionHandler() {
              @Override
              public boolean onActionSelected(ReaderAction item) {
                switch (item.cmd) {
                  case DCMD_EXIT:
                    //
                    cr.finish();
                    break;
                  case DCMD_FILE_BROWSER_ROOT:
                    cr.showRootWindow();
                    break;
                  case DCMD_FILE_BROWSER_UP:
                    cr.mBrowser.showParentDirectory();
                    break;
                  case DCMD_OPDS_CATALOGS:
                    cr.mBrowser.showOPDSRootDirectory();
                    break;
                  case DCMD_RECENT_BOOKS_LIST:
                    cr.mBrowser.showRecentBooks();
                    break;
                  case DCMD_SEARCH:
                    cr.mBrowser.showFindBookDialog(false, "", null);
                    break;
                  case DCMD_CURRENT_BOOK:
                    cr.showCurrentBook();
                    break;
                  case DCMD_CURRENT_BOOK_DIRECTORY:
                    cr.showCurrentBookDirectory();
                    break;
                  case DCMD_OPTIONS_DIALOG:
                    cr.showBrowserOptionsDialog();
                    break;
                  case DCMD_SCAN_DIRECTORY_RECURSIVE:
                    cr.mBrowser.scanCurrentDirectoryRecursive();
                    break;
                  case DCMD_FILE_BROWSER_SORT_ORDER:
                    cr.mBrowser.showSortOrderMenu();
                    break;
                  case DCMD_SAVE_LOGCAT:
                    cr.createLogcatFile();
                    break;
                  default:
                    // do nothing
                    break;
                }
                return false;
              }
            });
        cr.mBrowserFrame =
            new BrowserViewLayout(cr, cr.mBrowser, cr.mBrowserToolBar, cr.mBrowserTitleBar);
        //					if (getIntent() == null)
        //						cr.mBrowser.showDirectory(Services.getScanner().getDownloadDirectory(), null);
      }
      task.run();
      if (!dontShowBrowser) cr.setCurrentFrame(cr.mBrowserFrame);
    });
  }
}
