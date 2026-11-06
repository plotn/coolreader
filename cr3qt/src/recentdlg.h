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
#ifndef RecentBooksDlg_H
#define RecentBooksDlg_H

#include <qglobal.h>
#if QT_VERSION >= 0x050000
#include <QtWidgets/QDialog>
#else
#include <QtGui/QDialog>
#endif
#include <QModelIndex>

namespace Ui {
    class RecentBooksDlg;
}

class CR3View;

class RecentBooksDlg : public QDialog {
    Q_OBJECT
    Q_DISABLE_COPY(RecentBooksDlg)
public:
    virtual ~RecentBooksDlg();

    static bool showDlg( QWidget * parent, CR3View * docView );
protected:
    explicit RecentBooksDlg(QWidget *parent, CR3View * docView );
    virtual void changeEvent(QEvent *e);
    virtual void closeEvent ( QCloseEvent * event );

private:
    Ui::RecentBooksDlg *m_ui;
    CR3View * m_docview;
    void openBook( int index );
private slots:
    void on_actionClearAll_triggered();
    void on_actionRemoveItem_triggered();
    void on_tableWidget_customContextMenuRequested(QPoint pos);
    void on_tableWidget_doubleClicked(QModelIndex index);
    void on_buttonBox_rejected();
    void on_buttonBox_accepted();
};

#endif // RecentBooksDlg_H
