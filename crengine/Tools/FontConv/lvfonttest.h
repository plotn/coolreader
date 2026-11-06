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
// lvfonttest.h

#ifndef __LVFONTTEST_H_INCLUDED__
#define __LVFONTTEST_H_INCLUDED__

#include "../../include/lvfnt.h"
#include "../../include/lvfntman.h"
#include "../../include/lvbmpbuf.h"

void DrawBuf2DC(CDC & dc, int x, int y, draw_buf_t * buf, COLORREF * palette, int scale=1 );


#endif
