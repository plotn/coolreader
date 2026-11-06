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

// document property names
public interface DocProperties {
  String DOC_PROP_AUTHORS = "doc.authors";
  String DOC_PROP_TITLE = "doc.title";
  String DOC_PROP_LANGUAGE = "doc.language";
  String DOC_PROP_DESCRIPTION = "doc.description";
  String DOC_PROP_KEYWORDS = "doc.keywords";
  String DOC_PROP_IDENTIFIERS = "doc.identifiers";
  String DOC_PROP_SERIES_NAME = "doc.series.name";
  String DOC_PROP_SERIES_NUMBER = "doc.series.number";
  String DOC_PROP_ARC_NAME = "doc.archive.name";
  String DOC_PROP_ARC_PATH = "doc.archive.path";
  String DOC_PROP_ARC_SIZE = "doc.archive.size";
  String DOC_PROP_ARC_FILE_COUNT = "doc.archive.file.count";
  String DOC_PROP_FILE_NAME = "doc.file.name";
  String DOC_PROP_FILE_PATH = "doc.file.path";
  String DOC_PROP_FILE_SIZE = "doc.file.size";
  String DOC_PROP_FILE_FORMAT = "doc.file.format";
  String DOC_PROP_FILE_FORMAT_ID = "doc.file.format.id";
  String DOC_PROP_FILE_CRC32 = "doc.file.crc32";
  String DOC_PROP_CODE_BASE = "doc.file.code.base";
  String DOC_PROP_COVER_FILE = "doc.cover.file";
}
