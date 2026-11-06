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

public class ImageInfo {
  public int width;
  public int height;
  public int scaledWidth;
  public int scaledHeight;
  public int x;
  public int y;
  public int bufWidth;
  public int bufHeight;
  public int bufDpi;
  public int rotation;

  public ImageInfo() {}

  public ImageInfo(ImageInfo v) {
    width = v.width;
    height = v.height;
    scaledWidth = v.scaledWidth;
    scaledHeight = v.scaledHeight;
    x = v.x;
    y = v.y;
    bufWidth = v.bufWidth;
    bufHeight = v.bufHeight;
    rotation = v.rotation;
    bufDpi = v.bufDpi;
  }

  @Override
  public int hashCode() {
    final int prime = 31;
    int result = 1;
    result = prime * result + bufHeight;
    result = prime * result + bufWidth;
    result = prime * result + height;
    result = prime * result + scaledHeight;
    result = prime * result + scaledWidth;
    result = prime * result + width;
    result = prime * result + x;
    result = prime * result + y;
    result = prime * result + rotation;
    result = prime * result + bufDpi;
    return result;
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) return true;
    if (obj == null) return false;
    if (getClass() != obj.getClass()) return false;
    ImageInfo other = (ImageInfo) obj;
    if (bufHeight != other.bufHeight) return false;
    if (bufWidth != other.bufWidth) return false;
    if (height != other.height) return false;
    if (scaledHeight != other.scaledHeight) return false;
    if (scaledWidth != other.scaledWidth) return false;
    if (width != other.width) return false;
    if (x != other.x) return false;
    if (y != other.y) return false;
    if (bufDpi != other.bufDpi) return false;
    if (rotation != other.rotation) return false;
    return true;
  }
}
