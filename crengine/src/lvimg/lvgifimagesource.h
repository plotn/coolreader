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

#ifndef __LVGIFIMAGESOURCE_H_INCLUDED__
#define __LVGIFIMAGESOURCE_H_INCLUDED__

#include "crsetup.h"

#if (USE_GIF==1)

#include "lvnodeimagesource.h"

class LVGifFrame;

class LVGifImageSource : public LVNodeImageSource
{
    friend class LVGifFrame;
protected:
    LVGifFrame ** m_frames;
    int m_frame_count;
    unsigned char m_version;
    unsigned char m_bpp;     //
    unsigned char m_flg_gtc; // GTC (gobal table of colors) flag
    unsigned char m_transparent_color; // index
    unsigned char m_background_color;
    lUInt32 * m_global_color_table;
    int m_global_color_table_color_count;
    bool defined_transparent_color;
public:
    LVGifImageSource( ldomNode * node, LVStreamRef stream );
    virtual ~LVGifImageSource();

    static bool CheckPattern( const lUInt8 * buf, int );
    virtual void   Compact();
    virtual bool Decode( LVImageDecoderCallback * callback );

    int DecodeFromBuffer(unsigned char *buf, int buf_size, LVImageDecoderCallback * callback);
    //int LoadFromFile( const char * fname );
    void Clear();
    lUInt32 * GetColorTable();
    int GetColorTableColorCount() { return m_flg_gtc ? m_global_color_table_color_count : 0; }
};

#endif  // (USE_GIF==1)

#endif  // __LVGIFIMAGESOURCE_H_INCLUDED__
