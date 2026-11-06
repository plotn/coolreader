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
#ifndef CR3MAIN_H_INCLUDED
#define CR3MAIN_H_INCLUDED


#ifndef CRSKIN
#define CRSKIN "/usr/share/crengine"
#endif

bool initHyph(const char * fname);

void ShutdownCREngine();

#if (USE_FREETYPE==1)
bool getDirectoryFonts( lString16Collection & pathList, lString16 ext, lString16Collection & fonts, bool absPath );
#endif

bool InitCREngine( const char * exename, lString16Collection & fontPathList );

void InitCREngineLog( const char * cfgfile );

bool loadKeymaps(CRGUIWindowManager & winman,  const char * locations[] );

#endif
