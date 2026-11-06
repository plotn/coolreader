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

public class PositionProperties {
  public int x;
  public int y;
  public int fullHeight;
  public int pageHeight;
  public int pageWidth;
  public int pageNumber;
  public int pageCount;
  public int pageMode; // 1, 2 for page mode, 0 for scroll mode
  public int charCount;
  public int imageCount;
  public String pageText;
  public int pagesLeftToChapter;
  // scroll mode: window area where document text is drawn (without page header and margins, when
  // the header is shown in scroll mode; else the whole window). Set by native code.
  public int scrollTextTop;
  public int scrollTextHeight;

  public PositionProperties(PositionProperties v) {
    x = v.x;
    y = v.y;
    fullHeight = v.fullHeight;
    pageHeight = v.pageHeight;
    pageWidth = v.pageWidth;
    pageNumber = v.pageNumber;
    pageCount = v.pageCount;
    pageMode = v.pageMode;
    charCount = v.charCount;
    imageCount = v.imageCount;
    pagesLeftToChapter = v.pagesLeftToChapter;
    scrollTextTop = v.scrollTextTop;
    scrollTextHeight = v.scrollTextHeight;
  }

  /// scroll mode: height of the visible document part
  public int getScrollTextHeight() {
    return scrollTextHeight > 0 ? scrollTextHeight : pageHeight;
  }

  public PositionProperties() {}

  public int getPercent() {
    int visibleHeight = pageMode == 0 ? getScrollTextHeight() : pageHeight;
    if (fullHeight - visibleHeight <= 0) return 0;
    int p = 10000 * y / (fullHeight - visibleHeight);
    if (p < 0) p = 0;
    if (p > 10000) p = 10000;
    return p;
  }

  @Override
  public Object clone() throws CloneNotSupportedException {
    return super.clone();
  }

  public boolean canMoveToNextPage() {
    if (pageMode == 0) {
      int visibleHeight = getScrollTextHeight();
      return fullHeight > visibleHeight && y < fullHeight - visibleHeight;
    }
    return pageNumber < pageCount - pageMode;
  }

  @Override
  public String toString() {
    return "PositionProperties [pageMode="
        + pageMode
        + ", pageNumber="
        + pageNumber
        + ", pageCount="
        + pageCount
        + ", x="
        + x
        + ", y="
        + y
        + ", pageHeight="
        + pageHeight
        + ", pageWidth="
        + pageWidth
        + ", fullHeight="
        + fullHeight
        + "]";
  }

  @Override
  public int hashCode() {
    final int prime = 31;
    int result = 1;
    result = prime * result + fullHeight;
    result = prime * result + pageCount;
    result = prime * result + pageHeight;
    result = prime * result + pageMode;
    result = prime * result + pageNumber;
    result = prime * result + pageWidth;
    result = prime * result + x;
    result = prime * result + y;
    return result;
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) return true;
    if (obj == null) return false;
    if (getClass() != obj.getClass()) return false;
    PositionProperties other = (PositionProperties) obj;
    if (fullHeight != other.fullHeight) return false;
    if (pageCount != other.pageCount) return false;
    if (pageHeight != other.pageHeight) return false;
    if (pageMode != other.pageMode) return false;
    if (pageNumber != other.pageNumber) return false;
    if (pageWidth != other.pageWidth) return false;
    if (x != other.x) return false;
    if (y != other.y) return false;
    return true;
  }
}
