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
package org.coolreader.plugins;

import java.util.ArrayList;
import java.util.Collections;
import org.coolreader.utils.Utils;

public class OnlineStoreBooks implements AsyncResponse {
  public double account;
  public int pages;
  public int records;
  private ArrayList<OnlineStoreBook> list = new ArrayList<>();

  public void add(OnlineStoreBook item) {
    list.add(item);
  }

  public int size() {
    return list.size();
  }

  public OnlineStoreBook get(int index) {
    return list.get(index);
  }

  public void sortBySeriesAndTitle() {
    Collections.sort(
        list,
        (lhs, rhs) -> {
          if (lhs.sequenceName != null) {
            if (rhs.sequenceName == null) return -1;
            int res = lhs.sequenceName.compareToIgnoreCase(rhs.sequenceName);
            if (res != 0) return res;
            if (lhs.sequenceNumber < rhs.sequenceNumber) return -1;
            else if (lhs.sequenceNumber > rhs.sequenceNumber) return 1;
            else return Utils.cmp(lhs.bookTitle, rhs.bookTitle);
          }
          if (rhs.sequenceName != null) return 1;
          return Utils.cmp(lhs.bookTitle, rhs.bookTitle);
        });
  }
}
