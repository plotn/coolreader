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
package org.coolreader.dic.struct;

import java.util.ArrayList;
import java.util.List;

public class TranslLine {

  public String transGroup = "";
  public String transText = "";
  public String transTextHTML = "";
  public String transType = "";
  public String transLink = "";
  public boolean canSwitchTo = false;

  public List<ExampleLine> exampleLines = new ArrayList<>();
}
