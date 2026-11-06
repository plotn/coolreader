package org.coolreader.onyx;

import android.content.Context;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.FileInfo;

/** No-op stub for non-Onyx flavours. */
public class OnyxStatistics {
  public static void onOpen(Context context, FileInfo fi, int page, int total) {}
  public static void onPage(Context context, int page, int total) {}
  public static void onPause(Context context) {}
  public static void onResume(Context context) {}
  public static void onFinished(Context context) {}
  public static void close(Context context, int page, int total) {}
  public static int pageFromBookmark(Bookmark bmk, int total) { return 0; }
}
