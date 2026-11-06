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

#ifndef __LVZIPARC_H_INCLUDED__
#define __LVZIPARC_H_INCLUDED__

#include "crsetup.h"

#if (USE_ZLIB==1)

#include "lvarccontainerbase.h"
#include "lvstring.h"

class LVZipArc : public LVArcContainerBase
{
protected:
    // whether the alternative "truncated" method was used, or is to be used
    bool m_alt_reading_method = false;
public:
    LVZipArc( LVStreamRef stream );
    virtual ~LVZipArc();

    bool isAltReadingMethod() { return m_alt_reading_method; }
    void setAltReadingMethod() { m_alt_reading_method = true; }

    virtual LVStreamRef OpenStream( const char32_t * fname, lvopen_mode_t /*mode*/ );
    virtual int ReadContents();

    static LVArcContainerBase * OpenArchieve( LVStreamRef stream );
};

#endif  // (USE_ZLIB==1)

#endif  // __LVZIPARC_H_INCLUDED__
