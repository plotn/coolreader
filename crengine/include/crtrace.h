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
#ifndef __CRTRACE
#define __CRTRACE 1

#include "lvstring.h"

struct endtrace {
    endtrace() {}
};

class crtrace {
    lString8 buffer_;
public:
    crtrace() : buffer_()  {}
    crtrace(const char *c) : buffer_(c) {}
    virtual ~crtrace() { flush(); }
    void flush() {
        CRLog::info(buffer_.c_str());
        buffer_.clear();
    }

    crtrace& operator << (const char *s) {
        buffer_.append(s);
        return *this;
    }

    crtrace& operator << (const lString8& ls8) {
        buffer_.append(ls8);
        return *this;
    }

    crtrace& operator << (const lString32& ls32) {
        buffer_.append(UnicodeToUtf8(ls32));
        return *this;
    }

    crtrace& operator << (int i) {
        buffer_.append(lString8::itoa(i));
        return *this;
    }

    void operator << (const endtrace&) {
        flush();
    }

};

#endif
