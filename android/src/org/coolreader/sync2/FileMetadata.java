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

package org.coolreader.sync2;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public final class FileMetadata implements Cloneable {

  public static final String CUSTOM_PROP_FINGERPRINT = "cr3.fingerprint";
  public static final String CUSTOM_PROP_SOURCE_SIZE = "cr3.filesize";

  public String id;
  public String fileName;
  public String description;
  public long fileSize;
  public Date createdDate;
  public Date modifiedDate;
  public String mimeType;
  public boolean isFolder;
  public boolean isTrashed;
  public boolean isShared;
  public Map<String, String> appProperties;
  public FileMetadata parent;

  public FileMetadata() {}

  public FileMetadata(String id, String fileName, boolean isFolder) {
    this.id = id;
    this.fileName = fileName;
    this.isFolder = isFolder;
  }

  public boolean isNull() {
    return null == fileName;
  }

  public String getCustomPropFingerprint() {
    String fingerprint = "";
    if (null != appProperties) {
      String str = appProperties.get(CUSTOM_PROP_FINGERPRINT);
      if (null != str) {
        fingerprint = str;
      }
    }
    return fingerprint;
  }

  public void setCustomPropFingerprint(String fingerprint) {
    if (null == appProperties) appProperties = new HashMap<String, String>();
    appProperties.put(CUSTOM_PROP_FINGERPRINT, fingerprint);
  }

  public int getCustomPropSourceSize() {
    int size = -1;
    if (null != appProperties) {
      String str = appProperties.get(CUSTOM_PROP_SOURCE_SIZE);
      if (null != str) {
        try {
          size = Integer.parseInt(str, 10);
        } catch (Exception ignored) {
        }
      }
    }
    return size;
  }

  public void setCustomPropSourceSize(int size) {
    if (null == appProperties) appProperties = new HashMap<String, String>();
    appProperties.put(CUSTOM_PROP_SOURCE_SIZE, Integer.toString(size, 10));
  }

  public Object clone() {
    FileMetadata meta = new FileMetadata();
    meta.id = id;
    meta.fileName = fileName;
    meta.description = description;
    meta.fileSize = fileSize;
    meta.createdDate = createdDate;
    meta.modifiedDate = modifiedDate;
    meta.mimeType = mimeType;
    meta.isFolder = isFolder;
    meta.isTrashed = isTrashed;
    meta.isShared = isShared;
    meta.appProperties = appProperties;
    meta.parent = parent;
    return meta;
  }

  public String toString() {
    String result;
    if (isFolder) result = "[dir]  ";
    else result = "[file] ";
    if (null != fileName) result += fileName;
    else result += "null";
    if (!isFolder) result += " [size=" + fileSize + "]";
    return result;
  }
}
