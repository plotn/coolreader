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

package org.coolreader.sync2;

import org.coolreader.crengine.BookInfo;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.Properties;

// Synchronization status listener interface
public interface OnSyncStatusListener {
  void onSyncStarted(
      Synchronizer.SyncDirection direction, boolean showProgress, boolean interactively);

  void OnSyncProgress(
      Synchronizer.SyncDirection direction,
      boolean showProgress,
      int current,
      int total,
      boolean interactively);

  void onSyncCompleted(
      Synchronizer.SyncDirection direction, boolean showProgress, boolean interactively);

  void onSyncError(Synchronizer.SyncDirection direction, String errorString);

  void onAborted(Synchronizer.SyncDirection direction);

  void onSettingsLoaded(Properties settings, boolean interactively);

  void onBookmarksLoaded(BookInfo bookInfo, boolean interactively);

  void onCurrentBookInfoLoaded(FileInfo fileInfo, boolean interactively);

  void onFileNotFound(FileInfo fileInfo);
}
