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

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.Log;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.PositionProperties;
import org.coolreader.crengine.ReaderCommand;

/**
 * Page-turn animation "Develop": the current page slowly dissolves into the page background and the
 * next page develops from the background. The whole page bitmap is faded, so the letters blend into
 * the same paper colour the background is painted with.
 */
public class FadePageAnimation extends ViewAnimationBase {

  public static final Logger log = L.create("rvfade", Log.VERBOSE);

  private static final int PROGRESS_MAX = 1000;
  private static final int HALF = PROGRESS_MAX / 2;

  private final int startX;
  private final int maxX;
  private final int direction;
  private final Paint paint = new Paint();
  private final boolean crossFade;
  private int progress;
  private int destProgress;

  private BitmapInfo image1;
  private BitmapInfo image2;
  private int page1;
  private int page2;

  FadePageAnimation(ReaderView rv, int startX, int maxX, int direction) {
    this(rv, startX, maxX, direction, false);
  }

  FadePageAnimation(ReaderView rv, int startX, int maxX, int direction, boolean crossFade) {
    super(rv);
    this.crossFade = crossFade;
    this.startX = startX;
    this.maxX = maxX;
    this.direction = direction;
    PositionProperties currPos =
        mReaderView.mCurrentPageInfo == null ? null : mReaderView.mCurrentPageInfo.position;
    if (currPos == null) currPos = mReaderView.doc.getPositionProps(null, false);
    if (currPos == null) return;
    page1 = currPos.pageNumber;
    page2 = currPos.pageNumber + direction;
    if (page2 < 0 || page2 >= currPos.pageCount) {
      mReaderView.currentAnimation = null;
      return;
    }
    image1 = mReaderView.preparePageImage(0);
    image2 = mReaderView.preparePageImage(direction);
    if (image1 == null || image2 == null || page1 == page2) {
      log.v("FadePageAnimation -- cannot start: page image is null or not moved");
      mReaderView.currentAnimation = null;
      return;
    }
    page2 = image2.position.pageNumber;
    mReaderView.currentAnimation = this;
  }

  @Override
  public void update(int x, int y) {
    int delta = direction > 0 ? startX - x : x - startX;
    if (delta <= 0) destProgress = 0;
    else if (delta < maxX) destProgress = delta * PROGRESS_MAX / maxX;
    else destProgress = PROGRESS_MAX;
  }

  @Override
  public void move(int duration, boolean accelerated) {
    if (mReaderView.getPageFlipAnimationSpeedMs() != 0)
      moveTimed(progress, destProgress, duration, accelerated, p -> progress = p);
    progress = destProgress;
    draw();
  }

  @Override
  public void stop(int x, int y) {
    if (mReaderView.currentAnimation == null) return;
    boolean moved = false;
    if (x != -1) {
      int threshold = mReaderView.getActivity().getPalmTipPixels() * 7 / 8;
      if (direction > 0) moved = startX - x > threshold;
      else moved = x - startX > threshold;
      destProgress = moved ? PROGRESS_MAX : 0;
      move(moved ? 300 : 200, false);
    } else {
      moved = true;
    }
    mReaderView.doc.doCommand(
        ReaderCommand.DCMD_GO_PAGE_DONT_SAVE_HISTORY.nativeId, moved ? page2 : page1);
    mReaderView.scheduleSaveCurrentPositionBookmark(mReaderView.getDefSavePositionInterval());
    close();
    mReaderView.preparePageImage(0);
    mReaderView.preparePageImage(direction);
    mReaderView.updateCurrentPositionStatus();
  }

  @Override
  public void animate() {
    if (progress == destProgress) return;
    started = true;
    if (mReaderView.getPageFlipAnimationSpeedMs() == 0) {
      progress = destProgress;
    } else {
      int delta = Math.abs(progress - destProgress);
      int step = (delta + 3) / 4;
      if (step > 250) step = 250;
      if (step < 1) step = 1;
      progress += progress < destProgress ? step : -step;
      if ((progress - destProgress) * (progress < destProgress ? 1 : -1) > 0) progress = destProgress;
    }
    draw();
    if (progress != destProgress) mReaderView.scheduleAnimation();
  }

  @Override
  public void draw(Canvas canvas) {
    // The page bitmaps can be released by the reader while the animation frame is being composed,
    // so take local references and check them right before every draw call.
    Bitmap old = image1 != null ? image1.bitmap : null;
    Bitmap next = image2 != null ? image2.bitmap : null;
    if (old == null || old.isRecycled()) return;
    // Use the page bitmap's own paper colour as the backdrop: drawPageBackground() depends on the
    // texture having been loaded and can leave the canvas black in some modes, which made the text
    // dissolve into a grey/black field instead of the paper.
    int paperColor = 0xFF000000;
    int px = old.getWidth() / 2;
    int py = Math.max(0, old.getHeight() - 3);
    paperColor = 0xFF000000 | old.getPixel(px, py);
    canvas.drawColor(paperColor);
    Rect dst = new Rect(0, 0, canvas.getWidth(), canvas.getHeight());
    paint.setAlpha(255);
    if (crossFade) {
      // Fast develop: the old page stays opaque and the new page is blended on top in one pass,
      // so the old letters dissolve while the new letters appear at the same time.
      canvas.drawBitmap(old, null, dst, paint);
      int alpha = progress * 255 / PROGRESS_MAX;
      if (alpha > 0 && next != null && !next.isRecycled()) {
        paint.setAlpha(alpha);
        canvas.drawBitmap(next, null, dst, paint);
      }
      paint.setAlpha(255);
      return;
    }
    if (progress <= HALF) {
      int alpha = 255 - progress * 255 / HALF;
      if (alpha > 0) {
        paint.setAlpha(alpha);
        canvas.drawBitmap(old, null, dst, paint);
      }
    } else {
      int alpha = (progress - HALF) * 255 / HALF;
      if (alpha > 0 && next != null && !next.isRecycled()) {
        paint.setAlpha(alpha);
        canvas.drawBitmap(next, null, dst, paint);
      }
    }
    paint.setAlpha(255);
  }
}
