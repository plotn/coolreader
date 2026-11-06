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

#ifndef __LVASSETCONTAINERFACTORY_H_INCLUDED__
#define __LVASSETCONTAINERFACTORY_H_INCLUDED__

#include "lvstream.h"
#include "lvcontainer.h"

/// factory to handle filesystem access for paths started with ASSET_PATH_PREFIX (@ sign)
class LVAssetContainerFactory {
public:
    virtual LVContainerRef openAssetContainer(lString32 path) = 0;
    virtual LVStreamRef openAssetStream(lString32 path) = 0;
    LVAssetContainerFactory() {}
    virtual ~LVAssetContainerFactory() {}
};

#endif  // __LVASSETCONTAINERFACTORY_H_INCLUDED__
