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
import org.coolreader.crengine.ImageInfo;
import org.coolreader.crengine.PositionProperties;

public class BitmapInfo {

  final BitmapFactory mFactory;

  public BitmapInfo(BitmapFactory factory) {
    mFactory = factory;
  }

  Bitmap bitmap;
  PositionProperties position;
  ImageInfo imageInfo;

  void recycle() {
    mFactory.release(bitmap);
    bitmap = null;
    position = null;
    imageInfo = null;
  }

  boolean isReleased() {
    return bitmap == null;
  }

  @Override
  public String toString() {
    return "BitmapInfo [position=" + position + "]";
  }
}
