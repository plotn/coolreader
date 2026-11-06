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
#ifndef __MOD_CITE_H
#define __MOD_CITE_H 1

#include <cstdlib>
#include <tinydict.h>
#include "lvdocview.h"
#include "crgui.h"

class V3DocViewWin;


extern void
activate_cite(CRGUIWindowManager *wm, V3DocViewWin * mainwin);

#endif
