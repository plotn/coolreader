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
import java.io.IOException;
import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.FlavourConstants;
import org.coolreader.utils.StrUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public class DeeplTranslate {

  public static int unauthCntDeepl = 0;
  public static boolean deeplAuthenticated = false;

  private static final MediaType JSON_MEDIA_TYPE =
      MediaType.parse("application/json; charset=utf-8");

  // keys of the free API end with ":fx"
  private static String deeplBaseUrl(String token) {
    if (StrUtils.getNonEmptyStr(token, false).endsWith(":fx"))
      return Dictionaries.DEEPL_DIC_ONLINE_FREE;
    return Dictionaries.DEEPL_DIC_ONLINE;
  }

  // DeepL no longer accepts auth_key as a query/form parameter, only the Authorization header
  private static Request.Builder deeplRequest(String token, String method) {
    return new Request.Builder()
        .url(deeplBaseUrl(token) + method)
        .header("Authorization", "DeepL-Auth-Key " + StrUtils.getNonEmptyStr(token, true));
  }

  public void deeplAuthThenTranslate(
      CoolReader cr,
      String s,
      boolean fullScreen,
      String langf,
      String lang,
      Dictionaries.DictInfo curDict,
      View view,
      CoolReader.DictionaryCallback dcb) {
    deeplAuthenticated = false;
    cr.readDeeplCloudSettings();
    Request request = deeplRequest(cr.deeplCloudSettings.deeplToken, "/usage").build();
    Call call = Dictionaries.client.newCall(request);
    call.enqueue(
        new okhttp3.Callback() {
          public void onResponse(Call call, Response response) throws IOException {
            String sBody = response.body().string();
            if ((response.code() == 403) || (response.code() == 456)) {
              String sErr = "";
              if (response.code() == 403) sErr = cr.getString(R.string.deepl_unauth);
              if (response.code() == 456) sErr = cr.getString(R.string.deepl_quoata);
              String finalSErr = sErr;
              BackgroundThread.instance()
                  .postBackground(() ->
                      BackgroundThread.instance()
                          .postGUI(
                              () -> {
                                if (dcb == null)
                                  cr.showDicToast(
                                      cr.getString(R.string.dict_err),
                                      finalSErr,
                                      DicToastView.IS_DEEPL,
                                      "",
                                      curDict,
                                      fullScreen);
                                else {
                                  if (dcb.showDicToast())
                                    cr.showDicToast(
                                        cr.getString(R.string.dict_err),
                                        finalSErr,
                                        DicToastView.IS_DEEPL,
                                        "",
                                        curDict,
                                        fullScreen);
                                  dcb.fail(null, finalSErr);
                                }
                              },
                              100));
              return;
            }
            if (response.code() != 200) {
              BackgroundThread.instance()
                  .postBackground(() ->
                      BackgroundThread.instance()
                          .postGUI(
                              () -> {
                                if (dcb == null)
                                  cr.showDicToast(
                                      cr.getString(R.string.dict_err),
                                      cr.getString(R.string.http_error) + " " + response.code(),
                                      DicToastView.IS_DEEPL,
                                      "",
                                      curDict,
                                      fullScreen);
                                else {
                                  if (dcb.showDicToast())
                                    cr.showDicToast(
                                        cr.getString(R.string.dict_err),
                                        cr.getString(R.string.http_error) + " " + response.code(),
                                        DicToastView.IS_DEEPL,
                                        "",
                                        curDict,
                                        fullScreen);
                                  dcb.fail(
                                      null,
                                      cr.getString(R.string.http_error) + " " + response.code());
                                }
                              },
                              100));
              return;
            }
            BackgroundThread.instance()
                .postBackground(() ->
                    BackgroundThread.instance()
                        .postGUI(
                            () -> {
                              deeplAuthenticated = true;
                              deeplTranslate(
                                  cr,
                                  s,
                                  fullScreen,
                                  deeplGetDefLangCode(langf, true),
                                  deeplGetDefLangCode(lang, true),
                                  curDict,
                                  view,
                                  dcb);
                            },
                            100));
          }

          public void onFailure(Call call, IOException e) {
            BackgroundThread.instance()
                .postBackground(() ->
                    BackgroundThread.instance()
                        .postGUI(
                            () -> {
                              if (dcb == null)
                                cr.showDicToast(
                                    cr.getString(R.string.dict_err),
                                    e.getMessage(),
                                    DicToastView.IS_DEEPL,
                                    "",
                                    curDict,
                                    fullScreen);
                              else {
                                if (dcb.showDicToast())
                                  cr.showDicToast(
                                      cr.getString(R.string.dict_err),
                                      e.getMessage(),
                                      DicToastView.IS_DEEPL,
                                      "",
                                      curDict,
                                      fullScreen);
                                dcb.fail(e, e.getMessage());
                              }
                            },
                            100));
          }
        });
  }

  public String deeplGetDefLangCode(String langCode, boolean isSrc) {
    if (isSrc) {
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("en-")) return "en";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("nl-")) return "nl";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("fr-")) return "fr";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("de-")) return "de";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("it-")) return "it";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("es-")) return "es";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("pt-")) return "pt";
    } else {
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().equalsIgnoreCase("en"))
        return "en-us";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("nl-")) return "nl";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("fr-")) return "fr";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("de-")) return "de";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("it-")) return "it";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().equalsIgnoreCase("pt"))
        return "pt-pt";
      if (StrUtils.getNonEmptyStr(langCode, true).toLowerCase().startsWith("es-")) return "es";
    }
    return StrUtils.getNonEmptyStr(langCode, true).toUpperCase();
  }

  public void deeplTranslate(
      CoolReader cr,
      String s,
      boolean fullScreen,
      String langf,
      String lang,
      Dictionaries.DictInfo curDict,
      View view,
      CoolReader.DictionaryCallback dcb) {
    if (!FlavourConstants.PREMIUM_FEATURES) {
      cr.showDicToast(
          cr.getString(R.string.dict_err),
          cr.getString(R.string.only_in_premium),
          DicToastView.IS_DEEPL,
          "",
          curDict,
          fullScreen);
      return;
    }
    if ((StrUtils.isEmptyStr(langf)) || (StrUtils.isEmptyStr(lang))) {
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
                              DicToastView.IS_DEEPL,
                              "",
                              curDict,
                              fullScreen),
                      100));
      return;
    }
    if ((!(lang.equalsIgnoreCase("DE")
        || lang.equalsIgnoreCase("EN-GB")
        || lang.equalsIgnoreCase("EN-US")
        || lang.equalsIgnoreCase("EN")
        || lang.equalsIgnoreCase("FR")
        || lang.equalsIgnoreCase("IT")
        || lang.equalsIgnoreCase("JA")
        || lang.equalsIgnoreCase("ES")
        || lang.equalsIgnoreCase("NL")
        || lang.equalsIgnoreCase("PL")
        || lang.equalsIgnoreCase("PT-PT")
        || lang.equalsIgnoreCase("PT-BR")
        || lang.equalsIgnoreCase("PT")
        || lang.equalsIgnoreCase("RU")
        || lang.equalsIgnoreCase("ZH")))) {
      BackgroundThread.instance()
          .postBackground(() ->
              BackgroundThread.instance()
                  .postGUI(
                      () ->
                          cr.showDicToast(
                              cr.getString(R.string.dict_err),
                              cr.getString(R.string.translate_lang_not_found)
                                  + ": ["
                                  + langf
                                  + "] -> ["
                                  + lang
                                  + "]",
                              DicToastView.IS_DEEPL,
                              "",
                              curDict,
                              fullScreen),
                      100));
      return;
    }
    String jsonBody;
    try {
      JSONObject jso = new JSONObject();
      jso.put("text", new JSONArray().put(s));
      jso.put("target_lang", lang.toUpperCase());
      jsonBody = jso.toString();
    } catch (Exception e) {
      cr.showDicToast(
          cr.getString(R.string.dict_err),
          e.getMessage(),
          DicToastView.IS_DEEPL,
          "",
          curDict,
          fullScreen);
      return;
    }
    Request request =
        deeplRequest(cr.deeplCloudSettings.deeplToken, "/translate")
            .post(RequestBody.create(JSON_MEDIA_TYPE, jsonBody))
            .build();
    Call call = Dictionaries.client.newCall(request);
    call.enqueue(
        new okhttp3.Callback() {
          public void onResponse(Call call, Response response) throws IOException {
            String sBody = response.body().string();
            if ((response.code() == 403) || (response.code() == 456)) {
              String sErr = "";
              if (response.code() == 403) sErr = cr.getString(R.string.deepl_unauth);
              if (response.code() == 456) sErr = cr.getString(R.string.deepl_quoata);
              String finalSErr = sErr;
              BackgroundThread.instance()
                  .postBackground(() ->
                      BackgroundThread.instance()
                          .postGUI(
                              () -> {
                                if (dcb == null)
                                  cr.showDicToast(
                                      cr.getString(R.string.dict_err),
                                      finalSErr,
                                      DicToastView.IS_DEEPL,
                                      "",
                                      curDict,
                                      fullScreen);
                                else {
                                  if (dcb.showDicToast())
                                    cr.showDicToast(
                                        cr.getString(R.string.dict_err),
                                        finalSErr,
                                        DicToastView.IS_DEEPL,
                                        "",
                                        curDict,
                                        fullScreen);
                                  dcb.fail(null, finalSErr);
                                }
                              },
                              100));
              deeplAuthenticated = false;
              return;
            }
            if (response.code() != 200) {
              BackgroundThread.instance()
                  .postBackground(() ->
                      BackgroundThread.instance()
                          .postGUI(
                              () -> {
                                if (dcb == null)
                                  cr.showDicToast(
                                      cr.getString(R.string.dict_err),
                                      cr.getString(R.string.http_error) + " " + response.code(),
                                      DicToastView.IS_DEEPL,
                                      "",
                                      curDict,
                                      fullScreen);
                                else {
                                  if (dcb.showDicToast())
                                    cr.showDicToast(
                                        cr.getString(R.string.dict_err),
                                        cr.getString(R.string.http_error) + " " + response.code(),
                                        DicToastView.IS_DEEPL,
                                        "",
                                        curDict,
                                        fullScreen);
                                  dcb.fail(
                                      null,
                                      cr.getString(R.string.http_error) + " " + response.code());
                                }
                              },
                              100));
              deeplAuthenticated = false;
              return;
            }
            BackgroundThread.instance()
                .postBackground(() ->
                    BackgroundThread.instance()
                        .postGUI(
                            () -> {
                              try {
                                JSONObject jso = new JSONObject(sBody);
                                if (jso.has("translations")) {
                                  String sDic = "";
                                  JSONArray jsoT = jso.getJSONArray("translations");
                                  if (jsoT.length() > 0) {
                                    if (jsoT.getJSONObject(0).has("detected_source_language"))
                                      sDic =
                                          "Deepl.com, "
                                              + cr.getString(R.string.translated_from)
                                              + " "
                                              + jsoT.getJSONObject(0)
                                                  .getString("detected_source_language");
                                    if (jsoT.getJSONObject(0).has("text")) {
                                      String sTrans = jsoT.getJSONObject(0).getString("text");
                                      if (StrUtils.isEmptyStr(sTrans))
                                        sTrans = cr.getString(R.string.not_found);
                                      if (dcb == null) {
                                        cr.showDicToast(
                                            s,
                                            sTrans,
                                            Toast.LENGTH_LONG,
                                            view,
                                            DicToastView.IS_DEEPL,
                                            sDic,
                                            curDict,
                                            fullScreen);
                                        if (!sTrans.equals(cr.getString(R.string.not_found)))
                                          Dictionaries.saveToDicSearchHistory(
                                              cr, s, sTrans, curDict, "");
                                      } else {
                                        dcb.done(sTrans, "");
                                        if (dcb.showDicToast()) {
                                          cr.showDicToast(
                                              s,
                                              sTrans,
                                              Toast.LENGTH_LONG,
                                              view,
                                              DicToastView.IS_DEEPL,
                                              sDic,
                                              curDict,
                                              fullScreen);
                                        }
                                        if (dcb.saveToHist()) {
                                          if (!sTrans.equals(cr.getString(R.string.not_found)))
                                            Dictionaries.saveToDicSearchHistory(
                                                cr, s, sTrans, curDict, "");
                                        }
                                      }
                                    } else {
                                      boolean bShowToast = dcb == null;
                                      if (!bShowToast) bShowToast = dcb.showDicToast();
                                      if (bShowToast) {
                                        cr.showDicToast(
                                            s,
                                            sBody,
                                            DicToastView.IS_DEEPL,
                                            "",
                                            curDict,
                                            fullScreen);
                                      } else dcb.fail(null, sBody);
                                    }
                                  } else {
                                    boolean bShowToast = dcb == null;
                                    if (!bShowToast) bShowToast = dcb.showDicToast();
                                    if (bShowToast) {
                                      cr.showDicToast(
                                          s, sBody, DicToastView.IS_DEEPL, "", curDict, fullScreen);
                                    } else dcb.fail(null, sBody);
                                  }
                                } else {
                                  boolean bShowToast = dcb == null;
                                  if (!bShowToast) bShowToast = dcb.showDicToast();
                                  if (bShowToast) {
                                    cr.showDicToast(
                                        s, sBody, DicToastView.IS_DEEPL, "", curDict, fullScreen);
                                  } else dcb.fail(null, sBody);
                                }
                              } catch (Exception e) {
                                boolean bShowToast = dcb == null;
                                if (!bShowToast) bShowToast = dcb.showDicToast();
                                if (bShowToast) {
                                  cr.showDicToast(
                                      s, sBody, DicToastView.IS_DEEPL, "", curDict, fullScreen);
                                } else dcb.fail(e, e.getMessage());
                              }
                            },
                            100));
          }

          public void onFailure(Call call, IOException e) {
            deeplAuthenticated = false;
            if (unauthCntDeepl == 0) {
              unauthCntDeepl++;
              deeplAuthThenTranslate(cr, s, fullScreen, langf, lang, curDict, view, dcb);
            } else {
              if (dcb == null)
                BackgroundThread.instance()
                    .postBackground(() ->
                        BackgroundThread.instance()
                            .postGUI(() ->
                                cr.showDicToast(
                                    cr.getString(R.string.dict_err),
                                    e.getMessage(),
                                    DicToastView.IS_DEEPL,
                                    "",
                                    curDict,
                                    fullScreen)));
              else {
                dcb.fail(e, e.getMessage());
                if (dcb.showDicToast())
                  BackgroundThread.instance()
                      .postBackground(() ->
                          BackgroundThread.instance()
                              .postGUI(() ->
                                  cr.showDicToast(
                                      cr.getString(R.string.dict_err),
                                      e.getMessage(),
                                      DicToastView.IS_DEEPL,
                                      "",
                                      curDict,
                                      fullScreen)));
              }
              unauthCntDeepl = 0;
            }
          }
        });
  }
}
