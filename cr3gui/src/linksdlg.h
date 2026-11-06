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

#ifndef LINKSDLG_H_INCLUDED
#define LINKSDLG_H_INCLUDED

#include "viewdlg.h"


class CRLinksDialog : public CRGUIWindowBase
{
    enum {
        BACK = 0,
        FORWARD = 1,
        LINK = 2
    };
    protected:
        int _cursorPos;
        CRViewDialog * _docwin;
        LVDocView * _docview;
        lvRect _invalidateRect;
        int _additionalButtons[2];
        int _addButtonCount;
        int _linkCount;
        int _backSize;
        int _fwdSize;
        int _currentButton;
        int _nextButton[3];
        int _prevButton[3];
        LVImageSourceRef _activeIcons[2];
        LVImageSourceRef _normalIcons[2];
        lvRect _iconRects[2];
    protected:
        virtual void Update();
        virtual void draw();
    public:
        static CRLinksDialog * create( CRGUIWindowManager * wm, CRViewDialog * docwin );
        CRLinksDialog( CRGUIWindowManager * wm, CRViewDialog * docwin );
        virtual ~CRLinksDialog() { }
        /// returns true if command is processed
        virtual bool onCommand( int command, int params );
        void invalidateCurrentSelection();
};

#endif
