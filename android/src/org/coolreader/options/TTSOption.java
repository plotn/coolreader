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
package org.coolreader.options;

import android.annotation.TargetApi;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.Locale;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseDialog;
import org.coolreader.crengine.OptionOwner;
import org.coolreader.crengine.Settings;
import org.coolreader.tts.OnTTSCreatedListener;

public class TTSOption extends SubmenuOption {

  final OptionsDialog mOptionsDialog;

  int[] mTTSSentencePause =
      new int[] {
        0, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000, 1200, 1400, 1600, 1800, 1900
      };

  int[] mAutoStartMode = new int[] {0, 1, 2};

  int[] mAutoStartModeTitles =
      new int[] {
        R.string.auto_start_reading_0, R.string.auto_start_reading_1, R.string.auto_start_reading_2
      };

  int[] mAutoStartModeAddInfos =
      new int[] {
        R.string.option_add_info_empty_text,
        R.string.option_add_info_empty_text,
        R.string.option_add_info_empty_text
      };

  @TargetApi(Build.VERSION_CODES.LOLLIPOP)
  public static void fillTTSLanguages(OptionsDialog od, ListOption listOption) {
    listOption.clear();
    if (null != od.mTTSBinder) {
      od.mTTSBinder.retrieveAvailableLocales(list -> {
        BackgroundThread.instance()
            .executeGUI(() -> {
              for (Locale locale : list) {
                String language = locale.getDisplayLanguage();
                String country = locale.getDisplayCountry();
                if (country.length() > 0) language += " (" + country + ")";
                listOption.add(locale.toString(), language, "");
              }
              listOption.noIcon();
              listOption.refreshList();
            });
      });
    }
  }

  @TargetApi(Build.VERSION_CODES.LOLLIPOP)
  public static void fillTTSVoices(OptionsDialog od, ListOption listOption, String language) {
    listOption.clear();
    if (null != od.mTTSBinder) {
      od.mTTSBinder.retrieveAvailableVoices(
          new Locale(language),
          list -> {
            BackgroundThread.instance()
                .executeGUI(() -> {
                  for (Voice voice : list) {
                    String quality;
                    int qualityInt = voice.getQuality();
                    if (qualityInt >= Voice.QUALITY_VERY_HIGH)
                      quality =
                          od.mActivity.getString(R.string.options_tts_voice_quality_very_high);
                    else if (qualityInt >= Voice.QUALITY_HIGH)
                      quality = od.mActivity.getString(R.string.options_tts_voice_quality_high);
                    else if (qualityInt >= Voice.QUALITY_NORMAL)
                      quality = od.mActivity.getString(R.string.options_tts_voice_quality_normal);
                    else if (qualityInt >= Voice.QUALITY_LOW)
                      quality = od.mActivity.getString(R.string.options_tts_voice_quality_low);
                    else
                      quality = od.mActivity.getString(R.string.options_tts_voice_quality_very_low);
                    listOption.add(voice.getName(), voice.getName(), quality);
                  }
                  listOption.noIcon();
                  listOption.refreshList();
                });
          });
    }
  }

  public TTSOption(
      OptionsDialog od, OptionOwner owner, String label, String addInfo, String filter) {
    super(owner, label, Settings.PROP_TTS_TITLE, addInfo, filter);
    mOptionsDialog = od;
  }

  public void whenSelect() {
    BaseDialog dlg = new BaseDialog("TTSOption", mActivity, label, false, false);
    OptionsListView listView = new OptionsListView(mOptionsDialog.getContext(), this);
    listView.add(
        new ListOption(
                mOwner,
                mActivity.getString(R.string.save_pos_timeout_speak),
                Settings.PROP_SAVE_POS_SPEAK_TIMEOUT,
                mActivity.getString(R.string.option_add_info_empty_text),
                this.lastFilteredValue)
            .add(
                mOptionsDialog.mMotionTimeoutsSec,
                mOptionsDialog.mMotionTimeoutsTitlesSec,
                mOptionsDialog.mMotionTimeoutsAddInfosSec)
            .setDefaultValue("0")
            .setIconIdByAttr(
                R.attr.attr_icons8_position_to_disk_interval,
                R.drawable.icons8_position_to_disk_interval));
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      mOptionsDialog.mTTSEngineOption =
          new ListOption(
              mOwner,
              mActivity.getString(R.string.options_tts_engine),
              Settings.PROP_APP_TTS_ENGINE,
              mActivity.getString(R.string.option_add_info_empty_text),
              this.lastFilteredValue);
      mOptionsDialog.mTTSBinder.retrieveAvailableEngines(list -> {
        BackgroundThread.instance()
            .executeGUI(() -> {
              for (TextToSpeech.EngineInfo info : list) {
                mOptionsDialog.mTTSEngineOption.add(info.name, info.label, "");
              }
              String tts_package = mProperties.getProperty(Settings.PROP_APP_TTS_ENGINE, "");
              mOptionsDialog.mTTSEngineOption.setDefaultValue(tts_package);
              mOptionsDialog.mTTSEngineOption.refreshList();
            });
      });
      listView.add(mOptionsDialog.mTTSEngineOption.noIcon());
      mOptionsDialog.mTTSEngineOption.setOnChangeHandler(() -> {
        String tts_package = mProperties.getProperty(Settings.PROP_APP_TTS_ENGINE, "");
        mOptionsDialog.mTTSBinder.initTTS(
            tts_package,
            new OnTTSCreatedListener() {
              @Override
              public void onCreated() {
                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.LOLLIPOP) {
                  BackgroundThread.instance()
                      .executeGUI(() -> {
                        if (null != mOptionsDialog.mTTSLanguageOption)
                          fillTTSLanguages(mOptionsDialog, mOptionsDialog.mTTSLanguageOption);
                        if (null != mOptionsDialog.mTTSVoiceOption)
                          mOptionsDialog.mTTSVoiceOption.clear();
                      });
                }
              }

              @Override
              public void onFailed() {
                if (null != mOptionsDialog.mTTSLanguageOption)
                  mOptionsDialog.mTTSLanguageOption.clear();
              }

              @Override
              public void onTimedOut() {
                if (null != mOptionsDialog.mTTSLanguageOption)
                  mOptionsDialog.mTTSLanguageOption.clear();
              }
            });
      });
    }
    mOptionsDialog.mTTSUseDocLangOption =
        OptionsDialog.getOption(Settings.PROP_APP_TTS_USE_DOC_LANG, this.lastFilteredValue);
    listView.add(mOptionsDialog.mTTSUseDocLangOption);
    if (Build.VERSION.SDK_INT > Build.VERSION_CODES.LOLLIPOP) {
      boolean useDocLang = mProperties.getBool(Settings.PROP_APP_TTS_USE_DOC_LANG, true);
      mOptionsDialog.mTTSLanguageOption =
          new ListOption(
              mOwner,
              mActivity.getString(R.string.options_tts_language),
              Settings.PROP_APP_TTS_FORCE_LANGUAGE,
              mActivity.getString(R.string.option_add_info_empty_text),
              this.lastFilteredValue);
      fillTTSLanguages(mOptionsDialog, mOptionsDialog.mTTSLanguageOption);
      mOptionsDialog.mTTSLanguageOption.setEnabled(!useDocLang);
      listView.add(mOptionsDialog.mTTSLanguageOption);
      // onchange handler
      String lang = mProperties.getProperty(Settings.PROP_APP_TTS_FORCE_LANGUAGE, "");
      mOptionsDialog.mTTSUseDocLangOption.setOnChangeHandler(() -> {
        boolean value = mProperties.getBool(Settings.PROP_APP_TTS_USE_DOC_LANG, true);
        mOptionsDialog.mTTSLanguageOption.setEnabled(!value);
        mOptionsDialog.mTTSVoiceOption.setEnabled(!value);
      });
      mOptionsDialog.mTTSLanguageOption.setOnChangeHandler(() -> {
        String value = mProperties.getProperty(Settings.PROP_APP_TTS_FORCE_LANGUAGE, "");
        fillTTSVoices(mOptionsDialog, mOptionsDialog.mTTSVoiceOption, value);
      });

      mOptionsDialog.mTTSVoiceOption =
          new ListOption(
              mOwner,
              mActivity.getString(R.string.options_tts_voice),
              Settings.PROP_APP_TTS_VOICE,
              mActivity.getString(R.string.option_add_info_empty_text),
              this.lastFilteredValue);
      fillTTSVoices(mOptionsDialog, mOptionsDialog.mTTSVoiceOption, lang);
      mOptionsDialog.mTTSVoiceOption.setEnabled(!useDocLang);
      listView.add(mOptionsDialog.mTTSVoiceOption);
    }
    listView.add(
        new ListOption(
                mOwner,
                mActivity.getString(R.string.tts_panel_background),
                Settings.PROP_APP_OPTIONS_TTS_TOOLBAR_BACKGROUND,
                mActivity.getString(R.string.sel_panel_add_info),
                this.lastFilteredValue)
            .add(
                ToolbarOption.mSelPanelBackground,
                ToolbarOption.mSelPanelBackgroundTitles,
                ToolbarOption.mSelPanelBackgroundAddInfos)
            .setDefaultValue("0")
            .setIconIdByAttr(
                R.attr.attr_icons8_toolbar_background, R.drawable.icons8_toolbar_background));
    listView.add(
        OptionsDialog.getOption(
            Settings.PROP_APP_OPTIONS_TTS_TOOLBAR_TRANSP_BUTTONS, this.lastFilteredValue));
    listView.add(
        OptionsDialog.getOption(
            Settings.PROP_APP_TTS_GOOGLE_END_OF_SENTENCE_ABBR, this.lastFilteredValue));
    listView.add(
        OptionsDialog.getOption(Settings.PROP_APP_TTS_USE_AUDIOBOOK, this.lastFilteredValue));
    listView.add(
        new ListOption(
                mOwner,
                mActivity.getString(R.string.options_app_tts_stop_motion_timeout),
                Settings.PROP_APP_MOTION_TIMEOUT,
                mActivity.getString(R.string.options_app_tts_stop_motion_timeout_add_info),
                this.lastFilteredValue)
            .add(
                mOptionsDialog.mMotionTimeouts,
                mOptionsDialog.mMotionTimeoutsTitles,
                mOptionsDialog.mMotionTimeoutsAddInfos)
            .setDefaultValue(Integer.toString(mOptionsDialog.mMotionTimeouts[0]))
            .setIconIdByAttr(R.attr.attr_icons8_moving_sensor_n, R.drawable.icons8_moving_sensor));
    listView.add(
        OptionsDialog.getOption(
            Settings.PROP_PAGE_VIEW_MODE_TTS_DONT_CHANGE, this.lastFilteredValue));
    listView.add(
        new ListOption(
                mOwner,
                mActivity.getString(R.string.tts_sentence_pause),
                Settings.PROP_APP_TTS_SENTENCE_PAUSE,
                mActivity.getString(R.string.option_add_info_empty_text),
                this.lastFilteredValue)
            .add(mTTSSentencePause)
            .setDefaultValue(Integer.toString(mTTSSentencePause[0]))
            .noIcon());
    // plotn - disabled, since removed from tts code
    //			listView.add(new ListOption(mOwner, mActivity.getString(R.string.force_tts_koef),
    //					Settings.PROP_APP_TTS_FORCE_KOEF, mActivity.getString(R.string.force_tts_koef_add_info),
    // this.lastFilteredValue).
    //					add(mForceTTS, mForceTTSTitles, mForceTTSAddInfos).
    //					setDefaultValue("0").
    //					setIconIdByAttr(R.attr.attr_icons8_speaker_koef, R.drawable.icons8_speaker_koef));
    listView.add(
        new ListOption(
                mOwner,
                mActivity.getString(R.string.auto_start_reading),
                Settings.PROP_APP_TTS_AUTO_START,
                mActivity.getString(R.string.option_add_info_empty_text),
                this.lastFilteredValue)
            .add(mAutoStartMode, mAutoStartModeTitles, mAutoStartModeAddInfos)
            .setDefaultValue("0")
            .noIcon());
    dlg.setView(listView);
    dlg.show();
  }

  public void onSelect() {
    if (!enabled) return;
    String tts_package = mProperties.getProperty(Settings.PROP_APP_TTS_ENGINE, "");
    mOptionsDialog.mTTSBinder.initTTS(
        tts_package,
        new OnTTSCreatedListener() {
          @Override
          public void onCreated() {
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.LOLLIPOP) {
              BackgroundThread.instance()
                  .executeGUI(() -> {
                    if (null != mOptionsDialog.mTTSLanguageOption)
                      fillTTSLanguages(mOptionsDialog, mOptionsDialog.mTTSLanguageOption);
                    if (null != mOptionsDialog.mTTSVoiceOption)
                      mOptionsDialog.mTTSVoiceOption.clear();
                  });
            }
            whenSelect();
          }

          @Override
          public void onFailed() {
            if (null != mOptionsDialog.mTTSLanguageOption)
              mOptionsDialog.mTTSLanguageOption.clear();
            whenSelect();
          }

          @Override
          public void onTimedOut() {
            if (null != mOptionsDialog.mTTSLanguageOption)
              mOptionsDialog.mTTSLanguageOption.clear();
            whenSelect();
          }
        });
  }

  public boolean updateFilterEnd() {
    for (String s : mOptionsDialog.mMotionTimeoutsTitlesSec) this.updateFilteredMark(s);
    this.updateFilteredMark(
        mActivity.getString(R.string.save_pos_timeout_speak),
        Settings.PROP_SAVE_POS_SPEAK_TIMEOUT,
        mActivity.getString(R.string.option_add_info_empty_text));
    this.updateFilteredMark(
        mActivity.getString(R.string.force_tts_koef),
        Settings.PROP_APP_TTS_FORCE_KOEF,
        mActivity.getString(R.string.force_tts_koef_add_info));
    this.updateFilteredMark(
        mActivity.getString(R.string.options_tts_google_abbr_workaround),
        Settings.PROP_APP_TTS_GOOGLE_END_OF_SENTENCE_ABBR,
        mActivity.getString(R.string.options_tts_google_abbr_workaround_comment));
    this.updateFilteredMark(
        mActivity.getString(R.string.options_tts_use_audiobook),
        Settings.PROP_APP_TTS_USE_AUDIOBOOK,
        mActivity.getString(R.string.options_tts_use_audiobook_add_info));
    this.updateFilteredMark(
        mActivity.getString(R.string.options_app_tts_stop_motion_timeout),
        Settings.PROP_APP_MOTION_TIMEOUT,
        mActivity.getString(R.string.options_app_tts_stop_motion_timeout_add_info));
    for (String s : mOptionsDialog.mMotionTimeoutsTitles) this.updateFilteredMark(s);
    this.updateFilteredMark(
        mActivity.getString(R.string.force_tts_koef),
        Settings.PROP_APP_TTS_FORCE_KOEF,
        mActivity.getString(R.string.force_tts_koef_add_info));
    for (String s : mOptionsDialog.mForceTTSTitles) this.updateFilteredMark(s);
    for (int i : mOptionsDialog.mForceTTSAddInfos) this.updateFilteredMark(mActivity.getString(i));
    this.updateFilteredMark(
        mActivity.getString(R.string.options_tts_engine),
        Settings.PROP_APP_TTS_ENGINE,
        mActivity.getString(R.string.option_add_info_empty_text));
    if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH)
        && (mOptionsDialog.mTTSEngineOption != null)) {
      for (OptionsDialog.Three t : mOptionsDialog.mTTSEngineOption.list) {
        this.updateFilteredMark(t.label);
        this.updateFilteredMark(t.value);
        this.updateFilteredMark(t.addInfo);
      }
    }
    this.updateFilteredMark(
        mActivity.getString(R.string.options_tts_use_doc_lang),
        Settings.PROP_APP_TTS_USE_DOC_LANG,
        mActivity.getString(R.string.option_add_info_empty_text));
    if (Build.VERSION.SDK_INT > Build.VERSION_CODES.LOLLIPOP) {
      this.updateFilteredMark(
          mActivity.getString(R.string.options_tts_language),
          Settings.PROP_APP_TTS_FORCE_LANGUAGE,
          mActivity.getString(R.string.option_add_info_empty_text));
      this.updateFilteredMark(Settings.PROP_APP_TTS_FORCE_LANGUAGE);
      this.updateFilteredMark(Settings.PROP_APP_TTS_USE_DOC_LANG);
      this.updateFilteredMark(Settings.PROP_APP_TTS_FORCE_LANGUAGE);
    }
    this.updateFilteredMark(
        mActivity.getString(R.string.tts_panel_background),
        Settings.PROP_APP_OPTIONS_TTS_TOOLBAR_BACKGROUND,
        mActivity.getString(R.string.sel_panel_add_info));
    this.updateFilteredMark(
        mActivity.getString(R.string.tts_panel_transp_buttons),
        Settings.PROP_APP_OPTIONS_TTS_TOOLBAR_TRANSP_BUTTONS,
        mActivity.getString(R.string.sel_panel_add_info));
    this.updateFilteredMark(mActivity.getString(R.string.sel_panel_background_1));
    this.updateFilteredMark(mActivity.getString(R.string.sel_panel_background_2));
    this.updateFilteredMark(mActivity.getString(R.string.sel_panel_background_3));
    this.updateFilteredMark(
        mActivity.getString(R.string.tts_page_mode_dont_change),
        Settings.PROP_PAGE_VIEW_MODE_TTS_DONT_CHANGE,
        mActivity.getString(R.string.tts_page_mode_dont_change_add_info));
    this.updateFilteredMark(
        mActivity.getString(R.string.tts_sentence_pause),
        Settings.PROP_APP_TTS_SENTENCE_PAUSE,
        mActivity.getString(R.string.tts_sentence_pause));
    this.updateFilteredMark(
        mActivity.getString(R.string.auto_start_reading), Settings.PROP_APP_TTS_AUTO_START, "");
    this.updateFilteredMark(
        mActivity.getString(R.string.auto_start_reading_0),
        mActivity.getString(R.string.auto_start_reading_1),
        mActivity.getString(R.string.auto_start_reading_2));
    return this.lastFiltered;
  }

  public String getValueLabel() {
    return ">";
  }
}
