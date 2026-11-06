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
#ifndef CRTEST_H
#define CRTEST_H

#include "lvtypes.h"
#include "lvstring.h"
#include "lvstream.h"
#include "crlog.h"

#define MYASSERT(x,t) \
    if (!(x)) { \
            CRLog::error("Assertion failed at %s #%d : %s", __FILE__, __LINE__, t); \
            crFatalError(1111, "Exiting: UnitTest assertion failed"); \
    }


LVStreamRef LVCreateCompareTestStream( LVStreamRef stream1, LVStreamRef stream2 );

void runCRUnitTests();

#endif // CRTEST_H
