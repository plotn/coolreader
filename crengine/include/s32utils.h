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

#ifndef __S32_UTILS_H_INCLUDED__
#define __S32_UTILS_H_INCLUDED__

#ifdef __SYMBIAN32__

#include "lvfnt.h"
#include "lvdrawbuf.h"

#include <e32base.h>
#include <w32std.h>

/// draw gray bitmap buffer to Windows device context
void DrawBuf2DC(CWindowGc &dc, int x, int y, LVDrawBuf * buf, unsigned long * palette, int scale=1 );


#endif

#endif

