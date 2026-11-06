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

public interface FileInfoOperationListener {
  /**
   * Notify about file or directory operation result.
   *
   * @param fileInfo the object on which the operation was performed.
   * @param errorStatus result of the operation, 0 - if successful, otherwise - error code.
   */
  void onStatus(FileInfo fileInfo, int errorStatus);
}
