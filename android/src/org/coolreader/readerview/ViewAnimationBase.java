package org.coolreader.readerview;

import android.os.SystemClock;

abstract class ViewAnimationBase implements ReaderView.ViewAnimationControl {
  // long startTimeStamp;
  boolean started;

  public boolean isStarted() {
    return started;
  }

  ReaderView mReaderView;

  // don't draw more often than ~120 fps if the surface doesn't throttle us (no vsync wait)
  private static final long MIN_FRAME_MS = 8;

  interface PositionSetter {
    void set(int pos);
  }

  public ViewAnimationBase(ReaderView rv) {
    // startTimeStamp = android.os.SystemClock.uptimeMillis();
    mReaderView = rv;
    mReaderView.cancelGc();
  }

  public void close() {
    mReaderView.animationScheduler.cancel();
    mReaderView.currentAnimation = null;
    mReaderView.scheduleSaveCurrentPositionBookmark(mReaderView.getDefSavePositionInterval());
    mReaderView.lastSavedBookmark = null;
    mReaderView.updateCurrentPositionStatus();

    mReaderView.scheduleGc();
  }

  public void draw() {
    draw(false);
  }

  public void draw(boolean isPartially) {
    //	long startTs = android.os.SystemClock.uptimeMillis();
    mReaderView.drawCallback(this::draw, null, isPartially);
  }

  // Time-based animation from x0 to x1 (final position is not drawn here).
  // Each frame position is computed from the elapsed time plus the expected frame duration,
  // so on a slow device frames are skipped automatically and the animation always takes
  // about `duration` ms, regardless of how accurate the measured average frame time is.
  void moveTimed(int x0, int x1, int duration, boolean accelerated, PositionSetter setter) {
    if (duration <= 0 || (x0 - x1) < 10 && (x0 - x1) > -10) return;
    long frameEstimate = Math.min(mReaderView.getAvgAnimationDrawDuration(), duration / 2);
    long start = SystemClock.uptimeMillis();
    for (; ; ) {
      long frameStart = SystemClock.uptimeMillis();
      long t = frameStart - start + frameEstimate;
      if (t >= duration) break;
      int x = x0 + (int) ((long) (x1 - x0) * t / duration);
      setter.set(accelerated ? ReaderView.accelerate(x0, x1, x) : x);
      draw();
      long frameTime = SystemClock.uptimeMillis() - frameStart;
      if (frameTime < MIN_FRAME_MS) {
        try {
          Thread.sleep(MIN_FRAME_MS - frameTime);
        } catch (InterruptedException e) {
          break;
        }
      }
    }
  }
}
