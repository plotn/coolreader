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
#ifndef SEARCHDLG_H
#define SEARCHDLG_H

#include <lvstring.h>
#include <QDialog>

namespace Ui {
    class SearchDialog;
}

class CR3View;

class SearchDialog : public QDialog {
    Q_OBJECT
public:
    static bool showDlg( QWidget * parent, CR3View * docView );
    bool findText( lString32 pattern, int origin, bool reverse, bool caseInsensitive );
protected:
    SearchDialog(QWidget *parent, CR3View * docView);
    ~SearchDialog();
    void changeEvent(QEvent *e);
    void closeEvent(QCloseEvent* e);

private:
    Ui::SearchDialog *ui;
    CR3View * _docview;
    lString32 _lastPattern;
    static SearchDialog* _instance;
private slots:
    void on_btnFindNext_clicked();
    void on_btnClose_clicked();
};

#endif // SEARCHDLG_H
