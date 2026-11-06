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

#ifndef __W32_UTILS_H_INCLUDED__
#define __W32_UTILS_H_INCLUDED__

#if !defined(__SYMBIAN32__) && defined(_WIN32)

#include "lvfnt.h"
#include "lvdrawbuf.h"
#include "lvgraydrawbuf.h"

extern "C" {
#include <windows.h>
}

/// draw gray bitmap buffer to Windows device context
void DrawBuf2DC(HDC dc, int x, int y, LVDrawBuf * buf, COLORREF * palette, int scale=1 );
/// save gray bitmap to .BMP file
void SaveBitmapToFile( const char * fname, LVGrayDrawBuf * bmp );


#endif

#endif
