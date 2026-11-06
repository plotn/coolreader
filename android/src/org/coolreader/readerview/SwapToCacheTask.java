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
package org.coolreader.readerview;

import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.DocView;

public class SwapToCacheTask extends Task {
  boolean isTimeout;
  long startTime;

  final ReaderView mReaderView;

  public SwapToCacheTask(ReaderView rv) {
    startTime = System.currentTimeMillis();
    mReaderView = rv;
  }

  public void reschedule() {
    if (this != mReaderView.currentSwapTask) return;
    BackgroundThread.instance().postGUI(() -> mReaderView.post(SwapToCacheTask.this), 2000);
  }

  @Override
  public void work() throws Exception {
    if (this != mReaderView.currentSwapTask) return;
    int res = mReaderView.doc.swapToCache();
    isTimeout = res == DocView.SWAP_TIMEOUT;
    long duration = System.currentTimeMillis() - startTime;
    if (!isTimeout) {
      log.i("swapToCacheInternal is finished with result " + res + " in " + duration + " ms");
    } else {
      log.d("swapToCacheInternal exited by TIMEOUT in " + duration + " ms: rescheduling");
    }
  }

  @Override
  public void done() {
    if (isTimeout) reschedule();
  }
}
