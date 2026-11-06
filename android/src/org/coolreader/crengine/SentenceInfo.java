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

public class SentenceInfo {
  public String text;
  public String startPos;

  public SentenceTiming sentenceTiming = new SentenceTiming();
  public SentenceInfo nextSentence;

  public SentenceInfo() {}

  public void setText(String text) {
    this.text = text;
  }

  public void setStartPos(String startPos) {
    this.startPos = startPos;
  }
}
