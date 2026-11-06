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

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.util.Log;
import android.widget.ImageView;
import java.io.InputStream;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

public class DownloadImageTask extends AsyncTask<String, Void, Bitmap> {

  BitmapReadyCallback mBitmapReady;

  ImageView bmImage;

  public DownloadImageTask(BitmapReadyCallback bitmapReady) {
    this.bmImage = null;
    mBitmapReady = bitmapReady;
  }

  public DownloadImageTask(ImageView bmImage) {
    this.bmImage = bmImage;
  }

  protected Bitmap doInBackground(String... urls) {
    String urldisplay = urls[0];
    Bitmap mIcon11 = null;
    Bitmap resizedBitmap = null;
    try {
      String redir_url = Utils.getUrlLoc(new java.net.URL(urldisplay));
      InputStream in = null;
      if (StrUtils.isEmptyStr(redir_url)) in = new java.net.URL(urldisplay).openStream();
      else in = new java.net.URL(redir_url).openStream();
      mIcon11 = BitmapFactory.decodeStream(in);
      final int maxSize = 200;
      int outWidth;
      int outHeight;
      if (mIcon11 != null) {
        int inWidth = mIcon11.getWidth();
        int inHeight = mIcon11.getHeight();
        if (inWidth > inHeight) {
          outWidth = maxSize;
          outHeight = (inHeight * maxSize) / inWidth;
        } else {
          outHeight = maxSize;
          outWidth = (inWidth * maxSize) / inHeight;
        }
        resizedBitmap = Bitmap.createScaledBitmap(mIcon11, outWidth, outHeight, false);
      }
    } catch (Exception e) {
      Log.e("Error", e.getMessage());
      L.e("exception", e);
    }
    return resizedBitmap;
  }

  protected void onPostExecute(Bitmap result) {
    if (result != null) if (bmImage != null) bmImage.setImageBitmap(result);
    if (mBitmapReady != null) mBitmapReady.bitmapReady(result);
  }
}
