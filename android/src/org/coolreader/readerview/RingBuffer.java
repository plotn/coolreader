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

import android.util.Log;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

public class RingBuffer {
  private final long[] mArray;
  private final long[] mSortBuf;
  private long mAvg;
  private boolean mAvgDirty;
  private boolean mChanged;
  private int mPos;
  private int mCount;
  private final int mSize;
  private final ReaderView mReaderView;

  public static final Logger log = L.create("rvrb", Log.VERBOSE);

  public RingBuffer(ReaderView rv, int size, long initialAvg) {
    mSize = size;
    mArray = new long[size];
    mSortBuf = new long[size];
    mPos = 0;
    mCount = 0;
    mAvg = Math.max(1, initialAvg);
    mAvgDirty = false;
    mReaderView = rv;
  }

  // Median of collected values: single slow frames (GC, texture upload, first frame of a flip)
  // do not shift it, unlike the plain mean
  public synchronized long average() {
    if (mAvgDirty) {
      System.arraycopy(mArray, 0, mSortBuf, 0, mCount);
      Arrays.sort(mSortBuf, 0, mCount);
      long median =
          (mCount % 2 == 1)
              ? mSortBuf[mCount / 2]
              : (mSortBuf[mCount / 2 - 1] + mSortBuf[mCount / 2]) / 2;
      mAvg = Math.max(1, median);
      mAvgDirty = false;
    }
    return mAvg;
  }

  public synchronized void add(long val) {
    if (val <= 0) return;
    mArray[mPos] = val;
    if (mCount < mSize) mCount++;
    mPos++;
    if (mPos >= mSize) mPos = 0;
    mAvgDirty = true;
    mChanged = true;
  }

  public synchronized boolean isEmpty() {
    return 0 == mCount;
  }

  public synchronized void fill(long value) {
    mPos = 0;
    mCount = 0;
    for (int i = 0; i < mSize; i++) {
      add(value);
    }
  }

  public void readRingBuffer() {
    log.d("Reading rbuf.json");
    try {
      String spath = mReaderView.getActivity().getSettingsFileF(0).getParent() + "/rbuf.json";
      File f = new File(spath);
      if (f.exists()) {
        String rb = Utils.readFileToString(spath);
        fullRecalc(new ArrayList<>(StrUtils.stringToArray(rb, Long[].class)));
      }
    } catch (Exception e) {
      log.e("readRingBuffer: " + e);
    }
  }

  // Saves only when new values were added since the last save; must not be called from the draw
  // path
  public void saveRingBuffer() {
    final ArrayList<Long> buf;
    synchronized (this) {
      if (!mChanged || mCount == 0) return;
      buf = getBuffer();
      mChanged = false;
    }
    log.d("Starting save rbuf.json");
    try {
      final Gson gson = new GsonBuilder().setPrettyPrinting().create();
      final String prettyJson = gson.toJson(buf);
      Utils.saveStringToFileSafe(
          prettyJson, mReaderView.getActivity().getSettingsFileF(0).getParent() + "/rbuf.json");
    } catch (Exception e) {
      log.e("saveRingBuffer: " + e);
    }
  }

  // Values are expected in chronological order (oldest first), as written by getBuffer();
  // non-positive values (empty slots saved by older versions) are skipped
  public synchronized void fullRecalc(ArrayList<Long> newArray) {
    mPos = 0;
    mCount = 0;
    int start = Math.max(0, newArray.size() - mSize);
    for (int i = start; i < newArray.size(); i++) {
      Long v = newArray.get(i);
      if (v != null && v > 0 && v <= 1000) add(v);
    }
    mChanged = false;
    log.d("Ring buffer fullRecalc, cnt = " + mCount);
  }

  // Only filled slots, oldest first
  public synchronized ArrayList<Long> getBuffer() {
    ArrayList<Long> res = new ArrayList<>(mCount);
    int first = mCount < mSize ? 0 : mPos;
    for (int i = 0; i < mCount; i++) {
      res.add(mArray[(first + i) % mSize]);
    }
    return res;
  }
}
