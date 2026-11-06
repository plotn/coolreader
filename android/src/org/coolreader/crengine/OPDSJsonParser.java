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

import java.net.URL;
import java.util.ArrayList;
import org.coolreader.utils.Utils;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Parser for OPDS 2.0 JSON feeds (application/opds+json).
 *
 * <p>Supports the common shape used by Open Library and Fulcrum: top-level "navigation" links, and
 * "publications" either at the root or inside "groups". Each publication may carry acquisition
 * links (EPUB/PDF) and cover images, which are converted into the existing {@link OPDSUtil.EntryInfo}
 * model used by the browser.
 */
public class OPDSJsonParser {
  public static class Feed {
    public OPDSUtil.DocInfo doc = new OPDSUtil.DocInfo();
    public ArrayList<OPDSUtil.EntryInfo> entries = new ArrayList<>();
  }

  /** Parses a JSON feed body. Relative hrefs are resolved against {@code baseUrl}. */
  public static Feed parse(String body, URL baseUrl) throws Exception {
    Feed feed = new Feed();
    JSONObject root = new JSONObject(body);
    fillDoc(feed.doc, root, baseUrl);
    addNavigation(feed, root, baseUrl);
    addPublications(feed, root, baseUrl);
    JSONArray groups = root.optJSONArray("groups");
    if (groups != null) {
      for (int i = 0; i < groups.length(); i++) {
        addPublications(feed, groups.optJSONObject(i), baseUrl);
      }
    }
    addNextPageEntry(feed);
    return feed;
  }


  /** Parses a single publication document (application/opds-publication+json). */
  public static OPDSUtil.EntryInfo parsePublication(String body, URL baseUrl) {
    try {
      return makeEntry(new JSONObject(body), baseUrl);
    } catch (Exception e) {
      return null;
    }
  }

  private static void addNextPageEntry(Feed feed) {
    if (feed.doc.nextLink == null || feed.doc.nextLink.href == null) return;
    OPDSUtil.EntryInfo entry = new OPDSUtil.EntryInfo();
    entry.link = feed.doc.nextLink;
    entry.links.add(feed.doc.nextLink);
    feed.entries.add(entry);
  }

  private static void fillDoc(OPDSUtil.DocInfo doc, JSONObject root, URL baseUrl) {
    JSONObject md = root.optJSONObject("metadata");
    if (md != null) doc.title = md.optString("title", null);
    JSONArray links = root.optJSONArray("links");
    if (links == null) return;
    for (int i = 0; i < links.length(); i++) {
      JSONObject l = links.optJSONObject(i);
      if (l == null) continue;
      OPDSUtil.LinkInfo link = makeLink(l, baseUrl);
      if (link == null) continue;
      String rel = link.rel != null ? link.rel : "";
      if (rel.contains("search")) doc.searchLink = link;
      else if (rel.contains("next")) doc.nextLink = link;
      else if (rel.equals("self")) doc.selfLink = link;
      else if (rel.contains("start")) doc.alternateLink = link;
    }
  }

  private static void addNavigation(Feed feed, JSONObject root, URL baseUrl) {
    JSONArray nav = root.optJSONArray("navigation");
    if (nav == null) return;
    for (int i = 0; i < nav.length(); i++) {
      JSONObject n = nav.optJSONObject(i);
      if (n == null) continue;
      OPDSUtil.LinkInfo link = makeLink(n, baseUrl);
      if (link == null || link.href == null) continue;
      OPDSUtil.EntryInfo entry = new OPDSUtil.EntryInfo();
      entry.title = link.title != null ? link.title : link.href;
      entry.link = link;
      entry.links.add(link);
      feed.entries.add(entry);
    }
  }

  private static void addPublications(Feed feed, JSONObject container, URL baseUrl) {
    if (container == null) return;
    JSONArray pubs = container.optJSONArray("publications");
    if (pubs == null) return;
    for (int i = 0; i < pubs.length(); i++) {
      JSONObject pub = pubs.optJSONObject(i);
      OPDSUtil.EntryInfo entry = makeEntry(pub, baseUrl);
      if (entry != null) feed.entries.add(entry);
    }
  }

  private static OPDSUtil.EntryInfo makeEntry(JSONObject pub, URL baseUrl) {
    if (pub == null) return null;
    JSONObject md = pub.optJSONObject("metadata");
    OPDSUtil.EntryInfo entry = new OPDSUtil.EntryInfo();
    entry.id = pub.optString("id", null);
    if (md != null) {
      entry.title = md.optString("title", "");
      entry.summary = cleanHtml(md.optString("description", ""));
      entry.content = md.optString("subtitle", "");
      String authors = joinStrings(md.opt("author"));
      if (authors != null) splitAuthors(authors, entry);
      String subjects = joinSubjects(md.opt("subject"));
      if (subjects != null) {
        for (String s : subjects.split(",")) {
          if (s.trim().length() > 0) entry.categories.add(s.trim());
        }
      }
    }
    JSONArray links = pub.optJSONArray("links");
    if (links != null) {
      for (int i = 0; i < links.length(); i++) {
        JSONObject l = links.optJSONObject(i);
        if (l == null) continue;
        OPDSUtil.LinkInfo link = makeLink(l, baseUrl);
        if (link != null && link.href != null) entry.links.add(link);
      }
    }
    JSONArray images = pub.optJSONArray("images");
    if (images != null) {
      JSONObject best = null;
      int bestWidth = -1;
      for (int i = 0; i < images.length(); i++) {
        JSONObject img = images.optJSONObject(i);
        if (img == null) continue;
        int w = img.optInt("width", 0);
        if (w >= bestWidth) {
          best = img;
          bestWidth = w;
        }
      }
      if (best != null) {
        OPDSUtil.LinkInfo cover =
            new OPDSUtil.LinkInfo(
                OPDSUtil.LinkInfo.convertHref(baseUrl, best.optString("href", null)),
                best.optString("type", "image/jpeg"),
                "http://opds-spec.org/cover",
                null);
        if (cover.href != null) entry.links.add(cover);
      }
    }
    if (entry.links.isEmpty()) return null;
    entry.link = entry.links.get(0);
    for (OPDSUtil.LinkInfo link : entry.links) {
      if (link.rel != null && link.rel.contains("acquisition")) {
        entry.link = link;
        break;
      }
    }
    return entry;
  }

  private static OPDSUtil.LinkInfo makeLink(JSONObject l, URL baseUrl) {
    if (l == null) return null;
    String href = l.optString("href", null);
    if (href == null) return null;
    String rel = relOf(l.opt("rel"));
    String type = l.optString("type", null);
    String title = l.optString("title", null);
    return new OPDSUtil.LinkInfo(
        OPDSUtil.LinkInfo.convertHref(baseUrl, href), type, rel, title);
  }

  private static String relOf(Object rel) {
    if (rel == null) return null;
    if (rel instanceof JSONArray) {
      JSONArray arr = (JSONArray) rel;
      return arr.length() > 0 ? arr.optString(0, null) : null;
    }
    return rel.toString();
  }

  private static String joinStrings(Object value) {
    if (value == null) return null;
    if (value instanceof JSONArray) {
      JSONArray arr = (JSONArray) value;
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < arr.length(); i++) {
        Object o = arr.opt(i);
        String s = nameOf(o);
        if (s == null || s.trim().length() == 0) continue;
        if (sb.length() > 0) sb.append(", ");
        sb.append(s.trim());
      }
      return sb.length() > 0 ? sb.toString() : null;
    }
    return nameOf(value);
  }

  private static String nameOf(Object o) {
    if (o == null) return null;
    if (o instanceof JSONObject) {
      JSONObject obj = (JSONObject) o;
      String name = obj.optString("name", null);
      return name != null ? name : obj.optString("title", null);
    }
    return o.toString();
  }

  private static String joinSubjects(Object value) {
    if (value == null) return null;
    if (value instanceof JSONArray) {
      return joinStrings(value);
    }
    return nameOf(value);
  }

  private static void splitAuthors(String authors, OPDSUtil.EntryInfo entry) {
    for (String a : authors.split(",")) {
      String name = a.trim();
      if (name.length() == 0) continue;
      OPDSUtil.AuthorInfo ai = new OPDSUtil.AuthorInfo();
      ai.name = name;
      entry.authors.add(ai);
    }
  }

  private static String cleanHtml(String s) {
    if (s == null || s.length() == 0) return "";
    return Utils.cleanupHtmlTags(s);
  }
}
