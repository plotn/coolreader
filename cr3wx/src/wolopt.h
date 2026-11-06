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

#ifndef _WOLOPT_H_
#define _WOLOPT_H_

#include <wx/wx.h>

/**
 * @short WOL export options window
 * @author Vadim Lopatin <vadim.lopatin@coolreader.org>
 * @version 0.1
 */

class
WolOptions : public wxDialog
{
    private:
        wxComboBox * cbMode;
        wxComboBox * cbLevels; 
    public:
        WolOptions( wxWindow * parent );
        virtual ~WolOptions();

        int getMode()
        {
            return cbMode->GetCurrentSelection();
        }
        int getLevels()
        {
            return cbLevels->GetCurrentSelection()+1;
        }
        void OnInitDialog(wxInitDialogEvent& event);
    private:
        DECLARE_EVENT_TABLE()
};

#endif // _WOLOPT_H_
