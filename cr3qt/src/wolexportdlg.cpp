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
#include "wolexportdlg.h"
#include "ui_wolexportdlg.h"

WolExportDlg::WolExportDlg(QWidget *parent) :
    QDialog(parent),
    m_ui(new Ui::WolExportDlg)
{
    m_bpp = 2;
    m_tocLevels = 3;
    m_ui->setupUi(this);
    m_ui->cbBitsPerPixel->setCurrentIndex(1);
    m_ui->cbTocLevels->setCurrentIndex(2);
}

WolExportDlg::~WolExportDlg()
{
    delete m_ui;
}

void WolExportDlg::changeEvent(QEvent *e)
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

void WolExportDlg::on_cbBitsPerPixel_currentIndexChanged(int index)
{
    m_bpp = index+1;
}

void WolExportDlg::on_cbTocLevels_currentIndexChanged(int index)
{
    m_tocLevels = index+1;
}

void WolExportDlg::on_buttonBox_accepted()
{
    accept();
}
