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
package org.coolreader.plugins.litres;

import android.util.Log;
import org.coolreader.plugins.AsyncResponse;
import org.coolreader.plugins.ErrorResponse;
import org.xml.sax.helpers.DefaultHandler;

public abstract class ResponseHandler extends DefaultHandler implements ResponseCallback {
  private int errorCode = -1;
  private String errorMessage;

  @Override
  public void onError(int errorCode, String errorMessage) {
    Log.e("litres", "error " + errorCode + ": " + errorMessage);
    this.errorCode = errorCode;
    this.errorMessage = errorMessage;
  }

  @Override
  public AsyncResponse getResponse() {
    if (errorCode != -1) return new ErrorResponse(errorCode, errorMessage);
    return null;
  }
}
