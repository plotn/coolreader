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

public class OnlineStoreRegistrationParam {
  public static final String NEW_ACCOUNT_PARAM_LOGIN = "login";
  public static final String NEW_ACCOUNT_PARAM_PASSWORD = "password";
  public static final String NEW_ACCOUNT_PARAM_EMAIL = "email";
  public static final String NEW_ACCOUNT_PARAM_FIRST_NAME = "firstName";
  public static final String NEW_ACCOUNT_PARAM_MIDDLE_NAME = "middleName";
  public static final String NEW_ACCOUNT_PARAM_LAST_NAME = "lastName";
  public static final String NEW_ACCOUNT_PARAM_CITY = "city";
  public static final String NEW_ACCOUNT_PARAM_PHONE = "phone";
  public static final String NEW_ACCOUNT_PARAM_BIRTH_DAY = "birthDay";
  public static final String NEW_ACCOUNT_PARAM_GENDER = "gender";
  public static final String NEW_ACCOUNT_PARAM_SUBSCRIBE = "subscribe";

  public final String id;
  public final String name;
  public final String description;
  public final boolean mandatory;

  public OnlineStoreRegistrationParam(
      String id, String name, String description, boolean mandatory) {
    super();
    this.id = id;
    this.name = name;
    this.description = description;
    this.mandatory = mandatory;
  }
}
