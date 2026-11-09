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
package org.coolreader.crengine;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.ColorInt;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Random;
import java.util.zip.CRC32;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.db.CRDBService;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

public class CoverpageManager {

  public static final Logger log = L.create("cp");
  HashMap<Integer, Integer> themeColors;

  public CoolReader getmCoolReader() {
    return mCoolReader;
  }

  public void setmCoolReader(CoolReader mCoolReader) {
    this.mCoolReader = mCoolReader;
    isEInk = DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink());
    blackPaint.setColor(Color.BLACK);
  }

  private CoolReader mCoolReader;

  boolean isEInk = false;
  private final Paint blackPaint = new Paint();
  private long blackFlashUntil = 0;

  public static class ImageItem {
    public FileInfo file;
    public int maxWidth;
    public int maxHeight;

    public ImageItem(FileInfo file, int maxWidth, int maxHeight) {
      this.file = file;
      this.maxWidth = maxWidth;
      this.maxHeight = maxHeight;
    }

    public boolean fileMatches(ImageItem item) {
      return file.pathNameEquals(item.file);
    }

    public boolean sizeMatches(ImageItem item) {
      return (maxWidth == item.maxWidth && maxHeight == item.maxHeight)
          || (item.maxHeight <= -1 && item.maxWidth <= -1)
          || (maxHeight <= -1 && maxWidth <= -1);
    }

    public boolean matches(ImageItem item) {
      return fileMatches(item) && sizeMatches(item);
    }

    @Override
    public String toString() {
      return "[" + file + " " + maxWidth + "x" + maxHeight + "]";
    }
  }

  /** Callback on coverpage decoding finish. */
  public interface CoverpageReadyListener {
    void onCoverpagesReady(ArrayList<ImageItem> file);
  }

  public interface CoverpageBitmapReadyListener {
    void onCoverpageReady(ImageItem file, Bitmap bitmap);
  }

  /** Cancel queued tasks for specified files. */
  public void unqueue(Collection<ImageItem> filesToUnqueue) {
    synchronized (LOCK) {
      for (ImageItem file : filesToUnqueue) {
        mCheckFileCacheQueue.remove(file);
        mScanFileQueue.remove(file);
        mReadyQueue.remove(file);
        mCache.unqueue(file);
      }
    }
  }

  /** Set listener for cover page load completion. */
  public void addCoverpageReadyListener(CoverpageReadyListener listener) {
    this.listeners.add(listener);
  }

  /** Set listener for cover page load completion. */
  public void removeCoverpageReadyListener(CoverpageReadyListener listener) {
    this.listeners.remove(listener);
  }

  public boolean setCoverpageSize(int width, int height) {
    synchronized (LOCK) {
      if (maxWidth == width && maxHeight == height) return false;
      // clear();
      maxWidth = width;
      maxHeight = height;
      return true;
    }
  }

  public boolean setFontFace(String face) {
    synchronized (LOCK) {
      clear();
      if (fontFace.equals(face)) return false;
      fontFace = face;
      return true;
    }
  }

  public void setCoverpageData(final CRDBService.LocalBinder db, FileInfo fileInfo, byte[] data) {
    synchronized (LOCK) {
      ImageItem item = new ImageItem(fileInfo, -1, -1);
      unqueue(Collections.singleton(item));
      mCache.remove(item);
      if (db != null) db.saveBookCoverpage(item.file, data);
      coverpageLoaded(item, data);
    }
  }

  /**
   * A cover was produced outside of the normal draw pipeline (for example by the scanner for a
   * PDF). Drop the cached bitmaps and tell the lists to redraw the item.
   */
  public void coverpageGenerated(FileInfo fileInfo) {
    if (fileInfo == null) return;
    synchronized (LOCK) {
      ImageItem probe = new ImageItem(fileInfo, -1, -1);
      mCache.invalidateFile(probe);
      unqueue(Collections.singleton(probe));
    }
    notifyBitmapIsReady(new ImageItem(new FileInfo(fileInfo), maxWidth, maxHeight));
  }

  /** Drops cached bitmaps (all sizes) for the given file. */
  public void invalidate(FileInfo fileInfo) {
    if (fileInfo == null) return;
    synchronized (LOCK) {
      ImageItem probe = new ImageItem(fileInfo, -1, -1);
      mCache.invalidateFile(probe);
      unqueue(Collections.singleton(probe));
    }
  }

  public void clear() {
    log.d("CoverpageManager.clear()");
    synchronized (LOCK) {
      mCache.clear();
      mCheckFileCacheQueue.clear();
      mScanFileQueue.clear();
      mReadyQueue.clear();
    }
  }

  /** Constructor. */
  public CoverpageManager() {}

  /**
   * Returns coverpage drawable for book. Internally it will load coverpage in background.
   *
   * @param book is file to get coverpage for.
   * @return Drawable which can be used to draw coverpage.
   */
  public Drawable getCoverpageDrawableFor(final CRDBService.LocalBinder db, FileInfo book) {
    return new CoverImage(db, new ImageItem(new FileInfo(book), maxWidth, maxHeight));
  }

  /**
   * Returns coverpage drawable for book. Internally it will load coverpage in background.
   *
   * @param book is file to get coverpage for.
   * @param maxWidth is width in pixel of destination image size.
   * @param maxHeight is height in pixel of destination image size.
   * @return Drawable which can be used to draw coverpage.
   */
  public Drawable getCoverpageDrawableFor(
      final CRDBService.LocalBinder db, FileInfo book, int maxWidth, int maxHeight) {
    return new CoverImage(db, new ImageItem(new FileInfo(book), maxWidth, maxHeight));
  }

  private int maxWidth = 110;
  private int maxHeight = 140;
  private String fontFace = "Droid Sans";

  private enum State {
    UNINITIALIZED,
    LOAD_SCHEDULED,
    FILE_CACHE_LOOKUP,
    IMAGE_DRAW_SCHEDULED,
    DRAWING,
    READY,
  }

  // hack for heap size limit
  private static final VMRuntimeHack runtime = new VMRuntimeHack();

  private class BitmapCacheItem {
    private final ImageItem file;
    private Bitmap bitmap;
    private State state = State.UNINITIALIZED;

    public BitmapCacheItem(ImageItem file) {
      this.file = file;
    }

    private boolean canUnqueue() {
      switch (state) {
        case FILE_CACHE_LOOKUP:
        case LOAD_SCHEDULED:
        case UNINITIALIZED:
          return true;
        default:
          return false;
      }
    }

    private void setBitmap(Bitmap bmp) {
      if (bitmap != null) removed();
      bitmap = bmp;
      if (bitmap != null) {
        int bytes = bitmap.getRowBytes() * bitmap.getHeight();
        runtime.trackFree(bytes); // hack for heap size limit
      }
    }

    private void removed() {
      if (bitmap != null) {
        int bytes = bitmap.getRowBytes() * bitmap.getHeight();
        runtime.trackAlloc(bytes); // hack for heap size limit
        bitmap.recycle();
        bitmap = null;
      }
    }

    @Override
    protected void finalize() throws Throwable {
      // don't forget to free resource
      removed();
      super.finalize();
    }
  }

  private class BitmapCache {
    public BitmapCache(int maxSize) {
      this.maxSize = maxSize;
    }

    private final ArrayList<BitmapCacheItem> list = new ArrayList<BitmapCacheItem>();
    private final int maxSize;

    private int find(ImageItem file) {
      for (int i = 0; i < list.size(); i++) {
        BitmapCacheItem item = list.get(i);
        if (item.file.matches(file)) return i;
      }
      return -1;
    }

    private void moveOnTop(int index) {
      if (index >= list.size() - 1) return;
      BitmapCacheItem item = list.get(index);
      list.remove(index);
      list.add(item);
    }

    private void checkMaxSize() {
      int itemsToRemove = list.size() - maxSize;
      for (int i = itemsToRemove - 1; i >= 0; i--) {
        BitmapCacheItem item = list.get(i);
        list.remove(i);
        item.removed();
      }
    }

  public void clear() {
      for (BitmapCacheItem item : list) {
        if (item.bitmap != null) item.removed();
      }
      list.clear();
    }

    public BitmapCacheItem getItem(ImageItem file) {
      int index = find(file);
      if (index < 0) return null;
      BitmapCacheItem item = list.get(index);
      moveOnTop(index);
      return item;
    }

    public BitmapCacheItem addItem(ImageItem file) {
      BitmapCacheItem item = new BitmapCacheItem(file);
      list.add(item);
      checkMaxSize();
      return item;
    }

    public void unqueue(ImageItem file) {
      int index = find(file);
      if (index < 0) return;
      BitmapCacheItem item = list.get(index);
      if (item.canUnqueue()) {
        list.remove(index);
        item.removed();
      }
    }

    public void invalidateFile(ImageItem probe) {
      for (int i = list.size() - 1; i >= 0; i--) {
        BitmapCacheItem item = list.get(i);
        if (item.file.fileMatches(probe)) {
          list.remove(i);
          item.removed();
        }
      }
    }

    public void remove(ImageItem file) {
      int index = find(file);
      if (index < 0) return;
      BitmapCacheItem item = list.get(index);
      list.remove(index);
      item.removed();
    }

    public Bitmap getBitmap(ImageItem file) {
      synchronized (LOCK) {
        BitmapCacheItem item = getItem(file);
        if (item == null || item.bitmap == null || item.bitmap.isRecycled()) return null;
        return item.bitmap;
      }
    }
  }

  private final BitmapCache mCache = new BitmapCache(32);

  private FileInfoQueue mCheckFileCacheQueue = new FileInfoQueue();
  private FileInfoQueue mScanFileQueue = new FileInfoQueue();
  private FileInfoQueue mReadyQueue = new FileInfoQueue();

  private static class FileInfoQueue {
    ArrayList<ImageItem> list = new ArrayList<>();

    public int indexOf(ImageItem file) {
      for (int i = list.size() - 1; i >= 0; i--) {
        if (file.matches(list.get(i))) {
          return i;
        }
      }
      return -1;
    }

    public void remove(ImageItem file) {
      int index = indexOf(file);
      if (index >= 0) list.remove(index);
    }

    public void moveOnTop(ImageItem file) {
      int index = indexOf(file);
      if (index == 0) return;
      moveOnTop(index);
    }

    public void moveOnTop(int index) {
      ImageItem item = list.get(index);
      list.remove(index);
      list.add(0, item);
    }

    public boolean empty() {
      return list.size() == 0;
    }

    public void add(ImageItem file) {
      int index = indexOf(file);
      if (index >= 0) return;
      list.add(file);
    }

  public void clear() {
      list.clear();
    }

    public boolean addOnTop(ImageItem file) {
      int index = indexOf(file);
      if (index >= 0) {
        if (index > 0) moveOnTop(index);
        return false;
      }
      list.add(0, file);
      return true;
    }

    public ImageItem next() {
      if (list.size() == 0) return null;
      ImageItem item = list.get(0);
      list.remove(0);
      return item;
    }
  }

  private final Object LOCK = new Object();

  private Runnable lastCheckCacheTask = null;
  private Runnable lastScanFileTask = null;

  private BitmapCacheItem setItemState(ImageItem file, State state) {
    synchronized (LOCK) {
      BitmapCacheItem item = mCache.getItem(file);
      if (item == null) item = mCache.addItem(file);
      item.state = state;
      return item;
    }
  }

  private static final int COVERPAGE_UPDATE_DELAY =
      DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink()) ? 1000 : 100;
  private static final int COVERPAGE_MAX_UPDATE_DELAY =
      DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink()) ? 3000 : 300;
  private Runnable lastReadyNotifyTask;
  private long firstReadyTimestamp;

  private void notifyBitmapIsReady(final ImageItem file) {
    log.v("notifyBitmapIsReady " + file);
    synchronized (LOCK) {
      if (mReadyQueue.empty()) firstReadyTimestamp = Utils.timeStamp();
      mReadyQueue.add(file);
      // log.v("added file to queue");
    }
    Runnable task =
        () -> {
          //				if (lastReadyNotifyTask != this && Utils.timeInterval(firstReadyTimestamp) <
          // COVERPAGE_MAX_UPDATE_DELAY) {
          //					log.v("skipping update, " + Utils.timeInterval(firstReadyTimestamp));
          //					return;
          //				}
          // log.v("task is started");
          ArrayList<ImageItem> list = new ArrayList<>();
          synchronized (LOCK) {
            // log.v("LOCK 2 entered");
            for (; ; ) {
              ImageItem f = mReadyQueue.next();
              if (f == null) break;
              list.add(f);
            }
            mReadyQueue.clear();
            // log.v("filled list");
            if (list.size() > 0) log.v("ready coverpages: " + list.size());
          }
          if (list.size() > 0) {
            // log.v("list is not empty");
            // log.v("listeners count = " + listeners.size());
            for (CoverpageReadyListener listener : listeners) listener.onCoverpagesReady(list);
            firstReadyTimestamp = Utils.timeStamp();
          }
        };
    lastReadyNotifyTask = task;
    BackgroundThread.instance().postGUI(task, COVERPAGE_UPDATE_DELAY);
  }

  private void draw(ImageItem file, byte[] data) {
    BitmapCacheItem item;
    synchronized (LOCK) {
      item = mCache.getItem(file);
      if (item == null) return;
      if (item.state == State.DRAWING || item.state == State.READY) return;
      item.state = State.DRAWING;
    }
    Bitmap bmp = drawCoverpage(data, file);
    if (bmp != null) {
      // successfully decoded
      log.v("coverpage is decoded for " + file);
      item.setBitmap(bmp);
      item.state = State.READY;
      notifyBitmapIsReady(file);
    }
  }

  private void coverpageLoaded(final ImageItem file, final byte[] data) {
    log.v("coverpage data is loaded for " + file);
    setItemState(file, State.IMAGE_DRAW_SCHEDULED);
    BackgroundThread.instance().postBackground(() -> draw(file, data));
  }

  private void scheduleCheckCache(final CRDBService.LocalBinder db) {
    // cache lookup
    lastCheckCacheTask =
        new Runnable() {
          @Override
          public void run() {
            ImageItem file = null;
            synchronized (LOCK) {
              if (lastCheckCacheTask == this) {
                file = mCheckFileCacheQueue.next();
              }
            }
            if (file != null) {
              final ImageItem request = file;
              db.loadBookCoverpage(
                  file.file,
                  (fileInfo, data) -> {
                    if (data == null) {
                      log.v("cover not found in DB for " + fileInfo + ", scheduling scan");
                      mScanFileQueue.addOnTop(request);
                      scheduleScanFile(db);
                    } else {
                      coverpageLoaded(request, data);
                    }
                  });
              scheduleCheckCache(db);
            }
          }
        };
    BackgroundThread.instance().postGUI(lastCheckCacheTask);
  }

  private void scheduleScanFile(final CRDBService.LocalBinder db) {
    // file scan
    lastScanFileTask =
        new Runnable() {
          @Override
          public void run() {
            ImageItem file = null;
            synchronized (LOCK) {
              if (lastScanFileTask == this) {
                file = mScanFileQueue.next();
              }
            }
            if (file != null) {
              final ImageItem fileInfo = file;
              // try to download image
              if ((fileInfo.file.getPathName().startsWith("@"))
                  && ((fileInfo.file.links.size() > 0)
                      || (!StrUtils.isEmptyStr(fileInfo.file.cover_href))
                      || (!StrUtils.isEmptyStr(fileInfo.file.cover_href2)))) {
                if ((!StrUtils.isEmptyStr(fileInfo.file.cover_href))
                    || (!StrUtils.isEmptyStr(fileInfo.file.cover_href2))) {
                  if (!StrUtils.isEmptyStr(fileInfo.file.cover_href))
                    new DownloadImageTask(
                            bmp -> {
                              if (bmp != null) {
                                byte[] bytes = Utils.bitmapToPNG(bmp);
                                // db.saveBookCoverpage(fileInfo.file, bytes);
                                coverpageLoaded(fileInfo, bytes);
                              } else coverpageLoaded(fileInfo, new byte[] {});
                            })
                        .execute(fileInfo.file.cover_href);
                  if (!StrUtils.isEmptyStr(fileInfo.file.cover_href2))
                    new DownloadImageTask(
                            bmp -> {
                              if (bmp != null) {
                                byte[] bytes = Utils.bitmapToPNG(bmp);
                                // db.saveBookCoverpage(fileInfo.file, bytes);
                                coverpageLoaded(fileInfo, bytes);
                              } else coverpageLoaded(fileInfo, new byte[] {});
                            })
                        .execute(fileInfo.file.cover_href2);
                } else
                  for (OPDSUtil.LinkInfo link : fileInfo.file.links) {
                    if (link.type.contains("image")) {
                      new DownloadImageTask(
                              bmp -> {
                                if (bmp != null) {
                                  byte[] bytes = Utils.bitmapToPNG(bmp);
                                  // db.saveBookCoverpage(fileInfo.file, bytes);
                                  coverpageLoaded(fileInfo, bytes);
                                } else coverpageLoaded(fileInfo, new byte[] {});
                              })
                          .execute(link.href);
                      break;
                    }
                  }
              } else if (fileInfo.file.format.canParseCoverpages) {
                BackgroundThread.instance()
                    .postBackground(() -> {
                      byte[] data = Services.getEngine().scanBookCover(fileInfo.file.getPathName());
                      if (data == null) data = new byte[] {};
                      if (fileInfo.file.format.needCoverPageCaching())
                        db.saveBookCoverpage(fileInfo.file, data);
                      coverpageLoaded(fileInfo, data);
                    });
              } else {
                coverpageLoaded(fileInfo, new byte[] {});
              }
              scheduleScanFile(db);
            }
          }
        };
    BackgroundThread.instance().postGUI(lastScanFileTask);
  }

  private void queueForDrawing(final CRDBService.LocalBinder db, ImageItem file) {
    synchronized (LOCK) {
      if (file == null || file.file == null) return;
      boolean isCloud =
          ((file.file.getPathName().startsWith("@"))
              && ((file.file.links.size() > 0)
                  || (!StrUtils.isEmptyStr(file.file.cover_href))
                  || (!StrUtils.isEmptyStr(file.file.cover_href2))));
      if ((!isCloud) && (file.file.format == null)) return;
      BitmapCacheItem item = mCache.getItem(file);
      if (item != null && (item.state == State.READY || item.state == State.DRAWING)) return;
      boolean needCaching = false;
      if (file.file.format != null) needCaching = file.file.format.needCoverPageCaching();
      if (needCaching) {
        if (mCheckFileCacheQueue.addOnTop(file)) {
          log.v("Scheduled coverpage DB lookup for " + file);
          scheduleCheckCache(db);
        }
      } else {
        if (mScanFileQueue.addOnTop(file)) {
          log.v("Scheduled coverpage filescan for " + file);
          scheduleScanFile(db);
        }
      }
    }
  }

  public abstract static class CoverImageBase extends Drawable {
    protected ImageItem book;

    public CoverImageBase(ImageItem book) {
      this.book = book;
    }
  }

  private class CoverImage extends CoverImageBase {

    Paint defPaint;
    final CRDBService.LocalBinder db;
    static final int alphaLevels = 16;
    static final int shadowSizePercent = 6;
    static final int minAlpha = 40;
    static final int maxAlpha = 180;
    final Paint[] shadowPaints = new Paint[alphaLevels + 1];

    public CoverImage(final CRDBService.LocalBinder db, ImageItem book) {
      super(book);
      this.db = db;
      defPaint = new Paint();
      defPaint.setColor(0xFF000000);
      defPaint.setFilterBitmap(true);
      for (int i = 0; i <= alphaLevels; i++) {
        int alpha = (maxAlpha - minAlpha) * i / alphaLevels + minAlpha;
        shadowPaints[i] = new Paint();
        shadowPaints[i].setColor((alpha << 24) | 0x101010);
      }
    }

    public void drawShadow(Canvas canvas, Rect bookRect, Rect shadowRect) {
      int d = shadowRect.bottom - bookRect.bottom;
      if (d <= 0) return;
      Rect l = new Rect(shadowRect);
      Rect r = new Rect(shadowRect);
      Rect t = new Rect(shadowRect);
      Rect b = new Rect(shadowRect);
      for (int i = 0; i < d; i++) {
        shadowRect.left++;
        shadowRect.right--;
        shadowRect.top++;
        shadowRect.bottom--;
        if (shadowRect.bottom < bookRect.bottom || shadowRect.right < bookRect.right) break;
        l.set(shadowRect);
        l.top = bookRect.bottom;
        l.right = l.left + 1;
        t.set(shadowRect);
        t.left = bookRect.right;
        t.right--;
        t.bottom = t.top + 1;
        r.set(shadowRect);
        r.left = r.right - 1;
        b.set(shadowRect);
        b.top = b.bottom - 1;
        b.left++;
        b.right--;
        int index = i * alphaLevels / d;
        Paint paint = shadowPaints[index];
        if (!l.isEmpty()) canvas.drawRect(l, paint);
        if (!r.isEmpty()) canvas.drawRect(r, paint);
        if (!t.isEmpty()) canvas.drawRect(t, paint);
        if (!b.isEmpty()) canvas.drawRect(b, paint);
      }
    }

    @ColorInt
    int darkenColor(@ColorInt int color) {
      float[] hsv = new float[3];
      Color.colorToHSV(color, hsv);
      hsv[2] *= 0.7f;
      return Color.HSVToColor(hsv);
    }

    public void drawMarkers(Canvas canvas, Rect bookRect, ImageItem book) {
      themeColors = Utils.getThemeColors(getmCoolReader(), isEInk);
      int colorBlue = themeColors.get(R.attr.colorThemeBlue);
      int colorGreen = themeColors.get(R.attr.colorThemeGreen);
      int colorGray = themeColors.get(R.attr.colorThemeGray);
      int diff = bookRect.right - bookRect.left;
      int diff5 = (int) ((double) diff / 5.0D);
      Paint paint = new Paint();
      paint.setStrokeWidth(1);
      Paint paintBlack = new Paint();
      paint.setStrokeWidth(1);
      int t = 0;
      if (book.file.getReadingState() == FileInfo.STATE_READING) {
        paint.setColor(colorGreen);
        paintBlack.setColor(darkenColor(colorGreen));
        for (int i = diff5; i > 0; i--) {
          Rect l =
              new Rect(bookRect.left, bookRect.top + t, bookRect.left + i, bookRect.top + t + 2);
          canvas.drawRect(l, paint);
          Rect lFrame =
              new Rect(
                  bookRect.left + i, bookRect.top + t, bookRect.left + i + 1, bookRect.top + t + 2);
          canvas.drawRect(lFrame, paintBlack);
          t++;
        }
      } else if (book.file.getReadingState() == FileInfo.STATE_TO_READ) {
        paint.setColor(colorBlue);
        paintBlack.setColor(darkenColor(colorBlue));
        for (int i = 2; i < diff5 + 2; i++) {
          int half = diff5 / 2;
          Rect l;
          Rect lFrame1;
          Rect lFrame2;
          if (i < half) {
            l =
                new Rect(
                    bookRect.left + half - i,
                    bookRect.top + t,
                    bookRect.left + half + i,
                    bookRect.top + t + 1);
            lFrame1 =
                new Rect(
                    bookRect.left + half - i - 2,
                    bookRect.top + t,
                    bookRect.left + half - i,
                    bookRect.top + t + 1);
            lFrame2 =
                new Rect(
                    bookRect.left + half + i,
                    bookRect.top + t,
                    bookRect.left + half + i + 2,
                    bookRect.top + t + 1);
          } else {
            l =
                new Rect(
                    bookRect.left + half - (diff5 - i),
                    bookRect.top + t,
                    bookRect.left + half + (diff5 - i),
                    bookRect.top + t + 1);
            lFrame1 =
                new Rect(
                    bookRect.left + half - (diff5 - i) - 2,
                    bookRect.top + t,
                    bookRect.left + half - (diff5 - i),
                    bookRect.top + t + 1);
            lFrame2 =
                new Rect(
                    bookRect.left + half + (diff5 - i),
                    bookRect.top + t,
                    bookRect.left + half + (diff5 - i) + 2,
                    bookRect.top + t + 1);
          }
          canvas.drawRect(l, paint);
          canvas.drawRect(lFrame1, paintBlack);
          canvas.drawRect(lFrame2, paintBlack);
          t++;
        }
      } else if (book.file.getReadingState() == FileInfo.STATE_FINISHED) {
        paint.setColor(colorGray);
        paintBlack.setColor(darkenColor(colorGray));
        for (int i = diff5; i >= 0; i--) {
          Rect l =
              new Rect(
                  bookRect.left, bookRect.top + t, bookRect.left + diff5, bookRect.top + t + 1);
          Rect lFrame =
              new Rect(
                  bookRect.left + diff5,
                  bookRect.top + t,
                  bookRect.left + diff5 + 2,
                  bookRect.top + t + 1);
          canvas.drawRect(lFrame, paintBlack);
          canvas.drawRect(l, paint);
          t++;
        }
        Rect l =
            new Rect(bookRect.left, bookRect.top + t, bookRect.left + diff5, bookRect.top + t + 2);
        canvas.drawRect(l, paintBlack);
      }
    }

    boolean checkShadowSize(int bookSize, int shadowSize) {
      if (bookSize < 10) return false;
      int p = 100 * shadowSize / bookSize;
      if (p >= 0 && p >= shadowSizePercent - 2 && p <= shadowSizePercent + 2) return true;
      return false;
    }

    @Override
    public void draw(Canvas canvas) {
      try {
        private boolean startBlackFlash(Canvas canvas, Rect rc) {
          if (!isEInk) return false;
          long now = android.os.SystemClock.uptimeMillis();
          if (blackFlashUntil == 0) {
            blackFlashUntil = now + 200;
            canvas.drawRect(rc, blackPaint);
            BackgroundThread.instance().postGUI(this::invalidateSelf, 200);
            return true;
          }
          if (now < blackFlashUntil) {
            canvas.drawRect(rc, blackPaint);
            return true;
          }
          return false;
        }

        Rect fullrc = getBounds();
        if (fullrc.width() < 5 || fullrc.height() < 5) return;
        int w = book.maxWidth;
        int h = book.maxHeight;
        int shadowW = fullrc.width() - w;
        int shadowH = fullrc.height() - h;
        if (!checkShadowSize(w, shadowW) || !checkShadowSize(h, shadowH)) {
          w = fullrc.width() * 100 / (100 + shadowSizePercent);
          h = fullrc.height() * 100 / (100 + shadowSizePercent);
          shadowW = fullrc.width() - w;
          shadowH = fullrc.height() - h;
        }
        Rect rc =
            new Rect(fullrc.left, fullrc.top, fullrc.right - shadowW, fullrc.bottom - shadowH);
        synchronized (mCache) {
          boolean isCustomCover = false;
          final String sBookFName = book.file.getFilename();
          CRC32 crc = new CRC32();
          crc.update(sBookFName.getBytes());
          final String sFName = crc.getValue() + "_cover.png";
          String sDir = "";
          ArrayList<String> tDirs =
              Engine.getDataDirsExt(Engine.DataDirType.CustomCoversDirs, true);
          if (tDirs.size() > 0) sDir = tDirs.get(0);
          if (!StrUtils.isEmptyStr(sDir))
            if ((!sDir.endsWith("/")) && (!sDir.endsWith("\\"))) sDir = sDir + "/";
          if (!StrUtils.isEmptyStr(sDir)) {
            // getmCoolReader().showToast(sDir + sFName);
            try {
              File f = new File(sDir + sFName);
              if (f.exists()) {
                log.d("Image for " + book + " is custom, drawing...");
                Bitmap bitmap = BitmapFactory.decodeFile(sDir + sFName);
                Rect dst = getBestCoverSize(rc, bitmap.getWidth(), bitmap.getHeight());
                log.d("Image for " + book + " is custom, drawing...");
                Paint p = new Paint();
                p.setColor(getDominantColor(bitmap));
                canvas.drawRect(rc, p);
                if (startBlackFlash(canvas, rc)) return;
                try {
                  canvas.drawBitmap(bitmap, null, dst, defPaint);
                } catch (Exception ignored) {
                  log.e("Exception thrown while drawing coverpage");
                  // Remove broken bitmap from cache
                  mCache.remove(book);
                }
                if (shadowSizePercent > 0) {
                  Rect shadowRect =
                      new Rect(
                          rc.left + shadowW,
                          rc.top + shadowH,
                          rc.right + shadowW,
                          rc.bottom + shadowW);
                  drawShadow(canvas, rc, shadowRect);
                  drawMarkers(canvas, rc, book);
                }
                isCustomCover = true;
                return;
              }
            } catch (Exception e) {

            }
          }
          if (!isCustomCover) {
            Bitmap bitmap = mCache.getBitmap(book);
            boolean isDefCover = false;
            if (bitmap != null) {
              Bitmap emptyBitmap =
                  Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), bitmap.getConfig());
              emptyBitmap.eraseColor(Color.rgb(0, 0, 0));
              if (bitmap.sameAs(emptyBitmap)) isDefCover = true;
            }
            if ((bitmap != null) && (!isDefCover)) {
              log.d("Image for " + book + " is found in cache, drawing...");
              Rect dst = getBestCoverSize(rc, bitmap.getWidth(), bitmap.getHeight());
              if (startBlackFlash(canvas, rc)) return;
              try {
                canvas.drawBitmap(bitmap, null, dst, defPaint);
              } catch (Exception ignored) {
                log.e("Exception thrown while drawing coverpage");
                // Remove broken bitmap from cache
                mCache.remove(book);
              }
              if (shadowSizePercent > 0) {
                Rect shadowRect =
                    new Rect(
                        rc.left + shadowW,
                        rc.top + shadowH,
                        rc.right + shadowW,
                        rc.bottom + shadowW);
                drawShadow(canvas, rc, shadowRect);
                drawMarkers(canvas, rc, book);
              }
              return;
            } else {
              log.d("Image for " + book + " is not found in cache, drawing...");
              Bitmap
                  bmp; // = ((BitmapDrawable)
                       // CoverpageManager.this.getmCoolReader().getApplicationContext().getResources()
              // .getDrawable(
              //		Utils.resolveResourceIdByAttr(getmCoolReader(), R.attr.attr_icons8_book_2,
              // R.drawable.icons8_book_2)
              // R.drawable.icons8_book_2
              // )).getBitmap();
              String sTitle = "";
              String sAuthors = "";
              if (book.file != null) {
                sTitle = StrUtils.getNonEmptyStr(book.file.title, true);
                sAuthors = StrUtils.getNonEmptyStr(book.file.authors, true).replace("\\|", "\n");
                if (StrUtils.isEmptyStr(sTitle))
                  sTitle = StrUtils.stripExtension(book.file.getFilename());
              }
              bmp = getBookCoverWithTitleBitmap(sTitle, sAuthors, rc.width(), rc.height());
              canvas.drawBitmap(bmp, null, rc, defPaint);
              drawMarkers(canvas, rc, book);
            }
          }
        }
        log.d("Image for " + book + " is not found in cache, scheduling generation...");
        queueForDrawing(db, book);
        // if (h * bestWidth / bestHeight > w)
        // canvas.drawRect(rc, defPaint);
      } catch (Exception e) {
        log.e("exception in draw", e);
      }
    }

    @Override
    public int getIntrinsicHeight() {
      return book.maxHeight * (100 + shadowSizePercent) / 100;
    }

    @Override
    public int getIntrinsicWidth() {
      return book.maxWidth * (100 + shadowSizePercent) / 100;
    }

    @Override
    public int getOpacity() {
      return PixelFormat.TRANSPARENT; // part of pixels are transparent
    }

    @Override
    public void setAlpha(int alpha) {
      // ignore, not supported
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
      // ignore, not supported
    }
  }

  public void drawCoverpageFor(
      final CRDBService.LocalBinder db,
      final FileInfo file,
      final Bitmap buffer,
      boolean respectAspectRatio,
      final CoverpageBitmapReadyListener callback) {
    db.loadBookCoverpage(
        file,
        (fileInfo, data) ->
            BackgroundThread.instance()
                .postBackground(() -> {
                  byte[] imageData = data;
                  boolean bCan = false;
                  if (file.format != null) bCan = file.format.canParseCoverpages;
                  if (data == null && bCan) {
                    imageData = Services.getEngine().scanBookCover(file.getPathName());
                    if (imageData == null) imageData = new byte[] {};
                    if (file.format.needCoverPageCaching()) db.saveBookCoverpage(file, imageData);
                  }
                  Services.getEngine()
                      .drawBookCover(
                          buffer,
                          imageData,
                          respectAspectRatio,
                          fontFace,
                          file.getTitleOrFileName(),
                          file.getAuthors(),
                          file.series,
                          file.seriesNumber,
                          DeviceInfo.isBlackAndWhiteEinkScreen(BaseActivity.getScreenTypeForce())
                              ? 4
                              : 16);
                  stretchContrastForEink(buffer);
                  BackgroundThread.instance()
                      .postGUI(() -> {
                        boolean isCustomCover = false;
                        final String sBookFName =
                            StrUtils.getNonEmptyStr(file.getFilename(), false);
                        CRC32 crc = new CRC32();
                        crc.update(sBookFName.getBytes());
                        final String sFName = crc.getValue() + "_cover.png";
                        String sDir = "";
                        ArrayList<String> tDirs =
                            Engine.getDataDirsExt(Engine.DataDirType.CustomCoversDirs, true);
                        if (tDirs.size() > 0) sDir = tDirs.get(0);
                        if (!StrUtils.isEmptyStr(sDir))
                          if ((!sDir.endsWith("/")) && (!sDir.endsWith("\\"))) sDir = sDir + "/";
                        ImageItem item = null;
                        if (!StrUtils.isEmptyStr(sDir)) {
                          // getmCoolReader().showToast(sDir + sFName);
                          try {
                            File f = new File(sDir + sFName);
                            if (f.exists()) {
                              Bitmap bmp = BitmapFactory.decodeFile(sDir + sFName);
                              Bitmap resizedbitmap =
                                  Bitmap.createScaledBitmap(
                                      bmp, buffer.getWidth(), buffer.getHeight(), true);
                              isCustomCover = true;
                              item =
                                  new ImageItem(
                                      file, resizedbitmap.getWidth(), resizedbitmap.getHeight());
                              callback.onCoverpageReady(item, resizedbitmap);
                            }
                          } catch (Exception e) {
                            Log.e("cpm", e.getMessage());
                          }
                        }
                        if (!isCustomCover) {
                          boolean isDefCover = false;
                          if (buffer != null) {
                            Bitmap emptyBitmap =
                                Bitmap.createBitmap(
                                    buffer.getWidth(), buffer.getHeight(), buffer.getConfig());
                            emptyBitmap.eraseColor(Color.rgb(0, 0, 0));
                            if (buffer.sameAs(emptyBitmap)) isDefCover = true;
                          }
                          if ((buffer != null) && (isDefCover)) {
                            String sTitle = "";
                            String sAuthors = "";
                            if (file != null) {
                              sTitle = StrUtils.getNonEmptyStr(file.title, true);
                              sAuthors =
                                  StrUtils.getNonEmptyStr(file.authors, true).replace("\\|", "\n");
                              if (StrUtils.isEmptyStr(sTitle))
                                sTitle = StrUtils.stripExtension(file.getFilename());
                              Bitmap bmp =
                                  getBookCoverWithTitleBitmap(
                                      sTitle, sAuthors, buffer.getWidth(), buffer.getHeight());
                              item = new ImageItem(file, bmp.getWidth(), bmp.getHeight());
                              callback.onCoverpageReady(item, bmp);
                            }
                          } else {
                            item = new ImageItem(file, buffer.getWidth(), buffer.getHeight());
                            callback.onCoverpageReady(item, buffer);
                          }
                        }
                      });
                }));
  }

  private Rect getBestCoverSize(Rect dst, int srcWidth, int srcHeight) {
    int w = dst.width();
    int h = dst.height();
    if (srcWidth < 20 || srcHeight < 20) {
      return dst;
    }
    int w1 = srcWidth;
    int h1 = srcHeight;
    // reduce if needed
    if (w1 > w) {
      h1 = (int) ((double) h1 * (double) w / (double) w1);
      w1 = w;
    }
    if (h1 > h) {
      w1 = (int) ((double) w1 * (double) h / (double) h1);
      h1 = h;
    }
    // enlarge if needed
    if ((w1 < w) && (h1 < h)) {
      int w2 = (int) ((double) w1 * (double) h / (double) h1);
      int h2 = h;
      int h3 = (int) ((double) h1 * (double) w / (double) w1);
      int w3 = w;
      if ((w2 <= w1) && (h2 <= h1)) {
        w1 = w2;
        h1 = h2;
      } else if ((w3 <= w1) && (h3 <= h1)) {
        w1 = w3;
        h1 = h3;
      }
    }
    int dx = (w - w1) / 2;
    int dy = (h - h1) / 2;
    return new Rect(dst.left + dx, dst.top + dy, dst.left + w1, dst.top + h1);
  }

  /**
   * Black and white e-ink panels show a colour cover as a narrow band of mid greys, which looks
   * washed out. Stretch the luminance histogram of the drawn cover to the full 0..255 range; a 1%
   * cut on both ends keeps single hot pixels from breaking the mapping.
   */
  static void stretchContrastForEink(Bitmap bmp) {
    if (bmp == null || bmp.isRecycled()) return;
    if (!DeviceInfo.isBlackAndWhiteEinkScreen(BaseActivity.getScreenTypeForce())) return;
    int width = bmp.getWidth();
    int height = bmp.getHeight();
    if (width <= 0 || height <= 0) return;
    int[] pixels = new int[width * height];
    try {
      bmp.getPixels(pixels, 0, width, 0, 0, width, height);
    } catch (Exception e) {
      return;
    }
    int[] histogram = new int[256];
    int counted = 0;
    for (int pixel : pixels) {
      if (((pixel >>> 24) & 0xff) < 16) continue;
      histogram[luma(pixel)]++;
      counted++;
    }
    if (counted < 64) return;
    int cut = Math.max(1, counted / 100);
    int low = 0;
    int high = 255;
    int sum = 0;
    for (int i = 0; i < 256; i++) {
      sum += histogram[i];
      if (sum > cut) {
        low = i;
        break;
      }
    }
    sum = 0;
    for (int i = 255; i >= 0; i--) {
      sum += histogram[i];
      if (sum > cut) {
        high = i;
        break;
      }
    }
    // Already contrasty enough (or a flat image): leave it alone.
    if (high - low < 40) return;
    int[] lut = new int[256];
    float scale = 255f / (high - low);
    for (int i = 0; i < 256; i++) {
      int v = Math.round((i - low) * scale);
      lut[i] = Math.max(0, Math.min(255, v));
    }
    for (int i = 0; i < pixels.length; i++) {
      int pixel = pixels[i];
      int alpha = (pixel >>> 24) & 0xff;
      if (alpha < 16) continue;
      int gray = lut[luma(pixel)];
      pixels[i] = (alpha << 24) | (gray << 16) | (gray << 8) | gray;
    }
    try {
      bmp.setPixels(pixels, 0, width, 0, 0, width, height);
    } catch (Exception e) {
      log.w("cannot stretch cover contrast", e);
    }
  }

  private static int luma(int pixel) {
    int r = (pixel >> 16) & 0xff;
    int g = (pixel >> 8) & 0xff;
    int b = pixel & 0xff;
    return (r * 77 + g * 151 + b * 28) >> 8;
  }

  private Bitmap drawCoverpage(byte[] data, ImageItem file) {
    try {
      Bitmap bmp =
          Bitmap.createBitmap(
              file.maxWidth,
              file.maxHeight,
              DeviceInfo.getBufferColorFormat(BaseActivity.getScreenTypeForce()));
      Services.getEngine()
          .drawBookCover(
              bmp,
              data,
              false,
              fontFace,
              file.file.getTitleOrFileName(),
              file.file.getAuthors(),
              file.file.series,
              file.file.seriesNumber,
              DeviceInfo.isBlackAndWhiteEinkScreen(BaseActivity.getScreenTypeForce()) ? 4 : 16);
      stretchContrastForEink(bmp);
      return bmp;
    } catch (Exception e) {
      Log.e("cr3", "exception while decoding coverpage " + e.getMessage());
      return null;
    }
  }

  private ArrayList<CoverpageReadyListener> listeners = new ArrayList<>();

  public static void invalidateChildImages(View view, ArrayList<CoverpageManager.ImageItem> files) {
    if (view instanceof ViewGroup) {
      ViewGroup vg = (ViewGroup) view;
      for (int i = 0; i < vg.getChildCount(); i++) {
        invalidateChildImages(vg.getChildAt(i), files);
      }
    } else if (view instanceof ImageView) {
      if (view.getTag() instanceof CoverpageManager.ImageItem) {
        CoverpageManager.ImageItem item = (CoverpageManager.ImageItem) view.getTag();
        for (CoverpageManager.ImageItem v : files)
          if (v.matches(item)) {
            log.v("invalidating view for " + item);
            view.invalidate();
          }
      }
    }
  }

  static Random random = new Random();

  public static int randomColor() {
    return Color.HSVToColor(
        new float[] {random.nextInt(360), random.nextFloat(), (3f + random.nextInt(4)) / 10f});
  }

  public static int randomColor(int hash) {
    try {
      hash = Math.abs(hash);
      String num = "" + hash;
      float hue = 360f * Float.parseFloat(num.substring(0, 2)) / 100f;
      float sat = Float.parseFloat(num.substring(1, 3)) / 100f;
      float value = Float.parseFloat(num.substring(2, 4)) / 100f;

      return Color.HSVToColor(new float[] {hue, sat, Math.max(Math.min(0.1f, value), 0.5f)});
    } catch (Exception e) {
      return Color.HSVToColor(
          new float[] {
            new Random().nextInt(360),
            new Random().nextFloat(),
            (3f + new Random().nextInt(4)) / 10f
          });
    }
  }

  public Bitmap getBookCoverWithTitleBitmap(String ptitle, String pauthor, int w, int h) {
    String author = pauthor;
    String title = ptitle;
    if (StrUtils.isEmptyStr(author)) {
      author = "";
    }
    if (StrUtils.isEmptyStr(title)) {
      title = "";
    }

    title = StrUtils.ellipsize(title, 30);
    author = StrUtils.ellipsize(author.replaceAll("\\|", ", "), 30);

    TextPaint pNormal = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
    pNormal.setColor(isEInk ? Color.BLACK : Color.WHITE);
    pNormal.setTextSize(h / 11);

    TextPaint pBold = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
    pBold.setColor(isEInk ? Color.BLACK : Color.WHITE);
    pBold.setTextSize(h / 14);
    pBold.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

    Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(bitmap);
    c.save();
    if (!isEInk) c.drawColor(randomColor((title + author).hashCode()));
    int margin = Dips.dpToPx(10);
    int wd = c.getWidth() - margin * 2;
    if (wd < 0) wd = c.getWidth();
    StaticLayout mTextLayout =
        new StaticLayout(author, pBold, wd, Layout.Alignment.ALIGN_CENTER, 1.0f, 0.0f, false);
    c.translate(margin, Dips.dpToPx(10));
    mTextLayout.draw(c);

    StaticLayout text2 =
        new StaticLayout(title, pNormal, wd, Layout.Alignment.ALIGN_CENTER, 1.0f, 0.0f, false);
    c.translate(0, mTextLayout.getHeight() + (margin));
    text2.draw(c);

    Canvas c2 = new Canvas(bitmap);
    Drawable bookBGWithMark;
    if (isEInk)
      bookBGWithMark =
          CoverpageManager.this
              .getmCoolReader()
              .getApplicationContext()
              .getResources()
              .getDrawable(R.drawable.bookeffect_eink);
    else
      bookBGWithMark =
          CoverpageManager.this
              .getmCoolReader()
              .getApplicationContext()
              .getResources()
              .getDrawable(R.drawable.bookeffect_cr);
    bookBGWithMark.setBounds(0, 0, bitmap.getWidth(), bitmap.getHeight());
    bookBGWithMark.draw(c2);

    return bitmap;
  }

  public static int getDominantColor(Bitmap bitmap) {
    if (null == bitmap) return Color.TRANSPARENT;

    int redBucket = 0;
    int greenBucket = 0;
    int blueBucket = 0;
    int alphaBucket = 0;

    boolean hasAlpha = bitmap.hasAlpha();
    int pixelCount = bitmap.getWidth() * bitmap.getHeight();
    int[] pixels = new int[pixelCount];
    bitmap.getPixels(pixels, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());

    for (int y = 0, h = bitmap.getHeight(); y < h; y++) {
      for (int x = 0, w = bitmap.getWidth(); x < w; x++) {
        int color = pixels[x + y * w]; // x + y * width
        redBucket += (color >> 16) & 0xFF; // Color.red
        greenBucket += (color >> 8) & 0xFF; // Color.greed
        blueBucket += (color & 0xFF); // Color.blue
        if (hasAlpha) alphaBucket += (color >>> 24); // Color.alpha
      }
    }

    return Color.argb(
        (hasAlpha) ? (alphaBucket / pixelCount) : 255,
        redBucket / pixelCount,
        greenBucket / pixelCount,
        blueBucket / pixelCount);
  }
}
