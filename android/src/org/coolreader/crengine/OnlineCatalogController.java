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

import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.plugins.AuthenticationCallback;
import org.coolreader.plugins.BookInfoCallback;
import org.coolreader.plugins.FileInfoCallback;
import org.coolreader.plugins.OnlineStoreBookInfo;
import org.coolreader.plugins.OnlineStoreWrapper;

/**
 * Online store catalogs: opening plugin directories (with login when needed), the plugin book-info
 * dialog and plugin folder title translation.
 *
 * <p>Phase F2a of the refactoring; FileBrowser keeps the catalog wiring and calls this controller
 * for the plugin dialogs/requests.
 */
public class OnlineCatalogController {

  private static final Logger log = L.create("cr");

  private final FileBrowser fb;
  private final CoolReader cr;

  public OnlineCatalogController(FileBrowser fb, CoolReader cr) {
    this.fb = fb;
    this.cr = cr;
  }

  private void openPluginDirectory(OnlineStoreWrapper plugin, FileInfo dir) {
    fb.progress.show();
    plugin.openDirectory(
        dir,
        new FileInfoCallback() {
          @Override
          public void onFileInfoReady(FileInfo fileInfo) {
            fb.progress.hide();
            fb.showDirectoryInternal(fileInfo, null);
          }

          @Override
          public void onError(int errorCode, String description) {
            fb.progress.hide();
            cr.showToast("Cannot read from server");
          }
        });
  }

  private void openPluginDirectoryWithLoginDialog(
      final OnlineStoreWrapper plugin, final FileInfo dir) {
    OnlineStoreLoginDialog dlg =
        new OnlineStoreLoginDialog(cr, plugin, () -> openPluginDirectory(plugin, dir));
    dlg.show();
  }

  public void showOnlineStoreDirectory(final FileInfo dir) {
    log.v("showOnlineStoreDirectory(" + dir.pathname + ")");
    final OnlineStoreWrapper plugin = fb.getPlugin(dir);
    if (plugin != null) {
      if (dir.fileCount() > 0 || dir.dirCount() > 0) {
        fb.showDirectoryInternal(dir, null);
        return;
      }
      String path = dir.getOnlineCatalogPluginPath();
      String id = dir.getOnlineCatalogPluginId();
      if ("my".equals(path)) {
        String login = plugin.getLogin();
        String password = plugin.getPassword();
        if (login != null && password != null) {
          fb.progress.show();
          plugin.authenticate(
              login,
              password,
              new AuthenticationCallback() {
                @Override
                public void onError(int errorCode, String errorMessage) {
                  // ignore error
                  fb.progress.hide();
                  openPluginDirectoryWithLoginDialog(plugin, dir);
                }

                @Override
                public void onSuccess() {
                  fb.progress.hide();
                  openPluginDirectory(plugin, dir);
                }
              });
          return;
        } else {
          openPluginDirectoryWithLoginDialog(plugin, dir);
        }
      }
      if ("genres".equals(path)
          || "popular".equals(path)
          || "new".equals(path)
          || (path.startsWith("genre=") && id != null)
          || (path.startsWith("authors=") && id != null)
          || (path.startsWith("author=") && id != null)) {
        openPluginDirectory(plugin, dir);
      }
    }
  }

  public String translateOnlineStorePluginItem(FileInfo item) {
    String path = item.getOnlineCatalogPluginPath();
    int resourceId = 0;
    if ("genres".equals(path)) resourceId = R.string.online_store_genres;
    else if ("authors".equals(path)) resourceId = R.string.online_store_authors;
    else if ("my".equals(path)) resourceId = R.string.online_store_my;
    else if ("popular".equals(path)) resourceId = R.string.online_store_popular;
    else if ("new".equals(path)) resourceId = R.string.online_store_new;
    if (resourceId != 0) return cr.getString(resourceId);
    return item.getFilename();
  }

  public void showOnlineCatalogBookDialog(final FileInfo book) {
    OnlineStoreWrapper plugin = fb.getPlugin(book);
    if (plugin == null) {
      cr.showToast("cannot find plugin");
      return;
    }
    String bookId = book.getOnlineCatalogPluginId();
    fb.progress.show();
    plugin.loadBookInfo(
        bookId,
        new BookInfoCallback() {
          @Override
          public void onError(int errorCode, String errorMessage) {
            fb.progress.hide();
            cr.showToast("Error while loading book info");
          }

          @Override
          public void onBookInfoReady(OnlineStoreBookInfo bookInfo) {
            fb.progress.hide();
            OnlineStoreBookInfoDialog dlg = new OnlineStoreBookInfoDialog(cr, bookInfo, book);
            dlg.show();
          }
        });
  }
}
