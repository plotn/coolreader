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

import android.util.Log;
import org.coolreader.crengine.Engine;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;

abstract class Task implements Engine.EngineTask {

  public static final Logger log = L.create("rvtask", Log.VERBOSE);

  public void done() {
    // override to do something useful
  }

  public void fail(Exception e) {
    // do nothing, just log exception
    // override to do custom action
    log.e(
        "Task " + this.getClass().getSimpleName() + " is failed with exception " + e.getMessage(),
        e);
  }
}
