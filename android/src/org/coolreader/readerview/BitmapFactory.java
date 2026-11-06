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
import android.util.Log;
import java.util.ArrayList;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.VMRuntimeHack;

public class BitmapFactory {

  public static final Logger log = L.create("rvbf", Log.VERBOSE);

  final VMRuntimeHack mRuntime;

  public BitmapFactory(VMRuntimeHack runtime) {
    mRuntime = runtime;
  }

  public static final int MAX_FREE_LIST_SIZE = 2;
  ArrayList<Bitmap> freeList = new ArrayList<Bitmap>();
  ArrayList<Bitmap> usedList = new ArrayList<Bitmap>();

  public synchronized Bitmap get(int dx, int dy) {
    for (int i = 0; i < freeList.size(); i++) {
      Bitmap bmp = freeList.get(i);
      if (bmp.getWidth() == dx && bmp.getHeight() == dy) {
        // found bitmap of proper size
        freeList.remove(i);
        usedList.add(bmp);
        // log.d("BitmapFactory: reused free bitmap, used list = " + usedList.size() + ", free
        // list=" + freeList.size());
        return bmp;
      }
    }
    for (int i = freeList.size() - 1; i >= 0; i--) {
      Bitmap bmp = freeList.remove(i);
      mRuntime.trackAlloc(bmp.getWidth() * bmp.getHeight() * 2);
      // log.d("Recycling free bitmap "+bmp.getWidth()+"x"+bmp.getHeight());
      // bmp.recycle(); //20110109
    }
    Bitmap bmp =
        Bitmap.createBitmap(
            dx, dy, DeviceInfo.getBufferColorFormat(BaseActivity.getScreenTypeForce()));
    mRuntime.trackFree(dx * dy * 2);
    // bmp.setDensity(0);
    usedList.add(bmp);
    // log.d("Created new bitmap "+dx+"x"+dy+". New bitmap list size = " + usedList.size());
    return bmp;
  }

  public synchronized void compact() {
    while (freeList.size() > 0) {
      // freeList.get(0).recycle();//20110109
      Bitmap bmp = freeList.remove(0);
      mRuntime.trackAlloc(bmp.getWidth() * bmp.getHeight() * 2);
    }
  }

  public synchronized void release(Bitmap bmp) {
    for (int i = 0; i < usedList.size(); i++) {
      if (usedList.get(i) == bmp) {
        freeList.add(bmp);
        usedList.remove(i);
        while (freeList.size() > MAX_FREE_LIST_SIZE) {
          // freeList.get(0).recycle(); //20110109
          Bitmap b = freeList.remove(0);
          mRuntime.trackAlloc(b.getWidth() * b.getHeight() * 2);
          // b.recycle();
        }
        log.d(
            "BitmapFactory: bitmap released, used size = "
                + usedList.size()
                + ", free size="
                + freeList.size());
        return;
      }
    }
    // unknown bitmap, just recycle
    // bmp.recycle();//20110109
  }
}
