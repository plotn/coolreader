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
package org.coolreader.dic;

import android.database.sqlite.SQLiteDatabase;
import com.google.gson.annotations.Expose;
import tokyo.northside.dsl4j.DslDictionary;
import itkach.slob.Slob;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.util.zip.GZIPInputStream;
import java.io.InputStreamReader;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.coolreader.db.StarDict.StarDictDirect;
import org.coolreader.utils.StrUtils;

public class OfflineDicInfo {

  @Expose public String dicVersion;
  @Expose public String dicPath; // no trailing backslash
  @Expose public String dicNameWOExt;
  @Expose public String dicName;
  @Expose public Date dicDate;
  @Expose public int wordCount;
  @Expose public String dicDescription;
  public boolean dbExists;
  public boolean ifoExists;
  public boolean dictDzExists;
  public boolean dictExists;
  public boolean dslDzExists;
  public boolean dslExists;
  public boolean annExists;
  public boolean idxExists;
  public boolean abrvExists;
  @Expose public boolean dicEnabled = true;
  @Expose public String langFrom = "";
  @Expose public String langTo = "";
  @Expose public String displayFormat = "text";

  public boolean slobExists;
  public boolean mdxExists;
  public boolean mddExists;
  public transient Slob slobDic = null;
  public transient FileChannel slobFile = null;
  public transient String slobError = null;
  public transient String slobUri = "";
  public transient String slobSource = "";
  public transient String slobLabel = "";
  public transient HashMap<String, Slob> slobVolumeDics = null;
  public transient HashMap<String, FileChannel> slobVolumeFiles = null;
  @Expose public ArrayList<String> volumePaths = null;
  public transient MdxDictionary mdxDic = null;
  public transient MdxDictionary mddDic = null;
  public transient String mdxError = null;
  public transient StarDictDirect starDictDirect = null;
  public transient String starDictError = null;

  public SQLiteDatabase db = null;

  /** Human-readable dictionary format for the offline dictionaries list. */
  public String getFormatName() {
    if (mdxExists) return "MDict";
    if (slobExists) return "SLOB";
    if (dictExists || dictDzExists || dbExists) return "StarDict";
    if (dslExists || dslDzExists) return "Lingvo DSL";
    return "?";
  }

  public String getMddFullPath() {
    return dicPath + "/" + dicNameWOExt + ".mdd";
  }

  public MdxDictionary openMdd() {
    if (mddDic != null) return mddDic;
    File f = new File(getMddFullPath());
    if (!f.isFile()) return null;
    try {
      mddDic = new MdxDictionary(f.getAbsolutePath(), true);
      return mddDic;
    } catch (Exception e) {
      mddDic = null;
      return null;
    }
  }

  public void closeMdd() {
    if (mddDic != null) mddDic.close();
    mddDic = null;
  }

  public String getMdxFullPath() {
    return dicPath + "/" + dicNameWOExt + ".mdx";
  }

  /** Opens an MDX dictionary and fills metadata. Returns null on failure. */
  public MdxDictionary openMdx() {
    if (mdxDic != null) return mdxDic;
    File f = new File(getMdxFullPath());
    if (!f.isFile()) {
      mdxError = "not found";
      return null;
    }
    try {
      mdxDic = new MdxDictionary(f.getAbsolutePath());
      mdxError = null;
      if (!StrUtils.isEmptyStr(mdxDic.title)) dicName = mdxDic.title;
      if (StrUtils.isEmptyStr(dicDescription) && !StrUtils.isEmptyStr(mdxDic.description))
        dicDescription = mdxDic.description;
      return mdxDic;
    } catch (Exception e) {
      mdxError = e.getMessage();
      mdxDic = null;
      return null;
    }
  }

  public void closeMdx() {
    if (mdxDic != null) mdxDic.close();
    mdxDic = null;
    closeMdd();
  }

  public String getSlobFullPath() {
    return dicPath + "/" + dicNameWOExt + ".slob";
  }

  /** Opens the slob file and fills metadata from its tags. Returns null on failure. */
  public StarDictDirect openStarDict() {
    if (starDictDirect != null) return starDictDirect;
    try {
      starDictDirect = new StarDictDirect(dicPath, dicNameWOExt);
      starDictError = null;
      return starDictDirect;
    } catch (Exception e) {
      starDictError = e.getMessage();
      closeStarDict();
      return null;
    }
  }

  public void closeStarDict() {
    if (starDictDirect != null) {
      starDictDirect.close();
      starDictDirect = null;
    }
  }

  public ArrayList<String> getSlobPaths() {
    ArrayList<String> res = new ArrayList<>();
    if (volumePaths != null)
      for (String p : volumePaths) if (p != null && !p.isEmpty() && !res.contains(p)) res.add(p);
    String primary = getSlobFullPath();
    if (!res.contains(primary)) res.add(0, primary);
    return res;
  }

  public int getVolumeCount() {
    return getSlobPaths().size();
  }

  public Slob openSlob(String path) {
    if (path == null || path.isEmpty()) return null;
    synchronized (this) {
      if (slobVolumeDics == null) slobVolumeDics = new HashMap<>();
      if (slobVolumeFiles == null) slobVolumeFiles = new HashMap<>();
      Slob cached = slobVolumeDics.get(path);
      if (cached != null) return cached;
    }
    File f = new File(path);
    if (!f.isFile()) return null;
    try {
      java.nio.channels.FileChannel ch = new java.io.FileInputStream(f).getChannel();
      Slob slob = new Slob(ch, f.getAbsolutePath());
      synchronized (this) {
        slobVolumeDics.put(path, slob);
        slobVolumeFiles.put(path, ch);
      }
      if (path.equals(getSlobFullPath())) {
        slobFile = ch;
        slobDic = slob;
        readSlobMeta();
      }
      return slob;
    } catch (Exception e) {
      slobError = e.getMessage();
      return null;
    }
  }

  public synchronized Slob openSlob() {
    if (slobDic != null) return slobDic;
    File f = new File(getSlobFullPath());
    if (!f.isFile()) {
      slobError = "not found";
      return null;
    }
    try {
      slobFile = new java.io.FileInputStream(f).getChannel();
      slobDic = new Slob(slobFile, f.getAbsolutePath());
      slobError = null;
      readSlobMeta();
      return slobDic;
    } catch (Exception e) {
      slobError = e.getMessage();
      closeSlob();
      return null;
    }
  }

  public void closeSlob() {
    if (slobVolumeFiles != null) {
      for (FileChannel ch : slobVolumeFiles.values()) {
        try {
          ch.close();
        } catch (Exception ignored) {
        }
      }
      slobVolumeFiles.clear();
      slobVolumeFiles = null;
    }
    if (slobVolumeDics != null) {
      slobVolumeDics.clear();
      slobVolumeDics = null;
    }
    slobDic = null;
    if (slobFile != null) {
      try {
        slobFile.close();
      } catch (Exception ignored) {
      }
      slobFile = null;
    }
  }

  private void readSlobMeta() {
    if (slobDic == null) return;
    try {
      java.util.Map<String, String> tags = slobDic.getTags();
      String label = tags.get("label");
      if (!StrUtils.isEmptyStr(label)) dicName = label;
      slobLabel = StrUtils.getNonEmptyStr(label, true);
      slobUri = StrUtils.getNonEmptyStr(tags.get("uri"), true);
      slobSource = StrUtils.getNonEmptyStr(tags.get("source"), true);
      String desc = tags.get("description");
      if (!StrUtils.isEmptyStr(desc) && StrUtils.isEmptyStr(dicDescription)) dicDescription = desc;
      int count = (int) slobDic.getBlobCount();
      if (count > 0) wordCount = count;
      String langs = tags.get("lang");
      if (StrUtils.isEmptyStr(langs)) langs = tags.get("languages");
      if (!StrUtils.isEmptyStr(langs)) {
        String[] parts = langs.split("[-_,;\s]+");
        if (parts.length > 0 && StrUtils.isEmptyStr(langFrom))
          langFrom = normalizeLang(parts[0]) != null ? normalizeLang(parts[0]) : "";
        if (parts.length > 1 && StrUtils.isEmptyStr(langTo))
          langTo = normalizeLang(parts[1]) != null ? normalizeLang(parts[1]) : "";
      }
    } catch (Exception ignored) {
    }
  }

  public DslDictionary dslDic = null;

  public String getDBFullPath() {
    return dicPath + "/" + dicNameWOExt + ".db";
  }

  public void fillMarks() {
    dbExists = new File(dicPath + "/" + dicNameWOExt + ".db").exists();
    ifoExists = new File(dicPath + "/" + dicNameWOExt + ".ifo").exists();
    dictExists = new File(dicPath + "/" + dicNameWOExt + ".dict").exists();
    dictDzExists = new File(dicPath + "/" + dicNameWOExt + ".dict.dz").exists();
    idxExists = new File(dicPath + "/" + dicNameWOExt + ".idx").exists();
    annExists = new File(dicPath + "/" + dicNameWOExt + ".ann").exists();
    dslExists = new File(dicPath + "/" + dicNameWOExt + ".dsl").exists();
    dslDzExists = new File(dicPath + "/" + dicNameWOExt + ".dsl.dz").exists();
    abrvExists =
        new File(dicPath + "/" + dicNameWOExt + "_abrv.dsl").exists()
            || new File(dicPath + "/" + dicNameWOExt + "_abrv.dsl.dz").exists();
    slobExists = new File(getSlobFullPath()).isFile();
    mdxExists = new File(getMdxFullPath()).isFile();
    mddExists = new File(getMddFullPath()).isFile();
    autodetectLanguages();
  }

  /** Fills langFrom/langTo from the .ifo file (FreeDict puts "(en-ru)" into bookname). */
  private void autodetectLanguages() {
    if (!StrUtils.isEmptyStr(langFrom) && !StrUtils.isEmptyStr(langTo)) return;
    String text = "";
    File ifo = new File(dicPath + "/" + dicNameWOExt + ".ifo");
    if (ifo.isFile()) {
      try (BufferedReader r =
          new BufferedReader(new InputStreamReader(new FileInputStream(ifo), "UTF-8"))) {
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null && sb.length() < 16384) {
          sb.append(line).append('\n');
        }
        text = sb.toString();
      } catch (Exception ignored) {
      }
    }
    String from = null;
    String to = null;
    // Lingvo DSL: #INDEX_LANGUAGE "English", #CONTENTS_LANGUAGE "Russian"
    File dsl = new File(dicPath + "/" + dicNameWOExt + ".dsl");
    if (!dsl.isFile()) dsl = new File(dicPath + "/" + dicNameWOExt + ".dsl.dz");
    if (dsl.isFile()) {
      String cs = detectDslCharset(dsl);
      try (BufferedReader r =
          new BufferedReader(
              new InputStreamReader(
                  dsl.getName().endsWith(".dz")
                      ? new GZIPInputStream(new FileInputStream(dsl))
                      : new FileInputStream(dsl),
                  cs))) {
        String line;
        int n = 0;
        while ((line = r.readLine()) != null && n++ < 300) {
          String l = line.trim();
          if (l.startsWith("#INDEX_LANGUAGE"))
            from = from != null ? from : langCode(stripQuotes(l));
          if (l.startsWith("#CONTENTS_LANGUAGE"))
            to = to != null ? to : langCode(stripQuotes(l));
        }
      } catch (Exception ignored) {
      }
    }
    for (String line : text.split("\n")) {
      String l = line.trim().toLowerCase();
      if (from == null && l.startsWith("langfrom="))
        from = normalizeLang(l.substring("langfrom=".length()));
      if (to == null && l.startsWith("langto=")) to = normalizeLang(l.substring("langto=".length()));
      if (from == null && l.startsWith("lang_from="))
        from = normalizeLang(l.substring("lang_from=".length()));
      if (to == null && l.startsWith("lang_to="))
        to = normalizeLang(l.substring("lang_to=".length()));
    }
    if (from == null || to == null) {
      Matcher m =
          Pattern.compile("\\(([a-z]{2,3})[-_]([a-z]{2,3})\\)").matcher(text.toLowerCase());
      if (m.find()) {
        from = from != null ? from : normalizeLang(m.group(1));
        to = to != null ? to : normalizeLang(m.group(2));
      }
    }
    if (from == null || to == null) {
      String base = (dicPath + "/" + dicNameWOExt).toLowerCase();
      Matcher m = Pattern.compile("([a-z]{2,3})[-_]([a-z]{2,3})").matcher(base);
      if (m.find()) {
        from = from != null ? from : normalizeLang(m.group(1));
        to = to != null ? to : normalizeLang(m.group(2));
      }
    }
    if (from != null && StrUtils.isEmptyStr(langFrom)) langFrom = from;
    if (to != null && StrUtils.isEmptyStr(langTo)) langTo = to;
  }

  private static String detectDslCharset(File dsl) {
    try (FileInputStream in = new FileInputStream(dsl)) {
      int b0 = in.read();
      int b1 = in.read();
      if (b0 == 0xFF && b1 == 0xFE) return "UTF-16LE";
      if (b0 == 0xFE && b1 == 0xFF) return "UTF-16BE";
      if (b0 == 0xEF && b1 == 0xBB) return "UTF-8";
    } catch (Exception ignored) {
    }
    return "UTF-8";
  }

  private static String stripQuotes(String s) {
    int a = s.indexOf('"');
    int b = s.lastIndexOf('"');
    if (a >= 0 && b > a) return s.substring(a + 1, b);
    String[] parts = s.split("\\s+");
    return parts.length > 1 ? parts[parts.length - 1] : "";
  }

  private static String langCode(String name) {
    String n = name == null ? "" : name.trim().toLowerCase();
    if (n.length() == 2) return n;
    switch (n) {
      case "english": return "en";
      case "russian": return "ru";
      case "german": return "de";
      case "french": return "fr";
      case "spanish": return "es";
      case "italian": return "it";
      case "portuguese": return "pt";
      case "dutch": return "nl";
      case "polish": return "pl";
      case "ukrainian": return "uk";
      case "czech": return "cs";
      case "turkish": return "tr";
      case "chinese": return "zh";
      case "japanese": return "ja";
      case "latin": return "la";
      case "greek": return "el";
      case "finnish": return "fi";
      case "swedish": return "sv";
      case "danish": return "da";
      case "norwegian": return "no";
      case "hungarian": return "hu";
      case "romanian": return "ro";
      case "bulgarian": return "bg";
      case "serbian": return "sr";
      case "croatian": return "hr";
      case "korean": return "ko";
      case "arabic": return "ar";
      case "hebrew": return "he";
      default: return name;
    }
  }

  private static String normalizeLang(String s) {
    if (s == null) return null;
    String v = s.trim().toLowerCase();
    if (v.length() < 2 || v.length() > 3) return null;
    for (int i = 0; i < v.length(); i++) if (v.charAt(i) < 'a' || v.charAt(i) > 'z') return null;
    return v;
  }
}
