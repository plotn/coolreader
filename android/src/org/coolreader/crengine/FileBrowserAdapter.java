package org.coolreader.crengine;

import android.annotation.SuppressLint;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.Map;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.cloud.litres.LitresConfig;
import org.coolreader.cloud.litres.LitresSearchParams;
import org.coolreader.plugins.*;
import org.coolreader.utils.FileUtils;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

/**
 * List adapter for the file browser: file/folder rows, cover pages, OPDS book rows and
 * title/subtitle formatting.
 *
 * <p>Phase F3 of the refactoring; extracted from FileBrowser as a top-level adapter that holds a
 * FileBrowser reference.
 */
public class FileBrowserAdapter extends BaseListAdapter {

  private final FileBrowser fb;
  private final CoolReader mActivity;

  public FileBrowserAdapter(FileBrowser fb) {
    this.fb = fb;
    this.mActivity = fb.mActivity;
  }

  public boolean areAllItemsEnabled() {
    return true;
  }

  public boolean isEnabled(int arg0) {
    return true;
  }

  public int getCount() {
    if (fb.currDirectoryFiltered == null) return 0;
    return fb.currDirectoryFiltered.fileCount() + fb.currDirectoryFiltered.dirCount();
  }

  public Object getItem(int position) {
    if (fb.currDirectoryFiltered == null) return null;
    if (position < 0) return null;
    return fb.currDirectoryFiltered.getItem(position);
  }

  public long getItemId(int position) {
    if (fb.currDirectoryFiltered == null) return 0;
    return position;
  }

  public final int VIEW_TYPE_LEVEL_UP = 0;
  public final int VIEW_TYPE_DIRECTORY = 1;
  public final int VIEW_TYPE_FILE = 2;
  public final int VIEW_TYPE_FILE_SIMPLE = 3;
  public final int VIEW_TYPE_OPDS_BOOK = 4;
  public final int VIEW_TYPE_DIRECTORY_LITRES = 5;
  public final int VIEW_TYPE_DIRECTORY_LITRES_1BTN = 6;
  public final int VIEW_TYPE_DIRECTORY_LITRES_2BTN = 7;
  public final int VIEW_TYPE_COUNT = 11;
  public final int VIEW_TYPE_STUB = 9;
  public final int VIEW_TYPE_OPDS_NEXT = 10;

  public int getItemViewType(int position) {
    Object itm = getItem(position);
    if (fb.currDirectoryFiltered == null) return 0;
    if (position < 0) return Adapter.IGNORE_ITEM_VIEW_TYPE;
    if (itm instanceof FileInfo) {
      FileInfo fi = (FileInfo) itm;
      if ("opds_next_page".equals(fi.tag)) return VIEW_TYPE_OPDS_NEXT;
      if (fi.isLoadingStub() || (fi.isNotFoundStub())) return VIEW_TYPE_DIRECTORY;
    }
    if (position < fb.currDirectoryFiltered.dirCount()) {
      if (itm instanceof FileInfo) {
        FileInfo fi = (FileInfo) itm;
        if ((fi.isLitresSpecialDir()) && (!fi.isLitresPagination())) {
          if (fi.isLitresPerson()) {
            return VIEW_TYPE_DIRECTORY_LITRES_2BTN;
          }
          if (fi.isBooksByLitresGenreGroupDir()) {
            return VIEW_TYPE_DIRECTORY_LITRES_1BTN;
          }
          if (fi.isBooksByLitresGenreDir())
            if ((StrUtils.isEmptyStr(fi.top_genres)) && (StrUtils.isEmptyStr(fi.top_arts)))
              return VIEW_TYPE_DIRECTORY;
          return VIEW_TYPE_DIRECTORY_LITRES;
        }
      }
      return VIEW_TYPE_DIRECTORY;
    }
    int position2 = position - fb.currDirectoryFiltered.dirCount();
    if (position2 < fb.currDirectoryFiltered.fileCount()) {
      if (itm instanceof FileInfo) {
        FileInfo fi = (FileInfo) itm;
        if (fi.isOPDSBook()) return VIEW_TYPE_OPDS_BOOK;
        if (fi.isLitresPrefix()) return VIEW_TYPE_FILE;
      }
      return (fb.fileBrowserModeSelected == 4) ? VIEW_TYPE_FILE_SIMPLE : VIEW_TYPE_FILE;
    }
    return Adapter.IGNORE_ITEM_VIEW_TYPE;
  }

  class ViewHolder {
    int viewType;
    ImageView image;
    TextView name;
    TextView author;
    TextView series;
    TextView filename;
    LinearLayout linearLayoutF1and2;
    TextView field1;
    TextView field2;
    View fbody;
    TextView linkToFile;
    TextView fieldState;

    private boolean actionsSpread;
    private LinearLayout actionInfoHalf;
    private LinearLayout actionMenuHalf;

    /**
     * A row with a cover page is tall, so the action icons are stacked vertically and centred in
     * the two halves of the row height: each icon stays easy to hit and the row looks balanced.
     * Rows without a cover keep the icons side by side.
     */
    private void layoutActionButtons(boolean spreadVertically) {
      if (browserItemBtnsBody == null || imageAddInfo == null || imageAddMenu == null) return;
      if (spreadVertically && !actionsSpread) {
        actionInfoHalf = new LinearLayout(mActivity);
        actionInfoHalf.setOrientation(LinearLayout.VERTICAL);
        actionInfoHalf.setGravity(Gravity.CENTER);
        actionMenuHalf = new LinearLayout(mActivity);
        actionMenuHalf.setOrientation(LinearLayout.VERTICAL);
        actionMenuHalf.setGravity(Gravity.CENTER);
        browserItemBtnsBody.removeAllViews();
        imageAddInfo.setLayoutParams(actionButtonParams());
        actionInfoHalf.addView(imageAddInfo);
        imageAddMenu.setLayoutParams(actionButtonParams());
        actionMenuHalf.addView(imageAddMenu);
        browserItemBtnsBody.addView(
            actionInfoHalf,
            new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, 0, 1f));
        browserItemBtnsBody.addView(
            actionMenuHalf,
            new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, 0, 1f));
        actionsSpread = true;
      } else if (!spreadVertically && actionsSpread) {
        browserItemBtnsBody.removeAllViews();
        actionInfoHalf.removeAllViews();
        actionMenuHalf.removeAllViews();
        imageAddInfo.setLayoutParams(actionButtonParams());
        imageAddMenu.setLayoutParams(actionButtonParams());
        browserItemBtnsBody.addView(imageAddInfo);
        browserItemBtnsBody.addView(imageAddMenu);
        actionsSpread = false;
      }
      ViewGroup.LayoutParams bodyParams = browserItemBtnsBody.getLayoutParams();
      if (bodyParams instanceof LinearLayout.LayoutParams) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) bodyParams;
        lp.height =
            spreadVertically
                ? LinearLayout.LayoutParams.MATCH_PARENT
                : LinearLayout.LayoutParams.WRAP_CONTENT;
        lp.gravity = Gravity.CENTER_VERTICAL | Gravity.CENTER_HORIZONTAL;
        browserItemBtnsBody.setLayoutParams(lp);
      }
      browserItemBtnsBody.setOrientation(
          spreadVertically ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
      browserItemBtnsBody.requestLayout();
    }

    private LinearLayout.LayoutParams actionButtonParams() {
      int margin = (int) (4 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
      LinearLayout.LayoutParams lp =
          new LinearLayout.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      lp.setMargins(margin, margin, margin, margin);
      return lp;
    }

    /** File name adds nothing when it is empty or reduced to the "*" placeholder. */
    private boolean hasFileInfo(String name) {
      String s = StrUtils.getNonEmptyStr(name, true).trim();
      return s.length() > 0 && !"*".equals(s);
    }

    ImageView imageAddInfo;
    LinearLayout browserItemBtnsBody;
    ImageView imageAddMenu;
    ImageView imageFavFolder;
    Button btn1;
    Button btn2;
    LinearLayout llTags;

    // TextView field3;
    // ImageView infoButton; //CR - commenting

    void setText(TextView view, String text, int color) {
      setText(view, text, color, null);
    }

    void setText(TextView view, String text, int color, int count) {
      if (count > 0) setText(view, text, color, null);
      else setText(view, "", color, null);
    }

    void setText(TextView view, String text, int color, String pathname) {
      if (pathname != null) {
        String s = pathname;
        if (s.startsWith("@author:")) s = s.replace("@author:", "").trim();
        if (s.startsWith("@authorId:")) s = s.replace("@authorId:", "").trim();
        long l = 0L;
        try {
          l = Long.valueOf(s);
        } catch (Exception e) {

        }
        view.setTypeface(null, Typeface.NORMAL);
        if (l > 10000000L) view.setTypeface(null, Typeface.ITALIC);
      }

      if (view == null) return;
      if (text != null && text.length() > 0) {
        view.setText(text);
        if (color != 0) view.setTextColor(color);
        view.setVisibility(ViewGroup.VISIBLE);
      } else {
        view.setText(null);
        view.setVisibility(ViewGroup.INVISIBLE);
      }
    }

    @SuppressLint("ResourceType")
    void setItem(final FileInfo item, FileInfo parentItem) {
      int colorIcon;
      int colorGrayC;
      TypedArray a =
          mActivity
              .getTheme()
              .obtainStyledAttributes(new int[] {R.attr.colorIcon, R.attr.colorThemeGray2Contrast});
      colorIcon = a.getColor(0, Color.GRAY);
      colorGrayC = a.getColor(1, Color.GRAY);
      int colorGrayCT =
          Color.argb(30, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
      int colorGrayCT2 =
          Color.argb(200, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
      if (item == null) {
        image.setImageResource(
            Utils.resolveResourceIdByAttr(
                mActivity, R.attr.cr3_browser_back_drawable, R.drawable.cr3_browser_back));
        mActivity.tintViewIcons(image, true);
        String thisDir = "";
        if (parentItem != null) {
          if (parentItem.pathname.startsWith("@")) thisDir = "/" + parentItem.getFilename();
          //						else if ( parentItem.isArchive )
          //							thisDir = parentItem.arcname;
          else thisDir = parentItem.pathname;
          // parentDir = parentItem.path;
        }
        name.setText(thisDir);
        return;
      }
      if (imageAddInfo != null) {
        mActivity.tintViewIcons(imageAddInfo, true);
        imageAddInfo.setOnClickListener(v ->
            Services.getHistory()
                .getOrCreateBookInfo(
                    mActivity.getDB(),
                    item,
                    bookInfo -> {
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
                      fb.doBookAddInfoClick(itemF);
                    }));
      }

      if (imageAddMenu != null) {
        mActivity.tintViewIcons(imageAddMenu, true);
        imageAddMenu.setOnClickListener(v -> {
          if (item != null) {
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

            }
            fb.selectedItem = itemF;
            fb.showItemPopupMenu();
          }
        });
      }

      if (browserItemBtnsBody != null) {
        browserItemBtnsBody.setOnClickListener(v -> {
          boolean b = false;
          if (imageFavFolder != null)
            if (imageFavFolder.getVisibility() == View.INVISIBLE) b = true;
          if (b && (item != null)) {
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

            }
            fb.selectedItem = itemF;
            fb.showItemPopupMenu();
          }
        });
      }

      if (imageFavFolder != null) {
        imageFavFolder.setVisibility(View.VISIBLE);
        boolean isFav = false;
        if ((fb.mOnlyFSFolders.contains(item.pathname))
            || (fb.containsEq(fb.mfavFolders, item.pathname))) {
          imageFavFolder.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity,
                  R.attr.attr_icons8_fav_star_filled,
                  R.drawable.icons8_fav_star_filled));
          mActivity.tintViewIcons(imageFavFolder, true);
        } else {
          imageFavFolder.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.attr_icons8_fav_star, R.drawable.icons8_fav_star));
          mActivity.tintViewIcons(imageFavFolder, true);
        }
        if (item.pathname.startsWith(FileInfo.OPDS_DIR_PREFIX + "search:"))
          imageFavFolder.setVisibility(View.INVISIBLE);
        if (!item.pathname.startsWith(FileInfo.OPDS_DIR_PREFIX)) {
          File f = new File(item.pathname);
          if (!f.exists()) imageFavFolder.setVisibility(View.INVISIBLE);
        }
        if (!item.isOPDSDir()) item.isFav = false;
        Long id = -1L;
        if (!item.isOPDSDir())
          if (fb.mFileSystemFoldersH != null)
            for (Map.Entry<Long, String> entry : fb.mFileSystemFoldersH.entrySet()) {
              if (entry.getValue().equals(item.pathname)) {
                id = entry.getKey();
                item.isFav = true;
                imageFavFolder.setImageResource(
                    Utils.resolveResourceIdByAttr(
                        mActivity,
                        R.attr.attr_icons8_fav_star_filled,
                        R.drawable.icons8_fav_star_filled));
                mActivity.tintViewIcons(imageFavFolder, true);
              }
            }
        final Long id2 = id;
        imageFavFolder.setOnClickListener(v -> {
          if (item != null) {
            fb.selectedItem = item;
            boolean bCont = fb.containsEq(fb.mfavFolders, item.pathname);
            bCont = bCont && item.isOPDSDir();
            if (!fb.mOnlyFSFolders.contains(item.pathname)) {
              if (!(item.isFav || bCont)) {
                fb.addToFavorites(fb.selectedItem);
                item.isFav = true;
                if (!item.isOPDSDir()) fb.mFileSystemFoldersH.put(item.id, item.pathname);
                if (item.isOPDSDir()) {
                  boolean bExists = false;
                  for (FileInfo fiF : fb.mfavFolders)
                    if (fiF.pathname.equals(item.pathname)) {
                      bExists = true;
                      break;
                    }
                  if (!bExists) fb.mfavFolders.add(item);
                }
              } else {
                FileInfo fi = new FileInfo(item);
                if (!item.isOPDSDir()) fi.id = id2;
                Services.getFileSystemFolders().removeFavoriteFolder(mActivity.getDB(), fi);
                item.isFav = false;
                if (!item.isOPDSDir()) fb.mFileSystemFoldersH.remove(id2);
                else {
                  for (FileInfo fi2 : fb.mfavFolders) {
                    if (fi2.pathname.equals(item.pathname)) {
                      fb.mfavFolders.remove(fi2);
                      break;
                    }
                  }
                }
              }
              fb.currentListAdapter = new FileBrowserAdapter(fb);
              fb.mListView.setAdapter(fb.currentListAdapter);
              fb.currentListAdapter.notifyDataSetChanged();
            }
          }
        });
      }
      boolean doTint = true;
      if (item.isDirectory) {
        // CR implementation of genres - commenting
        // if (item.isBooksByGenreRoot() || item.isBooksByGenreDir())
        //	image.setImageResource(Utils.resolveResourceIdByAttr(mActivity,
        // R.attr.cr3_browser_folder_authors_drawable, R.drawable.cr3_browser_folder_authors));
        if (item.isLitresPaginationNextPage()) {
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.cr3_button_next_drawable, R.drawable.icons8_forward));
        } else if (item.isLitresPaginationPrevPage())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.cr3_button_prev_drawable, R.drawable.icons8_back));
        else if (item.isBooksByAuthorDir()
            || item.isBooksByAuthorRoot()
            || item.isBooksByLitresPersonDir()
            || item.isBooksByLitresPersonRoot()
            || item.isBooksByCalibreAuthorDir())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.attr_icons8_folder_author, R.drawable.icons8_folder_author));
        else if (item.isBooksBySeriesRoot()
            || item.isBooksByLitresSequenceDir()
            || item.isBooksByLitresSequenceRoot()
            || item.isLitresSequence())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.attr_icons8_folder_hash, R.drawable.icons8_folder_hash));
        else if (item.isBooksByBookdateRoot()
            || item.isBooksByDocdateRoot()
            || item.isBooksByPublyearRoot()
            || item.isBooksByFiledateRoot())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.attr_icons8_folder_year, R.drawable.icons8_folder_year));
        else if (item.isBooksByTitleRoot())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity,
                  R.attr.cr3_browser_folder_authors_drawable,
                  R.drawable.cr3_browser_folder_authors));
        else if (item.isBooksByRatingRoot())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.attr_icons8_folder_stars, R.drawable.icons8_folder_stars));
        else if (item.isBooksByStateReadingRoot()
            || item.isBooksByStateToReadRoot()
            || item.isBooksByStateFinishedRoot())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity,
                  R.attr.cr3_browser_folder_authors_drawable,
                  R.drawable.cr3_browser_folder_authors));
        else if (item.isOPDSRoot() || item.isOPDSDir())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity,
                  R.attr.cr3_browser_folder_opds_drawable,
                  R.drawable.cr3_browser_folder_opds));
        else if (item.isBooksByLitresGenreRoot()
            || item.isBooksByLitresGenreDir()
            || item.isBooksByLitresGenreGroupDir()
            || item.isBooksByGenreDir()
            || item.isBooksByGenreRoot())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.attr_icons8_theatre_mask, R.drawable.icons8_theatre_mask));
        else if (item.isBooksByTagRoot() || item.isBooksByTagDir())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.attr_icons8_tag, R.drawable.icons8_tag));
        else if (item.isOnlineCatalogPluginDir()) {
          image.setImageResource(R.drawable.litres);
          doTint = false;
        } else if (item.isSearchShortcut())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.cr3_browser_find_drawable, R.drawable.cr3_browser_find));
        else if (item.isRecentDir())
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity,
                  R.attr.cr3_browser_folder_recent_drawable,
                  R.drawable.cr3_browser_folder_recent));
        else if (item.isArchive)
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity,
                  R.attr.cr3_browser_folder_zip_drawable,
                  R.drawable.cr3_browser_folder_zip));
        else
          image.setImageResource(
              Utils.resolveResourceIdByAttr(
                  mActivity, R.attr.cr3_browser_folder_drawable, R.drawable.cr3_browser_folder));
        if (doTint) mActivity.tintViewIcons(image, true);
        String title = item.getFilename();

        if (item.isOnlineCatalogPluginDir())
          title = fb.onlineCatalog().translateOnlineStorePluginItem(item);

        setText(name, title, 0, item.pathname);

        if (item.isLitresPrefix()) {
          setText(series, "", colorIcon);
          setText(author, "", colorIcon);
        }

        //					CR implementation of genres - commenting
        //					if ( item.isBooksByGenreDir() ) {
        //						if (item.tag instanceof Integer) {
        //							int code = (Integer) item.tag;
        //							setText(field1, "books: " + (code & FileInfo.GENRE_DATA_BOOKCOUNT_MASK));
        //							if ((code & FileInfo.GENRE_DATA_INCCHILD_MASK) ==
        // FileInfo.GENRE_DATA_INCCHILD_MASK) {
        //								setText(field2, mActivity.getString(R.string.including_subgenres));
        //							} else {
        //								setText(field2, "");
        //							}
        //						} else {
        //							setText(field1, "");
        //							setText(field2, "");
        //						}
        //					}

        if (item.isBooksBySeriesDir()
            || item.isBooksByBookdateDir()
            || item.isBooksByDocdateDir()
            || item.isBooksByPublyearDir()
            || item.isBooksByFiledateDir()
            || item.isBooksByAuthorDir()
            || item.isBooksByCalibreAuthorDir()
            || item.isBooksByGenreDir()
            || item.isBooksByTitleLevel()
            || item.isBooksByTagDir()) {
          int bookCount = 0;
          if (item.fileCount() > 0) bookCount = item.fileCountTotal();
          else if (item.tag != null && item.tag instanceof Integer) bookCount = (Integer) item.tag;
          if (!item.isLitresPrefix())
            setText(
                field1,
                mActivity.getString(R.string.books_l) + " " + bookCount,
                colorIcon,
                bookCount);
          else setText(field1, "", colorIcon);
          if (item.isLoadingStub())
            setText(field1, mActivity.getString(R.string.action_in_progress), colorIcon);
          if (item.isNotFoundStub())
            setText(field1, mActivity.getString(R.string.action_finished), colorIcon);
          // setText(field2, "folders: 0", colorIcon);
          setText(field2, "", colorIcon);
          setText(fieldState, "", colorIcon);
          if (item.isBooksByTagDir()) {
            if (fbody != null)
              fbody.setBackgroundColor(
                  CoverpageManager.randomColor((item.getFilename()).hashCode()));
          }
        } else if (item.isOPDSDir()) {
          setText(field1, item.title, colorIcon);
          setText(field2, "", colorIcon);
          setText(fieldState, "", colorIcon);
        } else if (!item.isOPDSDir()
            && !item.isSearchShortcut()
            && ((!item.isOPDSRoot()
                    && !item.isBooksByAuthorRoot()
                    && !item.isBooksBySeriesRoot()
                    && !item.isBooksByBookdateRoot()
                    && !item.isBooksByDocdateRoot()
                    && !item.isBooksByPublyearRoot()
                    && !item.isBooksByFiledateRoot()
                    && !item.isBooksByTitleRoot())
                || item.dirCount() > 0)
            && !item.isOnlineCatalogPluginDir()
            && !item.isLitresPrefix()) {
          int fc = item.fileCountTotal();
          setText(field1, mActivity.getString(R.string.books_l) + " " + fc, colorIcon, fc);
          if (item.dirCount() > 0)
            setText(
                field2,
                mActivity.getString(R.string.folders_l) + " " + item.dirCount(),
                colorIcon,
                item.dirCount());
          else setText(field2, "", colorIcon);
          setText(fieldState, "", colorIcon);
        } else {
          setText(field1, "", colorIcon);
          setText(field2, "", colorIcon);
          setText(fieldState, "", colorIcon);
        }
        if (item.isLoadingStub())
          setText(field1, mActivity.getString(R.string.action_in_progress), colorIcon);
        if (item.isNotFoundStub())
          setText(field1, mActivity.getString(R.string.action_finished), colorIcon);
        if (item.isLitresCollection()
            || item.isLitresSequence()
            || item.isBooksByLitresGenreGroupDir()
            || item.isBooksByLitresGenreDir()
            || item.isLitresPerson()) {
          setText(
              series, StrUtils.getNonEmptyStr(item.top_arts, true).replace("|", "; "), colorIcon);
        }
        if (item.isLitresSequence() || item.isLitresPerson()) {
          setText(
              author, StrUtils.getNonEmptyStr(item.top_genres, true).replace("|", "; "), colorIcon);
        }
        if (item.isLitresPerson()) {
          btn1.setBackgroundColor(colorGrayC);
          btn1.setText(R.string.info);
          btn1.setOnClickListener(v -> {
            mActivity.showCloudItemInfo(item, fb, fb.currDirectory);
          });
          btn2.setBackgroundColor(colorGrayC);
          btn2.setOnClickListener(v -> {
            mActivity.showCloudItemInfo(item, fb, fb.currDirectory);
          });
          btn2.setText(R.string.books);
          btn2.setOnClickListener(v -> {
            int personId =
                Integer.parseInt(item.pathname.replace(FileInfo.LITRES_PERSONS_PREFIX, ""));
            LitresSearchParams lsp =
                new LitresSearchParams(
                    LitresSearchParams.SEARCH_TYPE_ARTS_BY_PERSON, 0, 0, 20, "", personId, 0);
            mActivity.showBrowser(FileInfo.LITRES_TAG, lsp);
          });
        }
        if (item.isBooksByLitresGenreGroupDir()) {
          btn1.setBackgroundColor(colorGrayC);
          btn1.setText(R.string.books);
          btn1.setOnClickListener(v -> {
            int genreId =
                Integer.parseInt(item.pathname.replace(FileInfo.LITRES_GENRE_GROUP_PREFIX, ""));
            LitresSearchParams lsp =
                new LitresSearchParams(
                    LitresSearchParams.SEARCH_TYPE_ARTS_BY_GENRE, 0, 0, 20, "", genreId, 0);
            mActivity.showBrowser(FileInfo.LITRES_TAG, lsp);
          });
        }
      } else {
        boolean isSimple = (viewType == VIEW_TYPE_FILE_SIMPLE);
        layoutActionButtons(!isSimple && fb.coverPagesEnabled);
        if (image != null) {
          if (isSimple) {
            image.setImageResource(
                // item.format.getIconResourceId()
                item.format.getIconResourceIdThemed(mActivity));
            mActivity.tintViewIcons(image, true);
          } else {
            if (fb.coverPagesEnabled) {
              image.setImageDrawable(
                  fb.mCoverpageManager.getCoverpageDrawableFor(mActivity.getDB(), item));
              if (item.isOPDSBook()) {
                final FileInfo finalItem = item;
                if (((!StrUtils.isEmptyStr(item.pathnameR))
                        || (!StrUtils.isEmptyStr(item.arcnameR)))
                    && (!StrUtils.isEmptyStr(item.opdsLinkR))) {
                  Services.getHistory()
                      .getFileInfoByOPDSLink(
                          mActivity.getDB(),
                          finalItem.opdsLinkR,
                          finalItem.isLitresBook(),
                          new History.FileInfo1LoadedCallback() {

                            @Override
                            public void onFileInfoLoadBegin() {}

                            @Override
                            public void onFileInfoLoaded(final FileInfo fileInfo) {
                              if (fileInfo != null) {
                                image.setImageDrawable(
                                    fb.mCoverpageManager.getCoverpageDrawableFor(
                                        mActivity.getDB(), fileInfo));
                              } else {
                                image.setImageDrawable(
                                    fb.mCoverpageManager.getCoverpageDrawableFor(
                                        mActivity.getDB(), item));
                              }
                            }
                          });
                }
              }
              //								still doesnt work
              //								if (item!=null)
              //									if (item.isOPDSBook() || item.isOPDSRoot() || item.isOPDSDir()) {
              //										for (OPDSUtil.LinkInfo link: item.links) {
              //											if (link.type.contains("image")) {
              //												new DownloadImageTask(image).execute(link.href);
              //												break;
              //											}
              //										}
              //									}
              image.setMinimumHeight(fb.coverPageHeight);
              image.setMinimumWidth(fb.coverPageWidth);
              image.setMaxHeight(fb.coverPageHeight);
              image.setMaxWidth(fb.coverPageWidth);
              image.setTag(item);
            } else {
              image.setImageDrawable(null);
              image.setMinimumHeight(0);
              image.setMinimumWidth(0);
              image.setMaxHeight(0);
              image.setMaxWidth(0);
            }
            // mActivity.tintViewIcons(image,true);
          }
        }
        if (isSimple) {
          String fn = item.getFileNameToDisplay2();
          setText(filename, fn, 0);
        } else {
          setText(author, Utils.formatAuthors(item.getAuthors()), colorIcon);
          // setText( author, item.authors );
          String seriesName = Utils.formatSeries(item.series, item.seriesNumber);
          String genres = Utils.getGenreText(mActivity, item, false);
          if (!StrUtils.isEmptyStr(genres)) {
            if (!StrUtils.isEmptyStr(seriesName)) seriesName = seriesName + ";\n" + genres + "\n";
            else seriesName = genres + "\n";
          }
          String title = StrUtils.getNonEmptyStr(item.title, true);
          String filename1 = StrUtils.getNonEmptyStr(item.getFilename(), true);
          String filename2 =
              StrUtils.getNonEmptyStr(
                  item.isArchive && item.arcname != null /*&& !item.isDirectory */
                      ? new File(item.arcname).getName()
                      : null,
                  true);
          if (!StrUtils.isEmptyStr(filename1.trim())) {
            if (fb.fileBrowserModeSelected == 2)
              filename2 = StrUtils.getNonEmptyStr(filename2, true).replace(filename1.trim(), "*");
            else filename2 = StrUtils.getNonEmptyStr(filename2, true);
          }
          if (!StrUtils.isEmptyStr(title)) {
            filename1 = StrUtils.getNonEmptyStr(filename1, true).replace(title, "*");
          }
          String onlineBookInfo = "";
          if (item.getOnlineStoreBookInfo() != null) {
            OnlineStoreBook book = item.getOnlineStoreBookInfo();
            onlineBookInfo = "";
            if (book.rating > 0) onlineBookInfo = onlineBookInfo + "rating:" + book.rating + "  ";
            if (book.price > 0) onlineBookInfo = onlineBookInfo + "price: " + book.price + "  ";
          }
          if (item.isLitresBook()) {
            if (item.free == 1) {
              onlineBookInfo =
                  onlineBookInfo + mActivity.getString(R.string.online_store_status_free) + " ";
            } else if (item.finalPrice > 0)
              onlineBookInfo =
                  onlineBookInfo
                      + mActivity.getString(R.string.online_store_book_price)
                      + ": "
                      + String.format("%.2f", item.finalPrice)
                      + " "
                      + LitresConfig.currency
                      + " ";
            if (item.lvl > 0)
              onlineBookInfo =
                  onlineBookInfo
                      + mActivity.getString(R.string.online_store_book_rating)
                      + ": "
                      + item.lvl
                      + " ";
          }
          if (item.isLitresPerson()) {
            if (item.lvl > 0)
              onlineBookInfo =
                  onlineBookInfo
                      + mActivity.getString(R.string.online_store_book_rating)
                      + ": "
                      + item.lvl;
            if (!StrUtils.isEmptyStr(item.top_genres))
              // onlineBookInfo = onlineBookInfo + "\n" + item.top_genres.replace("|", "; ");
              seriesName = "; " + item.top_genres.replace("|", "; ");
            if (!StrUtils.isEmptyStr(item.top_arts))
              onlineBookInfo = onlineBookInfo + "; " + item.top_arts.replace("|", "; ");
            if (onlineBookInfo.startsWith("; ")) onlineBookInfo = onlineBookInfo.substring(1);
          }
          if (!item.isCloudBook()) {
            boolean wasFN1 = false;
            boolean wasFN2 = false;
            if (title == null || title.length() == 0) {
              title = filename1;
              wasFN1 = true;
              // Parentheses hold the archive name: with no archive there is nothing to show,
              // otherwise the row gets an empty "()" line.
              if (seriesName == null && hasFileInfo(filename2)) {
                seriesName = "(" + filename2 + ")";
                wasFN2 = true;
              }
            } else if (seriesName == null && hasFileInfo(filename1)) {
              seriesName = "(" + filename1 + ")";
              wasFN1 = true;
            }
            if ((fb.fileBrowserModeSelected == 1) || (fb.fileBrowserModeSelected == 2))
              if ((!wasFN1) && hasFileInfo(filename1))
                seriesName =
                    (StrUtils.getNonEmptyStr(seriesName, true) + "; (" + filename1 + ")").trim();
            if ((fb.fileBrowserModeSelected == 2) || (fb.fileBrowserModeSelected == 3))
              if ((!wasFN2) && hasFileInfo(filename2))
                seriesName =
                    (StrUtils.getNonEmptyStr(seriesName, true) + " [" + filename2 + "]").trim();
            if (seriesName != null && seriesName.startsWith(";"))
              seriesName = seriesName.substring(1).trim();
            // A lone "*" means the title and the file name are the same: nothing to add.
            if (seriesName != null && seriesName.matches("^[(\\[][*\\s]*[)\\]]$")) seriesName = null;
          }
          String sLangFrom = item.lang_from;
          String sLangTo = item.lang_to;
          String sLang = "";
          if ((!StrUtils.isEmptyStr(sLangFrom)) || (!StrUtils.isEmptyStr(sLangTo))) {
            if (StrUtils.isEmptyStr(sLangFrom)) sLangFrom = "any";
            if (StrUtils.isEmptyStr(sLangTo)) sLangTo = "any";
            sLang = "[" + sLangFrom + " > " + sLangTo + "] ";
          }
          if (sLang.equals("")) setText(name, title, 0);
          else setText(name, title + "; " + sLang, 0);
          setText(series, seriesName, colorIcon);
          // Do not leave an empty line where the series/archive name would be.
          if (series != null)
            series.setVisibility(
                StrUtils.isEmptyStr(seriesName) ? View.GONE : View.VISIBLE);

          //						field1.setVisibility(View.VISIBLE);
          //						field2.setVisibility(View.VISIBLE);
          //						field3.setVisibility(View.VISIBLE);
          String state = Utils.formatReadingState(mActivity, item);
          String pos = " " + Utils.formatLastPositionShort(mActivity, fb.mHistory.getLastPos(item));
          if (field1 != null) {
            if (fieldState == null) {
              field1.setText(
                  onlineBookInfo
                      + "  "
                      + state
                      + pos
                      + " "
                      + Utils.formatFileInfo(mActivity, item));
              field1.setTextColor(mActivity.getTextColor(colorIcon));
            } else {
              field1.setText(onlineBookInfo + pos + " " + Utils.formatFileInfo(mActivity, item));
              field1.setTextColor(mActivity.getTextColor(colorIcon));
            }
          }
          if (fieldState != null) {
            if (field1 == null) {
              fieldState.setText(state + pos);
            } else {
              fieldState.setText(state);
            }
            int colorBlue = fb.themeColors.get(R.attr.colorThemeBlue);
            int colorGreen = fb.themeColors.get(R.attr.colorThemeGreen);
            int colorGray = fb.themeColors.get(R.attr.colorThemeGray);
            fieldState.setTag("notint");
            if (state.contains(mActivity.getString(R.string.book_state_reading))) {
              fieldState.setTextColor(colorGreen);
            }
            if (state.contains(mActivity.getString(R.string.book_state_toread))) {
              fieldState.setTextColor(colorBlue);
            }
            if (state.contains(mActivity.getString(R.string.book_state_finished))) {
              fieldState.setTextColor(colorGray);
            }
          }
          if ((field2 != null) && (field1 == null) && (fieldState == null)) {
            field2.setText(Utils.formatLastPosition(mActivity, fb.mHistory.getLastPos(item)));
            field2.setTextColor(mActivity.getTextColor(colorIcon));
            field2.setBackgroundColor(colorGrayCT);
          }
          // field2.setText(formatDate(pos!=null ? pos.getTimeStamp() : item.createTime));
          TextView fld = linkToFile;
          if (fld == null) fld = field2;
          if (fld != null) fld.setText("");
          if (fld != null) {
            if ((!StrUtils.isEmptyStr(item.pathnameR)) || (!StrUtils.isEmptyStr(item.arcnameR))) {
              String s = "";
              if (!StrUtils.isEmptyStr(item.arcnameR)) {
                if ((item.arcnameR.contains(item.pathnameR))
                    || (item.arcnameR.contains(StrUtils.stripExtension(item.pathnameR))))
                  s = item.arcnameR;
                else s = item.arcnameR + "@" + item.pathnameR;
              } else s = item.pathnameR;
              s = s.replace("/storage/emulated/0", "/s/e/0");
              if (s.contains("/fragments/")) s = mActivity.getString(R.string.fragment) + ": " + s;
              final String fS = s;
              fld.setText(fS);
              // log.i("Setting linked file for: " + item.pathname + " to " +
              //		item.pathnameR);
              fld.setTextColor(mActivity.getTextColor(colorIcon));
              fld.setBackgroundColor(colorGrayCT2);
            }
          }
          if (llTags != null) {
            llTags.removeAllViews();
            if (!StrUtils.isEmptyStr(item.tag_list)) {
              for (String s : StrUtils.getNonEmptyStr(item.tag_list, true).split("\\|")) {
                TextView tagButton = new TextView(mActivity);
                tagButton.setText(s);
                tagButton.setTextSize(TypedValue.COMPLEX_UNIT_PX, fb.newTextSize);
                tagButton.setTextColor(mActivity.getTextColor(colorIcon));
                tagButton.setBackgroundColor(CoverpageManager.randomColor(s.hashCode()));
                tagButton.setPadding(5, 5, 5, 5);
                LinearLayout.LayoutParams llp =
                    new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                llp.setMargins(4, 2, 8, 4);
                tagButton.setLayoutParams(llp);
                tagButton.setMaxLines(1);
                tagButton.setEllipsize(TextUtils.TruncateAt.END);
                tagButton.setClickable(false);
                tagButton.setFocusable(false);
                tagButton.setFocusableInTouchMode(false);
                llTags.addView(tagButton);
              }
            }
          }
          //						CR infoButton - we dont use it, KR have its own UI here
          //						if (infoButton != null)
          //							infoButton.setOnClickListener(v ->
          // mActivity.editBookInfo(Services.getScanner().createRecentRoot(), item));
        }
      }
      // This is not a decision - view always reused and removing view affects future rendering
      //				if ((linearLayoutF1and2!=null)&&(field2!=null)) {
      //					if (StrUtils.isEmptyStr(field2.getText().toString())) {
      //						//linearLayoutF1and2.removeView(field2);
      //						field2.setTextSize(1);
      //					} else field2.setTextSize(TypedValue.COMPLEX_UNIT_PX, fb.newTextSize);
      //				}
    }
  }

  public View getView(int position, View convertView, ViewGroup parent) {
    if (fb.currDirectoryFiltered == null) return null;
    View view;
    ViewHolder holder;
    int vt = getItemViewType(position);
    if (vt == VIEW_TYPE_OPDS_NEXT) {
      view = convertView != null ? convertView : fb.mInflater.inflate(R.layout.browser_item_opds_next, null);
      TextView tv = view.findViewById(R.id.book_name);
      FileInfo nextItem = (FileInfo) getItem(position);
      if (tv != null && nextItem != null) {
        tv.setText(mActivity.getString(R.string.next_page) + " >>>");
        TypedArray a =
            mActivity
                .getTheme()
                .obtainStyledAttributes(new int[] {R.attr.colorIcon});
        int colorIcon = a.getColor(0, Color.GRAY);
        a.recycle();
        tv.setTextColor(mActivity.getTextColor(colorIcon));
      }
      return view;
    }
    if (convertView == null) {
      if (vt == VIEW_TYPE_LEVEL_UP)
        view = fb.mInflater.inflate(R.layout.browser_item_parent_dir, null);
      else if (vt == VIEW_TYPE_DIRECTORY)
        view = fb.mInflater.inflate(R.layout.browser_item_folder, null);
      else if (vt == VIEW_TYPE_DIRECTORY_LITRES)
        view = fb.mInflater.inflate(R.layout.browser_item_folder_litres, null);
      else if (vt == VIEW_TYPE_DIRECTORY_LITRES_1BTN)
        view = fb.mInflater.inflate(R.layout.browser_item_folder_litres_1btn, null);
      else if (vt == VIEW_TYPE_DIRECTORY_LITRES_2BTN)
        view = fb.mInflater.inflate(R.layout.browser_item_folder_litres_2btn, null);
      else if (vt == VIEW_TYPE_FILE_SIMPLE)
        view = fb.mInflater.inflate(R.layout.browser_item_book_simple, null);
      else if (vt == VIEW_TYPE_OPDS_BOOK)
        view = fb.mInflater.inflate(R.layout.browser_item_opds_book, null);
      else if (vt == VIEW_TYPE_STUB) view = fb.mInflater.inflate(R.layout.browser_item_stub, null);
      else view = fb.mInflater.inflate(R.layout.browser_item_book, null);
      holder = new ViewHolder();
      holder.image = view.findViewById(R.id.book_icon);
      holder.name = view.findViewById(R.id.book_name);
      holder.author = view.findViewById(R.id.book_author);
      holder.series = view.findViewById(R.id.book_series);
      holder.filename = view.findViewById(R.id.book_filename);
      holder.field1 = view.findViewById(R.id.browser_item_field1);
      holder.field2 = view.findViewById(R.id.browser_item_field2);
      holder.fbody = view.findViewById(R.id.browser_item_body);
      // holder.field2.setTextSize(2);
      holder.linearLayoutF1and2 = view.findViewById(R.id.browser_item_fields1_and_2);
      holder.linkToFile = view.findViewById(R.id.linkToFile);
      holder.fieldState = view.findViewById(R.id.browser_item_field_state);
      holder.llTags = view.findViewById(R.id.ll_tags);
      holder.imageAddInfo = view.findViewById(R.id.btn_option_add_info);
      holder.browserItemBtnsBody = view.findViewById(R.id.browser_item_btns_body);
      holder.imageAddMenu = view.findViewById(R.id.btn_add_menu);
      holder.imageFavFolder = view.findViewById(R.id.btn_fav_folder);
      holder.btn1 = view.findViewById(R.id.btn_1);
      holder.btn2 = view.findViewById(R.id.btn_2);
      // holder.field3 = (TextView)view.findViewById(R.id.browser_item_field3);
      // CR infoButton - we dont use it, KR have its own UI here
      // holder.infoButton = view.findViewById(R.id.browser_item_button_info);
      view.setTag(holder);
    } else {
      view = convertView;
      holder = (ViewHolder) view.getTag();
    }
    holder.viewType = vt;
    FileInfo item = (FileInfo) getItem(position);
    FileInfo parentItem = null; // item!=null ? item.parent : null;
    if (vt == VIEW_TYPE_LEVEL_UP) {
      item = null;
      parentItem = fb.currDirectoryFiltered;
    }
    if (vt == VIEW_TYPE_STUB) {
      item = null;
      parentItem = fb.currDirectoryFiltered;
    }
    holder.setItem(item, parentItem);
    //			if ( DeviceInfo.FORCE_HC_THEME ) {
    //				view.setBackgroundColor(Color.WHITE);
    //			}
    return view;
  }

  public int getViewTypeCount() {
    if (fb.currDirectoryFiltered == null) return 1;
    return VIEW_TYPE_COUNT;
  }

  public boolean hasStableIds() {
    return true;
  }

  public boolean isEmpty() {
    if (fb.currDirectoryFiltered == null) return true;
    return fb.mScanner.mFileList.size() == 0;
  }
}
