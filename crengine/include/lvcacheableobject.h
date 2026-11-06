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

#ifndef __LVCACHEABLEOBJECT_H_INCLUDED__
#define __LVCACHEABLEOBJECT_H_INCLUDED__

#include "lvtypes.h"

class CacheObjectListener {
public:
    virtual void onCachedObjectDeleted(lUInt32 objectId) { CR_UNUSED(objectId); }

    virtual ~CacheObjectListener() {}
};

/// object deletion listener callback function type
typedef void(*onObjectDestroyedCallback_t)(CacheObjectListener *pcache, lUInt32 pobject);

/// to handle object deletion listener
class CacheableObject {
    onObjectDestroyedCallback_t _callback;
    CacheObjectListener *_cache;
    lUInt32 _objectId;
public:
    CacheableObject();

    virtual ~CacheableObject() {
        if (_callback)
            _callback(_cache, _objectId);
    }

    virtual lUInt32 getObjectId() { return _objectId; }

    /// set callback to call on object destroy
    void setOnObjectDestroyedCallback(onObjectDestroyedCallback_t callback,
                                      CacheObjectListener *pcache) {
        _callback = callback;
        _cache = pcache;
    }
};

#endif  // __LVCACHEABLEOBJECT_H_INCLUDED__
