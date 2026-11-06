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
import com.onyx.android.sdk.readerutils.statistics.help.StatisticsHelper;
import java.util.ArrayList;
import java.util.Arrays;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.FileInfo;

/** Thin wrapper around the Onyx reading-statistics provider (Boox library progress/statistics). */
public class OnyxStatistics {
  private static String openedPath;
  private static int lastPage = -1;
  private static int totalPages = 0;

  private static boolean enabled(Context context) {
    try {
      return StatisticsHelper.getInstance().isEnableStatistics(context);
    } catch (Exception e) {
      return false;
    }
  }

  public static void onOpen(Context context, FileInfo fi, int page, int total) {
    if (fi == null || openedPath != null || !enabled(context)) return;
    try {
      String path = fi.getBasePath();
      String title = fi.title != null ? fi.title : fi.getFilename();
      String fileName = fi.getFilename();
      ArrayList<String> authors = new ArrayList<>();
      if (fi.getAuthors() != null)
        authors.addAll(Arrays.asList(fi.getAuthors().split("\\|")));
      StatisticsHelper.getInstance()
          .onDocumentOpenedEvent(context, path, title, authors, fileName, Math.max(0, page));
      openedPath = path;
      lastPage = page;
      totalPages = total;
    } catch (Exception ignored) {
    }
  }

  public static void onPage(Context context, int page, int total) {
    if (openedPath == null || page < 0 || !enabled(context)) return;
    if (page == lastPage) return;
    try {
      StatisticsHelper.getInstance().onPageChangedEvent(context, page);
      lastPage = page;
      totalPages = total;
    } catch (Exception ignored) {
    }
  }

  public static void onPause(Context context) {
    if (openedPath == null) return;
    try {
      StatisticsHelper.getInstance().onReaderPauseEvent(context);
    } catch (Exception ignored) {
    }
  }

  public static void onResume(Context context) {
    if (openedPath == null) return;
    try {
      StatisticsHelper.getInstance().onReaderResumeEvent(context);
    } catch (Exception ignored) {
    }
  }

  public static void onFinished(Context context) {
    if (openedPath == null) return;
    try {
      StatisticsHelper.getInstance().onDocumentFinishedEvent(context);
    } catch (Exception ignored) {
    }
    close(context, totalPages, totalPages);
  }

  public static void close(Context context, int page, int total) {
    if (openedPath == null) return;
    try {
      StatisticsHelper.getInstance().onDocumentClosedEvent(context, page, total);
    } catch (Exception ignored) {
    }
    openedPath = null;
    lastPage = -1;
    totalPages = 0;
  }

  /** Page index from a bookmark's 0..10000 percent. */
  public static int pageFromBookmark(Bookmark bmk, int total) {
    if (bmk == null || total <= 0) return 0;
    return Math.max(0, Math.min(total - 1, (int) ((long) total * bmk.getPercent() / 10000)));
  }
}
