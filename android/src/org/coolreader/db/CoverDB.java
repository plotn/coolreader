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
package org.coolreader.db;

import android.database.Cursor;
import android.database.sqlite.SQLiteStatement;
import android.util.Log;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.utils.StrUtils;

public class CoverDB extends BaseDB {

  public static final Logger log = L.create("cdb");

  public final int DB_VERSION = 9;
  private static final boolean CLEAR_ON_START = false;

  private static final String[] COVERPAGE_SCHEMA =
      new String[] {
        "CREATE TABLE IF NOT EXISTS coverpages ("
            + "book_path VARCHAR NOT NULL PRIMARY KEY,"
            + "imagedata BLOB NULL"
            + ")"
      };

  @Override
  protected boolean upgradeSchema() {
    if (mDB.needUpgrade(DB_VERSION)) {
      execSQL(COVERPAGE_SCHEMA);
      int currentVersion = mDB.getVersion();
      // ====================================================================
      // add more updates here

      if (currentVersion < 9) execSQLIgnoreErrors("DROP TABLE coverpage");
      // ====================================================================
      // set current version
      if (currentVersion < DB_VERSION) mDB.setVersion(DB_VERSION);
    }

    dumpStatistics();

    if (CLEAR_ON_START) {
      log.w("CLEAR_ON_START is ON: removing all coverpages from DB");
      execSQLIgnoreErrors("DELETE FROM coverpages");
    }

    return true;
  }

  @Override
  protected String dbFileName() {
    return "cr3db_cover.sqlite";
  }

  private void dumpStatistics() {
    log.i("coverDB: " + longQuery("SELECT count(*) FROM coverpages") + " coverpages");
  }

  public void clearCaches() {
    coverpageCache.clear();
  }

  private static final int COVERPAGE_CACHE_SIZE = 512 * 1024;
  private ByteArrayCache coverpageCache = new ByteArrayCache(COVERPAGE_CACHE_SIZE);

  /** One canonical key per document: PDF path (not its cache copy), /storage/... (not /sdcard). */
  private static String normalizeBookId(String bookId) {
    if (StrUtils.isEmptyStr(bookId)) return bookId;
    String id = bookId;
    String pdf = org.coolreader.crengine.PdfConverter.resolveIdentity(id);
    if (!StrUtils.isEmptyStr(pdf)) id = pdf;
    if (id.startsWith("/sdcard/")) id = "/storage/emulated/0/" + id.substring("/sdcard/".length());
    return id;
  }

  public void saveBookCoverpage(String bookId, byte[] data) {
    bookId = normalizeBookId(bookId);
    byte[] oldData = coverpageCache.get(bookId);
    if (oldData != null) return; // already in cache
    // update cache and DB
    coverpageCache.put(bookId, data);

    if (!isOpened()) return;
    if (data == null) return;
    ensureOpened();
    SQLiteStatement stmt = null;
    try {
      String existing =
          stringQuery("SELECT book_path FROM coverpages WHERE book_path=" + quoteSqlString(bookId));
      if (existing == null) {
        stmt = mDB.compileStatement("INSERT INTO coverpages (book_path, imagedata) VALUES (?, ?)");
        stmt.bindString(1, bookId);
        stmt.bindBlob(2, data);
        stmt.execute();
        Log.v("cr3", "db: saved " + data.length + " bytes of cover page for book " + bookId);
      }
    } catch (Exception e) {
      Log.e("cr3", "Exception while trying to save cover page to DB: " + e.getMessage());
    } finally {
      if (stmt != null) stmt.close();
    }
    // Commit immediately: the journal is cleaned on the next start, so uncommitted covers would
    // disappear after a restart.
    flushAndTransaction();
  }

  public boolean changeCoverPath(FileInfo bookFile, final String toFolder) {
    if (bookFile == null) return false;
    if (!isOpened()) return false;
    ensureOpened();
    SQLiteStatement stmt = null;
    boolean isArc = !StrUtils.isEmptyStr(bookFile.arcname);
    String fieldname = "arcname";
    String fname1 = bookFile.arcname;
    String fname = bookFile.arcname;
    if (!isArc) {
      fname1 = bookFile.pathname;
      fname = bookFile.pathname;
      fieldname = "pathname";
    }
    if (fname.lastIndexOf("/") >= 0) fname = fname.substring(fname.lastIndexOf("/") + 1);
    if (fname.lastIndexOf("\\") >= 0) fname = fname.substring(fname.lastIndexOf("\\") + 1);
    String slash = "";
    if ((!toFolder.endsWith("/")) && (!toFolder.endsWith("\\"))) slash = "/";

    try {
      if (isArc) {
        stmt =
            mDB.compileStatement(
                "update coverpages set book_path = replace(book_path, ?, ?) where book_path like ?");
        stmt.bindString(1, fname1 + "@/");
        stmt.bindString(2, toFolder + slash + fname + "@/");
        stmt.bindString(3, fname1 + "@/%");
      } else {
        stmt = mDB.compileStatement("update coverpages set book_path = ? where book_path = ?");
        stmt.bindString(1, toFolder + slash + fname);
        stmt.bindString(2, fname1);
      }
      stmt.execute();
    } catch (Exception e) {
      return false;
    }
    return true;
  }

  public byte[] loadBookCoverpage(String bookId) {
    bookId = normalizeBookId(bookId);
    byte[] data = coverpageCache.get(bookId);
    if (data != null) return data;
    if (!isOpened()) return null;
    Cursor rs = null;
    try {
      rs =
          mDB.rawQuery(
              "SELECT imagedata FROM coverpages WHERE book_path=" + quoteSqlString(bookId), null);
      if (rs.moveToFirst()) {
        Log.i("cr3", "cover lookup hit: " + bookId);
        return rs.getBlob(0);
      }
      Log.i("cr3", "cover lookup miss: " + bookId);
      return null;
    } catch (Exception e) {
      Log.e("cr3", "error while reading coverpage for book " + bookId + ": " + e.getMessage());
      return null;
    } finally {
      if (rs != null) rs.close();
    }
  }

  public void deleteCoverpage(String bookId) {
    bookId = normalizeBookId(bookId);
    coverpageCache.remove(bookId);
    if (!isOpened()) return;
    execSQLIgnoreErrors("DELETE FROM coverpages WHERE book_path=" + quoteSqlString(bookId));
  }
}
