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

public interface OnSignInListener {
  /**
   * @param data Not null if operation is successful, depends of implementation, otherwise see
   *     statusCode.
   * @param statusCode Status of operation, depends of implementation.
   * @brief Result of sign in activity. Produced in onActivityResultHandler().
   */
  void onSignInCompleted(Object data, int statusCode);
}
