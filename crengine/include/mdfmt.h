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

#ifndef __MDFMT_H_INCLUDED__
#define __MDFMT_H_INCLUDED__

#if USE_MD4C == 1

#include "lvstream.h"
#include "lvstring.h"

class ldomDocument;
class LVDocViewCallback;
class CacheLoadingCallback;

#define MARKDOWN_MAX_FILE_SIZE 10 * 1024 * 1024 // 10M

bool DetectMarkdownFormat(LVStreamRef stream, const lString32& fileName);
bool ImportMarkdownDocument(LVStreamRef stream, const lString32& fileName, ldomDocument* doc, LVDocViewCallback* progressCallback, CacheLoadingCallback* formatCallback);

#endif // USE_MD4C == 1

#endif // __MDFMT_H_INCLUDED__
