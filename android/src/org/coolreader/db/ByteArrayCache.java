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
package org.coolreader.db;

import java.util.ArrayList;

public class ByteArrayCache {

  public ByteArrayCache(int maxSize) {
    this.maxSize = maxSize;
  }

  public void put(String id, byte[] data) {
    int index = find(id);
    if (index >= 0) {
      ByteArrayItem item = list.get(index);
      if (item.data != null) currentSize -= item.data.length;
      item.data = data;
      if (item.data != null) currentSize += item.data.length;
      moveOnTop(index);
    } else {
      ByteArrayItem item = new ByteArrayItem(id, data);
      list.add(item);
      if (item.data != null) currentSize += item.data.length;
    }
    checkSize();
  }

  public byte[] get(String id) {
    int index = find(id);
    if (index < 0) return null;
    ByteArrayItem item = list.get(index);
    moveOnTop(index);
    return item.data;
  }

  public void remove(String id) {
    int index = find(id);
    if (index < 0) return;
    list.remove(index);
  }

  public void clear() {
    list.clear();
  }

  private static class ByteArrayItem {
    public String id;
    public byte[] data;

    public ByteArrayItem(String id, byte[] data) {
      this.id = id;
      this.data = data;
    }
  }

  private int maxSize;
  private int currentSize;
  private ArrayList<ByteArrayItem> list = new ArrayList<ByteArrayItem>();

  private int find(String id) {
    for (int i = 0; i < list.size(); i++) if (list.get(i).id.equals(id)) return i;
    return -1;
  }

  private void moveOnTop(int index) {
    if (index >= list.size() - 1) return; // already on top
    ByteArrayItem item = list.remove(index);
    list.add(item);
  }

  private void checkSize() {
    int extraSize = currentSize - maxSize;
    if (extraSize < maxSize / 10) return;
    ArrayList<Integer> itemsToRemove = new ArrayList<Integer>(list.size() / 2);
    for (int i = 0; i < list.size() - 1; i++) {
      ByteArrayItem item = list.get(i);
      if (item.data == null || item.data.length == 0) continue;
      extraSize -= item.data.length;
      itemsToRemove.add(i);
      if (extraSize < 0) break;
    }
    for (int i = itemsToRemove.size() - 1; i >= 0; i--) {
      ByteArrayItem item = list.get(itemsToRemove.get(i));
      list.remove(itemsToRemove.get(i));
      item.data = null; // faster GC
    }
  }
}
