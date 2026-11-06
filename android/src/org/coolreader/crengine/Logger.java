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

public interface Logger {
  public void i(String msg);

  public void i(String msg, Exception e);

  public void w(String msg);

  public void w(String msg, Exception e);

  public void e(String msg);

  public void e(String msg, Exception e);

  public void d(String msg);

  public void d(String msg, Exception e);

  public void v(String msg);

  public void v(String msg, Exception e);

  public void setLevel(int level);
}
