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

#ifndef __LVSTORAGEOBJECT_H_INCLUDED__
#define __LVSTORAGEOBJECT_H_INCLUDED__

#include "lvref.h"
#include "lvstream_types.h"

class LVContainer;

class LVStorageObject : public LVRefCounter
{
public:
    // construction/destruction
    //LVStorageObject() {  }
    virtual ~LVStorageObject() { }
    // storage object methods
    /// returns true for container (directory), false for stream (file)
    virtual bool IsContainer()
    {
        return false;
    }
    /// returns stream/container name, may be NULL if unknown
    virtual const lChar32 * GetName()
    {
        return NULL;
    }
    /// sets stream/container name, may be not implemented for some objects
    virtual void SetName(const lChar32 * name)
    {
    }
    /// returns parent container, if opened from container
    virtual LVContainer * GetParentContainer()
    {
        return NULL;
    }
    /// returns object size (file size or directory entry count)
    virtual lverror_t GetSize( lvsize_t * pSize ) = 0;
    /// returns object size (file size or directory entry count)
    virtual lvsize_t GetSize( )
    {
        lvsize_t sz;
        if ( GetSize( &sz )!=LVERR_OK )
            return LV_INVALID_SIZE;
        return sz;
    }
};

#endif  // __LVSTORAGEOBJECT_H_INCLUDED__
