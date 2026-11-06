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
package org.coolreader.dic;

import android.view.View;
import android.widget.Toast;
import org.coolreader.CoolReader;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.dic.Dictionaries.DictInfo;
import org.coolreader.dic.wiki.WikiArticles;

/**
 * Shows dictionary results as bottom panels (DicToastView) over the reader or the home screen.
 * Moved out of BaseActivity to keep it smaller; BaseActivity keeps thin delegate methods with the
 * usual names.
 */
public class DictionaryToasts {

  private static final Logger log = L.create("ba");

  public static void showDicToast(
      BaseActivity activity,
      String s,
      String msg,
      int dicT,
      String dicName,
      DictInfo curDict,
      boolean fullScreen) {
    activity.hideDicSearchIndicator();
    boolean bShown = false;
    CoolReader cr = activity.asCoolReader();
    if (cr.getReaderView() != null) {
      if (cr.getReaderView().getSurface() != null) {
        bShown = true;
        showDicToast(
            activity,
            s,
            msg,
            Toast.LENGTH_LONG,
            cr.getReaderView().getSurface(),
            dicT,
            dicName,
            curDict,
            fullScreen);
      }
    } else {
      bShown = true;
      showDicToast(
          activity, s, msg, Toast.LENGTH_LONG, cr.mHomeFrame, dicT, dicName, curDict, fullScreen);
    }
    if (!bShown) {
      activity.showToast(msg);
    }
  }

  public static void showDicToastExt(
      BaseActivity activity,
      String s,
      String msg,
      int dicT,
      String dicName,
      DictInfo curDict,
      Object dicStructObject,
      boolean fullScreen) {
    activity.hideDicSearchIndicator();
    boolean bShown = false;
    CoolReader cr = activity.asCoolReader();
    if (cr.getReaderView() != null)
      if (cr.getReaderView().getSurface() != null) {
        bShown = true;
        showDicToastExt(
            activity,
            s,
            msg,
            Toast.LENGTH_LONG,
            cr.getReaderView().getSurface(),
            dicT,
            dicName,
            curDict,
            dicStructObject,
            fullScreen);
      }
    if (!bShown)
      if (cr.mHomeFrame != null) {
        bShown = true;
        showDicToastExt(
            activity,
            s,
            msg,
            Toast.LENGTH_LONG,
            cr.mHomeFrame,
            dicT,
            dicName,
            curDict,
            dicStructObject,
            fullScreen);
      }
    if (!bShown) {
      activity.showToast(msg);
    }
  }

  public static void showDicToast(
      BaseActivity activity,
      String s,
      String msg,
      int duration,
      View view,
      int dicT,
      String dicName,
      DictInfo curDict,
      boolean fullScreen) {
    log.v("showing toast: " + msg);
    View view1 = view;
    if (view1 == null) view1 = activity.getContentView();
    DicToastView.showToast(
        activity, view1, s, msg, Toast.LENGTH_LONG, dicT, dicName, curDict, fullScreen);
  }

  public static void showDicToastExt(
      BaseActivity activity,
      String s,
      String msg,
      int duration,
      View view,
      int dicT,
      String dicName,
      DictInfo curDict,
      Object dicStructObject,
      boolean fullScreen) {
    log.v("showing toast: " + msg);
    View view1 = view;
    if (view1 == null) view1 = activity.getContentView();
    DicToastView.showToastExt(
        activity,
        view1,
        s,
        msg,
        Toast.LENGTH_LONG,
        dicT,
        dicName,
        curDict,
        dicStructObject,
        fullScreen);
  }

  public static void showDicToastWiki(
      BaseActivity activity,
      String s,
      String msg,
      int duration,
      View view,
      int dicT,
      String dicName,
      DictInfo curDict,
      String link,
      String link2,
      int curAction,
      boolean useFirstLink,
      String picAddr,
      boolean fullScreen) {
    log.v("showing toast: " + msg);
    View view1 = view;
    if (view1 == null) view1 = activity.getContentView();
    DicToastView.showToastWiki(
        activity,
        view1,
        s,
        msg,
        Toast.LENGTH_LONG,
        dicT,
        dicName,
        curDict,
        link,
        link2,
        curAction,
        useFirstLink,
        picAddr,
        fullScreen);
  }

  public static void showWikiListToast(
      BaseActivity activity,
      String s,
      String msg,
      View view,
      int dicT,
      String dicName,
      WikiArticles arrWA,
      DictInfo curDict,
      String link,
      String link2,
      int curAction,
      int listSkipCount,
      boolean useFirstLink,
      boolean fullScreen) {
    log.v("showing toast: " + msg);
    View view1 = view;
    if (view1 == null) view1 = activity.getContentView();
    DicToastView.showWikiListToast(
        activity,
        view1,
        s,
        msg,
        dicT,
        dicName,
        arrWA,
        curDict,
        link,
        link2,
        curAction,
        listSkipCount,
        useFirstLink,
        fullScreen);
  }
}
