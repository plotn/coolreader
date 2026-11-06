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

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Map;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.db.CalendarStats;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

/**
 * Builds and shows the "Book info" dialog: system, file, position and book metadata sections.
 *
 * <p>Phase B2b of the refactoring; CoolReader keeps thin delegates, so all call sites are
 * unchanged.
 */
public class BookInfoController {

  private static final Logger log = L.create("cr");

  private final CoolReader cr;

  public BookInfoController(CoolReader cr) {
    this.cr = cr;
  }

  private abstract class BodyTask implements Engine.EngineTask {
    public void done() {
      // override to do something useful
    }

    public void fail(Exception e) {
      log.e(
          "Task " + this.getClass().getSimpleName() + " is failed with exception " + e.getMessage(),
          e);
    }
  }

  public void bookInfoAddPublisher(FileInfo fi, ArrayList<BookInfoEntry> itemsBook) {
    boolean isEmpty = true;
    if (!StrUtils.isEmptyStr(fi.publname)) isEmpty = false;
    if (!StrUtils.isEmptyStr(fi.publisher)) isEmpty = false;
    if (!StrUtils.isEmptyStr(fi.publcity)) isEmpty = false;
    if (!StrUtils.isEmptyStr(fi.getPublyear())) isEmpty = false;
    if (!StrUtils.isEmptyStr(fi.publisbn)) isEmpty = false;
    if (fi.publseries != null) {
      String s = fi.publseries;
      if (fi.publseriesNumber > 0) isEmpty = false;
    }
    if (isEmpty) return;
    itemsBook.add(new BookInfoEntry("section", "section.book_publisher", "section"));
    if (!StrUtils.isEmptyStr(fi.publname)) {
      itemsBook.add(new BookInfoEntry("book.publname", fi.publname, "text"));
    }
    if (!StrUtils.isEmptyStr(fi.publisher)) {
      itemsBook.add(new BookInfoEntry("book.publisher", fi.publisher, "text"));
    }
    if (!StrUtils.isEmptyStr(fi.publcity)) {
      itemsBook.add(new BookInfoEntry("book.publcity", fi.publcity, "text"));
    }
    if (!StrUtils.isEmptyStr(fi.getPublyear())) {
      itemsBook.add(new BookInfoEntry("book.publyear", fi.getPublyear(), "text"));
    }
    if (!StrUtils.isEmptyStr(fi.publisbn)) {
      itemsBook.add(new BookInfoEntry("book.publisbn", fi.publisbn, "text"));
    }
    if (fi.publseries != null) {
      String s = fi.publseries;
      if (fi.publseriesNumber > 0) s = s + " #" + fi.publseriesNumber;
      itemsBook.add(new BookInfoEntry("book.publseries", s, "text"));
    }
  }

  public void showBookInfo(
      BookInfo setBI, final int actionType, final FileInfo currDir, final FileInfo origEntry) {
    showBookInfo(setBI, actionType, currDir, origEntry, false);
  }

  /**
   * Some books (notably FB2 inside ZIP) may have been indexed before the translator metadata was
   * parsed, so the database row can miss it while the file itself contains it. Before showing the
   * dialog, re-read the book properties once and merge the missing translator into the FileInfo.
   */
  private void showBookInfo(
      final BookInfo setBI,
      final int actionType,
      final FileInfo currDir,
      final FileInfo origEntry,
      boolean metadataChecked) {
    if (!metadataChecked && setBI != null && setBI.getFileInfo() != null) {
      final FileInfo fi = setBI.getFileInfo();
      if (StrUtils.isEmptyStr(fi.translator)
          && fi.format != null
          && fi.format.canParseProperties()
          && !StrUtils.isEmptyStr(fi.pathname)) {
        boolean exists =
            !StrUtils.isEmptyStr(fi.arcname)
                ? new File(fi.arcname).exists()
                : new File(fi.pathname).exists();
        if (exists) {
          BackgroundThread.instance()
              .postBackground(
                  () -> {
                    FileInfo scanned = new FileInfo(fi);
                    // The FileInfo of an opened archive book has pathname "arc@/inner"; the native
                    // scanner prepends the archive path itself, so pass the inner name only.
                    if (!StrUtils.isEmptyStr(scanned.arcname)
                        && scanned.pathname != null
                        && scanned.pathname.startsWith(scanned.arcname)) {
                      String inner = scanned.pathname.substring(scanned.arcname.length());
                      if (inner.startsWith("@/")) inner = inner.substring(2);
                      else if (inner.startsWith("@")) inner = inner.substring(1);
                      scanned.pathname = inner;
                    }
                    boolean ok = false;
                    try {
                      ok = Engine.getInstance(cr).scanBookProperties(scanned);
                    } catch (Exception e) {
                      log.e("Cannot rescan book properties for " + fi.pathname, e);
                    }
                    final boolean scannedOk = ok;
                    BackgroundThread.instance()
                        .postGUI(
                            () -> {
                              if (scannedOk && StrUtils.isEmptyStr(fi.translator)) {
                                fi.translator = scanned.translator;
                                if (!StrUtils.isEmptyStr(fi.translator)) {
                                  try {
                                    cr.waitForCRDBService(
                                        () -> cr.getDB().saveBookInfo(setBI));
                                  } catch (Exception ignored) {
                                  }
                                }
                              }
                              showBookInfo(setBI, actionType, currDir, origEntry, true);
                            });
                  });
          return;
        }
      }
    }
    final ArrayList<BookInfoEntry> itemsAll = new ArrayList<>();
    final ArrayList<BookInfoEntry> itemsSys = new ArrayList<>();
    final ArrayList<BookInfoEntry> itemsFile = new ArrayList<>();
    final ArrayList<BookInfoEntry> itemsPos = new ArrayList<>();
    final ArrayList<BookInfoEntry> itemsBook = new ArrayList<>();
    boolean readingSameBook = false;
    if (cr.getReaderView() != null)
      if (cr.getReaderView().getBookInfo() != null)
        readingSameBook = setBI.equals(cr.getReaderView().getBookInfo());
    itemsSys.add(new BookInfoEntry("section", "section.system", "section"));
    itemsSys.add(new BookInfoEntry("system.version", "KnownReader " + cr.getVersion(), "text"));
    if (cr.getReaderView() != null)
      itemsSys.add(
          new BookInfoEntry("system.battery", cr.getReaderView().getBatteryStateText(), "text"));
    itemsSys.add(
        new BookInfoEntry("system.time", Utils.formatTime(cr, System.currentTimeMillis()), "text"));
    if ((cr.getReaderView() != null)
        && (cr.getReaderView().getLastsetWidth() != 0)
        && (cr.getReaderView().getLastsetHeight() != 0))
      itemsSys.add(
          new BookInfoEntry(
              "system.resolution",
              "last requested ("
                  + Utils.formatTime(cr, cr.getReaderView().getRequestedResTime())
                  + "): "
                  + cr.getReaderView().getRequestedWidth()
                  + " x "
                  + cr.getReaderView().getRequestedHeight()
                  + "; last set ("
                  + Utils.formatTime(cr, cr.getReaderView().getLastsetResTime())
                  + "): "
                  + +cr.getReaderView().getLastsetWidth()
                  + " x "
                  + cr.getReaderView().getLastsetHeight()
                  + "; density: "
                  + cr.getDensityDpi()
                  + "; inches: "
                  + (Math.round(cr.getDiagonalInches() * 100) / 100.00),
              "text"));
    itemsSys.add(
        new BookInfoEntry(
            "system.device_model",
            DeviceInfo.MANUFACTURER
                + " / "
                + DeviceInfo.MODEL
                + " / "
                + DeviceInfo.DEVICE
                + " / "
                + DeviceInfo.PRODUCT
                + " / "
                + DeviceInfo.BRAND,
            "text"));
    itemsSys.add(new BookInfoEntry("system.device_flags", DeviceInfo.getDeviceFlags(), "text"));

    final BookInfo bi = setBI;
    if (bi != null) {
      FileInfo fi = bi.getFileInfo();
      itemsFile.add(new BookInfoEntry("section", "section.file", "section"));
      String fname = new File(fi.pathname).getName();
      itemsFile.add(new BookInfoEntry("file.name", fname, "text"));
      if (new File(fi.pathname).getParent() != null) {
        File f = new File(fi.pathname);
        itemsFile.add(new BookInfoEntry("file.path", f == null ? "" : f.getParent(), "text"));
      }
      itemsFile.add(new BookInfoEntry("file.size", StrUtils.readableFileSize(fi.size), "text"));
      if (fi.arcname != null) {
        File f = new File(fi.arcname);
        itemsFile.add(new BookInfoEntry("file.arcname", f == null ? "" : f.getName(), "text"));
        if (new File(fi.arcname).getParent() != null) {
          File f2 = new File(fi.arcname);
          itemsFile.add(
              new BookInfoEntry("file.arcpath", f2 == null ? "" : f2.getParent(), "text"));
        }
        itemsFile.add(
            new BookInfoEntry("file.arcsize", StrUtils.readableFileSize(fi.arcsize), "text"));
      }
      String sFormat = "";
      if (fi.format != null) if (fi.format != DocumentFormat.NONE) sFormat = fi.format.name();
      itemsFile.add(new BookInfoEntry("file.format", sFormat, "text"));
      if (!StrUtils.isEmptyStr(fi.opdsLink)) {
        itemsFile.add(new BookInfoEntry("file.opds_link", fi.opdsLink, "text"));
      }
    }
    boolean finalReadingSameBook = readingSameBook;
    long book_fk = setBI.getFileInfo().id == null ? 0 : setBI.getFileInfo().id;
    cr.waitForCRDBService(() ->
        cr.getDB()
            .getBookLastCalendarEntries(
                book_fk,
                10L,
                list -> {
                  cr.execute(
                      new BodyTask() {
                        Bookmark bm;

                        @Override
                        public void work() {
                          if (cr.getReaderView() != null)
                            if (cr.getReaderView().getDoc() != null)
                              bm = cr.getReaderView().getDoc().getCurrentPageBookmark();
                          if ((bm != null) && (finalReadingSameBook)) {
                            PositionProperties prop =
                                cr.getReaderView()
                                    .getDoc()
                                    .getPositionProps(bm.getStartPos(), true);
                            itemsPos.add(
                                new BookInfoEntry("section", "section.position", "section"));
                            if (prop.pageMode != 0) {
                              itemsPos.add(
                                  new BookInfoEntry(
                                      "position.page",
                                      "" + (prop.pageNumber + 1) + " / " + prop.pageCount,
                                      "text"));
                            }
                            int percent = (int) (10000 * (long) prop.y / prop.fullHeight);
                            itemsPos.add(
                                new BookInfoEntry(
                                    "position.percent",
                                    "" + (percent / 100) + "." + (percent % 100) + "%",
                                    "text"));
                            String chapter = bm.getTitleText();
                            if (chapter != null && chapter.length() > 100)
                              chapter = chapter.substring(0, 100) + "...";
                            itemsPos.add(new BookInfoEntry("position.chapter", chapter, "text"));
                            String calEntries = "";
                            for (CalendarStats cs : list) {
                              int minutes = (int) (cs.timeSpentSec / 60);
                              int hours = (int) (cs.timeSpentSec / 60 / 60);
                              String hm = "";
                              if (hours > 0) {
                                minutes = minutes - (hours * 60);
                                hm = hours + "h " + minutes + "m";
                              } else {
                                if (minutes != 0) hm = minutes + "m";
                              }
                              long val = cs.readDate;
                              java.util.Date date = new java.util.Date(val);
                              SimpleDateFormat df2 = new SimpleDateFormat("yyyy.MM.dd");
                              String dateText = df2.format(date);
                              if (StrUtils.isEmptyStr(calEntries))
                                calEntries = dateText + " -> " + hm;
                              else calEntries = calEntries + "; " + dateText + " -> " + hm;
                            }
                            if (StrUtils.isEmptyStr(calEntries))
                              itemsPos.add(
                                  new BookInfoEntry("position.calendar", calEntries, "text"));
                          }
                        }

                        public void done() {
                          FileInfo fi = bi.getFileInfo();
                          itemsBook.add(new BookInfoEntry("section", "section.book", "section"));
                          if (fi.getAuthors() != null
                              || fi.title != null
                              || fi.series != null
                              || fi.publseries != null) {
                            if (!StrUtils.isEmptyStr(fi.getAuthors())) {
                              itemsBook.add(
                                  new BookInfoEntry(
                                      "book.authors",
                                      fi.getAuthors().replaceAll("\\|", "; "),
                                      "text"));
                              String[] list = fi.getAuthors().split("\\|");
                              for (String s : list) {
                                itemsBook.add(
                                    new BookInfoEntry(
                                        s,
                                        cr.getString(R.string.mi_folder_authors_series),
                                        "author_series:" + s));
                                itemsBook.add(
                                    new BookInfoEntry(
                                        s,
                                        cr.getString(R.string.mi_folder_authors_books),
                                        "author_books:" + s));
                              }
                            }
                            if (!StrUtils.isEmptyStr(fi.series)) {
                              itemsBook.add(
                                  new BookInfoEntry(
                                      fi.series,
                                      cr.getString(R.string.mi_folder_series_authors),
                                      "series_authors:" + fi.series));
                              itemsBook.add(
                                  new BookInfoEntry(
                                      fi.series,
                                      cr.getString(R.string.mi_folder_series_books),
                                      "series_books:" + fi.series));
                            }
                            if ((!StrUtils.isEmptyStr(fi.publseries))
                                && (!StrUtils.getNonEmptyStr(fi.publseries, true)
                                    .equals(StrUtils.getNonEmptyStr(fi.series, true)))) {
                              itemsBook.add(
                                  new BookInfoEntry(
                                      fi.publseries,
                                      cr.getString(R.string.mi_folder_series_authors),
                                      "series_authors:" + fi.publseries));
                              itemsBook.add(
                                  new BookInfoEntry(
                                      fi.publseries,
                                      cr.getString(R.string.mi_folder_series_books),
                                      "series_books:" + fi.publseries));
                            }
                            if (!StrUtils.isEmptyStr(fi.title))
                              itemsBook.add(new BookInfoEntry("book.title", fi.title, "text"));
                            if (fi.series != null) {
                              String s = fi.series;
                              if (fi.seriesNumber > 0) s = s + " #" + fi.seriesNumber;
                              itemsBook.add(new BookInfoEntry("book.series", s, "text"));
                            }
                          }
                          if (!StrUtils.isEmptyStr(fi.getBookdate()))
                            itemsBook.add(new BookInfoEntry("book.date", fi.getBookdate(), "text"));
                          itemsBook.add(
                              new BookInfoEntry(
                                  "book.status", Utils.formatReadingState(cr, fi), "text"));
                          if (!StrUtils.isEmptyStr(fi.language)) {
                            itemsBook.add(new BookInfoEntry("book.language", fi.language, "text"));
                          }
                          // CR's implementation
                          //				if (fi.format == DocumentFormat.FB2) {
                          //					if (fi.genres != null && fi.genres.length() > 0) {
                          //						items.add("book.genres=" + fi.genres);
                          //					}
                          //				}
                          String genreText = Utils.getGenreText(cr, fi, true);
                          if (!StrUtils.isEmptyStr(genreText))
                            itemsBook.add(new BookInfoEntry("book.genre", genreText, "text"));
                          String annot = "";
                          if (!StrUtils.isEmptyStr(fi.annotation)) {
                            annot = fi.annotation;
                          }
                          if (!StrUtils.isEmptyStr(fi.srclang)) {
                            itemsBook.add(new BookInfoEntry("book.srclang", fi.srclang, "text"));
                          }
                          if (!StrUtils.isEmptyStr(fi.translator)) {
                            itemsBook.add(
                                new BookInfoEntry("book.translator", fi.translator, "text"));
                          }
                          if (!StrUtils.isEmptyStr(fi.keywords)) {
                            itemsBook.add(
                                new BookInfoEntry(
                                    "book.keywords",
                                    fi.keywords.replace("\n", ", "),
                                    "text"));
                          }
                          if (!StrUtils.isEmptyStr(fi.docid)) {
                            itemsBook.add(
                                new BookInfoEntry("book.docid", fi.docid, "text"));
                          }
                          itemsBook.add(
                              new BookInfoEntry("book.symcount", "" + fi.symCount, "text"));
                          itemsBook.add(
                              new BookInfoEntry("book.wordcount", "" + fi.wordCount, "text"));
                          itemsBook.add(new BookInfoEntry("book.sentenceinfo", "_", "text"));
                          String[] sLeft = cr.getReadingTimeLeft(fi, true);
                          if (sLeft.length == 2) {
                            itemsBook.add(new BookInfoEntry("book.minleft", sLeft[0], "text"));
                            itemsBook.add(
                                new BookInfoEntry("book.minlefttochapter", sLeft[1], "text"));
                          }
                          itemsBook.add(
                              new BookInfoEntry("section", "section.book_document", "section"));
                          if (!StrUtils.isEmptyStr(fi.docauthor)) {
                            itemsBook.add(
                                new BookInfoEntry("book.docauthor", fi.docauthor, "text"));
                          }
                          if (!StrUtils.isEmptyStr(fi.docprogram)) {
                            itemsBook.add(
                                new BookInfoEntry("book.docprogram", fi.docprogram, "text"));
                          }
                          if (!StrUtils.isEmptyStr(fi.getDocdate())) {
                            itemsBook.add(
                                new BookInfoEntry("book.docdate", fi.getDocdate(), "text"));
                          }
                          // new BookInfoEntry("", ,"text"));
                          if (!StrUtils.isEmptyStr(fi.docsrcurl)) {
                            itemsBook.add(
                                new BookInfoEntry("book.docsrcurl", fi.docsrcurl, "text"));
                          }
                          if (!StrUtils.isEmptyStr(fi.docsrcocr)) {
                            itemsBook.add(
                                new BookInfoEntry("book.docsrcocr", fi.docsrcocr, "text"));
                          }
                          if (!StrUtils.isEmptyStr(fi.docversion)) {
                            itemsBook.add(
                                new BookInfoEntry("book.docversion", fi.docversion, "text"));
                          }
                          BookInfoController.this.bookInfoAddPublisher(fi, itemsBook);
                          itemsBook.add(
                              new BookInfoEntry("section", "section.book_translation", "section"));
                          String lfrom = "[empty]";
                          if (!StrUtils.isEmptyStr(fi.lang_from)) lfrom = fi.lang_from;
                          String lto = "[empty]";
                          if (!StrUtils.isEmptyStr(fi.lang_to)) lto = fi.lang_to;
                          itemsBook.add(
                              new BookInfoEntry("book.translation", lfrom + " -> " + lto, "text"));
                          if (itemsPos.size() == 1) itemsPos.clear();
                          if (itemsBook.size() == 1) itemsBook.clear();
                          if (itemsFile.size() == 1) itemsFile.clear();
                          if (itemsSys.size() == 1) itemsSys.clear();
                          boolean bSection = true;
                          for (BookInfoEntry s : itemsPos) {
                            if ((bSection)
                                && (s.infoType.equals("section"))
                                && (itemsAll.size() > 0)) itemsAll.remove(itemsAll.size() - 1);
                            bSection = s.infoType.equals("section");
                            itemsAll.add(s);
                          }
                          for (BookInfoEntry s : itemsBook) {
                            if ((bSection)
                                && (s.infoType.equals("section"))
                                && (itemsAll.size() > 0)) itemsAll.remove(itemsAll.size() - 1);
                            bSection = s.infoType.equals("section");
                            itemsAll.add(s);
                          }
                          for (BookInfoEntry s : itemsFile) {
                            if ((bSection)
                                && (s.infoType.equals("section"))
                                && (itemsAll.size() > 0)) itemsAll.remove(itemsAll.size() - 1);
                            bSection = s.infoType.equals("section");
                            itemsAll.add(s);
                          }
                          for (BookInfoEntry s : itemsSys) {
                            if ((bSection)
                                && (s.infoType.equals("section"))
                                && (itemsAll.size() > 0)) itemsAll.remove(itemsAll.size() - 1);
                            bSection = s.infoType.equals("section");
                            itemsAll.add(s);
                          }
                          BookInfoDialog dlg =
                              new BookInfoDialog(
                                  cr, itemsAll, bi, annot, actionType, null, null, currDir);
                          // PictureCameDialog dlg = new PictureCameDialog(cr, null, "image/jpeg");
                          dlg.show();
                        }
                      });
                }));
  }

  public void showCloudItemInfo(final FileInfo item, final FileBrowser fb, FileInfo currDir) {
    final ArrayList<BookInfoEntry> itemsAll = new ArrayList<>();
    itemsAll.add(new BookInfoEntry("section", "section.file", "section"));
    String sFormat = "";
    if (item.format != null) if (item.format != DocumentFormat.NONE) sFormat = item.format.name();
    itemsAll.add(new BookInfoEntry("file.format", sFormat, "text"));
    itemsAll.add(new BookInfoEntry("file.name", item.pathname, "text"));
    itemsAll.add(new BookInfoEntry("section", "section.book", "section"));
    if (!StrUtils.isEmptyStr(item.authors))
      itemsAll.add(
          new BookInfoEntry(
              "book.authors",
              StrUtils.getNonEmptyStr(item.getAuthors(), true).replace("|", "; "),
              "text"));
    itemsAll.add(new BookInfoEntry("book.title", item.title, "text"));
    if (!StrUtils.isEmptyStr(item.genre))
      itemsAll.add(new BookInfoEntry("book.genre", item.genre.replace("|", "; "), "text"));
    if (!StrUtils.isEmptyStr(item.getSeriesName()))
      itemsAll.add(
          new BookInfoEntry("book.series", item.getSeriesName().replace("|", "; "), "text"));
    bookInfoAddPublisher(item, itemsAll);
    if (item.tag != null)
      if (item.tag instanceof OPDSUtil.EntryInfo) {
        OPDSUtil.EntryInfo ei = (OPDSUtil.EntryInfo) item.tag;
        if (ei.categories != null)
          for (String cat : ei.categories) {
            itemsAll.add(new BookInfoEntry(cr.getString(R.string.category), cat, "text"));
            // li.type
          }
        if (ei.links != null)
          for (OPDSUtil.LinkInfo li : ei.links) {
            boolean found = false;
            for (BookInfoEntry bie : itemsAll) {
              if ((StrUtils.getNonEmptyStr(bie.infoTitle, true)
                      .equals(
                          (StrUtils.isEmptyStr(li.title) ? cr.getString(R.string.link) : li.title)))
                  && (StrUtils.getNonEmptyStr(bie.infoValue, true).equals(li.href))
                  && (StrUtils.getNonEmptyStr(bie.infoType, true)
                      .equals(("link:" + StrUtils.getNonEmptyStr(li.type, true))))) {
                found = true;
                break;
              }
            }
            if (!found)
              itemsAll.add(
                  new BookInfoEntry(
                      (StrUtils.isEmptyStr(li.title) ? cr.getString(R.string.link) : li.title),
                      li.href,
                      "link:" + StrUtils.getNonEmptyStr(li.type, true)));
          }
        if (ei.otherElements != null) {
          for (Map.Entry<String, String> entry : ei.otherElements.entrySet()) {
            String key = entry.getKey();
            final String value = entry.getValue();
            itemsAll.add(new BookInfoEntry(key, value, "text"));
          }
        }
      }
    String annot = item.getFilename();
    if (item.isLitresBook() || item.isLitresSpecialDir())
      if (!StrUtils.isEmptyStr(item.annotation)) annot = item.annotation;
    BookInfoDialog dlg =
        new BookInfoDialog(cr, itemsAll, null, annot, BookInfoDialog.OPDS_INFO, item, fb, currDir);
    dlg.show();
  }
}
