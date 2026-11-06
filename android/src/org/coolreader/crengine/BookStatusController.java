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
package org.coolreader.crengine;

import java.util.ArrayList;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.db.CRDBService;

/**
 * Book reading status and rating: mark as read/reading, star rating, and the "mark the book as
 * reading?" prompt shown after several pages.
 *
 * <p>Phase B2a of the refactoring; CoolReader keeps thin delegates, so all call sites are
 * unchanged.
 */
public class BookStatusController {

  private final CoolReader cr;

  public BookStatusController(CoolReader cr) {
    this.cr = cr;
  }

  private CRDBService.LocalBinder db() {
    return cr.getDB();
  }

  public void askBookStars(FileInfo book) {
    BackgroundThread.instance()
        .postGUI(
            () -> {
              ArrayList<String> sButtons = new ArrayList<String>();
              sButtons.add("*" + cr.getString(R.string.book_info_rating));
              sButtons.add(cr.getString(R.string.mi_book_rate_5));
              sButtons.add(cr.getString(R.string.mi_book_rate_4));
              sButtons.add(cr.getString(R.string.mi_book_rate_3));
              sButtons.add(cr.getString(R.string.mi_book_rate_2));
              sButtons.add(cr.getString(R.string.mi_book_rate_1));
              sButtons.add(cr.getString(R.string.mi_book_rate_0));
              sButtons.add(cr.getString(R.string.str_cancel));
              SomeButtonsToolbarDlg.showDialog(
                  cr,
                  cr.getReaderView().getSurface(),
                  10,
                  true,
                  "",
                  sButtons,
                  null,
                  (o22, btnPressed) -> {
                    if (btnPressed.equals(cr.getString(R.string.mi_book_rate_5))) {
                      setBookRate(book, 5);
                    }
                    if (btnPressed.equals(cr.getString(R.string.mi_book_rate_4))) {
                      setBookRate(book, 4);
                    }
                    if (btnPressed.equals(cr.getString(R.string.mi_book_rate_3))) {
                      setBookRate(book, 3);
                    }
                    if (btnPressed.equals(cr.getString(R.string.mi_book_rate_2))) {
                      setBookRate(book, 2);
                    }
                    if (btnPressed.equals(cr.getString(R.string.mi_book_rate_1))) {
                      setBookRate(book, 1);
                    }
                    if (btnPressed.equals(cr.getString(R.string.mi_book_rate_0))) {
                      setBookRate(book, 0);
                    }
                  });
            },
            200);
  }

  public void setBookState(FileInfo book1, int state) {
    Services.getHistory()
        .getOrCreateBookInfo(
            db(),
            book1,
            bookInfo -> {
              book1.setReadingState(state);
              BookInfo bi = new BookInfo(book1);
              db().saveBookInfo(bi);
              db().flush();
              if (bookInfo.getFileInfo() != null) {
                bookInfo.getFileInfo().setReadingState(state);
                if (bookInfo.getFileInfo().parent != null)
                  cr.directoryUpdated(bookInfo.getFileInfo().parent, bookInfo.getFileInfo());
              }
              BookInfo bi2 = Services.getHistory().getBookInfo(book1);
              if (bi2 != null) bi2.getFileInfo().setFileProperties(book1);
            });
  }

  public void setBookRate(FileInfo book1, int rate) {
    Services.getHistory()
        .getOrCreateBookInfo(
            db(),
            book1,
            bookInfo -> {
              book1.setRate(rate);
              BookInfo bi = new BookInfo(book1);
              db().saveBookInfo(bi);
              db().flush();
              if (bookInfo.getFileInfo() != null) {
                bookInfo.getFileInfo().setRate(rate);
                if (bookInfo.getFileInfo().parent != null)
                  cr.directoryUpdated(bookInfo.getFileInfo().parent, bookInfo.getFileInfo());
              }
              BookInfo bi2 = Services.getHistory().getBookInfo(book1);
              if (bi2 != null) bi2.getFileInfo().setFileProperties(book1);
            });
  }

  public void setBookRateAndReadingState(FileInfo book1, int rate, int state) {
    Services.getHistory()
        .getOrCreateBookInfo(
            db(),
            book1,
            bookInfo -> {
              book1.setRate(rate);
              book1.setReadingState(state);
              BookInfo bi = new BookInfo(book1);
              db().saveBookInfo(bi);
              db().flush();
              if (bookInfo.getFileInfo() != null) {
                bookInfo.getFileInfo().setRate(rate);
                bookInfo.getFileInfo().setReadingState(state);
                if (bookInfo.getFileInfo().parent != null)
                  cr.directoryUpdated(bookInfo.getFileInfo().parent, bookInfo.getFileInfo());
              }
              BookInfo bi2 = Services.getHistory().getBookInfo(book1);
              if (bi2 != null) bi2.getFileInfo().setFileProperties(book1);
            });
  }

  public boolean willBeCheckAskReading(FileInfo book, PositionProperties props, int pagesCnt) {
    if ((!book.askedMarkReading)
        && (book.getReadingState() != FileInfo.STATE_READING)
        && (props.pageNumber + 1 < 15)) {
      if (!book.arrReadBeg.contains(props.pageNumber)) book.arrReadBeg.add(props.pageNumber);
      if (book.arrReadBeg.size() > pagesCnt) {
        return true;
      }
    }
    return false;
  }

  public void checkAskReading(
      FileInfo book, PositionProperties props, int pagesCnt, final boolean openBrowser) {
    if ((!book.askedMarkReading)
        && (book.getReadingState() != FileInfo.STATE_READING)
        && (props.pageNumber + 1 < 15)) {
      if (!book.arrReadBeg.contains(props.pageNumber)) book.arrReadBeg.add(props.pageNumber);
      boolean bDontAsk = cr.settings().getBool(Settings.PROP_APP_HIDE_STATE_DIALOGS, false);
      if ((book.arrReadBeg.size() > pagesCnt) && (!bDontAsk)) {
        book.askedMarkReading = true;
        final FileInfo book1 = book;
        BackgroundThread.instance()
            .postGUI(
                () -> {
                  ArrayList<String> sButtons = new ArrayList<String>();
                  sButtons.add("*" + cr.getString(R.string.mark_book_as_reading));
                  sButtons.add(cr.getString(R.string.str_yes));
                  sButtons.add(cr.getString(R.string.str_no));
                  SomeButtonsToolbarDlg.showDialog(
                      cr,
                      cr.getReaderView().getSurface(),
                      10,
                      true,
                      "",
                      sButtons,
                      null,
                      (o22, btnPressed) -> {
                        if (btnPressed.equals(cr.getString(R.string.str_yes))) {
                          Services.getHistory()
                              .getOrCreateBookInfo(
                                  db(),
                                  book1,
                                  bookInfo -> {
                                    book1.setReadingState(FileInfo.STATE_READING);
                                    BookInfo bi = new BookInfo(book1);
                                    db().saveBookInfo(bi);
                                    db().flush();
                                    if (bookInfo.getFileInfo() != null) {
                                      bookInfo
                                          .getFileInfo()
                                          .setReadingState(FileInfo.STATE_READING);
                                      if (bookInfo.getFileInfo().parent != null)
                                        cr.directoryUpdated(
                                            bookInfo.getFileInfo().parent, bookInfo.getFileInfo());
                                    }
                                    BookInfo bi2 = Services.getHistory().getBookInfo(book1);
                                    if (bi2 != null) bi2.getFileInfo().setFileProperties(book1);
                                    if (openBrowser)
                                      cr.showBrowser(
                                          !cr.isBrowserCreated()
                                              ? cr.getReaderView().getOpenedFileInfo()
                                              : null,
                                          "");
                                  });
                        } else {
                          if (openBrowser)
                            cr.showBrowser(
                                !cr.isBrowserCreated()
                                    ? cr.getReaderView().getOpenedFileInfo()
                                    : null,
                                "");
                        }
                      });
                },
                200);
      }
    }
  }
}
