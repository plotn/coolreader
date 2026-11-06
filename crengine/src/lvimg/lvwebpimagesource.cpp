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

#include "lvwebpimagesource.h"

#if (USE_LIBWEBP==1)

#include "lvimagedecodercallback.h"
#include "crlog.h"

#include <stdlib.h>
#include <string.h>
#include <webp/decode.h>
#include <webp/demux.h>

LVWebPImageSource::LVWebPImageSource( ldomNode * node, LVStreamRef stream )
    : LVNodeImageSource(node, stream)
{
}

LVWebPImageSource::~LVWebPImageSource() {}

void LVWebPImageSource::Compact() {}

bool LVWebPImageSource::Decode( LVImageDecoderCallback * callback )
{
    WebPDecoderConfig config;
    if ( !WebPInitDecoderConfig(&config) ) {
        CRLog::error("LVWebPImageSource: decoder init failed!");
        return false;
    }
    // Read entire image data
    const lvsize_t sz = _stream->GetSize();
    if ( sz == 0 )
        return false;
    lUInt8 * data = (lUInt8 *)malloc(sz);
    if ( !data ) {
        CRLog::error("LVWebPImageSource: failed to allocate memory!");
        return false;
    }
    lvsize_t data_sz = 0;
    _stream->SetPos(0);
    if ( _stream->Read(data, sz, &data_sz) != LVERR_OK || data_sz != sz ) {
        CRLog::error("LVWebPImageSource: failed to read image data!");
        free(data);
        return false;
    }
    // Get image info
    bool res = WebPGetFeatures(data, data_sz, &config.input) == VP8_STATUS_OK;
    if ( !res ) {
        CRLog::error("LVWebPImageSource: retrieving the bitstream's features failed!");
        free(data);
        return false;
    }
    _width = config.input.width;
    _height = config.input.height;
    if ( callback ) {
        callback->OnStartDecode(this);
        // Set BGRA pixel order (as lUInt32 0xAARRGGBB on little endian)
        config.output.colorspace = MODE_BGRA;
        if ( config.input.has_animation ) {
            // Decode only the first frame
            WebPData webp_data;
            webp_data.bytes = data;
            webp_data.size = (size_t)data_sz;
            WebPDemuxer * demux = WebPDemux(&webp_data);
            if ( demux ) {
                WebPIterator iter;
                if ( WebPDemuxGetFrame(demux, 1, &iter) ) {
                    res = WebPDecode(iter.fragment.bytes, iter.fragment.size, &config) == VP8_STATUS_OK;
                    WebPDemuxReleaseIterator(&iter);
                } else {
                    res = false;
                    CRLog::error("LVWebPImageSource: getting the first frame failed!");
                }
                WebPDemuxDelete(demux);
            } else {
                res = false;
                CRLog::error("LVWebPImageSource: demuxer creation failed!");
            }
        } else {
            res = WebPDecode(data, data_sz, &config) == VP8_STATUS_OK;
        }
        if ( res ) {
            int stride = config.output.u.RGBA.stride;
            lUInt8 * pdata = config.output.u.RGBA.rgba;
            for ( int y = 0; y < config.output.height; y++ ) {
                // crengine alpha is inverted: 0 - opaque, 0xFF - transparent
                lUInt32 * row = (lUInt32 *)pdata;
                for ( int x = 0; x < config.output.width; x++ )
                    row[x] ^= 0xFF000000;
                callback->OnLineDecoded(this, y, row);
                pdata += stride;
            }
        } else {
            CRLog::error("LVWebPImageSource: image decode failed!");
        }
        WebPFreeDecBuffer(&config.output);
        callback->OnEndDecode(this, !res);
    }
    free(data);
    return res;
}

bool LVWebPImageSource::CheckPattern( const lUInt8 * buf, int len )
{
    // "RIFF" <size> "WEBP"
    if ( len < 12 || memcmp(buf, "RIFF", 4) != 0 || memcmp(buf + 8, "WEBP", 4) != 0 )
        return false;
    return WebPGetInfo(buf, len, NULL, NULL) != 0;
}

#endif  // (USE_LIBWEBP==1)
