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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.zip.Adler32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import org.anarres.lzo.LzoDecompressor1x;
import org.anarres.lzo.lzo_uintp;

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
  private final boolean isMdd;
  private TreeSet<Long> allOffsets = null;

  public MdxDictionary(String path) throws Exception {
    this(path, false);
  }

  public MdxDictionary(String path, boolean mdd) throws Exception {
    isMdd = mdd;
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
    if (isMdd) charset = StandardCharsets.UTF_16LE;
    else if (cs.contains("UTF-16") || cs.contains("UTF16")) charset = StandardCharsets.UTF_16LE;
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
    if (numBlocks <= 0 || numBlocks > 100000) throw new Exception("bad MDX block count");
    long indexOffset = keywordStart + 44;
    byte[] index =
        (encrypted & 2) != 0
            ? readEncryptedKeyIndex(indexOffset, (int) keyIndexCompLen, keyIndexDecompLen)
            : readCompressed(indexOffset, (int) keyIndexCompLen, keyIndexDecompLen);
    if (index.length != keyIndexDecompLen && keyIndexDecompLen > 0)
      throw new Exception("MDX key index size mismatch");
    int p = 0;
    long keyDataOffset = indexOffset + keyIndexCompLen;
    for (int i = 0; i < numBlocks; i++) {
      if (p + 8 > index.length) break;
      long entries = u64(index, p); p += 8;
      int unit = charset == StandardCharsets.UTF_16LE ? 2 : 1;
      int fl = u16(index, p); p += 2;
      String first = new String(index, p, fl * unit, charset); p += fl * unit + unit; // trailing NUL
      int ll = u16(index, p); p += 2;
      String last = new String(index, p, ll * unit, charset); p += ll * unit + unit; // trailing NUL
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

  private static int rol(int x, int s) { return (x << s) | (x >>> (32 - s)); }

  /** RIPEMD-128, needed for the keyword-index obfuscation key. */
  private static byte[] ripemd128(byte[] message) {
    int[] r = {0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,
        7,4,13,1,10,6,15,3,12,0,9,5,2,14,11,8,
        3,10,14,4,9,15,8,1,2,7,0,6,13,11,5,12,
        1,9,11,10,0,8,12,4,13,3,7,15,14,5,6,2};
    int[] rp = {5,14,7,0,9,2,11,4,13,6,15,8,1,10,3,12,
        6,11,3,7,0,13,5,10,14,15,8,12,4,9,1,2,
        15,5,1,3,7,14,6,9,11,8,12,2,10,0,4,13,
        8,6,4,1,3,11,15,0,5,12,2,13,9,7,10,14};
    int[] ss = {11,14,15,12,5,8,7,9,11,13,14,15,6,7,9,8,
        7,6,8,13,11,9,7,15,7,12,15,9,11,7,13,12,
        11,13,6,7,14,9,13,15,14,8,13,6,5,12,7,5,
        11,12,14,15,14,15,9,8,9,14,5,6,8,6,5,12};
    int[] sp = {8,9,9,11,13,15,15,5,7,7,8,11,14,14,12,6,
        9,13,15,7,12,8,9,11,7,7,12,7,6,15,13,11,
        9,7,15,11,8,6,6,14,12,13,5,14,13,13,7,5,
        15,5,8,11,14,14,6,14,6,9,12,9,12,5,15,8};
    int h0 = 0x67452301, h1 = 0xefcdab89, h2 = 0x98badcfe, h3 = 0x10325476;
    int orig = message.length;
    int padLen = 64 - Math.floorMod(orig - 56, 64);
    byte[] msg = new byte[orig + padLen + 8];
    System.arraycopy(message, 0, msg, 0, orig);
    msg[orig] = (byte) 0x80;
    long bits = (long) orig * 8;
    for (int i = 0; i < 8; i++) msg[msg.length - 8 + i] = (byte) (bits >>> (8 * i));
    for (int off = 0; off < msg.length; off += 64) {
      int[] x = new int[16];
      for (int i = 0; i < 16; i++)
        x[i] = (msg[off + i*4] & 0xff) | ((msg[off+i*4+1]&0xff)<<8)
            | ((msg[off+i*4+2]&0xff)<<16) | ((msg[off+i*4+3]&0xff)<<24);
      int a=h0,b=h1,c=h2,d=h3, ap=h0,bp=h1,cp=h2,dp=h3;
      for (int j=0;j<64;j++) {
        int f;
        if (j<16) f=b^c^d; else if (j<32) f=(b&c)|(~b&d);
        else if (j<48) f=(b|~c)^d; else f=(b&d)|(c&~d);
        int k = j<16?0:j<32?0x5a827999:j<48?0x6ed9eba1:0x8f1bbcdc;
        int t = rol(a + f + x[r[j]] + k, ss[j]);
        a=d; d=c; c=b; b=t;
        int fp;
        int jj=63-j;
        if (jj<16) fp=bp^cp^dp; else if (jj<32) fp=(bp&cp)|(~bp&dp);
        else if (jj<48) fp=(bp|~cp)^dp; else fp=(bp&dp)|(cp&~dp);
        int kp = j<16?0x50a28be6:j<32?0x5c4dd124:j<48?0x6d703ef3:0;
        int tp = rol(ap + fp + x[rp[j]] + kp, sp[j]);
        ap=dp; dp=cp; cp=bp; bp=tp;
      }
      int t = h1 + c + dp;
      h1 = h2 + d + ap;
      h2 = h3 + a + bp;
      h3 = h0 + b + cp;
      h0 = t;
    }
    byte[] out = new byte[16];
    int[] hs = {h0,h1,h2,h3};
    for (int i=0;i<4;i++) for (int j=0;j<4;j++) out[i*4+j] = (byte)(hs[i] >>> (8*j));
    return out;
  }

  private byte[] readEncryptedKeyIndex(long offset, int totalSize, long expected) throws Exception {
    if (totalSize < 8) throw new Exception("bad MDX key index size");
    byte[] buf = new byte[totalSize];
    file.seek(offset);
    file.readFully(buf);
    long type = u32le(buf, 0);
    byte[] checksumBytes = new byte[4];
    System.arraycopy(buf, 4, checksumBytes, 0, 4);
    byte[] keyInput = new byte[8];
    System.arraycopy(checksumBytes, 0, keyInput, 0, 4);
    keyInput[4] = (byte) 0x95; keyInput[5] = 0x36; keyInput[6] = 0; keyInput[7] = 0;
    byte[] key = ripemd128(keyInput);
    int prev = 0x36;
    for (int i = 8; i < totalSize; i++) {
      int enc = buf[i] & 0xff;
      int v = ((enc >> 4) | (enc << 4)) & 0xff;
      v ^= (i - 8) & 0xff;
      v ^= key[(i - 8) % 16] & 0xff;
      v ^= prev;
      buf[i] = (byte) v;
      prev = enc;
    }
    byte[] payload = new byte[totalSize - 8];
    System.arraycopy(buf, 8, payload, 0, payload.length);
    return decompress(type, payload, u32(checksumBytes, 0), expected);
  }

  private byte[] decompress(long type, byte[] payload, long adler, long expected) throws Exception {
    byte[] out;
    if (type == 0) {
      out = payload;
    } else if (type == 2) {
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
      if (expected <= 0 || expected > 256 * 1024 * 1024)
        throw new Exception("bad LZO output size");
      byte[] dst = new byte[(int) expected];
      lzo_uintp outSize = new lzo_uintp(dst.length);
      int rc = new LzoDecompressor1x().decompress(payload, 0, payload.length, dst, 0, outSize);
      if (rc != 0) throw new Exception("LZO decompression failed: " + rc);
      if ((int) outSize.value <= 0 || (int) outSize.value > dst.length)
        throw new Exception("bad LZO output");
      if ((int) outSize.value < dst.length) {
        byte[] trimmed = new byte[(int) outSize.value];
        System.arraycopy(dst, 0, trimmed, 0, trimmed.length);
        out = trimmed;
      } else out = dst;
    } else {
      throw new Exception("unknown MDX compression " + type);
    }
    return verify(out, adler);
  }

  private byte[] verify(byte[] out, long adler) throws Exception {
    Adler32 a = new Adler32();
    a.update(out);
    if ((a.getValue() & 0xffffffffL) != adler) throw new Exception("MDX checksum mismatch");
    return out;
  }

  private byte[] readCompressed(long offset, int totalSize, long expected) throws Exception {
    if (totalSize < 8) throw new Exception("bad MDX block size");
    byte[] buf = new byte[totalSize];
    file.seek(offset);
    file.readFully(buf);
    long type = u32le(buf, 0);
    long adler = u32(buf, 4);
    byte[] payload = new byte[totalSize - 8];
    System.arraycopy(buf, 8, payload, 0, payload.length);
    return decompress(type, payload, adler, expected);
  }

  private byte[] readKeyBlock(KeyBlock kb) throws Exception {
    return readCompressed(kb.firstKeyOffset, (int) kb.compSize, kb.decompSize);
  }

  private byte[] readRecordBlock(RecBlock rb) throws Exception {
    if (rb.data == null) rb.data = readCompressed(rb.dataOffset, (int) rb.compSize, rb.decompSize);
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

  private int keyEnd(byte[] data, int p) {
    int end = p;
    if (charset == StandardCharsets.UTF_16LE) {
      while (end + 1 < data.length && !(data[end] == 0 && data[end + 1] == 0)) end += 2;
      return end;
    }
    while (end < data.length && data[end] != 0) end++;
    return end;
  }

  private void buildOffsets() throws Exception {
    if (allOffsets != null) return;
    allOffsets = new TreeSet<>();
    for (KeyBlock kb : keyBlocks) {
      byte[] data = readKeyBlock(kb);
      int p = 0;
      while (p + 8 <= data.length) {
        long offset = u64(data, p); p += 8;
        allOffsets.add(offset);
        int end = keyEnd(data, p);
        p = end + (charset == StandardCharsets.UTF_16LE ? 2 : 1);
      }
    }
  }

  /** Reads a binary MDD resource by key (MDD keys are usually backslash paths). */
  public byte[] readBinary(String key) {
    if (!isMdd || key == null) return null;
    try {
      for (KeyBlock kb : keyBlocks) {
        byte[] data = readKeyBlock(kb);
        int p = 0;
        while (p + 8 <= data.length) {
          long offset = u64(data, p); p += 8;
          int end = keyEnd(data, p);
          String k = new String(data, p, end - p, charset);
          p = end + (charset == StandardCharsets.UTF_16LE ? 2 : 1);
          if (!k.equals(key)) continue;
          buildOffsets();
          Long next = allOffsets.higher(offset);
          RecBlock target = null;
          for (RecBlock rb : recordBlocks) {
            if (offset >= rb.decompStart && offset < rb.decompStart + rb.decompSize) {
              target = rb;
              break;
            }
          }
          if (target == null) return null;
          byte[] block = readRecordBlock(target);
          int start = (int) (offset - target.decompStart);
          int endPos = next != null
              ? (int) (next - target.decompStart)
              : block.length;
          if (endPos > block.length) endPos = block.length;
          if (endPos <= start) return null;
          byte[] out = new byte[endPos - start];
          System.arraycopy(block, start, out, 0, out.length);
          return out;
        }
      }
    } catch (Exception e) {
      error = e.getMessage();
    }
    return null;
  }

  private static String normalize(String s) {
    return s == null ? "" : s.trim().toLowerCase();
  }
}
