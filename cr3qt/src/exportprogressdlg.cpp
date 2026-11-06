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
#include "exportprogressdlg.h"
#include "ui_exportprogressdlg.h"

ExportProgressDlg::ExportProgressDlg(QWidget *parent) :
    QDialog(parent),
    m_ui(new Ui::ExportProgressDlg)
{
    m_ui->setupUi(this);
    m_ui->progressBar->setRange(0, 100);
}

ExportProgressDlg::~ExportProgressDlg()
{
    delete m_ui;
}

void ExportProgressDlg::setPercent( int n )
{
    m_ui->progressBar->setValue(n);
    repaint();
    m_ui->progressBar->repaint();
}

void ExportProgressDlg::changeEvent(QEvent *e)
{
    QDialog::changeEvent(e);
    switch (e->type()) {
    case QEvent::LanguageChange:
        m_ui->retranslateUi(this);
        break;
    default:
        break;
    }
}
