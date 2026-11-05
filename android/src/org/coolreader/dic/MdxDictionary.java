package org.coolreader.dic;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.Adler32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** Minimal MDX 2.0 reader: random-access blocks, zlib/no compression, no LZO/encryption. */
public class MdxDictionary {
  public static class Article {
    public final String key;
    public final String html;
    Article(String key, String html) { this.key = key; this.html = html; }
  }

  private static class KeyBlock {
    long firstKeyOffset, lastKeyOffset; // file offsets of key block data
    long compSize, decompSize;
    String first, last;
  }

  private static class RecBlock {
    long dataOffset, compSize, decompSize, decompStart;
    byte[] data;
  }

  private final RandomAccessFile file;
  private Charset charset;
  private final List<KeyBlock> keyBlocks = new ArrayList<>();
  private final List<RecBlock> recordBlocks = new ArrayList<>();
  public String title = "";
  public String description = "";
  public String encodingName = "UTF-8";
  public int encrypted = 0;
  public String error = null;

  public MdxDictionary(String path) throws Exception {
    file = new RandomAccessFile(new File(path), "r");
    try {
      parseHeader();
      parseBody();
    } catch (Exception e) {
      try { file.close(); } catch (Exception ignored) {}
      throw e;
    }
  }

  public void close() {
    try { file.close(); } catch (Exception ignored) {}
  }

  private static int u16(byte[] b, int p) { return ((b[p] & 0xff) << 8) | (b[p + 1] & 0xff); }
  private static int u16le(byte[] b, int p) { return (b[p] & 0xff) | ((b[p + 1] & 0xff) << 8); }
  private static long u32le(byte[] b, int p) {
    return ((long)(b[p] & 0xff)) | ((b[p+1] & 0xff) << 8) | ((b[p+2] & 0xff) << 16) | ((b[p+3] & 0xff) << 24);
  }
  private static long u32(byte[] b, int p) {
    return ((long)(b[p] & 0xff) << 24) | ((b[p+1] & 0xff) << 16) | ((b[p+2] & 0xff) << 8) | (b[p+3] & 0xff);
  }
  private static long u64(byte[] b, int p) {
    long v = 0;
    for (int i = 0; i < 8; i++) v = (v << 8) | (b[p + i] & 0xff);
    return v;
  }

  private void parseHeader() throws Exception {
    byte[] lenb = new byte[4];
    file.seek(0);
    file.readFully(lenb);
    int len = (int) u32(lenb, 0);
    if (len <= 0 || len > 1 << 20) throw new Exception("bad MDX header length");
    byte[] hb = new byte[len];
    file.readFully(hb);
    byte[] crc = new byte[4];
    file.readFully(crc);
    String xml = new String(hb, StandardCharsets.UTF_16LE);
    title = attr(xml, "Title");
    description = attr(xml, "Description");
    encodingName = attr(xml, "Encoding");
    String enc = attr(xml, "Encrypted");
    try { encrypted = Integer.parseInt(enc.trim()); } catch (Exception ignored) {}
    String ver = attr(xml, "GeneratedByEngineVersion");
    if (ver.startsWith("1.")) throw new Exception("MDX 1.x is not supported");
    String cs = encodingName.toUpperCase();
    if (cs.contains("UTF-16") || cs.contains("UTF16")) charset = StandardCharsets.UTF_16LE;
    else if (cs.contains("GBK")) charset = Charset.forName("GBK");
    else if (cs.contains("BIG5")) charset = Charset.forName("Big5");
    else charset = StandardCharsets.UTF_8;
    keywordStart = 4 + len + 4;
  }

  private long keywordStart;

  private static String attr(String xml, String name) {
    java.util.regex.Matcher m = java.util.regex.Pattern
        .compile(name + "\\s*=\\s*\"([^\"]*)\"", java.util.regex.Pattern.CASE_INSENSITIVE)
        .matcher(xml);
    return m.find() ? m.group(1) : "";
  }

  private void parseBody() throws Exception {
    file.seek(keywordStart);
    byte[] h = new byte[44];
    file.readFully(h);
    long numBlocks = u64(h, 0);
    long numEntries = u64(h, 8);
    long keyIndexDecompLen = u64(h, 16);
    long keyIndexCompLen = u64(h, 24);
    long keyBlocksLen = u64(h, 32);
    if ((encrypted & 1) != 0)
      throw new Exception("MDX keyword header is encrypted (RegCode is required)");
    if ((encrypted & 2) != 0)
      throw new Exception("MDX keyword index is encrypted; not supported yet");
    if (numBlocks <= 0 || numBlocks > 100000) throw new Exception("bad MDX block count");
    long indexOffset = keywordStart + 44;
    byte[] index = readCompressed(indexOffset, (int) keyIndexCompLen);
    if (index.length != keyIndexDecompLen && keyIndexDecompLen > 0)
      throw new Exception("MDX key index size mismatch");
    int p = 0;
    long keyDataOffset = indexOffset + keyIndexCompLen;
    for (int i = 0; i < numBlocks; i++) {
      if (p + 8 > index.length) break;
      long entries = u64(index, p); p += 8;
      int fl = u16(index, p); p += 2;
      String first = new String(index, p, fl, charset); p += fl + 1; // trailing NUL
      int ll = u16(index, p); p += 2;
      String last = new String(index, p, ll, charset); p += ll + 1; // trailing NUL
      long comp = u64(index, p); p += 8;
      long decomp = u64(index, p); p += 8;
      KeyBlock kb = new KeyBlock();
      kb.first = first; kb.last = last; kb.compSize = comp; kb.decompSize = decomp;
      kb.firstKeyOffset = keyDataOffset; kb.lastKeyOffset = keyDataOffset + comp;
      keyBlocks.add(kb);
      keyDataOffset += comp;
    }
    long recordStart = indexOffset + keyIndexCompLen + keyBlocksLen;
    file.seek(recordStart);
    byte[] rh = new byte[32];
    file.readFully(rh);
    long recBlocks = u64(rh, 0);
    long recEntries = u64(rh, 8);
    long recIndexLen = u64(rh, 16);
    long recBlocksLen = u64(rh, 24);
    if (recIndexLen != recBlocks * 16) throw new Exception("bad MDX record index");
    byte[] ri = new byte[(int) recIndexLen];
    file.readFully(ri);
    long recDataOffset = recordStart + 32 + recIndexLen;
    long decompStart = 0;
    for (int i = 0; i < recBlocks; i++) {
      long comp = u64(ri, i * 16);
      long decomp = u64(ri, i * 16 + 8);
      RecBlock rb = new RecBlock();
      rb.dataOffset = recDataOffset;
      rb.compSize = comp;
      rb.decompSize = decomp;
      rb.decompStart = decompStart;
      recordBlocks.add(rb);
      recDataOffset += comp;
      decompStart += decomp;
    }
  }

  private byte[] readCompressed(long offset, int totalSize) throws Exception {
    if (totalSize < 8) throw new Exception("bad MDX block size");
    byte[] buf = new byte[totalSize];
    file.seek(offset);
    file.readFully(buf);
    long type = u32le(buf, 0);
    long adler = u32(buf, 4);
    byte[] payload = new byte[totalSize - 8];
    System.arraycopy(buf, 8, payload, 0, payload.length);
    byte[] out;
    if (type == 0) out = payload;
    else if (type == 2) {
      Inflater inf = new Inflater();
      inf.setInput(payload);
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      byte[] tmp = new byte[8192];
      try {
        while (!inf.finished()) {
          int n = inf.inflate(tmp);
          if (n == 0) break;
          bos.write(tmp, 0, n);
        }
      } catch (DataFormatException e) {
        throw new Exception("bad zlib block", e);
      } finally { inf.end(); }
      out = bos.toByteArray();
    } else if (type == 1) {
      throw new Exception("LZO compression is not supported");
    } else throw new Exception("unknown MDX compression " + type);
    Adler32 a = new Adler32();
    a.update(out);
    if ((a.getValue() & 0xffffffffL) != adler) throw new Exception("MDX checksum mismatch");
    return out;
  }

  private byte[] readKeyBlock(KeyBlock kb) throws Exception {
    return readCompressed(kb.firstKeyOffset, (int) kb.compSize);
  }

  private byte[] readRecordBlock(RecBlock rb) throws Exception {
    if (rb.data == null) rb.data = readCompressed(rb.dataOffset, (int) rb.compSize);
    return rb.data;
  }

  private String recordAt(long offset) throws Exception {
    RecBlock target = null;
    for (RecBlock rb : recordBlocks) {
      if (offset >= rb.decompStart && offset < rb.decompStart + rb.decompSize) {
        target = rb;
        break;
      }
    }
    if (target == null) return null;
    byte[] data = readRecordBlock(target);
    int p = (int) (offset - target.decompStart);
    int end = p;
    if (charset == StandardCharsets.UTF_16LE) {
      while (end + 1 < data.length && !(data[end] == 0 && data[end + 1] == 0)) end += 2;
      return new String(data, p, Math.max(0, end - p), charset);
    }
    while (end < data.length && data[end] != 0) end++;
    return new String(data, p, end - p, charset);
  }

  public List<Article> readArticles(String word) {
    List<Article> result = new ArrayList<>();
    if (word == null) return result;
    String needle = normalize(word);
    try {
      for (KeyBlock kb : keyBlocks) {
        if (kb.first == null) continue;
        String first = normalize(kb.first), last = normalize(kb.last);
        if (needle.compareTo(first) < 0 || needle.compareTo(last) > 0) continue;
        Article a = findInBlock(kb, needle);
        if (a != null) result.add(a);
      }
      if (result.isEmpty()) {
        for (KeyBlock kb : keyBlocks) {
          Article a = findInBlock(kb, needle);
          if (a != null) result.add(a);
        }
      }
    } catch (Exception e) {
      error = e.getMessage();
    }
    return result;
  }

  public List<Article> readArticlesPredictive(String prefix) {
    List<Article> result = new ArrayList<>();
    String needle = normalize(prefix);
    try {
      for (KeyBlock kb : keyBlocks) {
        String last = normalize(kb.last);
        if (last.compareTo(needle) < 0) continue;
        byte[] data = readKeyBlock(kb);
        int p = 0;
        while (p + 8 <= data.length) {
          long offset = u64(data, p); p += 8;
          int end = p;
          if (charset == StandardCharsets.UTF_16LE) {
            while (end + 1 < data.length && !(data[end] == 0 && data[end + 1] == 0)) end += 2;
          } else {
            while (end < data.length && data[end] != 0) end++;
          }
          String key = new String(data, p, Math.max(0, end - p), charset);
          p = end + (charset == StandardCharsets.UTF_16LE ? 2 : 1);
          if (normalize(key).startsWith(needle)) {
            String html = recordAt(offset);
            if (html != null) result.add(new Article(key, html));
            if (result.size() >= 20) return result;
          }
        }
      }
    } catch (Exception e) {
      error = e.getMessage();
    }
    return result;
  }

  private Article findInBlock(KeyBlock kb, String needle) throws Exception {
    byte[] data = readKeyBlock(kb);
    int p = 0;
    while (p + 8 <= data.length) {
      long offset = u64(data, p); p += 8;
      int end = p;
      if (charset == StandardCharsets.UTF_16LE) {
        while (end + 1 < data.length && !(data[end] == 0 && data[end + 1] == 0)) end += 2;
      } else {
        while (end < data.length && data[end] != 0) end++;
      }
      String key = new String(data, p, Math.max(0, end - p), charset);
      p = end + (charset == StandardCharsets.UTF_16LE ? 2 : 1);
      if (normalize(key).equals(needle)) {
        String html = recordAt(offset);
        if (html != null) return new Article(key, html);
      }
    }
    return null;
  }

  private static String normalize(String s) {
    return s == null ? "" : s.trim().toLowerCase();
  }
}
