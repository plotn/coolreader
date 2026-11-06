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

public interface OPDSConst {
  /*
   * This is a list of OPDS catalogs which may have problems with copyright.
   * Added by request of LitRes.
   * http://tr.reddit.com/r/Android/comments/17rtk0/moon_reader_was_blocked_from_play_market_by/
   */
  static final int BLACK_LIST_MODE_NONE = 0;
  static final int BLACK_LIST_MODE_WARN = 1;
  static final int BLACK_LIST_MODE_FORCE = 2;
  static int BLACK_LIST_MODE = BLACK_LIST_MODE_NONE;
  static final String[] BLACK_LIST = {
    "http://109.163.230.117/opds",
    "http://213.5.65.159/opds",
    "http://flibusta.net/opds",
    "http://dimonvideo.ru/lib.xml",
    "http://lib.rus.ec/opds",
    "http://books.vnuki.org/opds.xml",
    "http://coollib.net/opds",
    "http://iflip.ru/xml/",
    "http://www.zone4iphone.ru/catalog.php"
  };
}
