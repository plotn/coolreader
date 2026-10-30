/** @file lvjxlimagesource.h
    @brief library private stuff: JPEG XL image decoder (libjxl)

    Based on crengine-ng (Aleksey Chernov).
    This source code is distributed under the terms of
    GNU General Public License.

    See LICENSE file for details.

*/

#ifndef __LVJXLIMAGESOURCE_H_INCLUDED__
#define __LVJXLIMAGESOURCE_H_INCLUDED__

#include "crsetup.h"

#if (USE_LIBJXL==1)

#include "lvnodeimagesource.h"

class LVJxlImageSource : public LVNodeImageSource
{
public:
    LVJxlImageSource( ldomNode * node, LVStreamRef stream );
    virtual ~LVJxlImageSource();
    virtual void   Compact();
    virtual bool   Decode( LVImageDecoderCallback * callback );
    static bool CheckPattern( const lUInt8 * buf, int len );
};

#endif  // (USE_LIBJXL==1)

#endif  // __LVJXLIMAGESOURCE_H_INCLUDED__
