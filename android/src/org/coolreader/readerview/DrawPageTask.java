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

import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.DeviceInfo;

public class DrawPageTask extends Task {
  final int id;
  BitmapInfo bi;
  Runnable doneHandler;
  boolean isPartially;
  final ReaderView mReaderView;

  DrawPageTask(ReaderView rv, Runnable doneHandler, boolean isPartially) {
    mReaderView = rv;
    this.id = ++mReaderView.lastDrawTaskId;
    this.doneHandler = doneHandler;
    this.isPartially = isPartially;
    mReaderView.cancelGc();
  }

  public void work() {
    BackgroundThread.ensureBackground();
    if (this.id != mReaderView.lastDrawTaskId) {
      log.d("skipping duplicate drawPage request");
      return;
    }
    mReaderView.nextHiliteId++;
    if (mReaderView.currentAnimation != null) {
      log.d("skipping drawPage request while scroll animation is in progress");
      return;
    }
    log.e("DrawPageTask.work(" + mReaderView.internalDX + "," + mReaderView.internalDY + ")");
    bi = mReaderView.preparePageImage(0);
    if (bi != null) {
      if (DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink())) {
        if (mReaderView.needSwitchMode) {
          mReaderView.toggleScreenUpdateModeMode(false);
          mReaderView.needSwitchMode = false;
        }
        boolean needDraw = true;
        if (!isPartially)
          if (mReaderView.lastCachedBitmap != null)
            if (bi.bitmap.sameAs(mReaderView.lastCachedBitmap)) needDraw = false;
        if (needDraw) {
          mReaderView.lastCachedBitmap = bi.bitmap.copy(bi.bitmap.getConfig(), true);
          BackgroundThread.instance()
              .postGUI(
                  () -> {
                    mReaderView.bookView.draw(isPartially);
                  },
                  0);
        } else log.v("Unnessesary redraw skipped");
      } else
        BackgroundThread.instance()
            .postGUI(
                () -> {
                  mReaderView.bookView.draw(isPartially);
                },
                0);
    }
  }

  @Override
  public void done() {
    BackgroundThread.ensureGUI();
    //			log.d("drawPage : bitmap is ready, invalidating view to draw new bitmap");
    //			if (bi != null) {
    //				setBitmap( bi.bitmap );
    //				invalidate();
    //			}
    //    		if (mOpened)
    // hideProgress();
    if (doneHandler != null) doneHandler.run();
    mReaderView.scheduleGc();
  }

  @Override
  public void fail(Exception e) {
    mReaderView.hideProgress();
  }
}
