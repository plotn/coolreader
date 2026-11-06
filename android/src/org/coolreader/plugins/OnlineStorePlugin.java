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

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import org.coolreader.crengine.FileInfo;

public interface OnlineStorePlugin {
  String getPackageName();

  String getName();

  String getUrl();

  String getDescription();

  String getLogin();

  String getPassword();

  String getFirstAuthorNameLetters();

  String getAccountRefillUrl();

  // return null if no new account creation is supported
  ArrayList<OnlineStoreRegistrationParam> getNewAccountParameters();

  void registerNewAccount(
      AsyncOperationControl control,
      HashMap<String, String> params,
      AuthenticationCallback callback);

  void authenticate(
      AsyncOperationControl control,
      String login,
      String password,
      AuthenticationCallback callback);

  void fillGenres(AsyncOperationControl control, FileInfo dir, FileInfoCallback callback);

  void getBookInfo(
      AsyncOperationControl control, String bookId, boolean myOnly, BookInfoCallback callback);

  void getBooksForGenre(
      AsyncOperationControl control, FileInfo dir, String genreId, FileInfoCallback callback);

  void getPurchasedBooks(AsyncOperationControl control, FileInfo dir, FileInfoCallback callback);

  void getPopularBooks(AsyncOperationControl control, FileInfo dir, FileInfoCallback callback);

  void getNewBooks(AsyncOperationControl control, FileInfo dir, FileInfoCallback callback);

  void getBooksByAuthor(
      AsyncOperationControl control, FileInfo dir, String authorId, FileInfoCallback callback);

  void getAuthorsByPrefix(
      AsyncOperationControl control, FileInfo dir, String prefix, FileInfoCallback callback);

  void purchaseBook(AsyncOperationControl control, String bookId, PurchaseBookCallback callback);

  void downloadBook(
      AsyncOperationControl control,
      OnlineStoreBook book,
      boolean trial,
      File fileToSave,
      DownloadBookCallback callback);
}
