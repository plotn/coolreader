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
package org.coolreader.crengine;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.text.TextPosition;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.util.Properties;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.coolreader.utils.FileUtils;
import org.coolreader.utils.StrUtils;

/**
 * Converts PDF books into simple HTML that the standard engine can reflow (similar to Markdown).
 *
 * <p>Text is extracted with PDFBox; headings are recognised by font size, paragraphs by vertical
 * gaps, and hyphenated line breaks are joined. PDFs without a text layer (scans) are rendered page
 * by page with the platform PdfRenderer and embedded as images.
 */
public class PdfConverter {

  private static final Logger log = L.create("pdf");
  public interface Progress {
    void onProgress(int percent);
  }

  private static final int CACHE_VERSION = 14; // bump when the conversion changes
  private static final String META_FILE = "meta.properties";
  private static final int SCAN_TEXT_THRESHOLD = 40; // chars per page to treat a PDF as scanned
  private static final int SCAN_RENDER_WIDTH = 1400;

  /**
   * Removes history entries for generated cache files left by older versions that opened the HTML
   * path instead of the PDF path.
   */
  public static void cleanupLegacyHistory(org.coolreader.db.CRDBService.LocalBinder db) {
    if (db == null) return;
    File base = Engine.getCacheDirectory();
    if (base == null) return;
    File pdfDir = new File(base, "pdf");
    File[] dirs = pdfDir.listFiles();
    if (dirs == null) return;
    ArrayList<String> stale = new ArrayList<>();
    for (File dir : dirs) {
      if (!dir.isDirectory()) continue;
      File[] files = dir.listFiles();
      if (files != null) {
        for (File f : files) {
          String n = f.getName().toLowerCase();
          if (n.endsWith(".html") || n.equals("book.epub")) stale.add(f.getAbsolutePath());
        }
      }
    }
    for (String stalePath : stale) {
      db.deleteBookByPath(stalePath);
    }
    // The engine copies every stream-loaded document into its private bookCache; such copies must
    // never stay in the recent-books list (they are not real user files).
    try {
      db.loadRecentBooks(
          300,
          new org.coolreader.db.CRDBService.RecentBooksLoadingCallback() {
                @Override
                public void onRecentBooksListLoadBegin() {}

                @Override
                public void onRecentBooksListLoaded(ArrayList<BookInfo> bookList) {
                  if (bookList == null) return;
                  for (BookInfo bi : bookList) {
                    FileInfo fi = bi.getFileInfo();
                    if (fi == null || fi.pathname == null) continue;
                    if (fi.pathname.contains("/cache/bookCache/")) {
                      // Remove from DB and from the in-memory list, otherwise the app reopens the
                      // cached copy as "last book" and writes it back into the database.
                      Services.getHistory().removeBookInfo(db, fi, true, true);
                    }
                  }
            }
          });
    } catch (Exception e) {
      // history may not be ready yet; the per-book restore below handles the open book
    }
  }

  private static final String IDENTITY_MAP = "identity.properties";

  /** Remembers the PDF that produced an engine bookCache copy, so stale paths can be resolved. */
  public static synchronized void registerIdentity(String cachePath, String pdfPath) {
    if (cachePath == null || pdfPath == null) return;
    File base = Engine.getCacheDirectory();
    if (base == null) return;
    File dir = new File(base, "pdf");
    if (!dir.exists()) dir.mkdirs();
    File f = new File(dir, IDENTITY_MAP);
    Properties p = new Properties();
    try (FileInputStream in = new FileInputStream(f)) {
      p.load(in);
    } catch (Exception ignored) {
    }
    p.setProperty(cachePath, pdfPath);
    try (FileOutputStream out = new FileOutputStream(f)) {
      p.store(out, "pdf cache identity");
    } catch (Exception e) {
      // not critical
    }
  }

  /** @return the original PDF path for an engine bookCache copy, or null. */
  public static String resolveIdentity(String cachePath) {
    if (cachePath == null) return null;
    File base = Engine.getCacheDirectory();
    if (base == null) return null;
    File f = new File(new File(base, "pdf"), IDENTITY_MAP);
    if (!f.isFile()) return null;
    Properties p = new Properties();
    try (FileInputStream in = new FileInputStream(f)) {
      p.load(in);
    } catch (Exception e) {
      return null;
    }
    return p.getProperty(cachePath);
  }

  public static File convert(Context context, File pdf, Progress progress) throws IOException {
    File base = Engine.getCacheDirectory();
    if (base == null || !base.isDirectory() || !base.canWrite()) base = context.getCacheDir();
    File cacheDir = new File(base, "pdf");
    if (!cacheDir.exists()) cacheDir.mkdirs();
    File outDir = new File(cacheDir, cacheKey(pdf));
    File html = new File(outDir, pdf.getName() + ".html");
    File epub = new File(outDir, "book.epub");
    File cached = html.exists() ? html : (epub.exists() ? epub : null);
    if (cached != null && isCacheValid(outDir, pdf, cached)) return cached;
    // invalid or missing cache: rebuild from scratch
    deleteDir(outDir);
    outDir.mkdirs();
    if (progress != null) progress.onProgress(1);
    PDFBoxResourceLoader.init(context.getApplicationContext());
    String body;
    String title = null;
    int pages;
    try (PDDocument doc = PDDocument.load(pdf)) {
      pages = doc.getNumberOfPages();
      title = doc.getDocumentInformation() != null ? doc.getDocumentInformation().getTitle() : null;
      body = extractText(doc, progress);
    }
    int textChars = body.replaceAll("<[^>]+>", "").trim().length();
    if (textChars < Math.max(SCAN_TEXT_THRESHOLD, pages * SCAN_TEXT_THRESHOLD / 4)) {
      if (progress != null) progress.onProgress(10);
      File scanBook =
          buildScannedEpub(pdf, outDir, StrUtils.getNonEmptyStr(title, true), progress);
      writeCacheMeta(outDir, pdf, scanBook);
      if (progress != null) progress.onProgress(100);
      return scanBook;
    }
    if (progress != null) progress.onProgress(95);
    writeHtml(html, StrUtils.getNonEmptyStr(title, true), body, false);
    writeCacheMeta(outDir, pdf, html);
    if (progress != null) progress.onProgress(100);
    return html;
  }

  private static String extractText(PDDocument doc, Progress progress) throws IOException {
    PositionCollector stripper = new PositionCollector();
    stripper.setSortByPosition(true);
    stripper.getText(doc);
    return buildHtml(stripper.lines, progress, doc.getNumberOfPages());
  }

  private static String buildHtml(List<Line> lines, Progress progress, int pages) {
    StringBuilder html = new StringBuilder();
    float bodySize = medianFontSize(lines);
    java.util.Set<String> repeated = findRepeatedLines(lines, pages);
    float prevY = Float.NaN;
    int prevPage = -1;
    boolean paragraphOpen = false;
    boolean firstHeading = true;
    int processed = 0;
    for (Line line : lines) {
      String text = line.text;
      if (text.length() == 0) continue;
      if (repeated.contains(text)) continue;
      if (text.matches("^\\d{1,4}$")) continue; // page number
      boolean heading = bodySize > 0 && line.fontSize >= bodySize * 1.35f && text.length() < 120;
      boolean newParagraph =
          prevPage != line.page
              || Float.isNaN(prevY)
              || heading
              || Math.abs(prevY - line.y) > bodySize * 1.7f;
      if (heading) {
        if (paragraphOpen) {
          html.append("</p>\n");
          paragraphOpen = false;
        }
        String tag = firstHeading ? "h1" : "h2";
        firstHeading = false;
        html.append('<').append(tag).append('>').append(escape(text)).append("</").append(tag).append(">\n");
      } else {
        if (newParagraph) {
          if (paragraphOpen) html.append("</p>\n");
          html.append("<p>");
          paragraphOpen = true;
        } else {
          int len = html.length();
          if (len > 0 && html.charAt(len - 1) == '-') {
            html.setLength(len - 1); // join hyphenated line break
          } else {
            html.append(' ');
          }
        }
        html.append(escape(text));
      }
      prevY = line.y;
      prevPage = line.page;
      processed++;
      if (progress != null && lines.size() > 0 && processed % 200 == 0) {
        progress.onProgress(5 + 85 * processed / Math.max(1, lines.size()));
      }
    }
    if (paragraphOpen) html.append("</p>\n");
    return html.toString();
  }

  private static float medianFontSize(List<Line> lines) {
    if (lines.isEmpty()) return 0;
    ArrayList<Float> sizes = new ArrayList<>();
    for (Line l : lines) if (l.fontSize > 0) sizes.add(l.fontSize);
    if (sizes.isEmpty()) return 0;
    java.util.Collections.sort(sizes);
    return sizes.get(sizes.size() / 2);
  }

  private static java.util.Set<String> findRepeatedLines(List<Line> lines, int pages) {
    java.util.HashMap<String, Integer> counts = new java.util.HashMap<>();
    for (Line l : lines) {
      String t = l.text.trim();
      if (t.length() > 2) counts.put(t, counts.containsKey(t) ? counts.get(t) + 1 : 1);
    }
    java.util.HashSet<String> repeated = new java.util.HashSet<>();
    for (java.util.Map.Entry<String, Integer> e : counts.entrySet()) {
      if (pages > 2 && e.getValue() > pages / 2) repeated.add(e.getKey());
    }
    return repeated;
  }

  /** Renders the first PDF page to JPEG bytes for use as the book cover. */
  public static byte[] renderCover(Context context, File pdf) {
    try (ParcelFileDescriptor pfd =
            ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY);
        PdfRenderer renderer = new PdfRenderer(pfd)) {
      if (renderer.getPageCount() <= 0) return null;
      try (PdfRenderer.Page page = renderer.openPage(0)) {
        int width = 600;
        int height = Math.max(1, page.getHeight() * width / Math.max(1, page.getWidth()));
        Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, bos);
        bmp.recycle();
        return bos.toByteArray();
      }
    } catch (Exception e) {
      L.e("PDF cover rendering failed", e);
      return null;
    }
  }

  private static File buildScannedEpub(
      File pdf, File outDir, String title, Progress progress) throws IOException {
    File epub = new File(outDir, "book.epub");
    try (ParcelFileDescriptor pfd =
            ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY);
        PdfRenderer renderer = new PdfRenderer(pfd);
        ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(epub))) {
      int count = renderer.getPageCount();
      zip.putNextEntry(new ZipEntry("mimetype"));
      zip.write("application/epub+zip".getBytes("UTF-8"));
      zip.closeEntry();
      zip.putNextEntry(new ZipEntry("META-INF/container.xml"));
      zip.write(
          ("<?xml version=\"1.0\"?><container version=\"1.0\" "
                  + "xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\"><rootfiles>"
                  + "<rootfile full-path=\"OEBPS/content.opf\" "
                  + "media-type=\"application/oebps-package+xml\"/></rootfiles></container>")
              .getBytes("UTF-8"));
      zip.closeEntry();
      StringBuilder manifest = new StringBuilder();
      StringBuilder spine = new StringBuilder();
      for (int i = 0; i < count; i++) {
        int n = i + 1;
        try (PdfRenderer.Page page = renderer.openPage(i)) {
          int width = SCAN_RENDER_WIDTH;
          int height = Math.max(1, page.getHeight() * width / Math.max(1, page.getWidth()));
          Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
          page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
          ByteArrayOutputStream bos = new ByteArrayOutputStream();
          bmp.compress(Bitmap.CompressFormat.JPEG, 82, bos);
          bmp.recycle();
          String imgName = "page" + n + ".jpg";
          zip.putNextEntry(new ZipEntry("OEBPS/" + imgName));
          zip.write(bos.toByteArray());
          zip.closeEntry();
          String xhtmlName = "page" + n + ".xhtml";
          zip.putNextEntry(new ZipEntry("OEBPS/" + xhtmlName));
          zip.write(
              ("<?xml version=\"1.0\" encoding=\"utf-8\"?>"
                      + "<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>"
                      + escape(title)
                      + "</title><style>body{margin:0;padding:0;text-align:center}img{width:100%;max-width:100%}</style></head>"
                      + "<body><img width=\"100%\" style=\"width:100%\" src=\""
                      + imgName
                      + "\" alt=\"\"/></body></html>")
                  .getBytes("UTF-8"));
          zip.closeEntry();
          manifest
              .append("<item id=\"p")
              .append(n)
              .append("\" href=\"")
              .append(xhtmlName)
              .append("\" media-type=\"application/xhtml+xml\"/>")
              .append("<item id=\"i")
              .append(n)
              .append("\" href=\"")
              .append(imgName)
              .append("\" media-type=\"image/jpeg\"/>");
          spine.append("<itemref idref=\"p").append(n).append("\"/>");
        }
        if (progress != null) progress.onProgress(10 + 85 * (i + 1) / Math.max(1, count));
      }
      zip.putNextEntry(new ZipEntry("OEBPS/content.opf"));
      zip.write(
          ("<?xml version=\"1.0\" encoding=\"utf-8\"?>"
                  + "<package xmlns=\"http://www.idpf.org/2007/opf\" version=\"2.0\" "
                  + "unique-identifier=\"bookid\"><metadata "
                  + "xmlns:dc=\"http://purl.org/dc/elements/1.1/\">"
                  + "<dc:title>"
                  + escape(title)
                  + "</dc:title><dc:identifier id=\"bookid\">pdf-scan</dc:identifier>"
                  + "<dc:language>und</dc:language></metadata><manifest>"
                  + manifest
                  + "</manifest><spine>"
                  + spine
                  + "</spine></package>")
              .getBytes("UTF-8"));
      zip.closeEntry();
    }
    return epub;
  }

  private static void writeHtml(File out, String title, String body, boolean scanned)
      throws IOException {
    try (FileOutputStream fos = new FileOutputStream(out);
        Writer writer = new OutputStreamWriter(fos, "UTF-8")) {
      writer.write("<html><head><meta charset=\"utf-8\"/></head><body>\n");
      if (scanned) writer.write("<p><i>PDF без текстового слоя: страницы показаны как изображения.</i></p>\n");
      writer.write(body);
      writer.write("\n</body></html>\n");
    }
  }

  /**
   * Some PDFs embed fonts with CP1251 bytes but no usable Unicode mapping, so the extracted line
   * looks like Latin-1 text ("ÓÄÊ 613"). Re-decode such lines from CP1251 when the result becomes
   * Cyrillic and the original had none.
   */
  private static String fixEncoding(String s) {
    if (s == null || s.length() == 0) return s;
    boolean hasCyrillic = s.matches(".*[\\u0400-\\u04FF].*");
    if (hasCyrillic) return s;
    if (!s.matches(".*[\\u0080-\\u00FF].*")) return s;
    try {
      // Lines may mix CP1251 bytes (decoded as Latin-1) with real Unicode punctuation
      // such as the em dash; convert only the 0x80..0xFF characters and keep the rest.
      if (s.matches(".*[\\u0100-\\uFFFF].*")) {
        StringBuilder mixed = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
          char c = s.charAt(i);
          if (c >= 0x80 && c <= 0xFF) {
            mixed.append(new String(new byte[] {(byte) c}, Charset.forName("windows-1251")));
          } else {
            mixed.append(c);
          }
        }
        String converted = mixed.toString();
        if (converted.matches(".*[\\u0400-\\u04FF].*")) return converted;
        return s;
      }
      byte[] bytes = s.getBytes(Charset.forName("ISO-8859-1"));
      String decoded = FileUtils.decodeWithDetectedCharset(bytes);
      if (decoded == null || !decoded.matches(".*[\\u0400-\\u04FF].*")) {
        decoded = new String(bytes, Charset.forName("windows-1251"));
      }
      if (decoded.matches(".*[\\u0400-\\u04FF].*")) return decoded;
    } catch (Exception e) {
      // keep the original text
    }
    return s;
  }

  private static String escape(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  /**
   * A cached conversion is valid only if it was produced by this converter version, the PDF
   * content matches the stored checksum and the generated file itself is intact.
   */
  private static boolean isCacheValid(File outDir, File pdf, File cached) {
    File metaFile = new File(outDir, META_FILE);
    if (!metaFile.isFile()) return false;
    Properties meta = new Properties();
    try (FileInputStream in = new FileInputStream(metaFile)) {
      meta.load(in);
    } catch (Exception e) {
      return false;
    }
    if (!String.valueOf(CACHE_VERSION).equals(meta.getProperty("version"))) return false;
    if (!sha256(pdf).equals(meta.getProperty("pdf.sha256"))) return false;
    String expected = meta.getProperty("result.sha256");
    String expectedName = meta.getProperty("result.name");
    if (expected == null || expectedName == null) return false;
    if (!cached.getName().equals(expectedName)) return false;
    return sha256(cached).equals(expected);
  }

  private static void writeCacheMeta(File outDir, File pdf, File result) {
    Properties meta = new Properties();
    meta.setProperty("version", String.valueOf(CACHE_VERSION));
    meta.setProperty("pdf.sha256", sha256(pdf));
    meta.setProperty("pdf.size", String.valueOf(pdf.length()));
    meta.setProperty("pdf.mtime", String.valueOf(pdf.lastModified()));
    meta.setProperty("result.name", result.getName());
    meta.setProperty("result.sha256", sha256(result));
    meta.setProperty("result.size", String.valueOf(result.length()));
    File tmp = new File(outDir, META_FILE + ".tmp");
    try (FileOutputStream out = new FileOutputStream(tmp)) {
      meta.store(out, "PDF conversion cache");
    } catch (Exception e) {
      L.e("PDF cache meta write failed", e);
      return;
    }
    File metaFile = new File(outDir, META_FILE);
    if (!tmp.renameTo(metaFile)) {
      metaFile.delete();
      tmp.renameTo(metaFile);
    }
  }

  private static String sha256(File file) {
    try (FileInputStream in = new FileInputStream(file)) {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] buf = new byte[64 * 1024];
      int n;
      while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
      StringBuilder sb = new StringBuilder();
      for (byte b : md.digest()) sb.append(String.format("%02x", b));
      return sb.toString();
    } catch (Exception e) {
      return "";
    }
  }

  private static void deleteDir(File dir) {
    if (dir == null || !dir.exists()) return;
    File[] files = dir.listFiles();
    if (files != null) {
      for (File f : files) {
        if (f.isDirectory()) deleteDir(f);
        else f.delete();
      }
    }
    dir.delete();
  }

  private static String cacheKey(File pdf) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-1");
      String src =
          CACHE_VERSION + "|" + pdf.getAbsolutePath() + "|" + pdf.length() + "|" + pdf.lastModified();
      byte[] digest = md.digest(src.getBytes("UTF-8"));
      StringBuilder sb = new StringBuilder();
      for (byte b : digest) sb.append(String.format("%02x", b));
      return sb.toString();
    } catch (Exception e) {
      return "pdf-" + Long.toHexString(pdf.length() ^ pdf.lastModified());
    }
  }


  static class Line {
    final int page;
    final String text;
    final float fontSize;
    final float y;

    Line(int page, String text, float fontSize, float y) {
      this.page = page;
      this.text = text;
      this.fontSize = fontSize;
      this.y = y;
    }
  }

  /** Collects text positions per page and assembles lines by baseline and font size. */
  static class PositionCollector extends PDFTextStripper {
    final ArrayList<Line> lines = new ArrayList<>();
    private final ArrayList<TextPosition> pageChars = new ArrayList<>();
    private int page;

    PositionCollector() throws IOException {
      super();
    }

    @Override
    protected void startPage(PDPage page) throws IOException {
      super.startPage(page);
      this.page++;
      pageChars.clear();
    }

    @Override
    protected void processTextPosition(TextPosition text) {
      if (text == null || text.getUnicode() == null || text.getUnicode().length() == 0) return;
      pageChars.add(text);
    }

    @Override
    protected void writePage() {
      if (pageChars.isEmpty()) return;
      ArrayList<TextPosition> sorted = new ArrayList<>(pageChars);
      java.util.Collections.sort(
          sorted,
          (a, b) -> {
            int yc = Float.compare(a.getYDirAdj(), b.getYDirAdj());
            return yc != 0 ? yc : Float.compare(a.getXDirAdj(), b.getXDirAdj());
          });
      ArrayList<TextPosition> line = new ArrayList<>();
      float lineY = Float.NaN;
      for (TextPosition t : sorted) {
        float tolerance = Math.max(2f, t.getFontSizeInPt() * 0.4f);
        if (!Float.isNaN(lineY) && Math.abs(t.getYDirAdj() - lineY) > tolerance) {
          flushLine(line);
          line.clear();
        }
        if (line.isEmpty()) lineY = t.getYDirAdj();
        line.add(t);
      }
      flushLine(line);
      pageChars.clear();
    }

    private void flushLine(ArrayList<TextPosition> line) {
      if (line.isEmpty()) return;
      StringBuilder sb = new StringBuilder();
      TextPosition prev = null;
      float size = 0;
      for (TextPosition t : line) {
        if (prev != null) {
          float gap = t.getXDirAdj() - (prev.getXDirAdj() + prev.getWidthDirAdj());
          // Use the font's own space width when available: a fixed fraction of the font size
          // either splits words (wide fonts) or glues them together (narrow ones).
          float space = t.getWidthOfSpace();
          float threshold = space > 0 ? Math.max(0.5f, space * 0.4f)
              : Math.max(0.5f, t.getFontSizeInPt() * 0.10f);
          if (gap > threshold) sb.append(' ');
        }
        sb.append(t.getUnicode());
        size += t.getFontSizeInPt();
        prev = t;
      }
      String text = fixEncoding(sb.toString().trim());
      if (text.length() == 0) return;
      lines.add(new Line(page, text, size / line.size(), line.get(0).getYDirAdj()));
    }
  }
}
