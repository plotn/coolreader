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

// This is a new glyph cache based on hash table, significally faster item lookup.

#ifndef __LV_FONTGLYPHCACHEB_H_INCLUDED__
#define __LV_FONTGLYPHCACHEB_H_INCLUDED__

#include "lvtypes.h"
#include "lvhashtable.h"

union GlyphCacheItemData {
	lChar32 ch;
#if USE_HARFBUZZ==1
	lUInt32 gindex;
#endif
};

struct LVFontGlyphCacheItemB;

class LVFontGlobalGlyphCacheB {
private:
	LVFontGlyphCacheItemB *head;
	LVFontGlyphCacheItemB *tail;
	int size;
	int max_size;

	void removeNoLock(LVFontGlyphCacheItemB *item);

	void putNoLock(LVFontGlyphCacheItemB *item);

public:
	LVFontGlobalGlyphCacheB(int maxSize)
			: head(NULL), tail(NULL), size(0), max_size(maxSize) {
	}

	~LVFontGlobalGlyphCacheB() {
		clear();
	}

	void put(LVFontGlyphCacheItemB *item);

	void remove(LVFontGlyphCacheItemB *item);

	void refresh(LVFontGlyphCacheItemB *item);

	void clear();

	int getSize() { return size; }
};

class LVFontLocalGlyphCacheB {
private:
	LVFontGlobalGlyphCacheB *global_cache;
	LVHashTable<GlyphCacheItemData, struct LVFontGlyphCacheItemB*> hashTable;
public:
	LVFontLocalGlyphCacheB(LVFontGlobalGlyphCacheB *globalCache, int hashTableSize)
			: global_cache(globalCache), hashTable(hashTableSize) {}

	~LVFontLocalGlyphCacheB() {
		clear();
	}

	void clear();

	LVFontGlyphCacheItemB *getByChar(lChar32 ch);
#if USE_HARFBUZZ==1
	LVFontGlyphCacheItemB *getByIndex(lUInt32 index);
#endif

	void put(LVFontGlyphCacheItemB *item);

	void remove(LVFontGlyphCacheItemB *item);
};

struct LVFontGlyphCacheItemB {
	LVFontGlyphCacheItemB *prev_global;
	LVFontGlyphCacheItemB *next_global;
	LVFontGlyphCacheItemB *prev_local;
	LVFontGlyphCacheItemB *next_local;
	LVFontLocalGlyphCacheB *local_cache;
	GlyphCacheItemData data;
	lUInt16 bmp_width;
	lUInt16 bmp_height;
	lInt16 origin_x;
	lInt16 origin_y;
	lUInt16 advance;
	lUInt8 bmp[1];

	//=======================================================================
	int getSize() {
		return sizeof(LVFontGlyphCacheItemB)
			   + (bmp_width * bmp_height - 1) * sizeof(lUInt8);
	}

	static LVFontGlyphCacheItemB *newItem(LVFontLocalGlyphCacheB *local_cache, lChar32 data, int w, int h);
#if USE_HARFBUZZ==1
	static LVFontGlyphCacheItemB *newItem(LVFontLocalGlyphCacheB *local_cache, lUInt32 glyph_index, int w, int h);
#endif

	static void freeItem(LVFontGlyphCacheItemB *item);
};

#endif //__LV_FONTGLYPHCACHEB_H_INCLUDED__
