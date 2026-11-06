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

#ifndef RECENTDLG_H_INCLUDED
#define RECENTDLG_H_INCLUDED

#include "fsmenu.h"

class CRRecentBooksMenu : public CRFullScreenMenu
{
private:
    lString16 _helpText;
    int _helpHeight;
    LVPtrVector<CRFileHistRecord> * _files;
    bool removeItem( int index );
public:
    CRRecentBooksMenu(CRGUIWindowManager * wm, LVDocView * docview, int numItems, lvRect & rc);

    virtual ~CRRecentBooksMenu() { }

#ifdef CR_POCKETBOOK
    void showContextMenu();
    void handleContextMenu(int index);
#endif
    virtual bool onCommand( int command, int params );
};



#endif
