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

import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.GotoPageDialog;
import org.coolreader.crengine.PositionProperties;
import org.coolreader.crengine.ReaderCommand;
import org.coolreader.utils.StrUtils;

/**
 * Page, position and bookmark navigation: page up/down (with the flip animation and black-page
 * handling), go-to page/position/percent, chapter moves, document edges, bookmark navigation and
 * reading position queries.
 *
 * <p>Phase C2c of the refactoring; ReaderView keeps public delegates for the dialogs and the cloud
 * code that call them directly.
 */
public class PageNavigator {

  private final ReaderView rv;
  private final CoolReader mActivity;

  public PageNavigator(ReaderView rv) {
    this.rv = rv;
    this.mActivity = rv.getActivity();
  }

  public void pageDown(final int param, final Runnable onFinishHandler) {
    boolean eink;
    if (rv.isBookLoaded()) {
      rv.checkCalendarStats();
      final FileInfo fileInfo = rv.mBookInfo.getFileInfo();
      if (fileInfo != null) {
        PositionProperties currpos = rv.doc.getPositionProps(null, true);
        if (null != currpos) {
          fileInfo.lastTimeSaved = System.currentTimeMillis();
          fileInfo.lastPageSet = currpos.pageNumber;
          ReadingStat rs = new ReadingStat();
          rs.pageNumber = currpos.pageNumber;
          rs.pageCount = rv.doc.getPageCount();
          rs.pageSymbolCount =
              StrUtils.getNonEmptyStr(rv.doc.getPageText(false, currpos.pageNumber - 1), true)
                  .length();
          rs.readingBeginTS = fileInfo.lastTimeSaved;
          rs.readingEndTS = 0;
          rs.speedKoef = 0.0;
          fileInfo.stats.add(rs);
          while (fileInfo.stats.size() > 100) fileInfo.stats.remove(0);
          for (ReadingStat rs1 : fileInfo.stats) {
            if ((rs1.pageNumber == rs.pageNumber - 1) && (rs1.readingEndTS == 0)) {
              rs1.readingEndTS = System.currentTimeMillis();
              if (rs1.pageSymbolCount > 0)
                rs1.speedKoef =
                    ((double) (rs1.readingEndTS - rs1.readingBeginTS))
                        / ((double) rs1.pageSymbolCount);
            }
          }
        }
      }
      eink = DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink());
      if (((param == 1) && (!eink) && (rv.pageFlipAnimationMode != ReaderView.PAGE_ANIMATION_NONE)))
        rv.animatePageFlip(1, onFinishHandler);
      else {
        if ((mActivity.getScreenBlackpageInterval() != 0)
            && (rv.curBlackpageInterval >= mActivity.getScreenBlackpageInterval() - 1)) {
          rv.curBlackpageInterval = 0;
          rv.bookView.draw(false, true);
          BackgroundThread.instance()
              .postGUI(
                  () -> {
                    // drawPage();
                    rv.doEngineCommand(ReaderCommand.DCMD_PAGEDOWN, param, onFinishHandler);
                  },
                  rv.blackpageDuration);
        } else {
          if (mActivity.getScreenBlackpageInterval() != 0) rv.curBlackpageInterval++;
          rv.doEngineCommand(ReaderCommand.DCMD_PAGEDOWN, param, onFinishHandler);
        }
      }
    }
    rv.setTimeLeft();
  }

  public void pageUp(final int param, final Runnable onFinishHandler) {
    boolean eink;
    if (rv.isBookLoaded()) {
      eink = DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink());
      if (((param == 1) && (!eink) && (rv.pageFlipAnimationMode != ReaderView.PAGE_ANIMATION_NONE)))
        rv.animatePageFlip(-1, onFinishHandler);
      else {
        if ((mActivity.getScreenBlackpageInterval() != 0)
            && (rv.curBlackpageInterval >= mActivity.getScreenBlackpageInterval() - 1)) {
          rv.curBlackpageInterval = 0;
          rv.bookView.draw(false, true);
          BackgroundThread.instance()
              .postGUI(
                  () -> {
                    // drawPage();
                    rv.doEngineCommand(ReaderCommand.DCMD_PAGEUP, param, onFinishHandler);
                  },
                  rv.blackpageDuration);
        } else {
          if (mActivity.getScreenBlackpageInterval() != 0) rv.curBlackpageInterval++;
          rv.doEngineCommand(ReaderCommand.DCMD_PAGEUP, param, onFinishHandler);
        }
      }
    }
    rv.setTimeLeft();
  }

  private int lastNavBmkIndex = -1;

  public void resetBookmarkNavigation(ReaderCommand cmd) {
    if ((cmd != ReaderCommand.DCMD_NEXT_BOOKMARK) && (cmd != ReaderCommand.DCMD_PREV_BOOKMARK))
      lastNavBmkIndex = -1;
  }

  public void nextBookmark() {
    if (lastNavBmkIndex >= 0) {
      if (lastNavBmkIndex < rv.mBookInfo.getBookmarkCount()) {
        if (lastNavBmkIndex + 1 < rv.mBookInfo.getBookmarkCount()) {
          lastNavBmkIndex++;
        } else lastNavBmkIndex = 0;
        goToBookmark(rv.mBookInfo.getBookmark(lastNavBmkIndex));
      } else lastNavBmkIndex = -1;
    } else {
      Bookmark bmkC = getCurrentPositionBookmark();
      int minP = 999999999;
      for (int i = 0; i < rv.mBookInfo.getBookmarkCount(); i++) {
        if (rv.mBookInfo.getBookmark(i).getPercent() > bmkC.getPercent())
          if (minP > rv.mBookInfo.getBookmark(i).getPercent() - bmkC.getPercent()) {
            minP = rv.mBookInfo.getBookmark(i).getPercent() - bmkC.getPercent();
            lastNavBmkIndex = i;
          }
      }
      if (lastNavBmkIndex >= 0) goToBookmark(rv.mBookInfo.getBookmark(lastNavBmkIndex));
    }
  }

  public void prevBookmark() {
    if (lastNavBmkIndex >= 0) {
      if (lastNavBmkIndex < rv.mBookInfo.getBookmarkCount()) {
        if (lastNavBmkIndex - 1 >= 0) {
          lastNavBmkIndex--;
        } else lastNavBmkIndex = rv.mBookInfo.getBookmarkCount() - 1;
        goToBookmark(rv.mBookInfo.getBookmark(lastNavBmkIndex));
      } else lastNavBmkIndex = -1;
    } else {
      Bookmark bmkC = getCurrentPositionBookmark();
      int minP = 999999999;
      for (int i = 0; i < rv.mBookInfo.getBookmarkCount(); i++) {
        if (bmkC.getPercent() > rv.mBookInfo.getBookmark(i).getPercent())
          if (minP > bmkC.getPercent() - rv.mBookInfo.getBookmark(i).getPercent()) {
            minP = bmkC.getPercent() - rv.mBookInfo.getBookmark(i).getPercent();
            lastNavBmkIndex = i;
          }
      }
      if (lastNavBmkIndex >= 0) goToBookmark(rv.mBookInfo.getBookmark(lastNavBmkIndex));
    }
  }

  public void moveByChapter(final int param, final Runnable onFinishHandler) {
    if (rv.isBookLoaded())
      rv.doEngineCommand(ReaderCommand.DCMD_MOVE_BY_CHAPTER, param, onFinishHandler);
    rv.setTimeLeft();
    rv.drawPage();
  }

  public void moveToDocumentEdge(ReaderCommand cmd, int param) {
    if (cmd == ReaderCommand.DCMD_BEGIN) rv.setTimeLeft();
    if (rv.isBookLoaded()) rv.doEngineCommand(cmd, param);
    rv.setTimeLeft();
  }

  public void goToBookmark(Bookmark bm) {
    BackgroundThread.ensureGUI();
    final String pos = bm.getStartPos();
    rv.mEngine.execute(
        new Task() {
          public void work() {
            BackgroundThread.ensureBackground();
            rv.doc.goToPosition(pos, true);
          }

          public void done() {
            BackgroundThread.ensureGUI();
            rv.drawPage();
          }
        });
  }

  public boolean goToBookmark(final int shortcut) {
    BackgroundThread.ensureGUI();
    if (rv.mBookInfo != null) {
      Bookmark bm = rv.mBookInfo.findShortcutBookmark(shortcut);
      if (bm == null) {
        rv.addBookmark(shortcut);
        return true;
      } else {
        // go to bookmark
        goToBookmark(bm);
        return false;
      }
    }
    return false;
  }

  public void goToPosition(int position) {
    BackgroundThread.ensureGUI();
    rv.doEngineCommand(ReaderCommand.DCMD_GO_POS, position);
  }

  public void goToPage(int pageNumber) {
    BackgroundThread.ensureGUI();
    rv.doEngineCommand(ReaderCommand.DCMD_GO_PAGE, pageNumber - 1);
    rv.setTimeLeft();
  }

  public void goToPercent(final int percent) {
    BackgroundThread.ensureGUI();
    if (percent >= 0 && percent <= 100)
      rv.post(
          new Task() {
            public void work() {
              PositionProperties pos = rv.doc.getPositionProps(null, true);
              if (pos != null && pos.pageCount > 0) {
                int pageNumber = pos.pageCount * percent / 100;
                rv.doCommandFromBackgroundThread(ReaderCommand.DCMD_GO_PAGE, pageNumber);
              }
            }
          });
    rv.setTimeLeft();
  }

  public void showGoToPageDialog(
      final String title,
      final String prompt,
      final boolean isNumberEdit,
      final int minValue,
      final int maxValue,
      final int lastValue,
      final GotoPageDialog.GotoPageHandler handler) {
    BackgroundThread.instance()
        .executeGUI(() -> {
          final GotoPageDialog dlg =
              new GotoPageDialog(
                  mActivity, title, prompt, isNumberEdit, minValue, maxValue, lastValue, handler);
          dlg.show();
        });
  }

  public void showGoToPageDialog() {
    getCurrentPositionProperties((props, positionText) -> {
      if (props == null) return;
      String pos = mActivity.getString(R.string.dlg_goto_current_position) + " " + positionText;
      String prompt = mActivity.getString(R.string.dlg_goto_input_value);
      showGoToPageDialog(
          mActivity.getString(R.string.mi_goto_page),
          pos + "\n" + prompt,
          true,
          1,
          props.pageCount,
          props.pageNumber,
          new GotoPageDialog.GotoPageHandler() {
            int val = 0;

            @Override
            public boolean validate(String s, boolean isPercent) {
              if (isPercent) {
                try {
                  val = Integer.parseInt(s);
                } catch (Exception e) {
                  val = 0;
                }
                return val >= 0;
              } else {
                try {
                  val = Integer.parseInt(s);
                } catch (Exception e) {
                  val = 0;
                }
                return val > 0 && val <= props.pageCount;
              }
            }

            @Override
            public void onOk(String s, boolean isPercent) {
              if (isPercent) {
                if (val >= 0 && val <= 100) goToPercent(val);
              } else goToPage(val);
            }

            @Override
            public void onOkPage(String s) {
              goToPage(val);
            }

            @Override
            public void onCancel() {}
          });
    });
  }

  public void getCurrentPositionProperties(final ReaderView.PositionPropertiesCallback callback) {
    BackgroundThread.instance()
        .postBackground(() -> {
          final Bookmark bmk = (rv.doc != null) ? rv.doc.getCurrentPageBookmarkNoRender() : null;
          final PositionProperties props =
              (bmk != null) ? rv.doc.getPositionProps(bmk.getStartPos(), true) : null;
          BackgroundThread.instance()
              .postBackground(() -> {
                String posText = null;
                if (props != null) {
                  int percent = (int) (10000 * (long) props.y / props.fullHeight);
                  String percentText = "" + (percent / 100) + "." + (percent % 10) + "%";
                  posText =
                      "" + props.pageNumber + " / " + props.pageCount + " (" + percentText + ")";
                }
                callback.onPositionProperties(props, posText);
              });
        });
  }

  public Bookmark getCurrentPositionBookmark() {
    if (!rv.mOpened) return null;
    Bookmark bmk = rv.doc.getCurrentPageBookmarkNoRender();
    if (bmk != null) {
      bmk.setTimeStamp(System.currentTimeMillis());
      bmk.setType(Bookmark.TYPE_LAST_POSITION);
      if (rv.mBookInfo != null) rv.mBookInfo.setLastPosition(bmk);
    }
    return bmk;
  }
}
