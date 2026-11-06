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

import org.coolreader.CoolReader;

public class LitresConfig {
  public static boolean didLogin = false;
  public static boolean needReAuth = false;
  public static String country = "";
  public static String currency = "";
  public static String region = "";
  public static String city = "";
  public static long whenLogin;

  public static LitresAccountInfo litresAccountInfo = null;

  public static boolean init(CoolReader cr) {
    cr.readLitresCloudSettings();
    return true;
  }
}
