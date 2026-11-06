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
package org.coolreader.onyx;

import android.content.Context;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.FileInfo;

/** No-op stub for non-Onyx flavours. */
public class OnyxStatistics {
  public static void onOpen(Context context, FileInfo fi, int page, int total) {}
  public static void onPage(Context context, int page, int total) {}
  public static void onPause(Context context) {}
  public static void onResume(Context context) {}
  public static void onFinished(Context context) {}
  public static void close(Context context, int page, int total) {}
  public static int pageFromBookmark(Bookmark bmk, int total) { return 0; }
}
