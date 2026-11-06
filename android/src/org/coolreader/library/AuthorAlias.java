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
package org.coolreader.library;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.zip.CRC32;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.Engine;
import org.coolreader.utils.StrUtils;

public class AuthorAlias {

  public static Long FILE_SIZE;
  public static CRC32 FILE_CRC;

  public Long origId;
  public String origText;
  public String origTextR;
  public Long aliasId;
  public String aliasText;
  public String aliasTextR;

  public static ArrayList<AuthorAlias> AUTHOR_ALIASES = new ArrayList<>();
  /** Human readable source of the last loaded aliases (file path or built-in resource). */
  public static String LAST_SOURCE = "";
  public static String LAST_ERROR = null;

  public static File findAliasesFile() {
    File[] dataDirs = Engine.getDataDirectories(null, false, true);
    if (dataDirs != null) {
      for (File dir : dataDirs) {
        File f = new File(dir, "aliases.utf8.txt");
        if (f.exists() && f.isFile()) return f;
      }
    }
    return null;
  }

  public interface ProgressListener {
    void onProgress(int percent);
  }

  public static void initAliasesList(android.content.Context context)
      throws FileNotFoundException {
    initAliasesList(context, null);
  }

  public static void initAliasesList(
      android.content.Context context, ProgressListener progressListener)
      throws FileNotFoundException {
    AUTHOR_ALIASES.clear();
    File existingFile = findAliasesFile();
    LAST_SOURCE =
        existingFile != null
            ? existingFile.getAbsolutePath()
            : "built-in resource res/raw/aliases_utf8";
    InputStream targetStream;
    if (existingFile != null) targetStream = new FileInputStream(existingFile);
    else targetStream = context.getResources().openRawResource(R.raw.aliases_utf8);
    if (targetStream != null) {
      try {
        java.io.BufferedInputStream buffered = new java.io.BufferedInputStream(targetStream, 8192);
        long total = 0;
        try {
          total = existingFile != null ? existingFile.length() : buffered.available();
        } catch (Exception ignored) {
        }
        BufferedReader reader = new BufferedReader(new InputStreamReader(buffered));
        long consumed = 0;
        int lastPercent = -1;
        String str = "";
        while ((str = reader.readLine()) != null) {
          if (str.startsWith("\uFEFF")) str = str.substring(1);
          if (progressListener != null && total > 0) {
            consumed += str.length() + 1;
            int percent = (int) Math.min(99, consumed * 100 / total);
            if (percent != lastPercent) {
              lastPercent = percent;
              progressListener.onProgress(percent);
            }
          }
          if (str.contains("=")) {
            AuthorAlias al = new AuthorAlias();
            String orig = StrUtils.getNonEmptyStr(str.split("=")[0], true);
            al.origText = orig;
            String alias = StrUtils.getNonEmptyStr(str.split("=")[1], true);
            al.aliasText = alias;
            if (orig.split(" ").length > 1) {
              String[] aorig = orig.split(" ");
              String origN = "";
              String origL = aorig[0];
              for (int i = 1; i <= aorig.length - 1; i++) {
                origN = origN + " " + aorig[i];
              }
              orig = origN + " " + origL;
            }
            al.origTextR = StrUtils.getNonEmptyStr(orig, true);
            if (alias.split(" ").length > 1) {
              String[] aalias = alias.split(" ");
              String aliasN = "";
              String aliasL = aalias[0];
              for (int i = 1; i <= aalias.length - 1; i++) {
                aliasN = aliasN + " " + aalias[i];
              }
              alias = aliasN + " " + aliasL;
            }
            al.aliasTextR = StrUtils.getNonEmptyStr(alias, true);
            AUTHOR_ALIASES.add(al);
          }
        }
        targetStream.close();
      } catch (Exception e) {
        LAST_ERROR =
            "Could not parse author aliases from "
                + LAST_SOURCE
                + ": "
                + e.getClass().getSimpleName()
                + " "
                + e.getMessage();
      }
    }
  }
}
