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

package org.coolreader.utils;

import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class SingletonUsbOtg {
  private static SingletonUsbOtg instance = null;

  public static SingletonUsbOtg getInstance() {
    if (instance == null) instance = new SingletonUsbOtg();
    return instance;
  }

  private UsbOtgRepresentation connectedDevice = null;
  private @Nullable Uri usbOtgRoot;

  private SingletonUsbOtg() {}

  public void setConnectedDevice(UsbOtgRepresentation connectedDevice) {
    this.connectedDevice = connectedDevice;
  }

  public boolean isDeviceConnected() {
    return connectedDevice != null;
  }

  public void setUsbOtgRoot(@Nullable Uri root) {
    if (connectedDevice == null) throw new IllegalStateException("No device connected!");
    usbOtgRoot = root;
  }

  public void resetUsbOtgRoot() {
    connectedDevice = null;
    usbOtgRoot = null;
  }

  public @Nullable Uri getUsbOtgRoot() {
    return usbOtgRoot;
  }

  public boolean checkIfRootIsFromDevice(@NonNull UsbOtgRepresentation device) {
    return usbOtgRoot != null && connectedDevice.hashCode() == device.hashCode();
  }
}
