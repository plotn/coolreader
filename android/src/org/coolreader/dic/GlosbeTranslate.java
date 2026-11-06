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
import okhttp3.HttpUrl;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.FlavourConstants;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.dic.struct.DicStruct;
import org.coolreader.dic.struct.DictEntry;
import org.coolreader.dic.struct.ExampleLine;
import org.coolreader.dic.struct.Lemma;
import org.coolreader.dic.struct.TranslLine;
import org.coolreader.utils.StrUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class GlosbeTranslate {

  public static final Logger log = L.create("cr3dict_glosbe");

  public static HttpUrl.Builder getSearchUrl(String query, String src, String dst) {
    HttpUrl.Builder urlBuilder =
        HttpUrl.parse(
                Dictionaries.GLOSBE_ONLINE.replace("{src_lang}", src).replace("{dst_lang}", dst))
            .newBuilder()
            .addEncodedPathSegment(query);
    return urlBuilder;
  }

  public String glosbeGetDefLangCode(String langCode) {
    String lc = StrUtils.getNonEmptyStr(langCode, true).toLowerCase();
    if (lc.length() > 2) return lc.substring(0, 2);
    return lc;
  }

  public void glosbeTranslate(
      CoolReader cr,
      String s,
      boolean fullScreen,
      String langf,
      String lang,
      Dictionaries.DictInfo curDict,
      View view,
      Dictionaries.LangListCallback llc,
      CoolReader.DictionaryCallback dcb) {
    if (llc == null) {
      if (!FlavourConstants.PREMIUM_FEATURES) {
        cr.showDicToast(
            cr.getString(R.string.dict_err),
            cr.getString(R.string.only_in_premium),
            DicToastView.IS_GLOSBE,
            "",
            curDict,
            fullScreen);
        return;
      }
      if ((StrUtils.isEmptyStr(lang)) || (StrUtils.isEmptyStr(langf))) {
        BackgroundThread.instance()
            .postBackground(() ->
                BackgroundThread.instance()
                    .postGUI(
                        () ->
                            cr.showDicToast(
                                cr.getString(R.string.dict_err),
                                cr.getString(R.string.translate_lang_not_set)
                                    + ": ["
                                    + langf
                                    + "] -> ["
                                    + lang
                                    + "]",
                                DicToastView.IS_GLOSBE,
                                "",
                                curDict,
                                fullScreen),
                        100));
        return;
      }
    }
    HttpUrl.Builder urlBuilder = getSearchUrl(s, langf, lang);
    BackgroundThread.instance()
        .postBackground(() -> {
          try {
            if (llc == null) {
              // Glosbe answers 403 to the jsoup default (desktop browser-like) user agent
              Document doc =
                  Jsoup.connect(urlBuilder.toString())
                      .userAgent(Dictionaries.APP_USER_AGENT)
                      .timeout(10000)
                      .get();

              DicStruct dsl = new DicStruct();
              dsl.srcText = s;

              // one section per source phrase (lemma): phrase summary header + list of
              // translations;
              // fallback to the whole page if markup changes again
              Elements phraseTs = doc.select("section:has(> div.phrase__translation__summary)");
              if (phraseTs.isEmpty()) phraseTs = new Elements(doc.body());

              for (Element phraseT : phraseTs) {
                Lemma le = new Lemma();
                for (Element li : phraseT.select("li[data-element=translation]")) {
                  String deText =
                      StrUtils.getNonEmptyStr(
                          li.select("h3.translation__item__pharse").text(), true);
                  // grammar info: noun, masculine...
                  String deType = "";
                  for (Element span : li.select("span.text-xxs > span")) {
                    String t = StrUtils.getNonEmptyStr(span.text(), true);
                    if (!StrUtils.isEmptyStr(t)) deType = deType.isEmpty() ? t : deType + ", " + t;
                  }
                  if (!StrUtils.isEmptyStr(deText)) {
                    DictEntry de = new DictEntry();
                    de.dictLinkText = deText;
                    de.tagType = deType;
                    le.dictEntries.add(de);
                  }
                  TranslLine lastTL = null;
                  for (Element p : li.select("p.translation__definition")) {
                    String def = StrUtils.getNonEmptyStr(p.text().replace("[..]", ""), true);
                    if (StrUtils.isEmptyStr(def)) continue;
                    TranslLine tl = new TranslLine();
                    tl.transText = StrUtils.isEmptyStr(deText) ? def : deText + ": " + def;
                    lastTL = tl;
                    le.translLines.add(tl);
                  }
                  Elements divExs = li.select("div.translation__example");
                  if ((lastTL == null) && (!divExs.isEmpty()) && (!StrUtils.isEmptyStr(deText))) {
                    // no definition - attach examples to the translation itself
                    lastTL = new TranslLine();
                    lastTL.transText = deText;
                    le.translLines.add(lastTL);
                  }
                  if (lastTL != null) {
                    for (Element divEx : divExs) {
                      // two paragraphs: source sentence and its translation
                      StringBuilder ex = new StringBuilder();
                      for (Element p : divEx.select("p")) {
                        String t = StrUtils.getNonEmptyStr(p.text(), true);
                        if (t.isEmpty()) continue;
                        if (ex.length() > 0) ex.append(" — ");
                        ex.append(t);
                      }
                      if (ex.length() > 0) lastTL.exampleLines.add(new ExampleLine(ex.toString()));
                    }
                  }
                }
                // less frequent translations: just a list of words
                StringBuilder lessFreq = new StringBuilder();
                for (Element li :
                    phraseT.select("ul[id^=less-frequent-translations-container] ul li")) {
                  String t = StrUtils.getNonEmptyStr(li.text(), true);
                  if (t.isEmpty()) continue;
                  if (lessFreq.length() > 0) lessFreq.append(", ");
                  lessFreq.append(t);
                }
                if (lessFreq.length() > 0) {
                  TranslLine tl = new TranslLine();
                  tl.transText = lessFreq.toString();
                  le.translLines.add(tl);
                }
                if ((le.translLines.size() > 0) || (le.dictEntries.size() > 0)) dsl.lemmas.add(le);
              }
              // sentence examples (translation memory) - in the current markup they are loaded by a
              // script,
              // so usually there is nothing here; left for the case when they are in the page
              Elements examples = doc.select("div#examples");
              for (Element example : examples) {
                Elements exLs = example.select("div[class~=w-1.*pr-2.*]");
                for (Element exL : exLs) {
                  dsl.elementsL.add(StrUtils.getNonEmptyStr(exL.text(), true));
                }
                Elements exRs = example.select("div[class~=w-1.*pl-2.*]");
                for (Element exR : exRs) {
                  dsl.elementsR.add(StrUtils.getNonEmptyStr(exR.text(), true));
                }
              }

              final String sTitle = cr.getString(R.string.not_found);
              BackgroundThread.instance()
                  .postBackground(() ->
                      BackgroundThread.instance()
                          .postGUI(
                              () -> {
                                if (dcb == null) {
                                  if (dsl.getCount() == 0) {
                                    cr.showDicToast(
                                        s,
                                        sTitle,
                                        DicToastView.IS_GLOSBE,
                                        urlBuilder.build().url().toString(),
                                        curDict,
                                        fullScreen);
                                  } else {
                                    Dictionaries.saveToDicSearchHistory(
                                        cr, s, dsl.getFirstTranslation(), curDict, dsl);
                                    cr.showDicToastExt(
                                        s,
                                        sTitle,
                                        DicToastView.IS_GLOSBE,
                                        urlBuilder.build().url().toString(),
                                        curDict,
                                        dsl,
                                        fullScreen);
                                  }
                                } else {
                                  dcb.done(
                                      dsl.getFirstTranslation(),
                                      Dictionaries.dslStructToString(dsl));
                                  if (dcb.showDicToast()) {
                                    if (dsl.getCount() == 0) {
                                      cr.showDicToast(
                                          s,
                                          sTitle,
                                          DicToastView.IS_GLOSBE,
                                          urlBuilder.build().url().toString(),
                                          curDict,
                                          fullScreen);
                                    } else {
                                      cr.showDicToastExt(
                                          s,
                                          sTitle,
                                          DicToastView.IS_GLOSBE,
                                          urlBuilder.build().url().toString(),
                                          curDict,
                                          dsl,
                                          fullScreen);
                                    }
                                  }
                                  if (dcb.saveToHist())
                                    if (dsl.getCount() == 0) {
                                      Dictionaries.saveToDicSearchHistory(
                                          cr, s, dsl.getFirstTranslation(), curDict, dsl);
                                    }
                                }
                              },
                              100));
            } else {
              BackgroundThread.instance()
                  .postBackground(() ->
                      BackgroundThread.instance()
                          .postGUI(
                              () -> {
                                cr.showDicToast(
                                    cr.getString(R.string.dict_err),
                                    cr.getString(R.string.not_implemented),
                                    DicToastView.IS_GLOSBE,
                                    "",
                                    curDict,
                                    fullScreen);
                              },
                              100));
            }
          } catch (Exception e) {
            BackgroundThread.instance()
                .postBackground(() ->
                    BackgroundThread.instance()
                        .postGUI(
                            () -> {
                              log.e(
                                  cr.getString(R.string.error)
                                      + ": "
                                      + e.getClass().getSimpleName()
                                      + " "
                                      + e.getMessage());
                              cr.showDicToast(
                                  cr.getString(R.string.dict_err),
                                  cr.getString(R.string.error)
                                      + ": "
                                      + e.getClass().getSimpleName()
                                      + " "
                                      + e.getMessage(),
                                  DicToastView.IS_GLOSBE,
                                  "",
                                  curDict,
                                  fullScreen);
                            },
                            100));
          }
        });
  }
}
