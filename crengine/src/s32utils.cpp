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

// lvfonttest.cpp

#include "../include/crsetup.h"
#ifdef __SYMBIAN32__

#include <e32base.h>
#include <w32std.h>

#include "../include/s32utils.h"
#include "../include/lvstream.h"


void DrawBuf2DC(CWindowGc &dc, int x, int y, LVDrawBuf * buf, unsigned long * palette, int scale )
{

    TUint16 *drawpixels;
		int dwidth = buf->GetWidth()*scale;
		int width = buf->GetWidth();
    
    int bytesPerRow = (width * buf->GetBitsPerPixel() + 7) / 8;
    CFbsBitmap* offScreenBitmap = new (ELeave) CFbsBitmap();
		User::LeaveIfError(offScreenBitmap->Create(TSize(buf->GetWidth()*scale, buf->GetHeight()*scale), EColor64K));
		
		// create an off-screen device and context
		CGraphicsContext* bitmapContext=NULL;
		CFbsBitmapDevice* bitmapDevice = CFbsBitmapDevice::NewL(offScreenBitmap);
		User::LeaveIfError(bitmapDevice->CreateContext(bitmapContext));

		offScreenBitmap->LockHeap();
		drawpixels = (TUint16 *)offScreenBitmap->DataAddress();
		offScreenBitmap->UnlockHeap();
    
    int pixelsPerByte = (8 / buf->GetBitsPerPixel());
    int mask = (1<<buf->GetBitsPerPixel()) - 1;
        
    for (int yy=0; yy<buf->GetHeight(); yy++)
    {
       unsigned char * src = buf->GetScanLine(yy);

       for (int yyi = 0; yyi<scale; yyi++)
       {
				if ( buf->GetBitsPerPixel()==32 )
          {
					for (int xx=0; xx<width; xx++)
             {
						TUint32 p32 = ((TUint32*)src)[xx];
						TUint16 p16 = ((p32&0xF80000)>>8) | ((p32&0x00FC00)>>5) | ((p32&0x0000F8)>>3);
                 for (int xxi=0; xxi<scale; xxi++)
                 {
							*drawpixels++ = p16;
                 }
             }
          }
       }
    }
		dc.BitBlt(TPoint(0, 0), offScreenBitmap);//, TRect(x, y, buf->GetWidth()*scale, buf->GetHeight()*scale));
		
		delete bitmapContext;
		delete bitmapDevice;
		delete offScreenBitmap;
}

#endif
