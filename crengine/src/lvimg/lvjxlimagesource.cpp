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

#include "lvjxlimagesource.h"

#if (USE_LIBJXL==1)

#include "lvimagedecodercallback.h"
#include "crlog.h"

#include <stdlib.h>
#include <string.h>
#include <jxl/decode.h>

LVJxlImageSource::LVJxlImageSource( ldomNode * node, LVStreamRef stream )
    : LVNodeImageSource(node, stream)
{
}

LVJxlImageSource::~LVJxlImageSource() {}

void LVJxlImageSource::Compact() {}

bool LVJxlImageSource::Decode( LVImageDecoderCallback * callback )
{
    // Images in books are small enough: read the whole file and pass it to
    // the decoder at once (no need to feed it chunk by chunk).
    const lvsize_t sz = _stream->GetSize();
    if ( sz == 0 )
        return false;
    lUInt8 * data = (lUInt8 *)malloc(sz);
    if ( !data ) {
        CRLog::error("LVJxlImageSource: failed to allocate memory!");
        return false;
    }
    lvsize_t data_sz = 0;
    _stream->SetPos(0);
    if ( _stream->Read(data, sz, &data_sz) != LVERR_OK || data_sz != sz ) {
        CRLog::error("LVJxlImageSource: failed to read image data!");
        free(data);
        return false;
    }
    JxlDecoder * decoder = JxlDecoderCreate(NULL);
    if ( !decoder ) {
        CRLog::error("LVJxlImageSource: decoder creation failed!");
        free(data);
        return false;
    }
    // When only the image size is requested, stop after the basic info.
    int events = JXL_DEC_BASIC_INFO;
    if ( callback )
        events |= JXL_DEC_COLOR_ENCODING | JXL_DEC_FULL_IMAGE;
    bool res = JxlDecoderSubscribeEvents(decoder, events) == JXL_DEC_SUCCESS
            && JxlDecoderSetInput(decoder, data, data_sz) == JXL_DEC_SUCCESS;
    if ( !res )
        CRLog::error("LVJxlImageSource: decoder setup failed!");
    JxlDecoderCloseInput(decoder);

    // RGBA, 8 bits per channel
    JxlPixelFormat format = { 4, JXL_TYPE_UINT8, JXL_NATIVE_ENDIAN, 0 };
    JxlBasicInfo info;
    lUInt8 * pixels = NULL;
    size_t pixels_sz = 0;
    bool done = !res;
    bool decoded = false;
    while ( !done ) {
        switch ( JxlDecoderProcessInput(decoder) ) {
            case JXL_DEC_BASIC_INFO:
                if ( JxlDecoderGetBasicInfo(decoder, &info) == JXL_DEC_SUCCESS ) {
                    _width = (int)info.xsize;
                    _height = (int)info.ysize;
                    if ( !callback )
                        done = true; // only the size was requested
                } else {
                    CRLog::error("LVJxlImageSource: JxlDecoderGetBasicInfo() failed!");
                    res = false;
                    done = true;
                }
                break;
            case JXL_DEC_COLOR_ENCODING: {
                // We want sRGB pixels (images may be stored in another color space)
                // (JxlColorEncodingSetToSRGB() belongs to the encoder API, which isn't built)
                JxlColorEncoding srgb;
                memset(&srgb, 0, sizeof(srgb));
                srgb.color_space = info.num_color_channels == 1 ? JXL_COLOR_SPACE_GRAY : JXL_COLOR_SPACE_RGB;
                srgb.white_point = JXL_WHITE_POINT_D65;
                srgb.primaries = JXL_PRIMARIES_SRGB;
                srgb.transfer_function = JXL_TRANSFER_FUNCTION_SRGB;
                srgb.rendering_intent = JXL_RENDERING_INTENT_PERCEPTUAL;
                JxlDecoderSetPreferredColorProfile(decoder, &srgb); // not fatal if refused
                break;
            }
            case JXL_DEC_NEED_IMAGE_OUT_BUFFER:
                if ( JxlDecoderImageOutBufferSize(decoder, &format, &pixels_sz) != JXL_DEC_SUCCESS
                        || pixels_sz < (size_t)_width * _height * 4 ) {
                    CRLog::error("LVJxlImageSource: JxlDecoderImageOutBufferSize() failed!");
                    res = false;
                    done = true;
                    break;
                }
                free(pixels);
                pixels = (lUInt8 *)malloc(pixels_sz);
                if ( !pixels || JxlDecoderSetImageOutBuffer(decoder, &format, pixels, pixels_sz) != JXL_DEC_SUCCESS ) {
                    CRLog::error("LVJxlImageSource: failed to set the output buffer!");
                    res = false;
                    done = true;
                }
                break;
            case JXL_DEC_FULL_IMAGE:
                // For an animation, only the first frame is used
                decoded = true;
                done = true;
                break;
            case JXL_DEC_SUCCESS:
                done = true;
                break;
            case JXL_DEC_NEED_MORE_INPUT:
                CRLog::error("LVJxlImageSource: truncated image data!");
                res = false;
                done = true;
                break;
            case JXL_DEC_ERROR:
            default:
                CRLog::error("LVJxlImageSource: decoder error!");
                res = false;
                done = true;
                break;
        }
    }
    if ( callback ) {
        res = res && decoded;
        callback->OnStartDecode(this);
        if ( res ) {
            // RGBA bytes -> crengine 0xAARRGGBB with inverted alpha (0 - opaque)
            lUInt32 * row = (lUInt32 *)malloc(sizeof(lUInt32) * _width);
            if ( row ) {
                const lUInt8 * src = pixels;
                for ( int y = 0; y < _height; y++ ) {
                    for ( int x = 0; x < _width; x++, src += 4 )
                        row[x] = ((lUInt32)(src[3] ^ 0xFF) << 24) | ((lUInt32)src[0] << 16)
                                | ((lUInt32)src[1] << 8) | (lUInt32)src[2];
                    callback->OnLineDecoded(this, y, row);
                }
                free(row);
            } else {
                res = false;
            }
        }
        callback->OnEndDecode(this, !res);
    }
    free(pixels);
    JxlDecoderDestroy(decoder);
    free(data);
    return res;
}

bool LVJxlImageSource::CheckPattern( const lUInt8 * buf, int len )
{
    JxlSignature sig = JxlSignatureCheck(buf, (size_t)len);
    return sig == JXL_SIG_CODESTREAM || sig == JXL_SIG_CONTAINER;
}

#endif  // (USE_LIBJXL==1)
