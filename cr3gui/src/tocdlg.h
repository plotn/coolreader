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

#ifndef TOCDLG_H_INCLUDED
#define TOCDLG_H_INCLUDED

#include "mainwnd.h"
#include "numedit.h"

class CRTOCDialog : public CRNumberEditDialog
{
    protected:
        LVPtrVector<LVTocItem, false> _items;
        LVFontRef _font;
        int _itemHeight;
        int _topItem;
        int _pageItems;
        LVDocView * _docview;

        virtual void draw();
    public:
        CRTOCDialog( CRGUIWindowManager * wm, lString16 title, int resultCmd, int pageCount, LVDocView * docview );
        virtual ~CRTOCDialog()
        {
        }
        bool digitEntered( lChar16 c );
        int getCurItemIndex();

        /// returns true if command is processed
        virtual bool onCommand( int command, int params );
};


#endif
