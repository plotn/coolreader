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

import android.graphics.Canvas;
import android.graphics.Rect;
import android.util.Log;
import org.coolreader.CoolReader;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.PositionProperties;
import org.coolreader.crengine.ReaderCommand;

// Scroll mode animation: two page images (image2 continues image1) are stitched together.
// When the page header is shown in scroll mode, only the text area (textTop, textHeight) is
// scrolled,
// page header and top/bottom margins stay in place.
public class ScrollViewAnimation extends ViewAnimationBase {
  int startY;
  int maxY;
  int textTop;
  int textHeight;
  int fullHeight;
  int pointerStartPos;
  int pointerDestPos;
  int pointerCurrPos;
  int minPos;
  int maxPos;
  BitmapInfo image1;
  BitmapInfo image2;

  final CoolReader mActivity;

  public static final Logger log = L.create("rvsva", Log.VERBOSE);
  public static final Logger alog = L.create("rvsva", Log.WARN);

  ScrollViewAnimation(ReaderView rv, int startY, int maxY) {
    super(rv);
    mReaderView = rv;
    mActivity = rv.getActivity();
    this.startY = startY;
    this.maxY = maxY;
    long start = android.os.SystemClock.uptimeMillis();
    log.v("ScrollViewAnimation -- creating: drawing two pages to buffer");
    PositionProperties currPos = mReaderView.doc.getPositionProps(null, false);
    textTop = currPos.scrollTextTop;
    textHeight = currPos.getScrollTextHeight();
    int pos = currPos.y;
    int pos0 = pos - (maxY - startY);
    if (pos0 < 0) pos0 = 0;
    pointerStartPos = pos;
    pointerCurrPos = pos;
    pointerDestPos = startY;
    fullHeight = currPos.fullHeight;
    mReaderView.doc.doCommand(ReaderCommand.DCMD_GO_POS.nativeId, pos0);
    mReaderView.pageWasScrolled = true;
    image1 = mReaderView.preparePageImage(0);
    if (image1 == null) {
      log.v("ScrollViewAnimation -- not started: image is null");
      return;
    }
    // image2 continues the text of image1
    image2 = mReaderView.preparePageImage(textHeight);
    mReaderView.doc.doCommand(ReaderCommand.DCMD_GO_POS.nativeId, pos);
    if (image2 == null) {
      log.v("ScrollViewAnimation -- not started: image is null");
      return;
    }
    // positions, which can be shown using these two images
    minPos = image1.position.y;
    maxPos = Math.min(image1.position.y + textHeight, image2.position.y);
    if (maxPos < minPos) maxPos = minPos;
    long duration = android.os.SystemClock.uptimeMillis() - start;
    log.v("ScrollViewAnimation -- created in " + duration + " millis");
    mReaderView.currentAnimation = this;
  }

  private int clampPos(int pos) {
    if (pos > maxPos) pos = maxPos;
    if (pos < minPos) pos = minPos;
    return pos;
  }

  @Override
  public void stop(int x, int y) {
    if (mReaderView.currentAnimation == null) return;
    // if ( started ) {
    if (y != -1) {
      int delta = startY - y;
      pointerCurrPos = pointerStartPos + delta;
    }
    pointerCurrPos = clampPos(pointerCurrPos);
    pointerDestPos = pointerCurrPos;
    draw();
    mReaderView.doc.doCommand(ReaderCommand.DCMD_GO_POS.nativeId, pointerDestPos);
    // }
    mReaderView.scheduleSaveCurrentPositionBookmark(mReaderView.getDefSavePositionInterval());
    close();
  }

  @Override
  public void move(int duration, boolean accelerated) {
    pointerDestPos = clampPos(pointerDestPos);
    if (mReaderView.getPageFlipAnimationSpeedMs() != 0)
      moveTimed(
          pointerCurrPos, pointerDestPos, duration, accelerated, x -> pointerCurrPos = clampPos(x));
    pointerCurrPos = pointerDestPos;
    draw();
  }

  @Override
  public void update(int x, int y) {
    int delta = startY - y;
    pointerDestPos = clampPos(pointerStartPos + delta);
  }

  @Override
  public void animate() {
    // log.d("animate() is called");
    if (pointerDestPos != pointerCurrPos) {
      if (!started) started = true;
      if (mReaderView.getPageFlipAnimationSpeedMs() == 0) pointerCurrPos = pointerDestPos;
      else {
        int delta = pointerCurrPos - pointerDestPos;
        if (delta < 0) delta = -delta;
        long avgDraw = mReaderView.getAvgAnimationDrawDuration();
        // int maxStep = (int)(maxY * PAGE_ANIMATION_DURATION / avgDraw);
        int maxStep =
            mReaderView.getPageFlipAnimationSpeedMs() > 0
                ? (int) (maxY * 1000 / avgDraw / mReaderView.getPageFlipAnimationSpeedMs())
                : maxY;
        int step;
        if (delta > maxStep * 2) step = maxStep;
        else step = (delta + 3) / 4;
        // int step = delta<3 ? 1 : (delta<5 ? 2 : (delta<10 ? 3 : (delta<15 ? 6 : (delta<25 ? 10 :
        // (delta<50 ? 15 : 30)))));
        if (pointerCurrPos < pointerDestPos) pointerCurrPos += step;
        else pointerCurrPos -= step;
        log.d("animate(" + pointerCurrPos + " => " + pointerDestPos + "  step=" + step + ")");
      }
      // pointerCurrPos = pointerDestPos;
      draw();
      if (pointerDestPos != pointerCurrPos) mReaderView.scheduleAnimation();
    }
  }

  public void draw(Canvas canvas) {
    if (image1 == null || image1.isReleased() || image2 == null || image2.isReleased()) return;
    int w = image1.bitmap.getWidth();
    int fullH = image1.bitmap.getHeight();
    int textBottom = textTop + textHeight;
    // page header and margins are not scrolled: take them from the first image
    if (textTop > 0) {
      Rect rc = new Rect(0, 0, w, textTop);
      mReaderView.drawDimmedBitmap(canvas, image1.bitmap, rc, rc);
    }
    if (textBottom < fullH) {
      Rect rc = new Rect(0, textBottom, w, fullH);
      mReaderView.drawDimmedBitmap(canvas, image1.bitmap, rc, rc);
    }
    // text area: rows of image1 (document rows [image1.y, image1.y + textHeight)), then of image2
    int rowsFromImg1 = image1.position.y + textHeight - pointerCurrPos;
    if (rowsFromImg1 > textHeight) rowsFromImg1 = textHeight;
    if (rowsFromImg1 < 0) rowsFromImg1 = 0;
    int rowsFromImg2 = textHeight - rowsFromImg1;
    if (rowsFromImg1 > 0) {
      Rect src1 = new Rect(0, textBottom - rowsFromImg1, w, textBottom);
      Rect dst1 = new Rect(0, textTop, w, textTop + rowsFromImg1);
      mReaderView.drawDimmedBitmap(canvas, image1.bitmap, src1, dst1);
    }
    if (rowsFromImg2 > 0) {
      // image2 position may be clamped at the end of document, so it does not always start right
      // after image1
      int img2Row = pointerCurrPos + rowsFromImg1 - image2.position.y;
      if (img2Row < 0) img2Row = 0;
      if (img2Row > textHeight - rowsFromImg2) img2Row = textHeight - rowsFromImg2;
      Rect src2 = new Rect(0, textTop + img2Row, w, textTop + img2Row + rowsFromImg2);
      Rect dst2 = new Rect(0, textTop + rowsFromImg1, w, textBottom);
      mReaderView.drawDimmedBitmap(canvas, image2.bitmap, src2, dst2);
    }
  }
}
