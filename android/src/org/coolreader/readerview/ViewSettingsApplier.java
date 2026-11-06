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

import java.util.Map;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.Engine;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Properties;
import org.coolreader.crengine.Settings;
import org.coolreader.eink.EinkScreen;

/**
 * Applies loaded settings to the view and the engine (font face/size, margins, interline spacing,
 * colours, status line, e-ink refresh mode) and syncs the engine-reported view settings back into
 * the saved properties.
 *
 * <p>Phase C4 of the refactoring; ReaderView keeps applySettings()/updateSettings() as thin
 * delegates, and the background-texture state stays with the drawing code.
 */
public class ViewSettingsApplier {

  private static final Logger log = L.create("cr");

  private final ReaderView rv;
  private final CoolReader mActivity;

  public ViewSettingsApplier(ReaderView rv) {
    this.rv = rv;
    this.mActivity = rv.getActivity();
  }

  void applySettings(Properties props) {
    rv.bNeedRedrawOnce = true;
    // mActivity.showToast("rv.bNeedRedrawOnce");
    props = new Properties(props); // make a copy
    props.remove(Settings.PROP_TXT_OPTION_PREFORMATTED);
    props.remove(Settings.PROP_EMBEDDED_STYLES);
    props.remove(Settings.PROP_EMBEDDED_FONTS);
    props.remove(Settings.PROP_REQUESTED_DOM_VERSION);
    props.remove(Settings.PROP_RENDER_BLOCK_RENDERING_FLAGS);
    BackgroundThread.ensureBackground();
    log.v("applySettings()");
    Properties oldSettings = rv.mSettings;
    int showBattery2 = 0;
    if (props.contains(Settings.PROP_SHOW_BATTERY_2))
      showBattery2 = props.getInt(Settings.PROP_SHOW_BATTERY_2, 0);
    else showBattery2 = oldSettings.getInt(Settings.PROP_SHOW_BATTERY_2, 0);
    int showTime2 = 0;
    if (props.contains(Settings.PROP_SHOW_TIME_2))
      showTime2 = props.getInt(Settings.PROP_SHOW_TIME_2, 0);
    else showTime2 = oldSettings.getInt(Settings.PROP_SHOW_TIME_2, 0);
    boolean isFullScreen = false;
    if (props.contains(Settings.PROP_SHOW_TIME_2))
      isFullScreen = props.getBool(Settings.PROP_APP_FULLSCREEN, false);
    else isFullScreen = oldSettings.getBool(Settings.PROP_APP_FULLSCREEN, false);
    props.setBool(
        Settings.PROP_SHOW_BATTERY, (showBattery2 == 1) || (isFullScreen && (showBattery2 == 0)));
    props.setBool(Settings.PROP_SHOW_TIME, (showTime2 == 1) || (isFullScreen && (showTime2 == 0)));
    String backgroundImageId = props.getProperty(Settings.PROP_PAGE_BACKGROUND_IMAGE);
    int backgroundColor = props.getColor(Settings.PROP_BACKGROUND_COLOR, 0xFFFFFF);
    rv.setBackgroundTexture(backgroundImageId, backgroundColor);
    int statusLocation =
        props.getInt(Settings.PROP_STATUS_LOCATION, Settings.VIEWER_STATUS_PAGE_HEADER);
    int statusLine = 0;
    switch (statusLocation) {
      case Settings.VIEWER_STATUS_PAGE_HEADER:
        statusLine = 1;
        break;
      case Settings.VIEWER_STATUS_PAGE_FOOTER:
        statusLine = 2;
        break;
      case Settings.VIEWER_STATUS_PAGE_2LINES_HEADER:
        statusLine = 3;
        break;
      case Settings.VIEWER_STATUS_PAGE_2LINES_FOOTER:
        statusLine = 4;
        break;
    }
    props.setInt(Settings.PROP_STATUS_LINE, statusLine);

    if (!rv.inDisabledFullRefresh()) {
      // If this function is called when new settings loaded from the cloud are applied,
      // we must prohibit changing the e-ink screen refresh mode, as this will lead to
      // a periodic full screen refresh when drawing the next phase of the progress bar.
      int updModeCode =
          props.getInt(Settings.PROP_APP_SCREEN_UPDATE_MODE, EinkScreen.EinkUpdateMode.Normal.code);
      int updInterval = props.getInt(Settings.PROP_APP_SCREEN_UPDATE_INTERVAL, 10);
      mActivity.setScreenUpdateMode(EinkScreen.EinkUpdateMode.byCode(updModeCode), rv.surface);
      mActivity.setScreenUpdateInterval(updInterval, rv.surface);
    }

    int blackpageInterval = props.getInt(Settings.PROP_APP_SCREEN_BLACKPAGE_INTERVAL, 0);
    rv.blackpageDuration = props.getInt(Settings.PROP_APP_SCREEN_BLACKPAGE_DURATION, 300);
    mActivity.setScreenBlackpageInterval(blackpageInterval);
    mActivity.setScreenBlackpageDuration(rv.blackpageDuration);

    mActivity.readResizeHistory();

    if (null != rv.mBookInfo) {
      FileInfo fileInfo = rv.mBookInfo.getFileInfo();
      final String bookLanguage = fileInfo.getLanguage();
      final String fontFace = props.getProperty(Settings.PROP_FONT_FACE);
      if ((null != bookLanguage) && (!bookLanguage.isEmpty())) {
        if (props.getBool(Settings.PROP_TEXTLANG_EMBEDDED_LANGS_ENABLED, false))
          props.setProperty(Settings.PROP_TEXTLANG_MAIN_LANG, bookLanguage);
        final String langDescr = Engine.getHumanReadableLocaleName(bookLanguage);
        if ((null != langDescr) && (!langDescr.isEmpty())) {
          Engine.font_lang_compat compat =
              Engine.checkFontLanguageCompatibility(fontFace, bookLanguage);
          log.d(
              "Checking font \""
                  + fontFace
                  + "\" for compatibility with language \""
                  + bookLanguage
                  + "\" fcLangCode="
                  + langDescr
                  + ": compat="
                  + compat);
          switch (compat) {
            case font_lang_compat_invalid_tag:
              log.w(
                  "Can't find compatible language code in embedded FontConfig catalog: language=\""
                      + bookLanguage
                      + "\", filename=\""
                      + fileInfo
                      + "\"");
              rv.skipFallbackWarning = true;
              break;
            case font_lang_compat_none:
              if (!rv.skipFallbackWarning)
                BackgroundThread.instance()
                    .executeGUI(() -> {
                      mActivity.showToast(
                          R.string.font_not_compat_with_language, fontFace, langDescr);
                      rv.skipFallbackWarning = true;
                    });
              break;
            case font_lang_compat_partial:
              if (!rv.skipFallbackWarning)
                BackgroundThread.instance()
                    .executeGUI(() -> {
                      mActivity.showToast(
                          R.string.font_compat_partial_with_language, fontFace, langDescr);
                      rv.skipFallbackWarning = true;
                    });
              break;
            case font_lang_compat_full:
              // good, do nothing
              rv.skipFallbackWarning = true;
              break;
          }
        } else {
          log.d("Invalid language tag: \"" + bookLanguage + "\", filename=\"" + fileInfo + "\"");
          rv.skipFallbackWarning = true;
        }
      }
    }
    // rv.skipFallbackWarning = false; // Too often, do it in our way
    rv.doc.applySettings(props);
    // if (!DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink()))
    rv.drawPage();
    // syncViewSettings(props, save, saveDelayed);
    if (mActivity.getmReaderFrame() != null) {
      BackgroundThread.instance()
          .postGUI(
              () -> {
                mActivity.getmReaderFrame().updateCRToolbar(((CoolReader) mActivity));
              },
              300);
    }
  }

  void syncViewSettings(
      final Properties currSettings, final boolean save, final boolean saveDelayed) {
    rv.post(
        new Task() {
          Properties props;

          public void work() {
            BackgroundThread.ensureBackground();
            java.util.Properties internalProps = rv.doc.getSettings();
            props = new Properties(internalProps);
          }

          public void done() {
            Properties changedSettings = props.diff(currSettings);
            for (Map.Entry<Object, Object> entry : changedSettings.entrySet()) {
              currSettings.setProperty((String) entry.getKey(), (String) entry.getValue());
            }
            rv.mSettings = currSettings;
            if (save) {
              mActivity.setSettings(rv.mSettings, saveDelayed ? 5000 : 0, false);
            } else {
              mActivity.setSettings(rv.mSettings, -1, false);
            }
          }
        });
  }

  public void updateSettings(Properties newSettings) {
    log.v("updateSettings() " + newSettings.toString());
    log.v(
        "oldNightMode="
            + rv.mSettings.getProperty(Settings.PROP_NIGHT_MODE)
            + " newNightMode="
            + newSettings.getProperty(Settings.PROP_NIGHT_MODE));
    BackgroundThread.ensureGUI();
    final Properties currSettings = new Properties(rv.mSettings);
    if (null != rv.ttsToolbar) {
      // ignore all non TTS options if TTS is active...
      rv.ttsToolbar.setAppSettings(newSettings, currSettings);
      Properties changedSettings = newSettings.diff(currSettings);
      currSettings.setAll(changedSettings);
      rv.mSettings = currSettings;
    } else {
      rv.setAppSettings(newSettings, currSettings);
      Properties changedSettings = newSettings.diff(currSettings);
      currSettings.setAll(changedSettings);
      rv.mSettings = currSettings;
      BackgroundThread.instance().postBackground(() -> applySettings(currSettings));
    }
  }
}
