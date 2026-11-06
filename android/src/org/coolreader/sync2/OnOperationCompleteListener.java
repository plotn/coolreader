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

public interface OnOperationCompleteListener<TResult> {
  /**
   * Called after the task completes, regardless of the result.
   *
   * @param result Result of task, may be null.
   * @param ok mark of the successful completion of the operation, i.e. without any I/O errors.
   */
  void onCompleted(TResult result, boolean ok);

  /**
   * Called when the task has failed.
   *
   * @param e
   */
  void onFailed(Exception e);
}
