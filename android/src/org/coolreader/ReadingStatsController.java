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
package org.coolreader;

import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.PositionProperties;
import org.coolreader.crengine.ReadingStatRes;
import org.coolreader.utils.StrUtils;

/**
 * Reading statistics: estimates the time left in the book and in the current chapter from the
 * collected per-book stats.
 *
 * <p>Phase B10 of the refactoring; CoolReader keeps the public getReadingTimeLeft() delegate used
 * by ReaderView.setTimeLeft() and BookInfoController.
 */
public class ReadingStatsController {

  private static final Logger log = L.create("cr");

  private final CoolReader cr;

  public ReadingStatsController(CoolReader cr) {
    this.cr = cr;
  }

  public String[] getReadingTimeLeft(FileInfo fi, boolean defString) {
    String sLeft = cr.getString(R.string.not_enough_stat_data);
    String sLeftToChapter = cr.getString(R.string.not_enough_stat_data);
    if (!defString) sLeft = "";
    if (!defString) sLeftToChapter = "";
    try {
      ReadingStatRes sres = cr.getReaderView().getBookInfo().getFileInfo().calcStats();
      double speedKoef = sres.val;
      int pagesLeft;
      int pagesLeftToChapter;
      double msecLeft;
      double msecLeftToChapter;
      double msecFivePages;
      if (speedKoef > 0.000001) {
        PositionProperties currpos = cr.getReaderView().getDoc().getPositionProps(null, true);
        if (fi.symCount > 0) {
          pagesLeft = cr.getReaderView().getDoc().getPageCount() - currpos.pageNumber;
          pagesLeftToChapter = currpos.pagesLeftToChapter;
          double msecAllPages;
          msecAllPages = speedKoef * (double) fi.symCount;
          msecFivePages =
              msecAllPages / ((double) cr.getReaderView().getDoc().getPageCount()) * 5.0;
          msecLeft = (((double) pagesLeft) / 5.0) * msecFivePages;
          msecLeftToChapter = (((double) pagesLeftToChapter) / 5.0) * msecFivePages;
          sLeft = " ";
          sLeftToChapter = " ";
          int minutes = (int) ((msecLeft / 1000) / 60);
          int hours = (int) ((msecLeft / 1000) / 60 / 60);
          int minutesToChapter = (int) ((msecLeftToChapter / 1000) / 60);
          int hoursToChapter = (int) ((msecLeftToChapter / 1000) / 60 / 60);
          if (hours > 0) {
            minutes = minutes - (hours * 60);
            if (!defString) sLeft = sLeft + hours + "h " + minutes + "m";
            else sLeft = sLeft + hours + "h " + minutes + "min (calc count: " + sres.cnt + ")";
          } else {
            if (!defString) sLeft = sLeft + minutes + "m";
            else sLeft = sLeft + minutes + "min (calc count: " + sres.cnt + ")";
          }
          if (hoursToChapter > 0) {
            minutesToChapter = minutesToChapter - (hoursToChapter * 60);
            if (!defString)
              sLeftToChapter = sLeftToChapter + hoursToChapter + "h " + minutesToChapter + "m";
            else
              sLeftToChapter =
                  sLeftToChapter
                      + hoursToChapter
                      + "h "
                      + minutesToChapter
                      + "min (calc count: "
                      + sres.cnt
                      + ")";
          } else {
            if (!defString) sLeftToChapter = sLeftToChapter + minutesToChapter + "m";
            else
              sLeftToChapter =
                  sLeftToChapter + minutesToChapter + "min (calc count: " + sres.cnt + ")";
          }
        } else {
          if (currpos.pageNumber > 4) {
            int fivePages =
                StrUtils.getNonEmptyStr(
                            cr.getReaderView().getDoc().getPageText(false, currpos.pageNumber - 1),
                            true)
                        .length()
                    + StrUtils.getNonEmptyStr(
                            cr.getReaderView().getDoc().getPageText(false, currpos.pageNumber - 2),
                            true)
                        .length()
                    + StrUtils.getNonEmptyStr(
                            cr.getReaderView().getDoc().getPageText(false, currpos.pageNumber - 3),
                            true)
                        .length()
                    + StrUtils.getNonEmptyStr(
                            cr.getReaderView().getDoc().getPageText(false, currpos.pageNumber - 4),
                            true)
                        .length()
                    + StrUtils.getNonEmptyStr(
                            cr.getReaderView().getDoc().getPageText(false, currpos.pageNumber - 5),
                            true)
                        .length();
            msecFivePages = speedKoef * (double) fivePages;
            pagesLeft = cr.getReaderView().getDoc().getPageCount() - currpos.pageNumber;
            pagesLeftToChapter = currpos.pagesLeftToChapter;
            msecLeft = (((double) pagesLeft) / 5.0) * msecFivePages;
            msecLeftToChapter = (((double) pagesLeftToChapter) / 5.0) * msecFivePages;
            sLeft = " ";
            sLeftToChapter = " ";
            int minutes = (int) ((msecLeft / 1000) / 60);
            int hours = (int) ((msecLeft / 1000) / 60 / 60);
            int minutesToChapter = (int) ((msecLeftToChapter / 1000) / 60);
            int hoursToChapter = (int) ((msecLeftToChapter / 1000) / 60 / 60);
            if (hours > 0) {
              minutes = minutes - (hours * 60);
              if (!defString) sLeft = sLeft + hours + "h " + minutes + "m";
              else sLeft = sLeft + hours + "h " + minutes + "min (calc count: " + sres.cnt + ")";
            } else {
              if (!defString) sLeft = sLeft + minutes + "m";
              else sLeft = sLeft + minutes + "min (calc count: " + sres.cnt + ")";
            }
            if (hoursToChapter > 0) {
              minutesToChapter = minutesToChapter - (hoursToChapter * 60);
              if (!defString)
                sLeftToChapter = sLeftToChapter + hoursToChapter + "h " + minutesToChapter + "m";
              else
                sLeftToChapter =
                    sLeftToChapter
                        + hoursToChapter
                        + "h "
                        + minutesToChapter
                        + "min (calc count: "
                        + sres.cnt
                        + ")";
            } else {
              if (!defString) sLeftToChapter = sLeftToChapter + minutesToChapter + "m";
              else
                sLeftToChapter =
                    sLeftToChapter + minutesToChapter + "min (calc count: " + sres.cnt + ")";
            }
          }
        }
      }
    } catch (Exception e) {
      log.e("Min left error");
    }
    return new String[] {sLeft, sLeftToChapter};
  }
}
