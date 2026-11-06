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

import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import com.google.gson.Gson;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BaseDialog;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.ProgressDialog;
import org.coolreader.dic.struct.DicStruct;
import org.coolreader.dic.struct.DictEntry;
import org.coolreader.dic.struct.Lemma;
import org.coolreader.dic.struct.TranslLine;

public class DicArticleDlg extends BaseDialog {
  CoolReader mCoolReader;
  private LayoutInflater mInflater;
  View mDialogView;
  public ViewGroup mBody;
  ExtDicList mExtDicList = null;
  private DicStruct mDicStruct = null;
  private String mFindText = null;
  private DicToastView.Toast mToast;
  private TranslLine mTranslLine;
  public boolean positiveClicked = false;
  public boolean negativeClicked = false;

  public static ProgressDialog progressDlg;

  public static final Logger log = L.create("dad");

  @Override
  protected void onPositiveButtonClick() {
    positiveClicked = true;
    DicArticleDlg dad = null;
    boolean dadExists = mActivity.getmBaseDialog().get("DicArticleDlg") != null;
    if (dadExists) dad = (DicArticleDlg) mActivity.getmBaseDialog().get("DicArticleDlg");
    boolean isDetailed = (dlgName.equals("DicArticleDlgDetailed"));
    // when we show detailed article from toast - allow close both toast and dialog
    if ((isDetailed) && (!dadExists)) {
      DicToastView.hideToast(mCoolReader);
      cancel();
    }
    // when we show detailed article from arcticle view - simple close dialog
    if ((isDetailed) && (dadExists)) {
      DicToastView.hideToast(mCoolReader);
      dad.positiveClicked = true;
      dad.cancel();
      cancel();
    }
    // when we show article list - allow close both toast and dialog
    if (!isDetailed) {
      DicToastView.hideToast(mCoolReader);
      cancel();
    }
  }

  @Override
  protected void onNegativeButtonClick() {
    if (!positiveClicked) {
      boolean dadExists = mActivity.getmBaseDialog().get("DicArticleDlg") != null;
      boolean isDetailed = (dlgName.equals("DicArticleDlgDetailed"));
      if (isDetailed) {
        cancel();
      }
      // when we show article list - allow close both toast and dialog
      if (!isDetailed) {
        if (!negativeClicked) DicToastView.hideToast(mCoolReader);
        cancel();
      }
    } else cancel();
    negativeClicked = true;
  }

  public static final int ITEM_POSITION = 0;

  public DicArticleDlg(
      String dlgName, CoolReader coolReader, DicToastView.Toast toast, int position) {
    super(
        dlgName,
        coolReader,
        coolReader.getResources().getString(R.string.dic_article_dlg),
        true,
        true);
    whenCreate(dlgName, coolReader, toast, position, null, null);
  }

  public DicArticleDlg(
      String dlgName,
      CoolReader coolReader,
      DicToastView.Toast toast,
      int position,
      TranslLine tl) {
    super(
        dlgName,
        coolReader,
        coolReader.getResources().getString(R.string.dic_article_dlg),
        true,
        true);
    whenCreate(dlgName, coolReader, toast, position, tl, null);
  }

  public DicArticleDlg(
      String dlgName,
      CoolReader coolReader,
      DicToastView.Toast toast,
      int position,
      View dicContent) {
    super(
        dlgName,
        coolReader,
        coolReader.getResources().getString(R.string.dic_article_dlg2),
        true,
        true);
    whenCreate(dlgName, coolReader, toast, position, null, dicContent);
  }

  public static Handler mHandler = new Handler();

  public Runnable handleOk =
      () -> {
        onPositiveButtonClick();
      };

  private static boolean hasVisibleText(String text) {
    if (text == null) return false;
    for (int i = 0; i < text.length(); ) {
      int cp = text.codePointAt(i);
      i += Character.charCount(cp);
      int type = Character.getType(cp);
      if (cp == 0xFEFF || (cp >= 0xFE00 && cp <= 0xFE0F)) continue;
      if (Character.isWhitespace(cp) || Character.isSpaceChar(cp)) continue;
      if (type == Character.CONTROL || type == Character.FORMAT) continue;
      return true;
    }
    return false;
  }

  private static void sanitizeLemma(Lemma lemma) {
    if (lemma == null) return;
    java.util.Iterator<DictEntry> de = lemma.dictEntries.iterator();
    while (de.hasNext()) if (!hasVisibleText(de.next().dictLinkText)) de.remove();
    java.util.Iterator<TranslLine> tl = lemma.translLines.iterator();
    while (tl.hasNext()) {
      TranslLine line = tl.next();
      boolean group = !org.coolreader.utils.StrUtils.isEmptyStr(line.transGroup);
      boolean text = hasVisibleText(line.transText);
      boolean html = hasVisibleText(line.transTextHTML);
      if (!group && !text && !html) tl.remove();
    }
  }

  private void whenCreate(
      String dlgName,
      CoolReader coolReader,
      DicToastView.Toast toast,
      int position,
      TranslLine tl,
      View dicContent) {
    coolReader.hideDicSearchIndicator();
    setCancelable(true);
    this.mCoolReader = coolReader;
    mTranslLine = tl;
    mInflater = LayoutInflater.from(getContext());
    mDialogView = mInflater.inflate(R.layout.dic_article_dialog, null);
    if (position == -1) {
      mDicStruct = toast.dicStruct;
    } else {
      mDicStruct = new DicStruct();
      mToast = toast;
      Lemma l = toast.dicStruct.getLemmaByNum(position);
      if (l != null) {
        // Work on a copy: sanitizing the original lemma would remove entries from the
        // compact dictionary card that is still shown behind the article.
        Lemma articleLemma = new Gson().fromJson(new Gson().toJson(l), Lemma.class);
        sanitizeLemma(articleLemma);
        mDicStruct.lemmas.add(articleLemma);
      }
      mDicStruct.elementsL = toast.dicStruct.elementsL;
      mDicStruct.elementsR = toast.dicStruct.elementsR;
      mDicStruct.suggs = toast.dicStruct.suggs;
    }

    mBody = mDialogView.findViewById(R.id.article_list);
    if (dicContent != null) {
      mBody.addView(dicContent);
    } else {
      if (tl == null) {
        mExtDicList =
            new ExtDicList(mActivity, toast, mDicStruct, mHandler, handleOk, position >= 0);
        mBody.addView(mExtDicList);
      } else {
        View v = mInflater.inflate(R.layout.dic_article_webview, null);
        WebView wv = v.findViewById(R.id.dic_article_wview);
        wv.setWebViewClient(
            new WebViewClient() {
              @Override
              public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url != null && (url.startsWith("bword://") || url.startsWith("entry://"))) {
                  String key =
                      url.substring(url.startsWith("bword://") ? "bword://".length() : "entry://".length());
                  int cut = key.indexOf('#');
                  if (cut >= 0) key = key.substring(0, cut);
                  cut = key.indexOf('?');
                  if (cut >= 0) key = key.substring(0, cut);
                  try {
                    key = java.net.URLDecoder.decode(key, "UTF-8");
                  } catch (Exception ignored) {
                  }
                  if (key.length() > 0) mCoolReader.findInDictionary(key, true, null);
                  return true;
                }
                return false;
              }
            });
        if (tl.transTextHTML != null && tl.transTextHTML.contains("playSound("))
          wv.getSettings().setJavaScriptEnabled(true);
        wv.loadData(tl.transTextHTML, "text/html", "utf8");
        mBody.addView(v);
      }
    }
    mCoolReader.tintViewIcons(mDialogView);
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setView(mDialogView);
  }
}
