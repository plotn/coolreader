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

  private static final int CACHE_VERSION = 4; // bump when the conversion changes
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
          html.append(' ');
        }
        appendJoined(html, text);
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

  private static void appendJoined(StringBuilder html, String text) {
    int len = html.length();
    if (len > 0 && html.charAt(len - 1) == '-') {
      html.setLength(len - 1); // join hyphenated line break
    }
    html.append(escape(text));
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
          if (gap > Math.max(1f, t.getFontSizeInPt() * 0.18f)) sb.append(' ');
        }
        sb.append(t.getUnicode());
        size += t.getFontSizeInPt();
        prev = t;
      }
      String text = sb.toString().trim();
      if (text.length() == 0) return;
      lines.add(new Line(page, text, size / line.size(), line.get(0).getYDirAdj()));
    }
  }
}
