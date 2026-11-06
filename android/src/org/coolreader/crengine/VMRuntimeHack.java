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

import android.util.Log;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class VMRuntimeHack {
  private Object runtime = null;
  private Method trackAllocation = null;
  private Method trackFree = null;
  private static int totalSize = 0;

  public boolean trackAlloc(long size) {
    if (runtime == null) return false;
    totalSize += size;
    L.v("trackAlloc(" + size + ")  total=" + totalSize);
    try {
      Object res = trackAllocation.invoke(runtime, Long.valueOf(size));
      return (res instanceof Boolean) ? (Boolean) res : true;
    } catch (IllegalArgumentException e) {
      return false;
    } catch (IllegalAccessException e) {
      return false;
    } catch (InvocationTargetException e) {
      return false;
    }
  }

  public boolean trackFree(long size) {
    if (runtime == null) return false;
    totalSize -= size;
    L.v("trackFree(" + size + ")  total=" + totalSize);
    try {
      Object res = trackFree.invoke(runtime, Long.valueOf(size));
      return (res instanceof Boolean) ? (Boolean) res : true;
    } catch (IllegalArgumentException e) {
      return false;
    } catch (IllegalAccessException e) {
      return false;
    } catch (InvocationTargetException e) {
      return false;
    }
  }

  public VMRuntimeHack() {
    if (!DeviceInfo.USE_BITMAP_MEMORY_HACK) return;
    boolean success = false;
    try {
      Class<?> cl = Class.forName("dalvik.system.VMRuntime");
      Method getRt = cl.getMethod("getRuntime", new Class[0]);
      runtime = getRt.invoke(null, new Object[0]);
      trackAllocation = cl.getMethod("trackExternalAllocation", new Class[] {long.class});
      trackFree = cl.getMethod("trackExternalFree", new Class[] {long.class});
      success = true;
    } catch (ClassNotFoundException e) {
    } catch (SecurityException e) {
    } catch (NoSuchMethodException e) {
    } catch (IllegalArgumentException e) {
    } catch (IllegalAccessException e) {
    } catch (InvocationTargetException e) {
    }
    if (!success) {
      Log.i("cr3", "VMRuntime hack does not work!");
      runtime = null;
      trackAllocation = null;
      trackFree = null;
    }
  }
}
