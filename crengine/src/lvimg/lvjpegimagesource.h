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

#ifndef __LVJPEGIMAGESOURCE_H_INCLUDED__
#define __LVJPEGIMAGESOURCE_H_INCLUDED__

#include "crsetup.h"

#if (USE_LIBJPEG==1)

#include "lvnodeimagesource.h"

#include <stdio.h>
#include <setjmp.h>

#define XMD_H

extern "C" {
#include <jpeglib.h>
}
#include <jerror.h>

struct my_error_mgr {
    struct jpeg_error_mgr pub;      /* "public" fields */
    jmp_buf setjmp_buffer;          /* for return to caller */
};

typedef struct my_error_mgr * my_error_ptr;

class LVJpegImageSource : public LVNodeImageSource
{
    my_error_mgr jerr;
    jpeg_decompress_struct cinfo;
public:
    LVJpegImageSource( ldomNode * node, LVStreamRef stream );
    virtual ~LVJpegImageSource() {}
    virtual void   Compact() { }
    virtual bool   Decode( LVImageDecoderCallback * callback );
    static bool CheckPattern( const lUInt8 * buf, int );
};

#endif  // (USE_LIBJPEG==1)

#endif  // __LVJPEGIMAGESOURCE_H_INCLUDED__
