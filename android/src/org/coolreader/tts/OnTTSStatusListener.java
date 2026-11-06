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
package org.coolreader.tts;

public interface OnTTSStatusListener {
  /** On utterance speech synthesis started. */
  void onUtteranceStart();

  /** On utterance speech synthesis completed. */
  void onUtteranceDone();

  /**
   * On error occurred.
   *
   * @param errorCode TTS error code
   */
  void onError(int errorCode);

  /** Playback state changed to state. */
  void onStateChanged(TTSControlService.State state);

  /**
   * On volume changed.
   *
   * @param currentVolume current volume
   * @param maxVolume maximum volume
   */
  void onVolumeChanged(int currentVolume, int maxVolume);

  /** On audio focus lost. */
  void onAudioFocusLost();

  /** On audio focus restored. */
  void onAudioFocusRestored();

  /**
   * Current sentence requested.
   *
   * @param ttsbinder
   */
  void onCurrentSentenceRequested(TTSControlBinder ttsbinder);

  /**
   * Next sentence requested.
   *
   * @param ttsbinder
   */
  void onNextSentenceRequested(TTSControlBinder ttsbinder);

  /**
   * Previous sentence requested.
   *
   * @param ttsbinder
   */
  void onPreviousSentenceRequested(TTSControlBinder ttsbinder);

  /**
   * Stop requested.
   *
   * @param ttsbinder
   */
  void onStopRequested(TTSControlBinder ttsbinder);
}
