package org.coolreader.dic;

import android.database.sqlite.SQLiteDatabase;
import com.google.gson.annotations.Expose;
import io.github.eb4j.dsl.DslDictionary;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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

  public SQLiteDatabase db = null;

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
    for (String line : text.split("\n")) {
      String l = line.trim().toLowerCase();
      if (l.startsWith("langfrom=")) from = normalizeLang(l.substring("langfrom=".length()));
      if (l.startsWith("langto=")) to = normalizeLang(l.substring("langto=".length()));
      if (l.startsWith("lang_from=")) from = normalizeLang(l.substring("lang_from=".length()));
      if (l.startsWith("lang_to=")) to = normalizeLang(l.substring("lang_to=".length()));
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

  private static String normalizeLang(String s) {
    if (s == null) return null;
    String v = s.trim().toLowerCase();
    if (v.length() < 2 || v.length() > 3) return null;
    for (int i = 0; i < v.length(); i++) if (v.charAt(i) < 'a' || v.charAt(i) > 'z') return null;
    return v;
  }
}
