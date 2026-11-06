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
package org.coolreader.plugins;

import android.util.Log;
import java.io.File;
import org.coolreader.plugins.litres.ResponseCallback;

public class FileResponse implements ResponseCallback, AsyncResponse {
  private int errorCode = -1;
  private String errorMessage;
  public OnlineStoreBook book;
  public File fileToSave;
  public boolean isTrial;

  public FileResponse(OnlineStoreBook book, File fileToSave, boolean isTrial) {
    this.book = book;
    this.fileToSave = fileToSave;
    this.isTrial = isTrial;
  }

  @Override
  public void onError(int errorCode, String errorMessage) {
    Log.e("litres", "error " + errorCode + ": " + errorMessage);
    this.errorCode = errorCode;
    this.errorMessage = errorMessage;
  }

  @Override
  public AsyncResponse getResponse() {
    if (errorCode != -1) return new ErrorResponse(errorCode, errorMessage);
    return this;
  }
}
