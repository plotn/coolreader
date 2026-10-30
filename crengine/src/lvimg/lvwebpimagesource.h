/** @file lvwebpimagesource.h
    @brief library private stuff: webp image decoder (libwebp)

    Ported from crengine-ng (Aleksey Chernov).
    This source code is distributed under the terms of
    GNU General Public License.

    See LICENSE file for details.

*/

#ifndef __LVWEBPIMAGESOURCE_H_INCLUDED__
#define __LVWEBPIMAGESOURCE_H_INCLUDED__

#include "crsetup.h"

#if (USE_LIBWEBP==1)

#include "lvnodeimagesource.h"

class LVWebPImageSource : public LVNodeImageSource
{
public:
    LVWebPImageSource( ldomNode * node, LVStreamRef stream );
    virtual ~LVWebPImageSource();
    virtual void   Compact();
    virtual bool   Decode( LVImageDecoderCallback * callback );
    static bool CheckPattern( const lUInt8 * buf, int len );
};

#endif  // (USE_LIBWEBP==1)

#endif  // __LVWEBPIMAGESOURCE_H_INCLUDED__
