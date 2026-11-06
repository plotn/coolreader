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

#ifndef __LV_EMBEDDEDFONT_H_INCLUDED__
#define __LV_EMBEDDEDFONT_H_INCLUDED__

#include "crsetup.h"
#include "lvstring.h"
#include "lvptrvec.h"

class SerialBuf;

class LVEmbeddedFontDef {
    lString32 _url;
    lString8 _face;
    bool _bold;
    bool _italic;
public:
    LVEmbeddedFontDef(lString32 url, lString8 face, bool bold, bool italic) :
            _url(url), _face(face), _bold(bold), _italic(italic) {
    }

    LVEmbeddedFontDef() : _bold(false), _italic(false) {
    }

    const lString32 &getUrl() { return _url; }

    const lString8 &getFace() { return _face; }

    bool getBold() { return _bold; }

    bool getItalic() { return _italic; }

    void setFace(const lString8 &face) { _face = face; }

    void setBold(bool bold) { _bold = bold; }

    void setItalic(bool italic) { _italic = italic; }

    bool serialize(SerialBuf &buf);

    bool deserialize(SerialBuf &buf);
};

class LVEmbeddedFontList : public LVPtrVector<LVEmbeddedFontDef> {
public:
    LVEmbeddedFontDef *findByUrl(lString32 url);

    void add(LVEmbeddedFontDef *def) { LVPtrVector<LVEmbeddedFontDef>::add(def); }

    bool add(lString32 url, lString8 face, bool bold, bool italic);

    bool add(lString32 url) { return add(url, lString8::empty_str, false, false); }

    bool addAll(LVEmbeddedFontList &list);

    void set(LVEmbeddedFontList &list) {
        clear();
        addAll(list);
    }

    bool serialize(SerialBuf &buf);

    bool deserialize(SerialBuf &buf);
};

#endif // __LV_EMBEDDEDFONT_H_INCLUDED__
