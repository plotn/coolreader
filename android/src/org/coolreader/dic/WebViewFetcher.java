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

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.json.JSONTokener;

/**
 * Fetches a HTML page with a hidden WebView.
 *
 * <p>Several dictionary sites (Reverso, Tureng) are protected by Cloudflare and answer HTTP 403
 * "Just a moment..." to plain HTTP clients (Jsoup, OkHttp, curl), because the challenge requires
 * JavaScript. A WebView is a real browser engine, so it executes the challenge and then the
 * requested page can be read back as HTML and parsed with Jsoup.
 *
 * <p>Must be called from a background thread: it blocks until the page is loaded (or the timeout
 * expires), while the WebView itself works on the GUI thread.
 */
public class WebViewFetcher {

  public static final Logger log = L.create("cr3dict_webview");

  private static final String USER_AGENT =
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

  private static final long POLL_INTERVAL = 1000;

  /**
   * Loads url in a hidden WebView and returns the page HTML.
   *
   * @param contentMarker text that must be present in the page to treat it as fully loaded (e.g.
   *     "translations-content"); once the challenge page is replaced by the real page the fetch
   *     stops immediately
   * @param timeoutMs maximum time to wait for the page
   */
  public static String fetchSync(
      BaseActivity activity, String url, String contentMarker, long timeoutMs) throws IOException {
    Fetcher fetcher = new Fetcher(activity, url, contentMarker, timeoutMs);
    fetcher.start();
    try {
      if (!fetcher.latch.await(timeoutMs + 5000, java.util.concurrent.TimeUnit.MILLISECONDS))
        throw new IOException("timeout");
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("interrupted");
    }
    if (fetcher.error != null && fetcher.html == null) throw new IOException(fetcher.error);
    if (fetcher.html == null) throw new IOException("no html received");
    return fetcher.html;
  }

  private static final class Fetcher {

    final BaseActivity activity;
    final String url;
    final String contentMarker;
    final long timeoutMs;
    final CountDownLatch latch = new CountDownLatch(1);
    final Handler handler = new Handler(Looper.getMainLooper());
    final AtomicBoolean done = new AtomicBoolean(false);
    final long startedAt = System.currentTimeMillis();

    volatile String html;
    volatile String error;

    WebView webView;
    int attempts;

    Fetcher(BaseActivity activity, String url, String contentMarker, long timeoutMs) {
      this.activity = activity;
      this.url = url;
      this.contentMarker = contentMarker;
      this.timeoutMs = timeoutMs;
    }

    void start() {
      handler.post(this::createWebView);
    }

    void createWebView() {
      if (done.get()) return;
      if (activity.isFinishing() || activity.isDestroyed()) {
        finish(null, "activity is finishing");
        return;
      }
      try {
        webView = new WebView(activity);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setUserAgentString(USER_AGENT);
        webView.setVisibility(View.INVISIBLE);
        ViewGroup root = activity.findViewById(android.R.id.content);
        if (root != null) root.addView(webView, new ViewGroup.LayoutParams(1, 1));
        webView.setWebViewClient(
            new WebViewClient() {
              @Override
              public void onPageFinished(WebView view, String finishedUrl) {
                handler.postDelayed(() -> poll(0), POLL_INTERVAL);
              }
            });
        webView.loadUrl(url);
        handler.postDelayed(this::onTimeout, timeoutMs);
      } catch (Exception e) {
        log.e("cannot create WebView", e);
        finish(null, "WebView error: " + e.getMessage());
      }
    }

    void poll(int attempt) {
      if (done.get() || webView == null) return;
      webView.evaluateJavascript(
          "(document.documentElement ? document.documentElement.outerHTML : '')",
          value -> {
            if (done.get()) return;
            String pageHtml = decodeJsString(value);
            if (pageHtml != null && pageHtml.length() > 0) {
              html = pageHtml;
              boolean challenge =
                  pageHtml.contains("Just a moment")
                      || pageHtml.contains("challenge-platform")
                      || pageHtml.contains("cf-mitigated");
              boolean hasContent = contentMarker == null || pageHtml.contains(contentMarker);
              if (hasContent) {
                finish(pageHtml, null);
                return;
              }
              // past the challenge but the expected markup is not
              // there yet: give the page some time to render
              if (!challenge && attempt >= 2) {
                finish(pageHtml, null);
                return;
              }
            }
            if (System.currentTimeMillis() - startedAt >= timeoutMs) {
              if (html != null) finish(html, null);
              else finish(null, "page did not load");
              return;
            }
            handler.postDelayed(() -> poll(attempt + 1), POLL_INTERVAL);
          });
    }

    void onTimeout() {
      if (done.get()) return;
      if (html != null) finish(html, null);
      else finish(null, "timeout");
    }

    void finish(String pageHtml, String err) {
      if (!done.compareAndSet(false, true)) return;
      html = pageHtml;
      error = err;
      log.d(
          "fetch finished, html="
              + (pageHtml == null ? "null" : pageHtml.length() + " chars")
              + ", error="
              + err);
      // cleanup must happen on the GUI thread
      handler.post(() -> {
        try {
          if (webView != null) {
            ViewGroup parent = (ViewGroup) webView.getParent();
            if (parent != null) parent.removeView(webView);
            webView.stopLoading();
            webView.destroy();
            webView = null;
          }
        } catch (Exception e) {
          log.e("error while destroying WebView", e);
        }
        latch.countDown();
      });
    }

    String decodeJsString(String value) {
      if (value == null || "null".equals(value)) return null;
      try {
        Object parsed = new JSONTokener(value).nextValue();
        if (parsed instanceof String) return (String) parsed;
      } catch (Exception e) {
        log.e("cannot decode JS result", e);
      }
      return null;
    }
  }
}
