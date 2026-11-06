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

import java.text.DateFormat;
import java.text.SimpleDateFormat;

public class CustomLog {
  static final DateFormat df = new SimpleDateFormat("dd.MM.yyyy hh:mm:ss.SSS");

  public static void doLog(String sRootName, String sFileName, String sLogData) {
    //        if (StrUtils.isEmptyStr(sRootName)) return;
    //        PrintWriter writer = null;
    //        try {
    //            writer = new PrintWriter(new FileOutputStream(sRootName + sFileName,true));
    //            String sDate = df.format(new Date())+" ";
    //            writer.println(sDate+sLogData);
    //        } catch (Exception e) {
    //            e.printStackTrace();
    //        }
    //        if (writer!=null) writer.close();
  }
}
