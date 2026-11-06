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

#ifndef VIEWDLG_H_INCLUDED
#define VIEWDLG_H_INCLUDED

#include <crgui.h>
//#ifdef WITH_DICT
#include "dictdlg.h"
//#endif



class CRViewDialog : public  CRDocViewWindow {
protected:
    lString8 _text;
    LVStreamRef _stream;
    bool _showScroll;
    bool _showFrame;
    int _lastNavigationDirection;
    lString16 _searchPattern;
	static LVRef<CRDictionary> _dict;
    virtual void draw( int pageOffset );
    virtual void draw();
public:

    int getLastNavigationDirection() { return _lastNavigationDirection; }
    void unsetLastNavigationDirection() { _lastNavigationDirection=0; }

    void prepareNextPageImage( int offset );

    void showWaitIcon() { /* _wm->showWaitIcon( lString16("cr3_wait_icon.png") );*/ }
    CRGUIAcceleratorTableRef getMenuAccelerators()
    {
        return  _wm->getAccTables().get("menu");
    }
    CRGUIAcceleratorTableRef getDialogAccelerators()
    {
        return  _wm->getAccTables().get("dialog");
    }

    void showGoToPageDialog();

    void showGoToPercentDialog();

    bool showLinksDialog();
    /// returns true if dictionaries found, shows warning window otherwise
    bool hasDictionaries();

    void showSearchDialog();

	void showDictWithVKeyboard();

    bool findText( lString16 pattern, int origin, int direction );

    int findPagesText( lString16 pattern, int origin, int direction );

	bool findInDictionary( lString16 pattern );

    void showKeymapDialog();


    /// adds XML and FictionBook tags for utf8 fb2 document
    static lString8 makeFb2Xml( const lString8 & body );
    virtual void setRect( const lvRect & rc );
    CRViewDialog(CRGUIWindowManager * wm, lString16 title, lString8 text, lvRect rect, bool showScroll, bool showFrame );

    virtual bool onCommand( int command, int params = 0 );
};

const char * getCommandName( int command, int param );
const char * getKeyName( int keyCode, int option );

#endif
