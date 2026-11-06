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

import org.coolreader.utils.Utils;

public class OnlineStoreAuthor {
  public String id;
  public String firstName;
  public String lastName;
  public String middleName;
  public String title;
  public String photo;

  public String getPrefix(int size) {
    String prefix = "";
    if (!Utils.empty(lastName)) {
      prefix = lastName.substring(0, size <= lastName.length() ? size : lastName.length());
    }
    while (prefix.length() < size) prefix = prefix + " ";
    return prefix.toUpperCase();
  }

  @Override
  public String toString() {
    return "LitresAuthor [id="
        + id
        + ", lastName="
        + lastName
        + ", firstName="
        + firstName
        + ", middleName="
        + middleName
        + ", title="
        + title
        + ", photo="
        + photo
        + "]";
  }
}
