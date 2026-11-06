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
package org.coolreader;

import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Settings;
import org.coolreader.tts.OnTTSCreatedListener;
import org.coolreader.tts.TTSControlServiceAccessor;

/**
 * Starts the TTS engine and binds the TTS control service.
 *
 * <p>Phase B5 of the refactoring; CoolReader keeps thin delegates. Lives in the same package as
 * CoolReader, so TTS state is shared without getters.
 */
public class TtsLauncher {

  private static final Logger log = L.create("cr");

  private final CoolReader cr;

  public TtsLauncher(CoolReader cr) {
    this.cr = cr;
  }

  public void initTTS(TTSControlServiceAccessor.Callback callback /*, boolean quiet*/) {
    // On Android 13+ the TTS foreground service shows a notification with
    // playback controls, so ask for the notification permission first
    // (with our own explanation) instead of letting the system prompt
    // appear unexpectedly when the first notification channel is created.
    cr.runWithNotificationPermission(() -> this.doInitTTS(callback));
  }

  public void doInitTTS(TTSControlServiceAccessor.Callback callback /*, boolean quiet*/) {
    cr.ensurePhoneStateHandler(false);

    // if (!quiet) cr.showToast(getString(R.string.init_tts));
    if (null == cr.ttsControlServiceAccessor)
      cr.ttsControlServiceAccessor = new TTSControlServiceAccessor(cr);
    cr.ttsControlServiceAccessor.bind(ttsbinder -> {
      ttsbinder.initTTS(
          cr.ttsEnginePackage,
          new OnTTSCreatedListener() {
            @Override
            public void onCreated() {
              if (null != callback) callback.run(cr.ttsControlServiceAccessor);
            }

            @Override
            public void onFailed() {
              BackgroundThread.instance().executeGUI(() -> cr.showToast("Cannot initialize TTS"));
            }

            @Override
            public void onTimedOut() {
              // TTS engine init hangs, remove it from settings
              log.e("TTS engine \"" + cr.ttsEnginePackage + "\" init failure, disabling!");
              BackgroundThread.instance()
                  .executeGUI(() -> {
                    cr.showToast(R.string.tts_init_failure, cr.ttsEnginePackage);
                    cr.setSetting(Settings.PROP_APP_TTS_ENGINE, "", false);
                    cr.ttsEnginePackage = "";
                    try {
                      cr.mReaderView.getTTSToolbar().stopAndClose();
                    } catch (Exception ignored) {
                    }
                  });
            }
          });
    });
  }
}
