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
#ifndef EXPORTPROGRESSDLG_H
#define EXPORTPROGRESSDLG_H

#include <qglobal.h>
#if QT_VERSION >= 0x050000
#include <QtWidgets/QDialog>
#else
#include <QtGui/QDialog>
#endif

namespace Ui {
    class ExportProgressDlg;
}

class ExportProgressDlg : public QDialog {
    Q_OBJECT
public:
    ExportProgressDlg(QWidget *parent = 0);
    ~ExportProgressDlg();

    void setPercent( int n );

protected:
    void changeEvent(QEvent *e);

private:
    Ui::ExportProgressDlg *m_ui;
};

#endif // EXPORTPROGRESSDLG_H
