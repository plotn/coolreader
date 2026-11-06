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
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.cloud.litres.LitresConfig;
import org.coolreader.plugins.OnlineStoreBook;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

/**
 * Text content of a book row in the file browser: author, title, series/archive line, online store
 * info and the reading state. Pure formatting without view access, so the row binder only has to
 * put the strings into the views.
 */
final class BookRowTexts {
  final String author;
  final String title;
  final String series;
  final String onlineInfo;
  final String state;

  private BookRowTexts(
      String author, String title, String series, String onlineInfo, String state) {
    this.author = author;
    this.title = title;
    this.series = series;
    this.onlineInfo = onlineInfo;
    this.state = state;
  }

  /**
   * Builds the row texts.
   *
   * @param browserMode file name display mode (see FileBrowser#fileBrowserModeSelected)
   */
  static BookRowTexts forBook(CoolReader context, FileInfo item, int browserMode) {
    String author = Utils.formatAuthors(item.getAuthors());
    String series = Utils.formatSeries(item.series, item.seriesNumber);
    String genres = Utils.getGenreText(context, item, false);
    if (!StrUtils.isEmptyStr(genres)) {
      if (!StrUtils.isEmptyStr(series)) series = series + ";\n" + genres + "\n";
      else series = genres + "\n";
    }
    String title = StrUtils.getNonEmptyStr(item.title, true);
    String filename = StrUtils.getNonEmptyStr(item.getFilename(), true);
    String archiveName =
        StrUtils.getNonEmptyStr(
            item.isArchive && item.arcname != null ? new File(item.arcname).getName() : null,
            true);
    if (!StrUtils.isEmptyStr(filename.trim())) {
      if (browserMode == 2) archiveName = StrUtils.getNonEmptyStr(archiveName, true).replace(filename.trim(), "*");
      else archiveName = StrUtils.getNonEmptyStr(archiveName, true);
    }
    if (!StrUtils.isEmptyStr(title)) filename = StrUtils.getNonEmptyStr(filename, true).replace(title, "*");

    String onlineInfo = "";
    OnlineStoreBook storeBook = item.getOnlineStoreBookInfo();
    if (storeBook != null) {
      if (storeBook.rating > 0) onlineInfo = onlineInfo + "rating:" + storeBook.rating + "  ";
      if (storeBook.price > 0) onlineInfo = onlineInfo + "price: " + storeBook.price + "  ";
    }
    if (item.isLitresBook()) {
      if (item.free == 1) {
        onlineInfo = onlineInfo + context.getString(R.string.online_store_status_free) + " ";
      } else if (item.finalPrice > 0) {
        onlineInfo =
            onlineInfo
                + context.getString(R.string.online_store_book_price)
                + ": "
                + String.format("%.2f", item.finalPrice)
                + " "
                + LitresConfig.currency
                + " ";
      }
      if (item.lvl > 0) {
        onlineInfo =
            onlineInfo
                + context.getString(R.string.online_store_book_rating)
                + ": "
                + item.lvl
                + " ";
      }
    }
    if (item.isLitresPerson()) {
      if (item.lvl > 0) {
        onlineInfo =
            onlineInfo
                + context.getString(R.string.online_store_book_rating)
                + ": "
                + item.lvl;
      }
      if (!StrUtils.isEmptyStr(item.top_genres)) series = "; " + item.top_genres.replace("|", "; ");
      if (!StrUtils.isEmptyStr(item.top_arts))
        onlineInfo = onlineInfo + "; " + item.top_arts.replace("|", "; ");
      if (onlineInfo.startsWith("; ")) onlineInfo = onlineInfo.substring(1);
    }
    if (!item.isCloudBook()) {
      boolean nameShown = false;
      boolean archiveShown = false;
      if (title == null || title.length() == 0) {
        title = filename;
        nameShown = true;
        // Parentheses hold the archive name: with no archive there is nothing to show,
        // otherwise the row gets an empty "()" line.
        if (series == null && hasFileNamePart(archiveName)) {
          series = "(" + archiveName + ")";
          archiveShown = true;
        }
      } else if (series == null && hasFileNamePart(filename)) {
        series = "(" + filename + ")";
        nameShown = true;
      }
      if ((browserMode == 1) || (browserMode == 2))
        if ((!nameShown) && hasFileNamePart(filename))
          series = (StrUtils.getNonEmptyStr(series, true) + "; (" + filename + ")").trim();
      if ((browserMode == 2) || (browserMode == 3))
        if ((!archiveShown) && hasFileNamePart(archiveName))
          series = (StrUtils.getNonEmptyStr(series, true) + " [" + archiveName + "]").trim();
      if (series != null && series.startsWith(";")) series = series.substring(1).trim();
      // A lone "*" means the title and the file name are the same: nothing to add.
      if (series != null && series.matches("^[(\\[][*\\s]*[)\\]]$")) series = null;
    }

    String langFrom = item.lang_from;
    String langTo = item.lang_to;
    String lang = "";
    if ((!StrUtils.isEmptyStr(langFrom)) || (!StrUtils.isEmptyStr(langTo))) {
      if (StrUtils.isEmptyStr(langFrom)) langFrom = "any";
      if (StrUtils.isEmptyStr(langTo)) langTo = "any";
      lang = "[" + langFrom + " > " + langTo + "] ";
    }
    String displayTitle = lang.isEmpty() ? title : title + "; " + lang;

    String state = Utils.formatReadingState(context, item);
    return new BookRowTexts(author, displayTitle, series, onlineInfo, state);
  }

  /** A file name adds nothing when it is empty or reduced to the "*" placeholder. */
  private static boolean hasFileNamePart(String name) {
    String s = StrUtils.getNonEmptyStr(name, true).trim();
    return s.length() > 0 && !"*".equals(s);
  }
}
