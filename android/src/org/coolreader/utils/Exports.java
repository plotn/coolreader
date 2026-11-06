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
package org.coolreader.utils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Writes a list of records to the export folder as CSV, Markdown or HTML.
 *
 * <p>The file name is built from the export time, a short tag of what is exported and the record
 * count, blocks separated with underscores: {@code 2026-11-02_141934_user-dictionary_8.csv}.
 */
public final class Exports {
  public static final int CSV = 1;
  public static final int MARKDOWN = 2;
  public static final int HTML = 3;

  private Exports() {}

  public static String extension(int format) {
    if (format == MARKDOWN) return "md";
    if (format == HTML) return "html";
    return "csv";
  }

  public static File write(
      File dir,
      String fileTag,
      int format,
      String title,
      String subtitle,
      String[] headers,
      List<String[]> rows)
      throws IOException {
    if (dir == null) throw new IOException("export folder is not available");
    if (!dir.exists() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
    String stamp = new SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.US).format(new Date());
    File file =
        new File(dir, stamp + "_" + fileTag + "_" + rows.size() + "." + extension(format));
    String content;
    if (format == MARKDOWN) content = toMarkdown(title, subtitle, headers, rows);
    else if (format == HTML) content = toHtml(title, subtitle, headers, rows);
    else content = toCsv(headers, rows);
    try (Writer writer =
        new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
      writer.write(content);
    }
    return file;
  }

  private static String toCsv(String[] headers, List<String[]> rows) {
    StringBuilder sb = new StringBuilder();
    appendCsvRow(sb, headers);
    for (String[] row : rows) appendCsvRow(sb, row);
    return sb.toString();
  }

  private static void appendCsvRow(StringBuilder sb, String[] values) {
    for (int i = 0; i < values.length; i++) {
      if (i > 0) sb.append(',');
      sb.append(csvField(values[i]));
    }
    sb.append("\r\n");
  }

  private static String csvField(String value) {
    String s = value == null ? "" : value;
    if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0)
      return '"' + s.replace("\"", "\"\"") + '"';
    return s;
  }

  private static String toMarkdown(
      String title, String subtitle, String[] headers, List<String[]> rows) {
    StringBuilder sb = new StringBuilder();
    sb.append("# ").append(title).append("\n\n");
    if (!StrUtils.isEmptyStr(subtitle)) sb.append(subtitle).append("\n\n");
    sb.append('|');
    for (String header : headers) sb.append(' ').append(mdField(header)).append(" |");
    sb.append("\n|");
    for (int i = 0; i < headers.length; i++) sb.append(" --- |");
    sb.append('\n');
    for (String[] row : rows) {
      sb.append('|');
      for (String value : row) sb.append(' ').append(mdField(value)).append(" |");
      sb.append('\n');
    }
    return sb.toString();
  }

  private static String mdField(String value) {
    String s = value == null ? "" : value;
    return s.replace("|", "\\|").replace("\n", "<br>");
  }

  private static String toHtml(
      String title, String subtitle, String[] headers, List<String[]> rows) {
    StringBuilder sb = new StringBuilder();
    sb.append("<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n");
    sb.append("<title>").append(htmlField(title)).append("</title>\n");
    sb.append(
        "<style>body{font-family:sans-serif;margin:24px}table{border-collapse:collapse}th,td{border:1px solid #999;padding:6px 10px;vertical-align:top;text-align:left}th{background:#eee}</style>\n");
    sb.append("</head>\n<body>\n<h1>").append(htmlField(title)).append("</h1>\n");
    if (!StrUtils.isEmptyStr(subtitle))
      sb.append("<p>").append(htmlField(subtitle)).append("</p>\n");
    sb.append("<table>\n<thead><tr>");
    for (String header : headers) sb.append("<th>").append(htmlField(header)).append("</th>");
    sb.append("</tr></thead>\n<tbody>\n");
    for (String[] row : rows) {
      sb.append("<tr>");
      for (String value : row) sb.append("<td>").append(htmlField(value)).append("</td>");
      sb.append("</tr>\n");
    }
    sb.append("</tbody>\n</table>\n</body>\n</html>\n");
    return sb.toString();
  }

  private static String htmlField(String value) {
    String s = value == null ? "" : value;
    return s.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("\n", "<br>");
  }
}
