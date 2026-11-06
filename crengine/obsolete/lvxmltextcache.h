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

#ifndef __LVXMLTEXTCACHE_H_INCLUDED__
#define __LVXMLTEXTCACHE_H_INCLUDED__

#include "lvtextfilebase.h"

/** @brief document text cache
    To read fragments of document text on demand.
*/
class LVXMLTextCache : public LVTextFileBase
{
private:
    struct cache_item
    {
        cache_item * next;
        lUInt32      pos;
        lUInt32      size;
        lUInt32      flags;
        lString32    text;
        cache_item( lString32 & txt )
            : next(NULL), pos(0), size(0), flags(0), text(txt)
        {
        }
    };

    cache_item * m_head;
    lUInt32    m_max_itemcount;
    lUInt32    m_max_charcount;

    void cleanOldItems( lUInt32 newItemChars );

    /// adds new item
    void addItem( lString32 & str );

public:
    /// returns true if format is recognized by parser
    virtual bool CheckFormat() {
        return true;
    }
    /// parses input stream
    virtual bool Parse() {
        return true;
    }
    /// constructor
    LVXMLTextCache( LVStreamRef stream, lUInt32 max_itemcount, lUInt32 max_charcount )
        : LVTextFileBase( stream ), m_head(NULL)
        , m_max_itemcount(max_itemcount)
        , m_max_charcount(max_charcount)
    {
    }
    /// destructor
    virtual ~LVXMLTextCache();
    /// reads text from cache or input stream
    lString32 getText( lUInt32 pos, lUInt32 size, lUInt32 flags );
};

#endif  // __LVXMLTEXTCACHE_H_INCLUDED__
