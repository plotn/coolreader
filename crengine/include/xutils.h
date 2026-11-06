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

#ifndef __X_UTILS_H_INCLUDED__
#define __X_UTILS_H_INCLUDED__

#ifdef LINUX

#include "lvfnt.h"
#include "lvdrawbuf.h"

/**
    \brief RGB offscreen image for X Window System
*/
class MyXImage
{
private:
    XImage * _img;
public:
    /// creates image buffer of specified size
    MyXImage( int dx, int dy );
    ~MyXImage();
    /// returns scanline pointer (pixel is 32bit unsigned)
    unsigned * getScanLine( int y );
    /// fills buffer with specified color
    void fill( unsigned pixel );
    /// returns XImage object
    XImage * getXImage()
    {
        return _img;
    }
};



/// draw gray bitmap buffer to X drawable
void DrawBuf2Drawable(Display *display, Drawable d, GC gc, int x, int y, LVDrawBuf * buf, unsigned * palette, int scale=1 );

#endif

#endif
