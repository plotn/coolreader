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
#ifndef WOLEXPORTDLG_H
#define WOLEXPORTDLG_H

#include <qglobal.h>
#if QT_VERSION >= 0x050000
#include <QtWidgets/QDialog>
#else
#include <QtGui/QDialog>
#endif

namespace Ui {
    class WolExportDlg;
}

class WolExportDlg : public QDialog {
    Q_OBJECT
public:
    WolExportDlg(QWidget *parent = 0);
    ~WolExportDlg();

    int getBitsPerPixel() { return m_bpp; }
    int getTocLevels() { return m_tocLevels; }
protected:
    void changeEvent(QEvent *e);

private:
    Ui::WolExportDlg *m_ui;
    int m_tocLevels;
    int m_bpp;

private slots:
    void on_buttonBox_accepted();
    void on_cbTocLevels_currentIndexChanged(int index);
    void on_cbBitsPerPixel_currentIndexChanged(int index);
};

#endif // WOLEXPORTDLG_H
