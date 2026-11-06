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
#ifndef FILEPROPSDLG_H
#define FILEPROPSDLG_H

#include <qglobal.h>
#if QT_VERSION >= 0x050000
#include <QtWidgets/QDialog>
#else
#include <QtGui/QDialog>
#endif

namespace Ui {
    class FilePropsDialog;
}

class CR3View;
class LVDocView;

class FilePropsDialog : public QDialog {
    Q_OBJECT
public:
    ~FilePropsDialog();

    static bool showDlg( QWidget * parent, CR3View * docView );

protected:
    QString getDocText( const char * path, const char * delim );
    QString getDocAuthors( const char * path, const char * delim );
    void fillItems();
    void addPropLine( QString name, QString value );
    void addInfoSection( QString name );
    explicit FilePropsDialog(QWidget *parent, CR3View * docView );
    void changeEvent(QEvent *e);
    virtual void closeEvent ( QCloseEvent * event );
    QStringList prop;
    QStringList value;

private:
    Ui::FilePropsDialog *m_ui;
    CR3View * _cr3v;
    LVDocView * _docview;
};

#endif // FILEPROPSDLG_H
