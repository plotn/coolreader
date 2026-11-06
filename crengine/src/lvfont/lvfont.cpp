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

#include "lvfont.h"

/**
 * Max width of -/./,/!/? to use for visial alignment by width
 */
int LVFont::getVisualAligmentWidth() {
    FONT_GUARD
    if (_visual_alignment_width == -1) {
        //lChar32 chars[] = { getHyphChar(), ',', '.', '!', ':', ';', 0 };
        lChar32 chars[] = {getHyphChar(), ',', '.', '!', ':', ';',
                           (lChar32) U'\xff0c', (lChar32) U'\x3302', (lChar32) U'\xff01', 0};
        //                  (lChar32)U'，', (lChar32)U'。', (lChar32)U'！', 0 };
        //                  65292 12290 65281
        //                  ff0c 3002 ff01
        int maxw = 0;
        for (int i = 0; chars[i]; i++) {
            int w = getCharWidth(chars[i]);
            if (w > maxw)
                maxw = w;
        }
        _visual_alignment_width = maxw;
    }
    return _visual_alignment_width;
}

static inline bool isFullShapingChar(lChar32 ch) {
    if (ch < 0x0590)
        return false;
    if (ch <= 0x08FF)  // Hebrew, Arabic, Syriac, Thaana, NKo, Samaritan, Mandaic, Arabic ext.
        return true;
    if (ch < 0x0900)
        return false;
    if (ch <= 0x109F)  // Indic (Devanagari..Sinhala), Thai, Lao, Tibetan, Myanmar
        return true;
    if (ch >= 0x1100 && ch <= 0x11FF) // Hangul Jamo (conjoining)
        return true;
    if (ch >= 0x1700 && ch <= 0x1C4F) // Philippine, Khmer, Mongolian, Limbu, Tai, Buginese, Balinese, Sundanese, Batak, Lepcha
        return true;
    if (ch >= 0xA800 && ch <= 0xAAFF) // Syloti Nagri, Phags-pa, Saurashtra, Devanagari ext., Kayah Li, Rejang, Javanese, Cham, Myanmar ext., Tai Viet
        return true;
    if (ch >= 0xABC0 && ch <= 0xABFF) // Meetei Mayek
        return true;
    if (ch >= 0xFB1D && ch <= 0xFDFF) // Hebrew and Arabic presentation forms A
        return true;
    if (ch >= 0xFE70 && ch <= 0xFEFF) // Arabic presentation forms B
        return true;
    if (ch >= 0x10A00 && ch <= 0x10A5F) // Kharoshthi
        return true;
    if (ch >= 0x11000 && ch <= 0x11FFF) // Brahmi and other historic Indic scripts
        return true;
    if (ch >= 0x1E900 && ch <= 0x1E95F) // Adlam
        return true;
    return false;
}

bool lvTextNeedsFullShaping(const lChar32 * text, int len) {
    for (int i = 0; i < len; i++) {
        if (isFullShapingChar(text[i]))
            return true;
    }
    return false;
}

/// to compare two fonts
bool operator==(const LVFont &r1, const LVFont &r2) {
    if (&r1 == &r2)
        return true;
    return r1.getSize() == r2.getSize()
           && r1.getWeight() == r2.getWeight()
           && r1.getItalic() == r2.getItalic()
           && r1.getFontFamily() == r2.getFontFamily()
           && r1.getTypeFace() == r2.getTypeFace()
           && r1.getShapingMode() == r2.getShapingMode()
           && r1.getKerning() == r2.getKerning()
           && r1.getHintingMode() == r2.getHintingMode();
}
