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

#ifndef __LV_FONTCACHE_H_INCLUDED__
#define __LV_FONTCACHE_H_INCLUDED__

#include "crsetup.h"
#include "lvfont.h"
#include "lvptrvec.h"
#include "lvstring32collection.h"
#include "lvfontdef.h"

/// font cache item
class LVFontCacheItem {
    friend class LVFontCache;

    LVFontDef _def;
    LVFontRef _fnt;
public:
    LVFontDef *getDef() { return &_def; }

    LVFontRef &getFont() { return _fnt; }

    void setFont(LVFontRef &fnt) { _fnt = fnt; }

    LVFontCacheItem(const LVFontDef &def)
            : _def(def) {}
};

/// font cache
class LVFontCache {
    LVPtrVector<LVFontCacheItem> _registered_list;
    LVPtrVector<LVFontCacheItem> _instance_list;
public:
    void clear() {
        clearFallbackFonts();
        _registered_list.clear();
        _instance_list.clear();
    }

    void gc(); // garbage collector
    void update(const LVFontDef *def, LVFontRef ref);

    void removefont(const LVFontDef *def);

    void removeDocumentFonts(int documentId);

    int length() { return _registered_list.length(); }

    void addInstance(const LVFontDef *def, LVFontRef ref);

    bool setAsPreferredFontWithBias( lString8 face, int bias, bool clearOthersBias );

    LVPtrVector<LVFontCacheItem> *getInstances() { return &_instance_list; }

    LVFontCacheItem *find(const LVFontDef *def, bool useBias=false);

    LVFontCacheItem *findFallback(lString8 face, int size);

    LVFontCacheItem *findDuplicate(const LVFontDef *def);

    LVFontCacheItem *findDocumentFontDuplicate(int documentId, lString8 name);

    /// get hash of installed fonts and fallback font
    virtual lUInt32 GetFontListHash(int documentId) {
        lUInt32 hash = 0;
        for (int i = 0; i < _registered_list.length(); i++) {
            int doc = _registered_list[i]->getDef()->getDocumentId();
            if (doc == -1 || doc == documentId) // skip document fonts
                hash = hash + _registered_list[i]->getDef()->getHash();
        }
        return hash;
    }

    virtual void getFaceList(lString32Collection &list) {
        list.clear();
        for (int i = 0; i < _registered_list.length(); i++) {
            if (_registered_list[i]->getDef()->getDocumentId() != -1)
                continue;
            lString32 name = Utf8ToUnicode(_registered_list[i]->getDef()->getTypeFace());
            if (!list.contains(name))
                list.add(name);
        }
        list.sort();
    }

    virtual void getFontFileNameList(lString32Collection &list) {
        list.clear();
        for (int i = 0; i < _registered_list.length(); i++) {
            if (_registered_list[i]->getDef()->getDocumentId() == -1) {
                lString32 name = Utf8ToUnicode(_registered_list[i]->getDef()->getName());
                if (!list.contains(name))
                    list.add(name);
            }
        }
        list.sort();
    }

    //plotn - for use in Android
    virtual void getFontFaceAndFileNameList(lString32Collection &list)
    {
        list.clear();
        for ( int i=0; i<_registered_list.length(); i++ ) {
            if (_registered_list[i]->getDef()->getDocumentId() == -1) {
                lString32 name = Utf8ToUnicode( _registered_list[i]->getDef()->getTypeFace() );
                lString32 fileName = Utf8ToUnicode(_registered_list[i]->getDef()->getName());
                if (!list.contains(name + "~" + fileName))
                    list.add(name + "~" + fileName);
            }
        }
        list.sort();
    }
    //\plotn

    virtual void getAvailableFontWeights(LVArray<int>& weights, lString8 faceName);

    virtual void clearFallbackFonts() {
        for (int i = 0; i < _instance_list.length(); i++) {
            LVFontRef fontRef = _instance_list[i]->getFont();
            if (!fontRef.isNull())
                fontRef->setFallbackFont(LVFontRef());
        }
        for (int i = 0; i < _registered_list.length(); i++) {
            LVFontRef fontRef = _registered_list[i]->getFont();
            if (!fontRef.isNull())
                fontRef->setFallbackFont(LVFontRef());
        }
    }

    LVFontCache() {}

    virtual ~LVFontCache() {}
};

#endif  // __LV_FONTCACHE_H_INCLUDED__
