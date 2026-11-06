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

#ifndef _CR3_TOC_H_
#define _CR3_TOC_H_

#include <wx/wx.h>
#include <wx/treectrl.h>
#include <crengine.h>

/**
 * @short WOL export options window
 */

class
TocDialog : public wxDialog
{
    private:
        wxTreeCtrl * _tree;
        LVTocItem *  _toc;
        LVTocItem *  _selection;
        void addTocItems( LVTocItem * tocitem, const wxTreeItemId & treeitem, ldomXPointer pos, wxTreeItemId & bestPosMatchNode );
    public:
        TocDialog( wxWindow * parent, LVTocItem * toc, lString32 title, ldomXPointer currentPos );
        virtual ~TocDialog();
        LVTocItem * getSelection() { return _selection; }
        void OnInitDialog(wxInitDialogEvent& event);
        void OnItemActivated(wxTreeEvent& event);
        void OnSelChanged(wxTreeEvent& event);
    private:
        DECLARE_EVENT_TABLE()
};

#endif // _CR3_TOC_H_
