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

import android.graphics.Bitmap;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.speech.tts.Voice;
import androidx.annotation.RequiresApi;
import java.io.File;
import java.util.Locale;
import org.coolreader.crengine.SentenceInfo;

public class TTSControlBinder extends Binder {

  public interface Callback {
    void run(TTSControlBinder ttsbinder);
  }

  private final TTSControlService mService;

  public TTSControlBinder(TTSControlService service) {
    mService = service;
  }

  public void initTTS(String engine, OnTTSCreatedListener listener) {
    mService.initTTS(engine, listener);
  }

  public void setMediaItemInfo(String authors, String title, Bitmap cover) {
    mService.setMediaItemInfo(authors, title, cover);
  }

  public void getState(TTSControlService.RetrieveStateCallback callback) {
    mService.retrieveState(callback, new Handler());
  }

  public void say(String utterance, TTSControlService.BooleanResultCallback callback) {
    mService.say(utterance, callback, new Handler());
  }

  public void setCurrentUtterance(String utterance) {
    mService.setCurrentUtterance(utterance);
  }

  public void pause(TTSControlService.BooleanResultCallback callback) {
    mService.pause(callback, new Handler());
  }

  public void stopUtterance(TTSControlService.BooleanResultCallback callback) {
    mService.stopUtterance(callback, new Handler());
  }

  public void stop(TTSControlService.BooleanResultCallback callback) {
    mService.stop(callback, new Handler());
  }

  public void retrieveAvailableEngines(TTSControlService.RetrieveEnginesListCallback callback) {
    mService.retrieveAvailableEngines(callback, new Handler());
  }

  public void retrieveAvailableLocales(TTSControlService.RetrieveLocalesListCallback callback) {
    mService.retrieveAvailableLocales(callback, new Handler());
  }

  public void retrieveAvailableVoices(
      Locale locale, TTSControlService.RetrieveVoicesListCallback callback) {
    mService.retrieveAvailableVoices(locale, callback, new Handler());
  }

  public void retrieveLanguage(TTSControlService.StringResultCallback callback) {
    mService.retrieveLanguage(callback, new Handler());
  }

  public void setLanguage(String language, TTSControlService.BooleanResultCallback callback) {
    mService.setLanguage(language, callback, new Handler());
  }

  public void retrieveVoice(TTSControlService.RetrieveVoiceCallback callback) {
    mService.retrieveVoice(callback, new Handler());
  }

  public void setVoice(Voice voice, TTSControlService.BooleanResultCallback callback) {
    mService.setVoice(voice, callback, new Handler());
  }

  public void setVoice(String voiceName, TTSControlService.BooleanResultCallback callback) {
    mService.setVoice(voiceName, callback, new Handler());
  }

  public void retrieveSpeechRate(TTSControlService.FloatResultCallback callback) {
    mService.retrieveSpeechRate(callback, new Handler());
  }

  public void setSpeechRate(float rate, TTSControlService.BooleanResultCallback callback) {
    mService.setSpeechRate(rate, callback, new Handler());
  }

  public void isAudioBookPlaybackAfterSentence(
      SentenceInfo sentence, TTSControlService.BooleanResultCallback callback) {
    mService.isAudioBookPlaybackAfterSentence(sentence, callback, new Handler());
  }

  public void retrieveVolume(TTSControlService.VolumeResultCallback callback) {
    mService.retrieveVolume(callback, new Handler());
  }

  public void setVolume(int volume) {
    mService.setVolume(volume);
  }

  public OnTTSStatusListener getStatusListener() {
    return mService.getStatusListener();
  }

  public void setStatusListener(OnTTSStatusListener listener) {
    mService.setStatusListener(listener);
  }

  @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
  public void setAudioFile(File audioFile, double startTime) {
    mService.setAudioFile(audioFile, startTime);
  }

  public boolean isAudioFocusLocked() {
    return mService.mAudioFocusLocked;
  }
}
