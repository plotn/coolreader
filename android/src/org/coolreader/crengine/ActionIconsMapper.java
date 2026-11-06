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

import android.app.Activity;
import android.content.res.TypedArray;
import org.coolreader.R;

/**
 * Maps theme attributes to ReaderAction icon resource ids.
 *
 * <p>Phase BA1 of the refactoring; extracted from BaseActivity (the mapping only needs the activity
 * theme, not the activity state).
 */
public class ActionIconsMapper {

  public static void update(Activity activity) {
    TypedArray a = activity.getTheme().obtainStyledAttributes(themeAttrs());
    applyIcons(a);
    a.recycle();
  }

  private static int[] themeAttrs() {
    return new int[] {
      R.attr.cr3_button_prev_drawable,
      R.attr.cr3_button_next_drawable,
      R.attr.cr3_viewer_toc_drawable,
      R.attr.cr3_viewer_find_drawable,
      R.attr.cr3_viewer_settings_drawable,
      R.attr.cr3_button_bookmarks_drawable,
      R.attr.cr3_browser_folder_root_drawable,
      R.attr.cr3_option_night_drawable,
      R.attr.cr3_option_touch_drawable,
      R.attr.cr3_button_go_page_drawable,
      R.attr.cr3_button_go_percent_drawable,
      R.attr.cr3_browser_folder_drawable,
      R.attr.cr3_button_tts_drawable,
      R.attr.cr3_browser_folder_recent_drawable,
      R.attr.cr3_button_scroll_go_drawable,
      R.attr.cr3_btn_books_swap_drawable,
      R.attr.cr3_logo_button_drawable,
      R.attr.cr3_viewer_exit_drawable,
      R.attr.cr3_button_book_open_drawable,
      R.attr.cr3_browser_folder_current_book_drawable,
      R.attr.cr3_browser_folder_opds_drawable,
      R.attr.attr_icons8_document_1,
      R.attr.attr_icons8_document_z,
      R.attr.attr_icons8_document_down,
      R.attr.attr_icons8_document_down2,
      R.attr.attr_icons8_document_up,
      R.attr.attr_icons8_document_up2,
      R.attr.attr_icons8_document_down_ch,
      R.attr.attr_icons8_document_up_ch,
      R.attr.attr_icons8_menu,
      R.attr.attr_icons8_lock_portrait_2,
      R.attr.attr_icons8_orientation,
      R.attr.attr_icons8_fullscreen,
      R.attr.attr_icons8_touchscreen,
      R.attr.attr_icons8_increase_font_2,
      R.attr.attr_icons8_decrease_font_1,
      R.attr.attr_icons8_font_up,
      R.attr.attr_icons8_font_down,
      R.attr.attr_icons8_navigation_toolbar_top,
      R.attr.attr_icons8_css_2,
      R.attr.attr_icons8_info,
      R.attr.attr_icons8_position_info,
      R.attr.attr_icons8_switch_profile,
      R.attr.attr_icons8_google_translate,
      R.attr.attr_icons8_google_translate_user,
      R.attr.attr_icons8_manual_2,
      R.attr.attr_icons8_google_translate_2,
      R.attr.attr_icons8_google_translate_switch,
      R.attr.attr_icons8_settings_to_gd,
      R.attr.attr_icons8_settings_from_gd,
      R.attr.attr_icons8_position_to_gd,
      R.attr.attr_icons8_position_from_gd,
      R.attr.attr_icons8_bookmarks_to_gd,
      R.attr.attr_icons8_bookmarks_from_gd,
      R.attr.attr_icons8_book_to_gd,
      R.attr.attr_icons8_book_from_gd,
      R.attr.attr_icons8_book_from_ynd,
      R.attr.attr_icons8_book_from_dbx,
      R.attr.attr_icons8_type_filled_2,
      R.attr.attr_icons8_cloud_storage,
      R.attr.attr_icons8_quote_2,
      R.attr.attr_icons8_bookmark_plus,
      R.attr.attr_icons8_google_translate_save,
      R.attr.attr_icons8_folder_scan,
      R.attr.attr_icons8_alphabetical_sorting,
      R.attr.attr_icons8_toggle_page_view_mode,
      R.attr.attr_icons8_settings_search,
      R.attr.cr3_option_font_face_drawable,
      R.attr.cr3_option_text_bold_drawable,
      R.attr.attr_icons8_send_by_email,
      R.attr.attr_icons8_whole_page_to_dic,
      R.attr.attr_icons8_texture,
      R.attr.attr_icons8_hide,
      R.attr.google_drive_drawable,
      R.attr.attr_icons8_bookmark_plus_q,
      R.attr.attr_icons8_sun,
      R.attr.attr_icons8_skim,
      R.attr.attr_icons8_combo,
      R.attr.attr_icons8_super_combo,
      R.attr.attr_icons8_sun_auto,
      R.attr.cr3_browser_find_drawable,
      R.attr.attr_icons8_folder_stars,
      R.attr.cr3_browser_folder_authors_drawable,
      R.attr.attr_icons8_folder_hash,
      R.attr.attr_icons8_folder_author,
      R.attr.attr_icons8_theatre_mask,
      R.attr.attr_icons8_folder_year,
      R.attr.icons8_litres_en_logo_2lines_big,
      R.attr.attr_icons8_calibre,
      R.attr.attr_icons8_opds,
      R.attr.attr_icons8_log,
      R.attr.attr_icons8_sun_auto,
      R.attr.attr_icons8_delete_database,
      R.attr.attr_icons8_physics,
      R.attr.attr_icons8_settings_from_hist,
      R.attr.attr_icons8_brightness_down,
      R.attr.attr_icons8_brightness_up,
      R.attr.attr_icons8_brightness_warm_down,
      R.attr.attr_icons8_brightness_warm_up,
      R.attr.attr_icons8_triangle,
      R.attr.attr_icons8_circle,
      R.attr.attr_icons8_square,
      R.attr.attr_icons8_refresh_screen,
      R.attr.attr_icons8_screenshot,
      R.attr.attr_icons8_tag,
      R.attr.attr_icons8_1,
      R.attr.attr_icons8_2,
      R.attr.attr_icons8_3,
      R.attr.attr_icons8_4,
      R.attr.attr_icons8_5,
      R.attr.attr_icons8_6,
      R.attr.attr_icons8_7,
      R.attr.attr_icons8_8,
      R.attr.attr_icons8_9,
      R.attr.attr_icons8_10,
      R.attr.attr_icons8_speaker_stop,
      R.attr.cr3_button_tts_drawable
    };
  }

  private static void applyIcons(TypedArray a) {
    int btnPrevDrawableRes = a.getResourceId(0, 0);
    int btnNextDrawableRes = a.getResourceId(1, 0);
    int viewerTocDrawableRes = a.getResourceId(2, 0);
    int viewerFindDrawableRes = a.getResourceId(3, 0);
    int viewerSettingDrawableRes = a.getResourceId(4, 0);
    int btnBookmarksDrawableRes = a.getResourceId(5, 0);
    int brFolderRootDrawableRes = a.getResourceId(6, 0);
    int optionNightDrawableRes = a.getResourceId(7, 0);
    int optionTouchDrawableRes = a.getResourceId(8, 0);
    int btnGoPageDrawableRes = a.getResourceId(9, 0);
    int btnGoPercentDrawableRes = a.getResourceId(10, 0);
    int brFolderDrawableRes = a.getResourceId(11, 0);
    int btnTtsDrawableRes = a.getResourceId(12, 0);
    int brFolderRecentDrawableRes = a.getResourceId(13, 0);
    int btnScrollGoDrawableRes = a.getResourceId(14, 0);
    int btnBooksSwapDrawableRes = a.getResourceId(15, 0);
    int logoBtnDrawableRes = a.getResourceId(16, 0);
    int viewerExitDrawableRes = a.getResourceId(17, 0);
    int btnBookOpenDrawableRes = a.getResourceId(18, 0);
    int brFolderCurrBookDrawableRes = a.getResourceId(19, 0);
    int brFolderOpdsDrawableRes = a.getResourceId(20, 0);
    int brDocument1DrawableRes = a.getResourceId(21, 0);
    int brDocumentZDrawableRes = a.getResourceId(22, 0);
    int brDocumentDownDrawableRes = a.getResourceId(23, 0);
    int brDocumentDown2DrawableRes = a.getResourceId(24, 0);
    int brDocumentUpDrawableRes = a.getResourceId(25, 0);
    int brDocumentUp2DrawableRes = a.getResourceId(26, 0);
    int brDocumentDownChDrawableRes = a.getResourceId(27, 0);
    int brDocumentUpChDrawableRes = a.getResourceId(28, 0);
    int brMenuDrawableRes = a.getResourceId(29, 0);
    int brLockPortrait2DrawableRes = a.getResourceId(30, 0);
    int brOrientationDrawableRes = a.getResourceId(31, 0);
    int brFullscreenDrawableRes = a.getResourceId(32, 0);
    int brTouchscreenDrawableRes = a.getResourceId(33, 0);
    int brIncreaseFont2DrawableRes = a.getResourceId(34, 0);
    int brDecreaseFont1DrawableRes = a.getResourceId(35, 0);
    int brFontUpDrawableRes = a.getResourceId(36, 0);
    int brFontDownDrawableRes = a.getResourceId(37, 0);
    int brNavigationToolbarTopDrawableRes = a.getResourceId(38, 0);
    int brCss2DrawableRes = a.getResourceId(39, 0);
    int brInfoDrawableRes = a.getResourceId(40, 0);
    int brPositionInfoDrawableRes = a.getResourceId(41, 0);
    int brSwitchProfileDrawableRes = a.getResourceId(42, 0);
    int brGoogleTranslateDrawableRes = a.getResourceId(43, 0);
    int brGoogleTranslateUserDrawableRes = a.getResourceId(44, 0);
    int brManualDrawableRes = a.getResourceId(45, 0);
    int brGoogleTranslate2DrawableRes = a.getResourceId(46, 0);
    int brGoogleTranslateSwitchDrawableRes = a.getResourceId(47, 0);
    int brSettingsToGdDrawableRes = a.getResourceId(48, 0);
    int brSettingsFromGdDrawableRes = a.getResourceId(49, 0);

    int brPositionToGdDrawableRes = a.getResourceId(50, 0);
    int brPositionFromGdDrawableRes = a.getResourceId(51, 0);
    int brBookmarksToGdDrawableRes = a.getResourceId(52, 0);
    int brBookmarksFromGdDrawableRes = a.getResourceId(53, 0);
    int brBookToGdDrawableRes = a.getResourceId(54, 0);
    int brBookFromGdDrawableRes = a.getResourceId(55, 0);
    int brBookFromYndDrawableRes = a.getResourceId(56, 0);
    int brBookFromDbxDrawableRes = a.getResourceId(57, 0);

    int brTypeFilled2DrawableRes = a.getResourceId(58, 0);
    int brGoogleDrive2DrawableRes = a.getResourceId(59, 0);
    int brQuote2DrawableRes = a.getResourceId(60, 0);
    int brBookmarkPlusDrawableRes = a.getResourceId(61, 0);
    int brGoogleTranslateSaveDrawableRes = a.getResourceId(62, 0);

    int brFolderScan = a.getResourceId(63, 0);
    int brAlphabeticalSorting = a.getResourceId(64, 0);
    int brTogglePageViewMode = a.getResourceId(65, 0);
    int brSettingsSearch = a.getResourceId(66, 0);
    int brFontFace = a.getResourceId(67, 0);
    int brFontBold = a.getResourceId(68, 0);

    int brBookmarksToEmailDrawableRes = a.getResourceId(69, 0);
    int brWholePageToDic = a.getResourceId(70, 0);
    int brChooseTexture = a.getResourceId(71, 0);
    int brHide = a.getResourceId(72, 0);
    int googleDriveDrawableRes = a.getResourceId(73, 0);

    int brBookmarkPlusQ = a.getResourceId(74, 0);
    int brSun = a.getResourceId(75, 0);
    int brSkim = a.getResourceId(76, 0);
    int brCombo = a.getResourceId(77, 0);
    int brSuperCombo = a.getResourceId(78, 0);
    int brSunAuto = a.getResourceId(79, 0);

    int brCalibreSearch = a.getResourceId(80, 0);
    int brCalibreRating = a.getResourceId(81, 0);
    int brCalibreTitles = a.getResourceId(82, 0);
    int brCalibreSeries = a.getResourceId(83, 0);
    int brCalibreAuthors = a.getResourceId(84, 0);
    int brCalibreTags = a.getResourceId(85, 0);
    int brCalibrePublDate = a.getResourceId(86, 0);

    int brLitresLogo = a.getResourceId(87, 0);
    int brCalibreLogo = a.getResourceId(88, 0);
    int brOpdsLogo = a.getResourceId(89, 0);

    int btnLogDrawableRes = a.getResourceId(90, 0);
    int btnLightDrawableRes = a.getResourceId(91, 0);
    int brDeleteDatabase = a.getResourceId(92, 0);
    int brPhysics = a.getResourceId(93, 0);
    int brSettingsFromHist = a.getResourceId(94, 0);

    int brSettingsBrightnessDown = a.getResourceId(95, 0);
    int brSettingsBrightnessUp = a.getResourceId(96, 0);
    int brSettingsBrightnessWarmDown = a.getResourceId(97, 0);
    int brSettingsBrightnessWarmUp = a.getResourceId(98, 0);

    int brEinkOnyxBack = a.getResourceId(99, 0);
    int brEinkOnyxHome = a.getResourceId(100, 0);
    int brEinkOnyxRecent = a.getResourceId(101, 0);
    int brEinkOnyxRepaintScreen = a.getResourceId(102, 0);
    int brEinkOnyxScreenshot = a.getResourceId(103, 0);
    int brTag = a.getResourceId(104, 0);

    int br1 = a.getResourceId(105, 0);
    int br2 = a.getResourceId(106, 0);
    int br3 = a.getResourceId(107, 0);
    int br4 = a.getResourceId(108, 0);
    int br5 = a.getResourceId(109, 0);
    int br6 = a.getResourceId(110, 0);
    int br7 = a.getResourceId(111, 0);
    int br8 = a.getResourceId(112, 0);
    int br9 = a.getResourceId(113, 0);
    int br10 = a.getResourceId(114, 0);

    int brSpeakerStop = a.getResourceId(115, 0);

    int brTtsDrawable = a.getResourceId(116, 0);

    if (btnPrevDrawableRes != 0) {
      ReaderAction.GO_BACK.setIconId(btnPrevDrawableRes);
      ReaderAction.FILE_BROWSER_UP.setIconId(btnPrevDrawableRes);
    }
    if (btnNextDrawableRes != 0) ReaderAction.GO_FORWARD.setIconId(btnNextDrawableRes);
    if (viewerTocDrawableRes != 0) ReaderAction.TOC.setIconId(viewerTocDrawableRes);
    if (viewerFindDrawableRes != 0) ReaderAction.SEARCH.setIconId(viewerFindDrawableRes);
    if (viewerSettingDrawableRes != 0) ReaderAction.OPTIONS.setIconId(viewerSettingDrawableRes);
    if (btnBookmarksDrawableRes != 0) ReaderAction.BOOKMARKS.setIconId(btnBookmarksDrawableRes);
    if (brFolderRootDrawableRes != 0)
      ReaderAction.FILE_BROWSER_ROOT.setIconId(brFolderRootDrawableRes);
    if (optionNightDrawableRes != 0)
      ReaderAction.TOGGLE_DAY_NIGHT.setIconId(optionNightDrawableRes);
    if (optionTouchDrawableRes != 0)
      ReaderAction.TOGGLE_SELECTION_MODE.setIconId(optionTouchDrawableRes);
    if (btnGoPageDrawableRes != 0) ReaderAction.GO_PAGE.setIconId(btnGoPageDrawableRes);
    // if (btnGoPercentDrawableRes != 0)
    //	ReaderAction.GO_PERCENT.setIconId(btnGoPercentDrawableRes);
    if (brFolderDrawableRes != 0) ReaderAction.FILE_BROWSER.setIconId(brFolderDrawableRes);
    if (btnTtsDrawableRes != 0) ReaderAction.TTS_PLAY.setIconId(btnTtsDrawableRes);
    if (brFolderRecentDrawableRes != 0)
      ReaderAction.RECENT_BOOKS.setIconId(brFolderRecentDrawableRes);
    if (btnScrollGoDrawableRes != 0)
      ReaderAction.TOGGLE_AUTOSCROLL.setIconId(btnScrollGoDrawableRes);
    if (btnBooksSwapDrawableRes != 0)
      ReaderAction.OPEN_PREVIOUS_BOOK.setIconId(btnBooksSwapDrawableRes);
    if (logoBtnDrawableRes != 0) ReaderAction.ABOUT.setIconId(logoBtnDrawableRes);
    if (viewerExitDrawableRes != 0) ReaderAction.EXIT.setIconId(viewerExitDrawableRes);
    if (btnBookOpenDrawableRes != 0) ReaderAction.CURRENT_BOOK.setIconId(btnBookOpenDrawableRes);
    if (brFolderCurrBookDrawableRes != 0)
      ReaderAction.CURRENT_BOOK_DIRECTORY.setIconId(brFolderCurrBookDrawableRes);
    if (brFolderOpdsDrawableRes != 0) ReaderAction.OPDS_CATALOGS.setIconId(brFolderOpdsDrawableRes);
    if (brDocument1DrawableRes != 0) ReaderAction.FIRST_PAGE.setIconId(brDocument1DrawableRes);
    if (brDocumentZDrawableRes != 0) ReaderAction.LAST_PAGE.setIconId(brDocumentZDrawableRes);
    if (brDocumentDownDrawableRes != 0) ReaderAction.PAGE_DOWN.setIconId(brDocumentDownDrawableRes);
    if (brDocumentDown2DrawableRes != 0)
      ReaderAction.PAGE_DOWN_10.setIconId(brDocumentDown2DrawableRes);
    if (brDocumentUpDrawableRes != 0) ReaderAction.PAGE_UP.setIconId(brDocumentUpDrawableRes);
    if (brDocumentUp2DrawableRes != 0) ReaderAction.PAGE_UP_10.setIconId(brDocumentUp2DrawableRes);
    if (brDocumentDownChDrawableRes != 0)
      ReaderAction.NEXT_CHAPTER.setIconId(brDocumentDownChDrawableRes);
    if (brDocumentUpChDrawableRes != 0)
      ReaderAction.PREV_CHAPTER.setIconId(brDocumentUpChDrawableRes);
    if (brMenuDrawableRes != 0) ReaderAction.READER_MENU.setIconId(brMenuDrawableRes);
    if (brLockPortrait2DrawableRes != 0)
      ReaderAction.TOGGLE_TOUCH_SCREEN_LOCK.setIconId(brLockPortrait2DrawableRes);
    if (brOrientationDrawableRes != 0)
      ReaderAction.TOGGLE_ORIENTATION.setIconId(brOrientationDrawableRes);
    if (brFullscreenDrawableRes != 0)
      ReaderAction.TOGGLE_FULLSCREEN.setIconId(brFullscreenDrawableRes);
    if (brTouchscreenDrawableRes != 0) ReaderAction.HOME_SCREEN.setIconId(brTouchscreenDrawableRes);
    if (brIncreaseFont2DrawableRes != 0) ReaderAction.ZOOM_IN.setIconId(brIncreaseFont2DrawableRes);
    if (brDecreaseFont1DrawableRes != 0)
      ReaderAction.ZOOM_OUT.setIconId(brDecreaseFont1DrawableRes);
    if (brFontUpDrawableRes != 0) ReaderAction.FONT_PREVIOUS.setIconId(brFontUpDrawableRes);
    if (brFontDownDrawableRes != 0) ReaderAction.FONT_NEXT.setIconId(brFontDownDrawableRes);
    if (brNavigationToolbarTopDrawableRes != 0)
      ReaderAction.TOGGLE_TITLEBAR.setIconId(brNavigationToolbarTopDrawableRes);
    if (brCss2DrawableRes != 0) ReaderAction.DOCUMENT_STYLES.setIconId(brCss2DrawableRes);
    if (brInfoDrawableRes != 0) ReaderAction.BOOK_INFO.setIconId(brInfoDrawableRes);
    if (brPositionInfoDrawableRes != 0)
      ReaderAction.SHOW_POSITION_INFO_POPUP.setIconId(brPositionInfoDrawableRes);
    if (brSwitchProfileDrawableRes != 0)
      ReaderAction.SWITCH_PROFILE.setIconId(brSwitchProfileDrawableRes);
    if (brGoogleTranslateDrawableRes != 0)
      ReaderAction.SHOW_DICTIONARY.setIconId(brGoogleTranslateDrawableRes);
    if (brGoogleTranslateUserDrawableRes != 0)
      ReaderAction.SHOW_USER_DIC.setIconId(brGoogleTranslateUserDrawableRes);
    if (brManualDrawableRes != 0) ReaderAction.USER_MANUAL.setIconId(brManualDrawableRes);
    if (brGoogleTranslate2DrawableRes != 0)
      ReaderAction.TOGGLE_DICT_ONCE.setIconId(brGoogleTranslate2DrawableRes);
    if (brGoogleTranslateSwitchDrawableRes != 0)
      ReaderAction.TOGGLE_DICT.setIconId(brGoogleTranslateSwitchDrawableRes);
    if (brSettingsToGdDrawableRes != 0)
      ReaderAction.SAVE_SETTINGS_TO_CLOUD.setIconId(brSettingsToGdDrawableRes);
    if (brSettingsFromGdDrawableRes != 0)
      ReaderAction.LOAD_SETTINGS_FROM_CLOUD.setIconId(brSettingsFromGdDrawableRes);
    if (brPositionToGdDrawableRes != 0)
      ReaderAction.SAVE_READING_POS.setIconId(brPositionToGdDrawableRes);
    if (brPositionFromGdDrawableRes != 0)
      ReaderAction.LOAD_READING_POS.setIconId(brPositionFromGdDrawableRes);
    if (brBookmarksToGdDrawableRes != 0)
      ReaderAction.SAVE_BOOKMARKS.setIconId(brBookmarksToGdDrawableRes);
    if (brBookmarksFromGdDrawableRes != 0)
      ReaderAction.LOAD_BOOKMARKS.setIconId(brBookmarksFromGdDrawableRes);
    if (brBookToGdDrawableRes != 0)
      ReaderAction.SAVE_CURRENT_BOOK_TO_CLOUD_YND.setIconId(brBookToGdDrawableRes);
    // if (brBookFromGdDrawableRes!=0)
    //	ReaderAction.OPEN_BOOK_FROM_CLOUD.setIconId(brBookFromGdDrawableRes);
    if (brBookFromYndDrawableRes != 0)
      ReaderAction.OPEN_BOOK_FROM_CLOUD_YND.setIconId(brBookFromYndDrawableRes);
    if (brBookFromDbxDrawableRes != 0)
      ReaderAction.OPEN_BOOK_FROM_CLOUD_DBX.setIconId(brBookFromDbxDrawableRes);
    if (brTypeFilled2DrawableRes != 0) ReaderAction.FONTS_MENU.setIconId(brTypeFilled2DrawableRes);
    if (brGoogleDrive2DrawableRes != 0)
      ReaderAction.CLOUD_MENU.setIconId(brGoogleDrive2DrawableRes);
    if (brQuote2DrawableRes != 0) ReaderAction.SHOW_CITATIONS.setIconId(brQuote2DrawableRes);
    if (brBookmarkPlusDrawableRes != 0)
      ReaderAction.SAVE_BOOKMARK_LAST_SEL.setIconId(brBookmarkPlusDrawableRes);
    if (brGoogleTranslateSaveDrawableRes != 0)
      ReaderAction.SAVE_BOOKMARK_LAST_SEL_USER_DIC.setIconId(brGoogleTranslateSaveDrawableRes);
    if (brFolderScan != 0) ReaderAction.SCAN_DIRECTORY_RECURSIVE.setIconId(brFolderScan);
    if (brAlphabeticalSorting != 0)
      ReaderAction.FILE_BROWSER_SORT_ORDER.setIconId(brAlphabeticalSorting);
    if (brTogglePageViewMode != 0)
      ReaderAction.TOGGLE_PAGE_VIEW_MODE.setIconId(brTogglePageViewMode);
    if (brSettingsSearch != 0) ReaderAction.OPTIONS_FILTER.setIconId(brSettingsSearch);
    if (brFontFace != 0) ReaderAction.FONT_SELECT.setIconId(brFontFace);
    if (brFontBold != 0) ReaderAction.FONT_BOLD.setIconId(brFontBold);
    if (brBookmarksToEmailDrawableRes != 0)
      ReaderAction.SAVE_CURRENT_BOOK_TO_CLOUD_EMAIL.setIconId(brBookmarksToEmailDrawableRes);
    if (brWholePageToDic != 0) ReaderAction.WHOLE_PAGE_TO_DIC.setIconId(brWholePageToDic);
    if (brChooseTexture != 0) ReaderAction.CHOOSE_TEXTURE.setIconId(brChooseTexture);
    if (brHide != 0) ReaderAction.HIDE.setIconId(brHide);
    if (googleDriveDrawableRes != 0) {
      ReaderAction.GDRIVE_SYNCTO.setIconId(googleDriveDrawableRes);
      ReaderAction.GDRIVE_SYNCFROM.setIconId(googleDriveDrawableRes);
    }
    if (brBookmarkPlusQ != 0) ReaderAction.SAVE_BOOKMARK_QUICK.setIconId(brBookmarkPlusQ);
    if (brSun != 0) ReaderAction.SHOW_SYSTEM_BACKLIGHT_DIALOG.setIconId(brSun);
    if (brSkim != 0) ReaderAction.SKIM.setIconId(brSkim);
    if (brCombo != 0) ReaderAction.ONLINE_COMBO.setIconId(brCombo);
    if (brSuperCombo != 0) ReaderAction.ONLINE_SUPER_COMBO.setIconId(brSuperCombo);
    if (brSunAuto != 0) ReaderAction.BACKLIGHT_SET_DEFAULT.setIconId(brSunAuto);
    if (brCalibreSearch != 0) ReaderAction.CALIBRE_SEARCH.setIconId(brCalibreSearch);
    if (brCalibreRating != 0) ReaderAction.CALIBRE_SHOW_RATING.setIconId(brCalibreRating);
    if (brCalibreTitles != 0) ReaderAction.CALIBRE_SHOW_TITLES.setIconId(brCalibreTitles);
    if (brCalibreSeries != 0) ReaderAction.CALIBRE_SHOW_SERIES.setIconId(brCalibreSeries);
    if (brCalibreAuthors != 0) ReaderAction.CALIBRE_SHOW_AUTHORS.setIconId(brCalibreAuthors);
    if (brCalibreTags != 0) ReaderAction.CALIBRE_SHOW_TAGS.setIconId(brCalibreTags);
    if (brCalibrePublDate != 0) ReaderAction.CALIBRE_SHOW_PUB_DATES.setIconId(brCalibrePublDate);
    if (brLitresLogo != 0) ReaderAction.ADD_REMOVE_LITRES_CATALOG.setIconId(brLitresLogo);
    if (brCalibreLogo != 0) ReaderAction.ADD_CALIBRE_CATALOG_YD.setIconId(brCalibreLogo);
    if (brCalibreLogo != 0) ReaderAction.ADD_CALIBRE_CATALOG_LOCAL.setIconId(brCalibreLogo);
    if (brOpdsLogo != 0) ReaderAction.ADD_OPDS_CATALOG.setIconId(brOpdsLogo);
    if (btnLogDrawableRes != 0) ReaderAction.SAVE_LOGCAT.setIconId(btnLogDrawableRes);
    if (btnLightDrawableRes != 0)
      ReaderAction.SHOW_SYSTEM_BACKLIGHT_DIALOG.setIconId(btnLightDrawableRes);
    if (brDeleteDatabase != 0) ReaderAction.INIT_APP_DIALOG.setIconId(brDeleteDatabase);
    if (brPhysics != 0) ReaderAction.EXPERIMENAL_FEATURE.setIconId(brPhysics);
    // if (brSettingsFromHist != 0) // not needed )))
    if (brSettingsBrightnessDown != 0)
      ReaderAction.BRIGHTNESS_DOWN.setIconId(brSettingsBrightnessDown);
    if (brSettingsBrightnessUp != 0) ReaderAction.BRIGHTNESS_UP.setIconId(brSettingsBrightnessUp);
    if (brSettingsBrightnessWarmDown != 0)
      ReaderAction.BRIGHTNESS_DOWN_WARM.setIconId(brSettingsBrightnessWarmDown);
    if (brSettingsBrightnessWarmUp != 0)
      ReaderAction.BRIGHTNESS_UP_WARM.setIconId(brSettingsBrightnessWarmUp);

    if (brEinkOnyxBack != 0) ReaderAction.EINK_ONYX_BACK.setIconId(brEinkOnyxBack);
    if (brEinkOnyxHome != 0) ReaderAction.EINK_ONYX_HOME.setIconId(brEinkOnyxHome);
    if (brEinkOnyxRecent != 0) ReaderAction.EINK_ONYX_RECENT.setIconId(brEinkOnyxRecent);
    if (brEinkOnyxRepaintScreen != 0)
      ReaderAction.EINK_ONYX_REPAINT_SCREEN.setIconId(brEinkOnyxRepaintScreen);
    if (brEinkOnyxScreenshot != 0)
      ReaderAction.EINK_ONYX_SCREENSHOT.setIconId(brEinkOnyxScreenshot);

    if (brTag != 0) ReaderAction.ADD_BOOK_TAGS.setIconId(brTag);

    if (br1 != 0) ReaderAction.COMMAND_GROUP_1.setIconId(br1);
    if (br2 != 0) ReaderAction.COMMAND_GROUP_2.setIconId(br2);
    if (br3 != 0) ReaderAction.COMMAND_GROUP_3.setIconId(br3);
    if (br4 != 0) ReaderAction.COMMAND_GROUP_4.setIconId(br4);
    if (br5 != 0) ReaderAction.COMMAND_GROUP_5.setIconId(br5);
    if (br6 != 0) ReaderAction.COMMAND_GROUP_6.setIconId(br6);
    if (br7 != 0) ReaderAction.COMMAND_GROUP_7.setIconId(br7);
    if (br8 != 0) ReaderAction.COMMAND_GROUP_8.setIconId(br8);
    if (br9 != 0) ReaderAction.COMMAND_GROUP_9.setIconId(br9);
    if (br10 != 0) ReaderAction.COMMAND_GROUP_10.setIconId(br10);

    if (brSpeakerStop != 0) ReaderAction.TTS_STOP.setIconId(brSpeakerStop);

    if (brTtsDrawable != 0) ReaderAction.SPEAK_SELECTION.setIconId(brTtsDrawable);
  }

}
