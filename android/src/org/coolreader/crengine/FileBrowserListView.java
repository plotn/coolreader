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

import android.view.*;
import android.widget.*;
import java.io.File;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.cloud.litres.LitresSearchParams;
import org.coolreader.plugins.*;
import org.coolreader.utils.FileUtils;
import org.coolreader.utils.StrUtils;

/**
 * File browser list view: long-click behavior, scroll position cache, context menu inflation and
 * key handling.
 *
 * <p>Phase F3b of the refactoring; extracted from FileBrowser and holds a browser reference.
 */
public class FileBrowserListView extends BaseListView {

  private static final Logger log = L.create("cr");

  private final FileBrowser fb;
  private final CoolReader mActivity;

  public FileBrowserListView(FileBrowser fb) {
    super(fb.getContext(), true);
    this.fb = fb;
    this.mActivity = fb.mActivity;
    setLongClickable(true);
    // registerForContextMenu(this);
    // final FileBrowser _this = this;
    setFocusable(true);
    setFocusableInTouchMode(true);
    requestFocus();

    setOnItemLongClickListener((arg0, arg1, position, id) -> {
      log.d("onItemLongClick(" + position + ")");
      // return super.performItemClick(view, position, id);
      FileInfo item = (FileInfo) getAdapter().getItem(position);
      if (item == null) return false;
      // need to scan book properies if they're absent
      try {
        if (StrUtils.isEmptyStr(item.getAuthors()))
          item =
              FileUtils.getFileProps(
                  item,
                  new File(item.getBasePath()),
                  new FileInfo(new File(item.getBasePath())),
                  true);
        if (StrUtils.isEmptyStr(item.getAuthors())) Services.getEngine().scanBookProperties(item);
      } catch (Exception e) {
        // do nothing
      }
      // \
      if (fb.currDirectory != null)
        if (!StrUtils.isEmptyStr(fb.currDirectory.pathname)) {
          if (mActivity.mCurrentFrame == mActivity.mBrowserFrame) {
            fb.mListPosCache.put(fb.currDirectory.pathname, position);
            // log.i("scroll fb.mListPosCache.put("+ fb.currDirectory.pathname +", "+ position
            // +");");
          }
        }
      fb.selectedItem = item;

      int longAction =
          mActivity.settings().getInt(Settings.PROP_APP_FILE_BROWSER_LONGTAP_ACTION, 1);
      boolean bookInfoDialogEnabled = true; // TODO: it's for debug
      if (!item.isDirectory
          && !item.isOPDSBook()
          && bookInfoDialogEnabled
          && !item.isOnlineCatalogPluginDir()
          && !item.isCloudBook()
          && !item.isLitresSpecialDir()) {
        if (longAction == 0) {
          FileInfo finalItem = item;
          Services.getHistory()
              .getOrCreateBookInfo(
                  mActivity.getDB(),
                  item,
                  bookInfo -> {
                    BookInfo bi = new BookInfo(finalItem);
                    doBookInfoClick(bi);
                  });
          return true;
        }
        if (longAction == 1) {
          ignoreActionSetting = true;
          performItemClick(arg1, position, id);
          return true;
        }
        if (longAction == 2) {
          mActivity.editBookInfo(fb.currDirectory, item);
          return true;
        }
      }
      try {
        showContextMenu();
      } catch (Exception e) {
        mActivity.showToast("Cannot show menu...");
      }
      return true;
    });
    setOnScrollListener(
        new OnScrollListener() {

          private int oldTop;
          private int oldFirstVisibleItem;

          @Override
          public void onScrollStateChanged(AbsListView view, int scrollState) {
            //	if (onScrollListener != null) {
            //		onScrollListener.onScrollStateChanged(view, scrollState);
            //	}
          }

          @Override
          public void onScroll(
              AbsListView view, int firstVisibleItem, int visibleItemCount, int totalItemCount) {
            //	if (onScrollListener != null) {
            //		onScrollListener.onScroll(view, firstVisibleItem, visibleItemCount, totalItemCount);
            //	}

            //	if (onDetectScrollListener != null) {
            //		onDetectedListScroll(view, firstVisibleItem);
            //	}
            if (fb.currDirectory != null)
              if (!StrUtils.isEmptyStr(fb.currDirectory.pathname)) {
                if (mActivity.mCurrentFrame == mActivity.mBrowserFrame) {
                  // int i = firstVisibleItem + (visibleItemCount / 3);
                  int i = firstVisibleItem;
                  fb.mListPosCache.put("##visibleItemCount##", visibleItemCount);
                  fb.mListPosCache.put(fb.currDirectory.pathname, i);
                  // log.i("scroll fb.mListPosCache.put("+ fb.currDirectory.pathname + ", "+ i
                  // +");");
                }
              }
          }

          private void onDetectedListScroll(AbsListView absListView, int firstVisibleItem) {
            View view = absListView.getChildAt(0);
            int top = (view == null) ? 0 : view.getTop();

            //	if (firstVisibleItem == oldFirstVisibleItem) {
            //		if (top > oldTop) {
            //			onDetectScrollListener.onUpScrolling();
            //		} else if (top < oldTop) {
            //			onDetectScrollListener.onDownScrolling();
            //		}
            //	} else {
            //		if (firstVisibleItem < oldFirstVisibleItem) {
            //			onDetectScrollListener.onUpScrolling();
            //		} else {
            //			onDetectScrollListener.onDownScrolling();
            //		}
            //	}

            oldTop = top;
            oldFirstVisibleItem = firstVisibleItem;
          }
        });
    setChoiceMode(CHOICE_MODE_SINGLE);
  }

  @Override
  public void createContextMenu(ContextMenu menu) {
    log.d("createContextMenu()");
    menu.clear();
    MenuInflater inflater = mActivity.getMenuInflater();
    if (fb.isRecentDir()) {
      // highly experimental - for SergeyTSA
      // inflater.inflate(R.menu.cr3_file_browser_file_context_menu, menu);
      // menu.setHeaderTitle(mActivity.getString(R.string.context_menu_title_book));
      inflater.inflate(R.menu.cr3_file_browser_recent_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_title_recent_book));
    } else if (fb.currDirectory.isOPDSRoot()) {
      inflater.inflate(R.menu.cr3_file_browser_opds_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.menu_title_catalog));
    } else if (fb.selectedItem != null && fb.selectedItem.isOPDSDir()) {
      inflater.inflate(R.menu.cr3_file_browser_opds_dir_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.menu_title_catalog));
    } else if (fb.selectedItem != null && fb.selectedItem.isOPDSBook()) {
      inflater.inflate(R.menu.cr3_file_browser_opds_book_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.menu_title_catalog));
    } else if ((fb.selectedItem != null)
        && (fb.selectedItem.pathname.startsWith("@"))
        && (fb.selectedItem.pathname.contains("Group:"))) {
      inflater.inflate(R.menu.cr3_file_browser_group_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_title_folder));
    } else if (fb.selectedItem != null
        && (fb.selectedItem.isBooksByAuthorRoot()
            || fb.selectedItem.isBooksByAuthorDir()
            || fb.selectedItem.isBooksByCalibreAuthorDir())) {
      inflater.inflate(R.menu.cr3_file_browser_author_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_author_folder));
    } else if (fb.selectedItem != null
        && (fb.selectedItem.isBooksBySeriesRoot() || fb.selectedItem.isBooksBySeriesDir())) {
      inflater.inflate(R.menu.cr3_file_browser_series_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_series_folder));
    } else if (fb.selectedItem != null
        && (fb.selectedItem.isBooksByGenreRoot() || fb.selectedItem.isBooksByGenreDir())) {
      inflater.inflate(R.menu.cr3_file_browser_categ_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_genres_folder));
    } else if (fb.selectedItem != null
        && (fb.selectedItem.isBooksByTagRoot() || fb.selectedItem.isBooksByTagDir())) {
      inflater.inflate(R.menu.cr3_file_browser_categ_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_tags_folder));
    } else if (fb.selectedItem != null
        && (fb.selectedItem.isBooksByBookdateRoot() || fb.selectedItem.isBooksByBookdateDir())) {
      inflater.inflate(R.menu.cr3_file_browser_categ_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_bookdate_folder));
    } else if (fb.selectedItem != null
        && (fb.selectedItem.isBooksByDocdateRoot() || fb.selectedItem.isBooksByDocdateDir())) {
      inflater.inflate(R.menu.cr3_file_browser_categ_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_docdate_folder));
    } else if (fb.selectedItem != null
        && (fb.selectedItem.isBooksByPublyearRoot() || fb.selectedItem.isBooksByPublyearDir())) {
      inflater.inflate(R.menu.cr3_file_browser_categ_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_publyear_folder));
    } else if (fb.selectedItem != null
        && (fb.selectedItem.isBooksByFiledateRoot() || fb.selectedItem.isBooksByFiledateDir())) {
      inflater.inflate(R.menu.cr3_file_browser_categ_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_filedate_folder));
    } else if (fb.selectedItem != null && (fb.selectedItem.isBooksByRatingRoot())) {
      inflater.inflate(R.menu.cr3_file_browser_categ_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_rating_folder));
    } else if (fb.selectedItem != null
        && (fb.selectedItem.isBooksByStateFinishedRoot()
            || fb.selectedItem.isBooksByStateReadingRoot()
            || fb.selectedItem.isBooksByStateToReadRoot())) {
      inflater.inflate(R.menu.cr3_file_browser_categ_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_state_folder));
    } else if (fb.selectedItem != null
        && fb.selectedItem.isDirectory
        && !fb.selectedItem.isOPDSDir()) {
      inflater.inflate(R.menu.cr3_file_browser_file_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_title_folder));
    } else if (fb.selectedItem != null
        && !fb.selectedItem.isDirectory
        && !fb.selectedItem.isOPDSDir()
        && !fb.selectedItem.isOPDSBook()) {
      inflater.inflate(R.menu.cr3_file_browser_file_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_title_book));
    } else if (fb.selectedItem != null && fb.selectedItem.isDirectory) {
      inflater.inflate(R.menu.cr3_file_browser_folder_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_title_book));
    } else {
      inflater.inflate(R.menu.cr3_file_browser_context_menu, menu);
      menu.setHeaderTitle(mActivity.getString(R.string.context_menu_title_book));
    }

    for (int i = 0; i < menu.size(); i++) {
      MenuItem menuItem = menu.getItem(i);
      if (fb.selectedItem != null
          && fb.selectedItem.isDirectory
          && fb.selectedItem.isSpecialDir()) {
        if (menuItem.getItemId() == R.id.folder_delete
            || menuItem.getItemId() == R.id.folder_to_favorites) {
          menuItem.setVisible(false);
        }
      }
      menu.getItem(i)
          .setOnMenuItemClickListener(item -> {
            fb.onContextItemSelected(item);
            return true;
          });
    }
  }

  boolean ignoreActionSetting = false;

  public void doBookInfoClick(BookInfo bi) {
    mActivity.showBookInfo(bi, BookInfoDialog.BOOK_INFO, fb.currDirectoryFiltered, null);
  }

  @Override
  public boolean performItemClick(View view, int position, long id) {
    log.d("performItemClick(" + position + ")");
    boolean ignoreActionSettingOnce = ignoreActionSetting;
    ignoreActionSetting = false;
    // return super.performItemClick(view, position, id);
    FileInfo item = (FileInfo) getAdapter().getItem(position);
    if (item == null) return false;
    if ("opds_next_page".equals(item.tag)) {
      FileInfo nextDir = new FileInfo();
      nextDir.pathname = item.pathname;
      nextDir.isDirectory = true;
      nextDir.title = item.getFilename();
      nextDir.setFilename(item.getFilename());
      nextDir.parent = fb.currDirectory;
      fb.showOPDSDir(nextDir, null, "");
      return true;
    }
    if (fb.currDirectory != null)
      if (!StrUtils.isEmptyStr(fb.currDirectory.pathname)) {
        if (mActivity.mCurrentFrame == mActivity.mBrowserFrame) {
          fb.mListPosCache.put(fb.currDirectory.pathname, position);
          // log.i("scroll fb.mListPosCache.put("+ fb.currDirectory.pathname +", "+ position +");");
        }
      }
    if (item.isLitresSpecialDir()) {
      if (item.isLitresPagination()) fb.showDirectory(item.parent, null, "", item.lsp, -1);
      if (item.isBooksByLitresGenreGroupDir()) fb.showDirectory(item, null, "", null, -1);
      if (item.isBooksByLitresCollectionDir()) fb.showDirectory(item, null, "", null, -1);
      if (item.isBooksByLitresSequenceDir()) fb.showDirectory(item, null, "", null, -1);
      if (item.isBooksByLitresGenreDir()) {
        int genreId = Integer.parseInt(item.pathname.replace(FileInfo.LITRES_GENRE_PREFIX, ""));
        LitresSearchParams lsp =
            new LitresSearchParams(
                LitresSearchParams.SEARCH_TYPE_ARTS_BY_GENRE, 0, 0, 20, "", genreId, 0);
        mActivity.showBrowser(FileInfo.LITRES_TAG, lsp);
      }
      if (item.isBooksByLitresCollectionDir()) {
        int collectionId =
            Integer.parseInt(item.pathname.replace(FileInfo.LITRES_COLLECTION_PREFIX, ""));
        LitresSearchParams lsp =
            new LitresSearchParams(
                LitresSearchParams.SEARCH_TYPE_ARTS_BY_COLLECTION, 0, 0, 20, "", collectionId, 0);
        mActivity.showBrowser(FileInfo.LITRES_TAG, lsp);
      }
      if (item.isBooksByLitresSequenceDir()) {
        int sequenceId =
            Integer.parseInt(item.pathname.replace(FileInfo.LITRES_SEQUENCE_PREFIX, ""));
        LitresSearchParams lsp =
            new LitresSearchParams(
                LitresSearchParams.SEARCH_TYPE_ARTS_BY_SEQUENCE, 0, 0, 20, "", sequenceId, 0);
        mActivity.showBrowser(FileInfo.LITRES_TAG, lsp);
      }
      if (item.isBooksByLitresPersonDir()) {
        int personId = Integer.parseInt(item.pathname.replace(FileInfo.LITRES_PERSONS_PREFIX, ""));
        LitresSearchParams lsp =
            new LitresSearchParams(
                LitresSearchParams.SEARCH_TYPE_ARTS_BY_PERSON, 0, 0, 20, "", personId, 0);
        mActivity.showBrowser(FileInfo.LITRES_TAG, lsp);
      }
      return true;
    }
    if (item.isDirectory) {
      if (item.isOPDSSearchDir()) {
        fb.showFindBookDialog(false, "", item);
      } else fb.showDirectory(item, null, "", null, -1);
      return true;
    }
    final FileInfo finalItem = item;
    if (item.isOPDSDir() || item.isCloudBook()) {
      if (item.isCloudBook()) {
        boolean bOpenExisting = false;
        if (((!StrUtils.isEmptyStr(item.pathnameR)) || (!StrUtils.isEmptyStr(item.arcnameR)))
            && ((!StrUtils.isEmptyStr(item.opdsLinkR))
                || (!StrUtils.isEmptyStr(item.opdsLinkRfull)))) {
          String q = mActivity.getString(R.string.open_previously_downloaded);
          boolean fragm =
              ((StrUtils.getNonEmptyStr(item.pathnameR, true).contains("/fragments/"))
                  || (StrUtils.getNonEmptyStr(item.arcnameR, true).contains("/fragments/")));
          if (fragm) q = mActivity.getString(R.string.open_previously_downloaded_fragment);
          String itemlink = finalItem.opdsLinkR;
          if (!fragm)
            if (!StrUtils.isEmptyStr(finalItem.opdsLinkRfull)) itemlink = finalItem.opdsLinkRfull;
          final String fitemLink = itemlink;
          mActivity.askConfirmation(
              q,
              () ->
                  Services.getHistory()
                      .getFileInfoByOPDSLink(
                          mActivity.getDB(),
                          fitemLink,
                          item.isLitresBook(),
                          new History.FileInfo1LoadedCallback() {

                            @Override
                            public void onFileInfoLoadBegin() {}

                            @Override
                            public void onFileInfoLoaded(final FileInfo fileInfo) {
                              if (fileInfo != null) {
                                boolean isArc = !StrUtils.isEmptyStr(fileInfo.arcname);
                                boolean fileExists = false;
                                if (isArc) fileExists = new File(fileInfo.arcname).exists();
                                else fileExists = new File(fileInfo.pathname).exists();
                                if (fileExists)
                                  mActivity.showBookInfo(
                                      new BookInfo(fileInfo),
                                      BookInfoDialog.BOOK_INFO,
                                      fb.currDirectory,
                                      null);
                                else {
                                  mActivity.showToast(R.string.could_not_find_by_link);
                                  mActivity.showCloudItemInfo(finalItem, fb, fb.currDirectory);
                                }
                              } else {
                                mActivity.showToast(R.string.could_not_find_by_link);
                                mActivity.showCloudItemInfo(finalItem, fb, fb.currDirectory);
                              }
                            }
                          }),
              () -> mActivity.showCloudItemInfo(finalItem, fb, fb.currDirectory));
        } else {
          mActivity.showCloudItemInfo(finalItem, fb, fb.currDirectory);
        }
      } else if (item.isOPDSSearchDir()) {
        fb.showFindBookDialog(false, "", item);
      } else fb.showOPDSDir(item, null, "");
    } else if (item.isOnlineCatalogPluginBook())
      fb.onlineCatalog().showOnlineCatalogBookDialog(item);
    else {
      boolean isODT = false;
      if (item.format != null) isODT = item.format.name().equals("ODT");
      if (
      // (item.format.name().equals("DOCX"))|| //we have native docx support now
      (isODT)
          && ((StrUtils.getNonEmptyStr(item.getFilename(), true).toLowerCase().contains(".ods"))
              || (StrUtils.getNonEmptyStr(item.getFilename(), true)
                  .toLowerCase()
                  .contains(".odp")))) {
        DocConvertDialog dlgConv = new DocConvertDialog(mActivity, item.pathname);
        dlgConv.show();
      } else {
        if (ignoreActionSettingOnce) {
          mActivity.loadDocument(item, true);
        } else {
          int tapAction = mActivity.settings().getInt(Settings.PROP_APP_FILE_BROWSER_TAP_ACTION, 0);

          FileInfo itemF = item;
          try {
            if (StrUtils.isEmptyStr(item.getAuthors()))
              itemF =
                  FileUtils.getFileProps(
                      itemF,
                      new File(item.getBasePath()),
                      new FileInfo(new File(item.getBasePath()).getParent()),
                      true);
            if (StrUtils.isEmptyStr(itemF.getAuthors()))
              Services.getEngine().scanBookProperties(itemF);
          } catch (Exception e) {
            // do nothing
          }

          if (tapAction == 0) {
            FileInfo finalItemF = itemF;
            Services.getHistory()
                .getOrCreateBookInfo(
                    mActivity.getDB(),
                    itemF,
                    bookInfo -> {
                      BookInfo bi = new BookInfo(finalItemF);
                      doBookInfoClick(bi);
                    });
            return true;
          }
          if (tapAction == 1) {
            ignoreActionSetting = true;
            mActivity.loadDocument(itemF, true);
          }
          if (tapAction == 2) {
            mActivity.editBookInfo(fb.currDirectory, itemF);
            return true;
          }
          if (tapAction == 3) {
            showContextMenu();
            return true;
          }
        }
      }
    }
    return true;
  }

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    // log.d("FileBrowser.ListView.onKeyDown(" + keyCode + ")");
    if (keyCode == KeyEvent.KEYCODE_BACK) {
      if (fb.isRootDir()) {
        mActivity.showRootWindow();
        //					if (mActivity.isBookOpened()) {
        //						mActivity.showReader();
        //						return true;
        //					} else
        //						return super.onKeyDown(keyCode, event);
      }
      fb.showParentDirectory();
      return true;
    }
    if (keyCode == KeyEvent.KEYCODE_SEARCH) {
      fb.showFindBookDialog(false, "", null);
      return true;
    }
    return super.onKeyDown(keyCode, event);
  }

  @Override
  public void setSelection(int position) {
    super.setSelection(position);
  }
}
