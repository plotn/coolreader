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

public class OnlineStoreAuthors implements AsyncResponse {
  private ArrayList<OnlineStoreAuthor> list = new ArrayList<>();

  public void add(OnlineStoreAuthor author) {
    list.add(author);
  }

  public int size() {
    return list.size();
  }

  public OnlineStoreAuthor get(int index) {
    return list.get(index);
  }

  public void sortByName() {
    Collections.sort(list, (lhs, rhs) -> Utils.cmp(lhs.lastName, rhs.lastName));
  }
}
