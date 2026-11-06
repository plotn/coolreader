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

public class Selection {
  // IN
  public int startX;
  public int startY;
  public int endX;
  public int endY;
  // OUT
  public String startPos;
  public String endPos;
  public String text;
  public String chapter;
  public int percent;

  public boolean isEmpty() {
    return startPos == null || endPos == null;
  }
}
