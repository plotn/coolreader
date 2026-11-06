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
package org.coolreader.utils;

public class StorageDirectory {

  public static final int STORAGE_INTERNAL = 0;
  public static final int STORAGE_SD_CARD = 1;
  public static final int ROOT = 2;
  public static final int NOT_KNOWN = 3;
  public static final int STORAGE_USB_CARD = 4;

  public String mPath;
  public String mName;
  public int mDirType;

  public StorageDirectory(String path, String name, int dirType) {
    this.mPath = path;
    this.mName = name;
    this.mDirType = dirType;
  }
}
