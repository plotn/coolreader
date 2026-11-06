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

#ifndef __LVRARARC_H_INCLUDED__
#define __LVRARARC_H_INCLUDED__

#include "crsetup.h"

#if (USE_UNRAR==1)

#include "lvarccontainerbase.h"

class LVRarArc : public LVArcContainerBase
{
public:
    LVRarArc( LVStreamRef stream ) : LVArcContainerBase(stream)
    {
    }
    virtual ~LVRarArc()
    {
    }

    virtual LVStreamRef OpenStream( const lChar32 * fname, lvopen_mode_t mode );
    virtual int ReadContents();

    static LVArcContainerBase * OpenArchieve( LVStreamRef stream );
};

#endif  // (USE_UNRAR==1)

#endif  // __LVRARARC_H_INCLUDED__
