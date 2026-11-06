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

#ifndef SCRKBD_H_INCLUDED
#define SCRKBD_H_INCLUDED

#include "mainwnd.h"


class CRScreenKeyboard : public CRGUIWindowBase
{
protected:
    lString16 & _buffer;
    lString16 _value;
    CRMenuSkinRef _skin;
    lString16 _title;
    int _resultCmd;
    lChar16 _lastDigit;
    int _rows;
    int _cols;
    lString16Collection _keymap;
    virtual void draw();
    virtual lChar16 digitsToChar( lChar16 digit1, lChar16 digit2 );
    bool digitEntered( lChar16 c );
public:
	void setDefaultLayout();
	void setLayout( CRKeyboardLayoutRef layout );
    CRScreenKeyboard(CRGUIWindowManager * wm, int id, const lString16 & caption, lString16 & buffer, lvRect & rc);

    virtual ~CRScreenKeyboard() { }

    //virtual const lvRect & getRect();

    //virtual lvPoint getSize();

    /// returns true if command is processed
    virtual bool onCommand( int command, int params );

};


#endif
