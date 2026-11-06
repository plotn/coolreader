package org.coolreader.db.StarDict;

import java.io.File;
import java.io.FileInputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.dict.zip.DictZipInputStream;
import org.dict.zip.RandomAccessInputStream;

/**
 * Direct StarDict reader: uses .idx + .dict (or dictzip .dict.dz) without converting the
 * dictionary to SQLite. Used for dictionaries shipped by Onyx/Boox in /sdcard/dicts.
 */
public class StarDictDirect implements AutoCloseable {
  public static class Entry {
    public final String word;
    public final String content;
    Entry(String word, String content) { this.word = word; this.content = content; }
  }

  private final byte[] idx;
  private final int[] starts;
  private final int count;
  private final int offsetBytes;
  private final String sametypesequence;
  private RandomAccessFile dictFile;
  private DictZipInputStream dictZip;
  private RandomAccessInputStream zipInput;
  private boolean closed;

  public StarDictDirect(String dir, String base) throws Exception {
    File idxFile = new File(dir, base + ".idx");
    if (!idxFile.isFile()) throw new java.io.FileNotFoundException(idxFile.getPath());
    idx = readAll(idxFile);
    File ifo = new File(dir, base + ".ifo");
    offsetBytes = readOffsetBits(ifo);
    sametypesequence = readSameTypeSequence(ifo);
    // One entry: word\0 + offset + size, where offset is 4 or 8 bytes little-endian.
    int n = 0;
    int cap = Math.max(16, idx.length / 16);
    int[] tmp = new int[cap];
    int p = 0;
    while (p < idx.length) {
      if (n == tmp.length) {
        int[] bigger = new int[tmp.length + tmp.length / 2 + 16];
        System.arraycopy(tmp, 0, bigger, 0, tmp.length);
        tmp = bigger;
      }
      tmp[n++] = p;
      int nul = p;
      while (nul < idx.length && idx[nul] != 0) nul++;
      p = nul + 1 + offsetBytes + 4;
    }
    starts = new int[n];
    System.arraycopy(tmp, 0, starts, 0, n);
    count = n;

    File dict = new File(dir, base + ".dict");
    File dictDz = new File(dir, base + ".dict.dz");
    if (dict.isFile()) {
      dictFile = new RandomAccessFile(dict, "r");
    } else if (dictDz.isFile()) {
      zipInput = new RandomAccessInputStream(new RandomAccessFile(dictDz, "r"));
      dictZip = new DictZipInputStream(zipInput);
    } else {
      throw new java.io.FileNotFoundException(base + ".dict[.dz]");
    }
  }

  private static byte[] readAll(File f) throws Exception {
    try (FileInputStream in = new FileInputStream(f)) {
      byte[] b = new byte[(int) f.length()];
      int off = 0;
      while (off < b.length) {
        int r = in.read(b, off, b.length - off);
        if (r <= 0) break;
        off += r;
      }
      if (off != b.length) {
        byte[] t = new byte[off];
        System.arraycopy(b, 0, t, 0, off);
        return t;
      }
      return b;
    }
  }

  private static String ifoText(File f) {
    if (!f.isFile()) return "";
    try {
      byte[] b = readAll(f);
      return new String(b, StandardCharsets.UTF_8);
    } catch (Exception e) {
      return "";
    }
  }

  private static int readOffsetBits(File ifo) {
    for (String line : ifoText(ifo).split("\n")) {
      if (line.startsWith("idxoffsetbits=")) {
        try {
          return Integer.parseInt(line.substring("idxoffsetbits=".length()).trim()) / 8;
        } catch (Exception ignored) {
        }
      }
    }
    return 4;
  }

  private static String readSameTypeSequence(File ifo) {
    for (String line : ifoText(ifo).split("\n")) {
      if (line.startsWith("sametypesequence="))
        return line.substring("sametypesequence=".length()).trim();
    }
    return "";
  }

  private int wordStart(int record) {
    return starts[record];
  }

  private int wordEnd(int record) {
    int p = starts[record];
    while (p < idx.length && idx[p] != 0) p++;
    return p;
  }

  private String wordAt(int record) {
    int s = wordStart(record);
    int e = wordEnd(record);
    return new String(idx, s, e - s, StandardCharsets.UTF_8);
  }

  private long offsetAt(int record) {
    int p = wordEnd(record) + 1;
    long v = 0;
    // StarDict stores index integers in network byte order (big-endian).
    for (int i = 0; i < offsetBytes; i++) v = (v << 8) | (idx[p + i] & 0xff);
    return v;
  }

  private int sizeAt(int record) {
    int p = wordEnd(record) + 1 + offsetBytes;
    return ((idx[p] & 0xff) << 24)
        | ((idx[p + 1] & 0xff) << 16)
        | ((idx[p + 2] & 0xff) << 8)
        | (idx[p + 3] & 0xff);
  }

  /** First record whose key is >= query, ignoring case. */
  private int lowerBound(String query) {
    int lo = 0, hi = count;
    while (lo < hi) {
      int mid = (lo + hi) >>> 1;
      int cmp = wordAt(mid).compareToIgnoreCase(query);
      if (cmp < 0) lo = mid + 1;
      else hi = mid;
    }
    return lo;
  }

  private String readContent(int record) throws Exception {
    long off = offsetAt(record);
    int size = sizeAt(record);
    if (size <= 0 || size > 8 * 1024 * 1024) return "";
    byte[] data = new byte[size];
    synchronized (this) {
      if (dictFile != null) {
        dictFile.seek(off);
        dictFile.readFully(data);
      } else if (dictZip != null) {
        dictZip.seek(off);
        int read = 0;
        while (read < size) {
          int r = dictZip.read(data, read, size - read);
          if (r <= 0) break;
          read += r;
        }
      }
    }
    String text = new String(data, StandardCharsets.UTF_8);
    // With sametypesequence, the type byte is omitted; otherwise it is the first byte.
    if (sametypesequence.isEmpty() && text.length() > 0) {
      char type = text.charAt(0);
      if (type >= 'a' && type <= 'z') text = text.substring(1);
    }
    return text;
  }

  public synchronized List<Entry> find(String query, boolean prefix, int max) {
    ArrayList<Entry> out = new ArrayList<>();
    if (closed || query == null || query.isEmpty() || count == 0) return out;
    int i = lowerBound(query);
    for (; i < count && out.size() < max; i++) {
      String w = wordAt(i);
      if (w.compareToIgnoreCase(query) == 0) {
        try {
          out.add(new Entry(w, readContent(i)));
        } catch (Exception ignored) {
        }
        if (!prefix) break;
      } else if (prefix && w.regionMatches(true, 0, query, 0, query.length())) {
        try {
          out.add(new Entry(w, readContent(i)));
        } catch (Exception ignored) {
        }
      } else if (prefix && w.compareToIgnoreCase(query) > 0) {
        break;
      } else if (!prefix) {
        break;
      }
    }
    return out;
  }

  public int getCount() { return count; }

  @Override
  public synchronized void close() {
    closed = true;
    if (dictFile != null) {
      try { dictFile.close(); } catch (Exception ignored) {}
      dictFile = null;
    }
    if (dictZip != null) {
      try { dictZip.close(); } catch (Exception ignored) {}
      dictZip = null;
    }
    if (zipInput != null) {
      try { zipInput.close(); } catch (Exception ignored) {}
      zipInput = null;
    }
  }
}
