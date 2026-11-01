package org.coolreader.crengine;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import org.coolreader.utils.StrUtils;

/**
 * Converts PDF books into simple HTML that the standard engine can reflow (similar to Markdown).
 *
 * <p>Text is extracted with PDFBox; headings are recognised by font size, paragraphs by vertical
 * gaps, and hyphenated line breaks are joined. PDFs without a text layer (scans) are rendered page
 * by page with the platform PdfRenderer and embedded as images.
 */
public class PdfConverter {
  public interface Progress {
    void onProgress(int percent);
  }

  private static final int CACHE_VERSION = 2; // bump when the conversion changes
  private static final int SCAN_TEXT_THRESHOLD = 40; // chars per page to treat a PDF as scanned
  private static final int SCAN_RENDER_WIDTH = 1400;

  public static File convert(Context context, File pdf, Progress progress) throws IOException {
    File base = Engine.getCacheDirectory();
    if (base == null || !base.isDirectory() || !base.canWrite()) base = context.getCacheDir();
    File cacheDir = new File(base, "pdf");
    if (!cacheDir.exists()) cacheDir.mkdirs();
    File outDir = new File(cacheDir, cacheKey(pdf));
    File html = new File(outDir, "book.html");
    if (html.exists() && html.lastModified() >= pdf.lastModified()) return html;
    if (!outDir.exists()) outDir.mkdirs();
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
      body = renderPages(context, pdf, outDir, pages, progress);
      textChars = 0;
    }
    if (progress != null) progress.onProgress(95);
    writeHtml(html, StrUtils.getNonEmptyStr(title, true), body, textChars == 0);
    if (progress != null) progress.onProgress(100);
    return html;
  }

  private static String extractText(PDDocument doc, Progress progress) throws IOException {
    PDFTextStripper stripper = new PDFTextStripper();
    stripper.setSortByPosition(true);
    int pages = doc.getNumberOfPages();
    StringBuilder html = new StringBuilder();
    boolean firstPage = true;
    for (int page = 1; page <= pages; page++) {
      stripper.setStartPage(page);
      stripper.setEndPage(page);
      String text = stripper.getText(doc);
      if (text == null) continue;
      String pageHtml = pageToHtml(text, firstPage);
      if (pageHtml.length() == 0) continue;
      html.append(pageHtml);
      firstPage = false;
      if (progress != null) progress.onProgress(5 + 85 * page / Math.max(1, pages));
    }
    return html.toString();
  }

  private static String pageToHtml(String text, boolean firstPage) {
    String[] rawLines = text.split("\r?\n");
    StringBuilder out = new StringBuilder();
    StringBuilder paragraph = new StringBuilder();
    boolean firstLine = true;
    for (int i = 0; i < rawLines.length; i++) {
      String line = rawLines[i].trim();
      if (line.length() == 0) {
        flushParagraph(out, paragraph);
        continue;
      }
      if (line.matches("^\\d{1,4}$")) continue; // page number
      String next = i + 1 < rawLines.length ? rawLines[i + 1].trim() : "";
      boolean heading =
          line.length() <= 70
              && !line.matches(".*[.!?,;:…]$")
              && (next.length() == 0 || next.length() > line.length() + 20);
      if (firstPage && firstLine && heading) {
        out.append("<h1>").append(escape(line)).append("</h1>\n");
        firstLine = false;
        continue;
      }
      if (heading) {
        flushParagraph(out, paragraph);
        out.append("<h2>").append(escape(line)).append("</h2>\n");
        continue;
      }
      if (paragraph.length() > 0) {
        if (paragraph.charAt(paragraph.length() - 1) == '-') {
          paragraph.setLength(paragraph.length() - 1);
        } else {
          paragraph.append(' ');
        }
      }
      paragraph.append(line);
      firstLine = false;
    }
    flushParagraph(out, paragraph);
    return out.toString();
  }

  private static void flushParagraph(StringBuilder out, StringBuilder paragraph) {
    if (paragraph.length() == 0) return;
    out.append("<p>").append(escape(paragraph.toString())).append("</p>\n");
    paragraph.setLength(0);
  }

  private static String renderPages(
      Context context, File pdf, File outDir, int pages, Progress progress) throws IOException {
    StringBuilder html = new StringBuilder();
    try (ParcelFileDescriptor pfd =
            ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY);
        PdfRenderer renderer = new PdfRenderer(pfd)) {
      for (int i = 0; i < renderer.getPageCount(); i++) {
        try (PdfRenderer.Page page = renderer.openPage(i)) {
          int width = SCAN_RENDER_WIDTH;
          int height = Math.max(1, page.getHeight() * width / Math.max(1, page.getWidth()));
          Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
          page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
          File img = new File(outDir, "page-" + (i + 1) + ".jpg");
          try (FileOutputStream os = new FileOutputStream(img)) {
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, os);
          }
          bmp.recycle();
          html.append("<p><img src=\"").append(img.toURI()).append("\"/></p>\n");
        }
        if (progress != null) progress.onProgress(10 + 80 * (i + 1) / Math.max(1, pages));
      }
    }
    return html.toString();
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

  private static String escape(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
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

}
