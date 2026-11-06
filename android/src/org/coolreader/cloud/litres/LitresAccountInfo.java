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
package org.coolreader.cloud.litres;

import java.util.HashMap;

public class LitresAccountInfo {
  public boolean success = false;
  public String errorMessage = "";
  public int errorCode = 0;
  public boolean needRefresh = true;
  public HashMap<String, String> fields = new HashMap<>();
  public HashMap<String, String> moneyDetails = new HashMap<>();
  public HashMap<String, String> socnet = new HashMap<>();
}
