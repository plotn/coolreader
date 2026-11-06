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
package org.eink_onyx_reflections;

public enum UpdateMode {
	None,
	DU,                         // black/white screen update
	GU,                         // 16 level gray partial update
	GU_FAST,                    // fast GU update mode, deprecated
	GC,                         // 16 level gray full screen update
	GCC,
	ANIMATION,                  // black/white screen update, faster than DU, but lower quality
	ANIMATION_QUALITY,          // optimized animation mode with dither
	ANIMATION_MONO,
	ANIMATION_X,
	GC4,                        // 4 level gray full screen update, deprecated
	REGAL,                      // optimized 16 level partial update mode for text pages
	REGAL_D,                    // same as REGAL now ???
	DU_QUALITY,                 // optimized DU mode with dither
	HAND_WRITING_REPAINT_MODE
}
