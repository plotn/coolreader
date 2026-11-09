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

import static org.coolreader.crengine.FileInfo.AUTHORS_TAG;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.zip.CRC32;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.cloud.CloudAction;
import org.coolreader.cloud.dropbox.DBXInputTokenDialog;
import org.coolreader.cloud.litres.LitresCredentialsDialog;
import org.coolreader.cloud.litres.LitresMainDialog;
import org.coolreader.cloud.yandex.YNDInputTokenDialog;
import org.coolreader.db.CRDBService;
import org.coolreader.dic.DictsDlg;
import org.coolreader.layouts.FlowLayout;
import org.coolreader.options.OptionsDialog;
import org.coolreader.utils.FileUtils;
import org.coolreader.utils.StorageDirectory;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

public class CRRootView extends ViewGroup {

  private final View[] tabPanels = new View[4];
  private final LinearLayout[] tabButtons = new LinearLayout[4];
  private final TextView[] tabLabels = new TextView[4];
  private final ImageView[] tabIcons = new ImageView[4];
  private int currentTab = 0;
  private LinearLayout mOpdsPanel;
  private int opdsSortMode = 0;
  private Button mSortAzButton;
  private Button mSortRecentButton;

  public static final Logger log = L.create("cr");

  boolean isEInk = false;
  HashMap<Integer, Integer> themeColors;
  public boolean needRefreshOnlineCatalogs = false;
  private final CoolReader mActivity;
  public ViewGroup mView;
  public LinearLayout mCurrentBook;
  public TableLayout mRecentHead;
  public LinearLayout mRecentScrl;
  public LinearLayout mFilesystemHead;
  public FlowLayout mFilesystemFl;
  public HorizontalScrollView mFilesystemScrl;
  public TableLayout mLibraryHead;
  public LinearLayout mLibraryFl;
  public HorizontalScrollView mLibraryScrl;
  public TableLayout mLibraryQSearch;
  public TableLayout mOpdsHead;
  public LinearLayout mOpdsFl;
  public HorizontalScrollView mOpdsScrl;
  public View mDelimitier1;
  public View mDelimitier2;
  public View mDelimitier3;
  public View mDelimitier4;
  public View mDelimitier5;
  private ViewGroup mRecentBooksContainer;
  private TextView mTextFilesystem;
  private ImageView mImgFilesystem;
  private boolean bFilesystemHidden = false;
  private ViewGroup mFilesystemContainer;
  private TextView mTextLibrary;
  private ImageView mImgLibrary;
  private boolean bLibraryHidden = false;
  private ViewGroup mLibraryContainer;
  private TextView mTextOnlineCatalogs;
  private ImageView mImgOnlineCatalogs;
  private TextView mTextSortAZ;
  private ImageView mImgSortAZ;
  private boolean bOnlineCatalogsHidden = false;
  private boolean bOnlineCatalogsSortAZ = false;
  private boolean bLitresHidden = false;
  private ViewGroup mOnlineCatalogsContainer;
  private Button btnCalendar;
  private Button btnStateToRead;
  private Button btnStateReading;
  private Button btnStateFinished;
  private Button btnRecentToRead;
  private Button btnRecentReading;
  private Button btnRecentFinished;
  private boolean bRecentToRead = true;
  private boolean bRecentReading = true;
  private boolean bRecentFinished = true;
  private final CoverpageManager mCoverpageManager;
  private final int coverWidth;
  private final int coverHeight;
  private final int currentCoverWidth;
  private final int currentCoverHeight;
  private BookInfo currentBook;
  // private CoverpageReadyListener coverpageListener;
  private int fsType;
  private int libType;
  private int opdsType;
  public ArrayList<FileInfo> lastRecentFiles = new ArrayList<>();

  public CRRootView(CoolReader activity) {
    super(activity);
    this.mActivity = activity;
    isEInk = DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink());
    themeColors = Utils.getThemeColors(activity, isEInk);
    this.setLayoutParams(new LayoutParams(LayoutParams.FILL_PARENT, LayoutParams.FILL_PARENT));
    this.mCoverpageManager = Services.getCoverpageManager();
    this.mCoverpageManager.setmCoolReader(mActivity);
    //		coverpageListener = files -> {
    //			onCoverpagesReady(files);
    //		};
    //		this.mCoverpageManager.addCoverpageReadyListener(coverpageListener);
    android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
    mActivity.getWindowManager().getDefaultDisplay().getMetrics(dm);
    float density = dm.density > 0 ? dm.density : 1f;
    int minScreen = Math.min(dm.widthPixels, dm.heightPixels);
    int originalH = minScreen / 4;
    int originalW = originalH * 3 / 4;
    currentCoverWidth = originalW;
    currentCoverHeight = originalH;
    int h = minScreen / 4;
    // E-ink screens have a much larger physical pixel pitch here: give them 15% smaller
    // covers, and cap the size in dp so high-density phones keep their current size.
    if (isEInk) h = h * 85 / 100;
    h = Math.min(h, (int) (180 * density));
    int w = h * 3 / 4;
    coverWidth = w;
    coverHeight = h;
    setFocusable(true);
    setFocusableInTouchMode(true);
    createViews();
  }

  private long menuDownTs = 0;
  private long backDownTs = 0;

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    if (event.getKeyCode() == KeyEvent.KEYCODE_MENU) {
      // L.v("CRRootView.onKeyDown(" + keyCode + ")");
      if (event.getRepeatCount() == 0) menuDownTs = Utils.timeStamp();
      return true;
    }
    if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
      // L.v("CRRootView.onKeyDown(" + keyCode + ")");
      if (event.getRepeatCount() == 0) backDownTs = Utils.timeStamp();
      return true;
    }
    return super.onKeyDown(keyCode, event);
  }

  @Override
  public boolean onKeyUp(int keyCode, KeyEvent event) {
    if (event.getKeyCode() == KeyEvent.KEYCODE_MENU) {
      long duration = Utils.timeInterval(menuDownTs);
      L.v("CRRootView.onKeyUp(" + keyCode + ") duration = " + duration);
      if (duration > 700 && duration < 10000)
        mActivity.showOptionsDialog(OptionsDialog.Mode.READER);
      else showMenu();
      return true;
    }
    if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
      // prevents from closing when dialog was closed
      if ((System.currentTimeMillis() - mActivity.mLastDialogClosed) < 2000) return true;
      long duration = Utils.timeInterval(backDownTs);
      L.v("CRRootView.onKeyUp(" + keyCode + ") duration = " + duration);
      if (duration > 700 && duration < 10000 || !mActivity.isBookOpened()) {
        mActivity.finish();
        return true;
      } else {
        // mActivity.showReader(); // plotn - bad logic, we will press true back
        mActivity.onBackPressed();
        return true;
      }
    }
    return super.onKeyUp(keyCode, event);
  }

  private InterfaceTheme lastTheme;

  public void onThemeChange(InterfaceTheme theme) {
    if (lastTheme != theme) {
      lastTheme = theme;
      createViews();
    }
  }

  public void onClose() {
    // this.mCoverpageManager.removeCoverpageReadyListener(coverpageListener);
    // coverpageListener = null;
    super.onDetachedFromWindow();
  }

  private void setBookInfoItem(ViewGroup baseView, int viewId, String value) {
    TextView view = baseView.findViewById(viewId);
    if (view != null) {
      if (value != null && value.length() > 0) {
        view.setText(value);
      } else {
        view.setText("");
      }
    }
  }

  public void refreshCurrentBook() {
    updateCurrentBook(Services.getHistory().getLastBook());
  }

  public void refreshHistory() {
    log.i(
        "refreshHistory: last="
            + (Services.getHistory().getLastBook() == null
                ? "null"
                : Services.getHistory().getLastBook().getFileInfo().getPathName()));
    updateCurrentBook(Services.getHistory().getLastBook());
  }

  private void updateCurrentBook(BookInfo book) {
    currentBook = book;

    // set current book cover page
    ImageView cover = mView.findViewById(R.id.book_cover);
    if (currentBook != null) bindCurrentBook(cover);
    else clearCurrentBook(cover);
  }

  private void bindCurrentBook(ImageView cover) {
    FileInfo item = currentBook.getFileInfo();
    log.i("bindCurrentBook cover path: " + item.pathname);
    mCoverpageManager.invalidate(item);
    cover.setImageDrawable(
        mCoverpageManager.getCoverpageDrawableFor(
            mActivity.getDB(), item, currentCoverWidth, currentCoverHeight));
    cover.setMinimumHeight(currentCoverHeight);
    cover.setMinimumWidth(currentCoverWidth);
    cover.setMaxHeight(currentCoverHeight);
    cover.setMaxWidth(currentCoverWidth);
    cover.setTag(new CoverpageManager.ImageItem(item, currentCoverWidth, currentCoverHeight));

    setBookInfoItem(mView, R.id.lbl_book_author, Utils.formatAuthors(item.getAuthors()));
    setBookInfoItem(mView, R.id.lbl_book_title, currentBook.getFileInfo().title);
    setBookInfoItem(
        mView, R.id.lbl_book_series, Utils.formatSeries(item.series, item.seriesNumber));
    String state = Utils.formatReadingState(mActivity, item);
    int colorBlue = themeColors.get(R.attr.colorThemeBlue);
    int colorGreen = themeColors.get(R.attr.colorThemeGreen);
    int colorGray = themeColors.get(R.attr.colorThemeGray);
    TextView tvInfo = mView.findViewById(R.id.lbl_book_info1);
    int n = item.getReadingState();
    tvInfo.setTag("notint");
    if (n == FileInfo.STATE_READING) tvInfo.setTextColor(colorGreen);
    else if (n == FileInfo.STATE_TO_READ) tvInfo.setTextColor(colorBlue);
    else if (n == FileInfo.STATE_FINISHED) tvInfo.setTextColor(colorGray);
    setBookInfoItem(mView, R.id.lbl_book_info1, state);
    state = " " + Utils.formatFileInfo(mActivity, item) + " ";
    if (Services.getHistory() != null)
      state =
          state + " " + Utils.formatLastPosition(mActivity, Services.getHistory().getLastPos(item));
    setBookInfoItem(mView, R.id.lbl_book_info, state);
  }

  private void clearCurrentBook(ImageView cover) {
    log.w("No current book in history");
    cover.setImageDrawable(null);
    cover.setMinimumHeight(0);
    cover.setMinimumWidth(0);
    cover.setMaxHeight(0);
    cover.setMaxWidth(0);

    setBookInfoItem(mView, R.id.lbl_book_author, "");
    setBookInfoItem(mView, R.id.lbl_book_title, "No last book"); // TODO: i18n
    setBookInfoItem(mView, R.id.lbl_book_series, "");
  }

  private static final int MAX_RECENT_BOOKS = 16;

  private void addRecentToRow(LinearLayout row, View item, int densityPx) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    int hGap = Math.max(4, (int) (6 * densityPx));
    int vGap = Math.max(2, (int) (4 * densityPx));
    lp.leftMargin = hGap;
    lp.rightMargin = hGap;
    lp.topMargin = vGap / 2;
    lp.bottomMargin = vGap / 2;
    item.setLayoutParams(lp);
    row.addView(item);
  }

  private void updateRecentBooks(ArrayList<BookInfo> booksF) {
    if (mRecentBooksContainer == null) return;
    ArrayList<BookInfo> books = filterRecentBooks(booksF);
    int colorBlue = themeColors.get(R.attr.colorThemeBlue);
    int colorGreen = themeColors.get(R.attr.colorThemeGreen);
    int colorGray = themeColors.get(R.attr.colorThemeGray);
    int colorIcon = themeColors.get(R.attr.colorIcon);
    ArrayList<FileInfo> files = collectRecentFiles(books);
    LayoutInflater inflater = LayoutInflater.from(mActivity);
    mRecentBooksContainer.removeAllViews();
    FileInfo moreItem = null;
    if (!files.isEmpty() && files.get(files.size() - 1).isRecentDir()) {
      moreItem = files.remove(files.size() - 1);
    }
    int screenW = mActivity.getResources().getDisplayMetrics().widthPixels;
    int margin = (int) (8 * mActivity.getResources().getDisplayMetrics().density);
    int densityPx = (int) mActivity.getResources().getDisplayMetrics().density;
    int columnW = Math.max(1, coverWidth + (int) (12 * mActivity.getResources().getDisplayMetrics().density));
    int maxCols = Math.max(2, (screenW - margin) / columnW);
    int maxItems = maxCols * 2;
    boolean overflow = files.size() > maxItems || moreItem != null;
    if (overflow) {
      int keep = Math.max(1, maxItems - 1);
      while (files.size() > keep) files.remove(files.size() - 1);
      if (moreItem == null && Services.getScanner() != null)
        moreItem = Services.getScanner().createRecentRoot();
    }
    for (int row = 0; row < 2; row++) {
      LinearLayout rowView = new LinearLayout(mActivity);
      rowView.setOrientation(LinearLayout.HORIZONTAL);
      rowView.setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
      int start = row * maxCols;
      for (int col = 0; col < maxCols; col++) {
        int idx = start + col;
        if (idx < files.size()) {
          addRecentToRow(rowView, createRecentBookItem(inflater, files.get(idx), colorBlue,
              colorGreen, colorGray, colorIcon), densityPx);
        } else if (overflow && row == 1 && col == maxCols - 1 && moreItem != null) {
          addRecentToRow(rowView, createRecentBookItem(inflater, moreItem, colorBlue, colorGreen,
              colorGray, colorIcon), densityPx);
        }
      }
      mRecentBooksContainer.addView(rowView);
    }
    mRecentBooksContainer.invalidate();
  }

  private ArrayList<BookInfo> filterRecentBooks(ArrayList<BookInfo> booksF) {
    ArrayList<BookInfo> books = new ArrayList<>();
    boolean bFirst = true;
    for (BookInfo bi : booksF) {
      boolean bSkip = false;
      int n = bi.getFileInfo().getReadingState();
      if ((n == FileInfo.STATE_READING) && (!bRecentReading)) bSkip = true;
      if ((n == FileInfo.STATE_TO_READ) && (!bRecentToRead)) bSkip = true;
      if ((n == FileInfo.STATE_FINISHED) && (!bRecentFinished)) bSkip = true;
      if (bFirst) bSkip = false;
      bFirst = false;
      if (!bSkip) books.add(bi);
    }
    return books;
  }

  private ArrayList<FileInfo> collectRecentFiles(ArrayList<BookInfo> books) {
    lastRecentFiles.clear();
    for (int i = 0; i < books.size(); i++) lastRecentFiles.add(books.get(i).getFileInfo());
    ArrayList<FileInfo> files = new ArrayList<>();
    for (int i = 1; i <= MAX_RECENT_BOOKS && i < books.size(); i++)
      files.add(books.get(i).getFileInfo());
    if (books.size() > MAX_RECENT_BOOKS && Services.getScanner() != null)
      files.add(Services.getScanner().createRecentRoot());
    return files;
  }

  private View createRecentBookItem(
      LayoutInflater inflater,
      final FileInfo item,
      int colorBlue,
      int colorGreen,
      int colorGray,
      int colorIcon) {
    final View view = inflater.inflate(R.layout.root_item_recent_book, null);
    ImageView cover = view.findViewById(R.id.book_cover);
    TextView label = view.findViewById(R.id.book_name);
    cover.setMinimumHeight(coverHeight);
    cover.setMaxHeight(coverHeight);
    cover.setMaxWidth(coverWidth);
    if (item.isRecentDir()) {
      cover.setImageResource(
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.cr3_button_next_drawable, R.drawable.cr3_button_next));
      mActivity.tintViewIcons(cover, true);
      if (label != null) {
        label.setText("More...");
        label.setTextColor(mActivity.getTextColor(colorIcon));
      }
      view.setOnClickListener(v -> mActivity.showRecentBooks());
    } else {
      cover.setMinimumWidth(coverWidth);
      cover.setTag(new CoverpageManager.ImageItem(item, coverWidth, coverHeight));
      cover.setImageDrawable(
          mCoverpageManager.getCoverpageDrawableFor(
              mActivity.getDB(), item, coverWidth, coverHeight));
      if (label != null) {
        String title = item.title;
        String authors = Utils.formatAuthors(item.getAuthors());
        String s = item.getFileNameToDisplay();
        if (!Utils.empty(title) && !Utils.empty(authors)) s = title + " - " + authors;
        else if (!Utils.empty(title)) s = title;
        else if (!Utils.empty(authors)) s = authors;
        label.setMinLines(2);
        label.setText(s != null ? s : "");
        label.setTextColor(mActivity.getTextColor(colorIcon));
        int n = item.getReadingState();
        if (n == FileInfo.STATE_READING) label.setTextColor(colorGreen);
        else if (n == FileInfo.STATE_TO_READ) label.setTextColor(colorBlue);
        else if (n == FileInfo.STATE_FINISHED) label.setTextColor(colorGray);
        label.setMaxWidth(coverWidth);
      }
      view.setOnClickListener(v -> mActivity.loadDocument(item, true));
      view.setOnLongClickListener(v -> {
        mActivity.editBookInfo(Services.getScanner().createRecentRoot(), item,
            () -> refreshRecentBooks(true));
        return true;
      });
    }
    return view;
  }

  public void refreshRecentBooks() { refreshRecentBooks(true); }

  public void refreshRecentBooks(boolean updateCurrent) {
    BackgroundThread.instance()
        .postGUI(() ->
            mActivity.waitForCRDBService(() -> {
              if (Services.getHistory() != null && mActivity.getDB() != null)
                Services.getHistory()
                    .getOrLoadRecentBooks(
                        mActivity.getDB(),
                        new CRDBService.RecentBooksLoadingCallback() {

                          @Override
                          public void onRecentBooksListLoadBegin() {}

                          @Override
                          public void onRecentBooksListLoaded(ArrayList<BookInfo> bookList) {
                            if (updateCurrent)
                              updateCurrentBook(
                                  bookList != null && bookList.size() > 0 ? bookList.get(0) : null);
                            updateRecentBooks(bookList);
                          }
                        });
            }));
  }

  public void refreshOnlineCatalogs(boolean readSetting) {
    needRefreshOnlineCatalogs = false;
    bOnlineCatalogsHidden = false;
    bLitresHidden = false;
    mActivity.waitForCRDBService(() ->
        mActivity
            .getDB()
            .loadOPDSCatalogs(catalogs -> updateOnlineCatalogs(catalogs, readSetting)));
  }

  public void refreshFileSystemFolders(boolean readSetting) {
    ArrayList<FileInfo> folders = Services.getFileSystemFolders().getFileSystemFolders();
    File f =
        new File(
            Environment.getExternalStorageDirectory().toString()
                + File.separator
                + Environment.DIRECTORY_DOWNLOADS);
    if ((f.exists()) && (folders != null)) {
      String label = f.getName();
      FileInfo fiDownl = new FileInfo(f);
      fiDownl.isDirectory = true;
      fiDownl.setType(FileInfo.TYPE_DOWNLOAD_DIR);
      fiDownl.setTitle(label);
      folders.add(fiDownl);
    }
    updateFilesystems(folders);
    bFilesystemHidden = false;
    if (fsType == 1)
      if (readSetting)
        bFilesystemHidden =
            mActivity.settings().getBool(Settings.PROP_APP_ROOT_VIEW_FS_SECTION_HIDE, false);
    if (bFilesystemHidden) {
      mFilesystemContainer.removeAllViews();
      Drawable d = mActivity.getResources().getDrawable(R.drawable.icons8_toc_item_collapsed);
      mImgFilesystem.setImageDrawable(d);
      mActivity.tintViewIcons(mImgFilesystem);
    }
  }

  public static ArrayList<FileInfo> lastCatalogs = new ArrayList<>();

  private void updateOnlineCatalogs(ArrayList<FileInfo> catalogs, boolean readSetting) {
    if (mOnlineCatalogsContainer == null) return;
    int colorIcon = themeColors.get(R.attr.colorIcon);
    int colorIconL = themeColors.get(R.attr.colorIconL);
    String lang = mActivity.getCurrentLanguage();
    if (readSetting)
      bLitresHidden = mActivity.settings().getBool(Settings.PROP_CLOUD_LITRES_DISABLED, false);
    if (Services.getScanner() == null) return;
    FileInfo opdsRoot = Services.getScanner().getOPDSRoot();
    // Manage / LitRes / Calibre are not shown as catalog cards yet.
    catalogs.remove(opdsRoot);
    catalogs.removeIf(item -> item.isLitresDir() || item.isCalibreRoot());
    lastCatalogs = catalogs;

    LayoutInflater inflater = LayoutInflater.from(mActivity);
    mOnlineCatalogsContainer.removeAllViews();
    if (readSetting) {
      opdsSortMode =
          mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_OPDS_SORT, 0);
    }
    Collections.sort(catalogs, (o1, o2) -> {
      // Dead/unreachable catalogs are always at the bottom, then the chosen sort applies.
      int dead1 = o1.was_error == 1 ? 1 : 0;
      int dead2 = o2.was_error == 1 ? 1 : 0;
      if (dead1 != dead2) return Integer.compare(dead1, dead2);
      if (opdsSortMode == 0)
        return o1.getFilename().compareToIgnoreCase(o2.getFilename());
      int r = Long.compare(o2.lastAccessTime, o1.lastAccessTime);
      return r != 0 ? r : o1.getFilename().compareToIgnoreCase(o2.getFilename());
    });
    updateSortButtons();
    ArrayList<View> catalogViews = new ArrayList<>();
    for (final FileInfo item : catalogs) {
      int opdsType = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_OPDS_SECTION_TYPE, 1);
      catalogViews.add(createOnlineCatalogItem(inflater, opdsType, item, colorIcon));
    }
    addTwoColumnViews(mOnlineCatalogsContainer, catalogViews, false);
    mOnlineCatalogsContainer.invalidate();
    updateOnlineCatalogsHeader(readSetting);
  }

  private View createOnlineCatalogItem(
      LayoutInflater inflater, int opdsType, final FileInfo item, int colorIcon) {
    int itemLayout = R.layout.root_item_library_h;
    if (opdsType == 2) itemLayout = R.layout.root_item_online_catalog;
    final View view = inflater.inflate(itemLayout, null);
    ImageView icon = view.findViewById(R.id.item_icon);
    setImageResource(
        icon,
        Utils.resolveResourceIdByAttr(
            mActivity,
            R.attr.cr3_browser_folder_authors_drawable,
            R.drawable.cr3_browser_folder_authors),
        opdsType == 2);
    TextView label = view.findViewById(R.id.item_name);
    if (item.isOPDSRoot()) {
      setImageResource(
          icon,
          Utils.resolveResourceIdByAttr(
              mActivity,
              R.attr.cr3_browser_folder_opds_add_drawable,
              R.drawable.cr3_browser_folder_opds_add),
          opdsType == 2);
      mActivity.tintViewIcons(icon, true);
      label.setText(mActivity.getString(R.string.str_manage));
      label.setTypeface(Typeface.DEFAULT_BOLD);
      label.setTextColor(mActivity.getTextColor(colorIcon));
      view.setOnClickListener(v -> showAddCatalogMenu(icon, mView));
    } else if (item.isLitresDir()) {
      setImageResource(icon, R.drawable.litres, opdsType == 2);
      label.setText(item.getFilename());
      label.setTextColor(mActivity.getTextColor(colorIcon));
      view.setOnLongClickListener(v -> {
        mActivity.litresCredentialsDialog = new LitresCredentialsDialog(mActivity);
        mActivity.litresCredentialsDialog.show();
        return true;
      });
      view.setOnClickListener(v -> {
        LitresMainDialog litresMainDialog = new LitresMainDialog(mActivity, FileBrowser.saveParams);
        litresMainDialog.show();
      });
    } else {
      if (label != null) {
        label.setText(item.getFileNameToDisplay());
        if (item.was_error == 1) {
          label.setTextColor(
              Color.argb(100, Color.red(colorIcon), Color.green(colorIcon), Color.blue(colorIcon)));
        } else label.setTextColor(mActivity.getTextColor(colorIcon));
        label.setMaxWidth(coverWidth * 3 / 2);
      }

      if (label.getText().toString().toLowerCase().contains("gutenberg"))
        setImageResource(icon, R.drawable.projectgutenberg, opdsType == 2);
      else if (label.getText().toString().toLowerCase().contains("legimi"))
        setImageResource(icon, R.drawable.legimi, opdsType == 2);
      else if (label.getText().toString().toLowerCase().matches(".*revues.*org.*"))
        setImageResource(icon, R.drawable.revues_org, opdsType == 2);
      else if (label.getText().toString().toLowerCase().matches(".*libres.*et.*gratuits.*"))
        setImageResource(icon, R.drawable.ebooks_gratuits, opdsType == 2);
      else if (label.getText().toString().toLowerCase().matches(".*internet.*archive.*"))
        setImageResource(icon, R.drawable.internet_archive, opdsType == 2);
      else if (label.getText().toString().toLowerCase().matches(".*feed.*books.*"))
        setImageResource(icon, R.drawable.feedbooks, opdsType == 2);
      else if (label.getText().toString().toLowerCase().matches(".*flibusta.*"))
        setImageResource(icon, R.drawable.flibusta, opdsType == 2);
      else if (label.getText().toString().toLowerCase().contains("manybooks"))
        setImageResource(icon, R.drawable.manybooks, opdsType == 2);
      else if (label.getText().toString().toLowerCase().contains("smashwords"))
        setImageResource(icon, R.drawable.smashwords, opdsType == 2);
      else if (label.getText().toString().toLowerCase().contains("webnovel"))
        setImageResource(icon, R.drawable.webnovel, opdsType == 2);
      else mActivity.tintViewIcons(icon, true);
      findIconForCatalog(item, icon);
      view.setOnClickListener(v -> {
        if (item.isCalibreRoot()) {
          showCalibreMenu(icon, mView, item);
        } else mActivity.showCatalog(item, "");
      });
      view.setOnLongClickListener(v -> {
        mActivity.editOPDSCatalog(item);
        return true;
      });
    }
    return view;
  }

  private void updateOnlineCatalogsHeader(boolean readSetting) {
    if (readSetting) {
      if (opdsType == 1)
        bOnlineCatalogsHidden =
            mActivity.settings().getBool(Settings.PROP_APP_ROOT_VIEW_OPDS_SECTION_HIDE, false);
      bLitresHidden = mActivity.settings().getBool(Settings.PROP_CLOUD_LITRES_DISABLED, false);
    }
    if (bOnlineCatalogsHidden) {
      mOnlineCatalogsContainer.removeAllViews();
      Drawable d = mActivity.getResources().getDrawable(R.drawable.icons8_toc_item_collapsed);
      mImgOnlineCatalogs.setImageDrawable(d);
      mActivity.tintViewIcons(mImgOnlineCatalogs);
    }
    mImgSortAZ.setImageDrawable(null);
    mTextSortAZ.setVisibility(bOnlineCatalogsHidden ? View.INVISIBLE : View.VISIBLE);
    if (bOnlineCatalogsSortAZ && (!bOnlineCatalogsHidden)) {
      Drawable d = mActivity.getResources().getDrawable(R.drawable.icons8_check_no_frame);
      mImgSortAZ.setImageDrawable(d);
      mActivity.tintViewIcons(mImgSortAZ);
    }
  }

  private void addTextViewSpacing(ViewGroup v) {
    LinearLayout.LayoutParams llp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    llp.setMargins(4, 4, 4, 4);
    TextView tv = new TextView(mActivity);
    tv.setText(" ");
    tv.setPadding(5, 1, 1, 1);
    tv.setLayoutParams(llp);
    v.addView(tv);
  }

  private void reflowFilesystemGrid() {
    ArrayList<View> all = new ArrayList<>();
    ArrayList<View> favorites = new ArrayList<>();
    ArrayList<FileInfo> favoriteDirs = Services.getFileSystemFolders() != null
        ? Services.getFileSystemFolders().getFavoriteFolders() : null;
    for (int i = 0; i < mFilesystemContainer.getChildCount(); i++) {
      View v = mFilesystemContainer.getChildAt(i);
      if (v instanceof TextView && " ".equals(((TextView) v).getText().toString())) continue;
      // After a previous reflow the container holds 2-column rows; flatten them back into
      // items so repeated refreshes keep the order stable.
      if (v instanceof ViewGroup && v.findViewById(R.id.item_icon) == null) {
        ViewGroup group = (ViewGroup) v;
        for (int j = 0; j < group.getChildCount(); j++) {
          View child = group.getChildAt(j);
          if (child.findViewById(R.id.item_icon) == null) continue;
          all.add(child);
        }
        continue;
      }
      Object tag = v.getTag();
      boolean isFav = false;
      if (tag instanceof FileInfo && favoriteDirs != null) {
        for (FileInfo f : favoriteDirs)
          if (f.pathname != null && f.pathname.equals(((FileInfo) tag).pathname)) {
            isFav = true;
            break;
          }
      }
      if (isFav) favorites.add(v);
      else all.add(v);
    }
    java.util.Collections.sort(all, (a, b) -> {
      int ra = fsOrderRank(a);
      int rb = fsOrderRank(b);
      return Integer.compare(ra, rb);
    });
    mFilesystemContainer.removeAllViews();
    addTwoColumnViews(mFilesystemContainer, all);
    View gap = new View(mActivity);
    gap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (12 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    mFilesystemContainer.addView(gap);
    TextView title = new TextView(mActivity);
    title.setText(R.string.scan_favorite_folder);
    title.setTextSize(14);
    title.setGravity(android.view.Gravity.CENTER_VERTICAL);
    title.setTypeface(null, android.graphics.Typeface.BOLD);
    title.setPadding((int) (8 * mActivity.getResources().getDisplayMetrics().density), 0,
        (int) (8 * mActivity.getResources().getDisplayMetrics().density), 0);
    if (isEInk) {
      title.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
      title.setTextColor(Color.BLACK);
    } else {
      int c = themeColors.get(R.attr.colorThemeGray2Contrast);
      title.setBackgroundColor(Color.argb(200, Color.red(c), Color.green(c), Color.blue(c)));
      title.setTextColor(mActivity.getTextColor(themeColors.get(R.attr.colorIcon)));
    }
    title.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (36 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    mFilesystemContainer.addView(title);
    View favGap = new View(mActivity);
    favGap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (6 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    mFilesystemContainer.addView(favGap);
    if (favorites.isEmpty() && (favoriteDirs == null || favoriteDirs.isEmpty())) {
      TextView empty = new TextView(mActivity);
      empty.setText(R.string.favorite_folders_empty);
      empty.setTextSize(13);
      empty.setPadding((int) (8 * mActivity.getResources().getDisplayMetrics().density), 0,
          (int) (8 * mActivity.getResources().getDisplayMetrics().density), 0);
      mFilesystemContainer.addView(empty);
      return;
    }
    addTwoColumnViews(mFilesystemContainer, favorites);
  }

  private int fsOrderRank(View v) {
    Object tag = v.getTag();
    if (tag instanceof FileInfo) {
      FileInfo fi = (FileInfo) tag;
      if (fi.getType() == FileInfo.TYPE_DOWNLOAD_DIR) return 1;
      if (fi.getType() == FileInfo.TYPE_FS_ROOT) return 2;
      return 0; // Books / local book folder
    }
    TextView label = v.findViewById(R.id.item_name);
    String text = label != null ? label.getText().toString() : "";
    if (text.equals(mActivity.getString(R.string.mi_book_system_dialog_short))) return 3;
    if (text.equals(mActivity.getString(R.string.mi_book_opds_root_short))) return 4;
    if (text.equals(mActivity.getString(R.string.open_book_from_y_short))) return 5;
    if (text.equals(mActivity.getString(R.string.open_book_from_dbx_short))) return 6;
    return 99;
  }

  private void addOnlineManagePlate(LinearLayout panel) {
    TextView title = new TextView(mActivity);
    title.setText(R.string.str_manage);
    title.setTextSize(14);
    title.setTypeface(null, android.graphics.Typeface.BOLD);
    title.setGravity(android.view.Gravity.CENTER_VERTICAL);
    int pad = (int) (12 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
    title.setPadding(pad, 0, pad, 0);
    if (isEInk) {
      title.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
      title.setTextColor(Color.BLACK);
    } else {
      int c = themeColors.get(R.attr.colorThemeGray2Contrast);
      title.setBackgroundColor(Color.argb(200, Color.red(c), Color.green(c), Color.blue(c)));
      title.setTextColor(mActivity.getTextColor(themeColors.get(R.attr.colorIcon)));
    }
    title.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (36 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    panel.addView(title);
    View gap = new View(mActivity);
    gap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (6 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    panel.addView(gap);
    Button add = new Button(mActivity);
    add.setText(R.string.add_opds_catalog_short);
    add.setTextSize(14);
    add.setAllCaps(false);
    add.setGravity(android.view.Gravity.LEFT | android.view.Gravity.CENTER_VERTICAL);
    add.setPadding((int) (12 * mActivity.getResources().getDisplayMetrics().density), 0, 0, 0);
    add.setBackgroundResource(0);
    add.setCompoundDrawablesWithIntrinsicBounds(
        ReaderAction.ADD_OPDS_CATALOG.getIconIdWithDef(mActivity), 0, 0, 0);
    add.setCompoundDrawablePadding((int) (8 * mActivity.getResources().getDisplayMetrics().density));
    mActivity.tintViewIcons(add, true);
    add.setOnClickListener(v -> handleAddCatalogMenuAction(ReaderAction.ADD_OPDS_CATALOG));
    add.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (44 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    panel.addView(add);
  }

  private void addTwoColumnViews(ViewGroup container, ArrayList<View> items) {
    addTwoColumnViews(container, items, true);
  }

  private void addTwoColumnViews(ViewGroup container, ArrayList<View> items, boolean fsStyle) {
    // Same column-major fill as Browse library: left column first, then right.
    int half = (items.size() + 1) / 2;
    int fsIcon = (int) (34 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
    for (View v : items) {
      if (v instanceof LinearLayout)
        ((LinearLayout) v).setGravity(android.view.Gravity.CENTER_VERTICAL);
      if (fsStyle) {
        int vPad = (int) (8 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
        v.setPadding(v.getPaddingLeft(), vPad, v.getPaddingRight(), vPad);
      }
      ImageView icon = v.findViewById(R.id.item_icon);
      if (icon != null) icon.setLayoutParams(new LinearLayout.LayoutParams(fsIcon, fsIcon));
      TextView label = v.findViewById(R.id.item_name);
      if (label != null) {
        label.setIncludeFontPadding(false);
        label.setGravity(android.view.Gravity.LEFT | android.view.Gravity.CENTER_VERTICAL);
        label.setSingleLine(true);
        label.setMinWidth(0);
        label.setMaxWidth(Integer.MAX_VALUE);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        labelLp.leftMargin = (int) ((fsStyle ? 6 : 3)
            * mActivity.getResources().getDisplayMetrics().density + 0.5f);
        label.setLayoutParams(labelLp);
      }
    }
    for (int i = 0; i < half; i++) {
      LinearLayout row = new LinearLayout(mActivity);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setWeightSum(2f);
      row.setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
      View left = items.get(i);
      left.setLayoutParams(new LinearLayout.LayoutParams(0,
          LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
      row.addView(left);
      int rightIndex = i + half;
      if (rightIndex < items.size()) {
        View right = items.get(rightIndex);
        right.setLayoutParams(new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(right);
      } else {
        View spacer = new View(mActivity);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(spacer);
      }
      container.addView(row);
    }
  }

  private void updateFilesystems(List<FileInfo> dirs) {
    if (dirs == null) return;
    if (mFilesystemContainer == null) return;

    int colorIcon = themeColors.get(R.attr.colorIcon);
    ensureOTGStorageEntries(dirs);
    //		for (Map.Entry<String, UsbDevice> entry : mActivity.usbDevices.entrySet()) {
    //			String key = entry.getKey();
    //			UsbDevice device = entry.getValue();
    //			FileInfo fi = new FileInfo();
    //			fi.usbDeviceName = key;
    //			fi.usbDevice = device;
    //			fi.pathname = fi.getUsbDeviceLabel();
    //			dirs.add(fi);
    //		}
    if (dirs.size() != 0) {
      int itemLayout = R.layout.root_item_library_h;
      if (fsType == 2) itemLayout = R.layout.root_item_dir;
      LayoutInflater inflater = LayoutInflater.from(mActivity);
      mFilesystemContainer.removeAllViews();
      int idx = 0;
      ImageView icon;
      TextView label;
      View view;

      View viewGD = inflater.inflate(itemLayout, null);
      ImageView iconGD = viewGD.findViewById(R.id.item_icon);
      TextView labelGD = viewGD.findViewById(R.id.item_name);
      setImageResource(
          iconGD,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_google_drive_2, R.drawable.icons8_google_drive_2),
          fsType == 2);
      mActivity.tintViewIcons(iconGD, true);
      labelGD.setText(R.string.open_book_from_gd_short);
      labelGD.setTextColor(mActivity.getTextColor(colorIcon));
      labelGD.setMaxWidth(coverWidth * 25 / 10);
      viewGD.setOnClickListener(v -> {
        if (!FlavourConstants.PREMIUM_FEATURES) {
          mActivity.showToast(R.string.only_in_premium);
          return;
        }
        mActivity.showToast("Coming soon...");
      });
      viewGD.setOnLongClickListener(v -> {
        if (!FlavourConstants.PREMIUM_FEATURES) {
          mActivity.showToast(R.string.only_in_premium);
          return true;
        }
        mActivity.showToast("Coming soon...");
        return true;
      });
      // plotn //not now
      // mFilesystemScroll.addView(viewGD);

      View viewDBX = inflater.inflate(itemLayout, null);
      ImageView iconDBX = viewDBX.findViewById(R.id.item_icon);
      TextView labelDBX = viewDBX.findViewById(R.id.item_name);
      setImageResource(
          iconDBX,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_dropbox_filled, R.drawable.icons8_dropbox_filled),
          fsType == 2);
      mActivity.tintViewIcons(iconDBX, true);
      labelDBX.setText(R.string.open_book_from_dbx_short);
      labelDBX.setTextColor(mActivity.getTextColor(colorIcon));
      labelDBX.setMaxWidth(coverWidth * 25 / 10);
      viewDBX.setOnClickListener(v -> {
        if (!FlavourConstants.PREMIUM_FEATURES) {
          mActivity.showToast(R.string.only_in_premium);
          return;
        }
        CloudAction.dbxOpenBookDialog(mActivity);
      });
      viewDBX.setOnLongClickListener(v -> {
        if (!FlavourConstants.PREMIUM_FEATURES) {
          mActivity.showToast(R.string.only_in_premium);
          return true;
        }
        mActivity.dbxInputTokenDialog = new DBXInputTokenDialog(mActivity);
        mActivity.dbxInputTokenDialog.show();
        return true;
      });
      viewDBX.setTag(R.id.item_name, "fsorder:6");
      mFilesystemContainer.addView(viewDBX);
      addTextViewSpacing(mFilesystemContainer);

      View viewYandex = inflater.inflate(itemLayout, null);
      ImageView iconYandex = viewYandex.findViewById(R.id.item_icon);
      TextView labelYandex = viewYandex.findViewById(R.id.item_name);
      setImageResource(
          iconYandex,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_yandex, R.drawable.icons8_yandex_logo),
          fsType == 2);
      mActivity.tintViewIcons(iconYandex, true);
      labelYandex.setText(R.string.open_book_from_y_short);
      addTextViewSpacing(mFilesystemContainer);
      labelYandex.setTextColor(mActivity.getTextColor(colorIcon));
      labelYandex.setMaxWidth(coverWidth * 25 / 10);
      viewYandex.setOnClickListener(v -> {
        if (!FlavourConstants.PREMIUM_FEATURES) {
          mActivity.showToast(R.string.only_in_premium);
          return;
        }
        CloudAction.yndOpenBookDialog(mActivity, null, true);
      });
      viewYandex.setOnLongClickListener(v -> {
        if (!FlavourConstants.PREMIUM_FEATURES) {
          mActivity.showToast(R.string.only_in_premium);
          return true;
        }
        mActivity.yndInputTokenDialog = new YNDInputTokenDialog(mActivity);
        mActivity.yndInputTokenDialog.show();
        return true;
      });
      viewYandex.setTag(R.id.item_name, "fsorder:5");
      mFilesystemContainer.addView(viewYandex);
      addTextViewSpacing(mFilesystemContainer);

      addStorageDirectoryItems(inflater, itemLayout, colorIcon, dirs);
      View viewOpds = inflater.inflate(itemLayout, null);
      ImageView iconOpds = viewOpds.findViewById(R.id.item_icon);
      TextView labelOpds = viewOpds.findViewById(R.id.item_name);
      setImageResource(
          iconOpds,
          Utils.resolveResourceIdByAttr(
              mActivity,
              R.attr.cr3_browser_folder_opds_drawable,
              R.drawable.icons8_internet_folder_2),
          fsType == 2);
      mActivity.tintViewIcons(iconOpds, true);
      labelOpds.setText(R.string.mi_book_opds_root_short);
      addTextViewSpacing(mFilesystemContainer);
      labelOpds.setTextColor(mActivity.getTextColor(colorIcon));
      labelOpds.setMaxWidth(coverWidth * 25 / 10);
      viewOpds.setOnClickListener(v -> {
        mActivity.showOnlineCatalogs();
      });
      viewOpds.setTag(R.id.item_name, "fsorder:4");
      mFilesystemContainer.addView(viewOpds);
      View viewExternal = inflater.inflate(itemLayout, null);
      ImageView iconExternal = viewExternal.findViewById(R.id.item_icon);
      TextView labelExternal = viewExternal.findViewById(R.id.item_name);
      setImageResource(
          iconExternal,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_system_folder, R.drawable.icons8_system_folder),
          fsType == 2);
      mActivity.tintViewIcons(iconExternal, true);
      labelExternal.setText(R.string.mi_book_system_dialog_short);
      addTextViewSpacing(mFilesystemContainer);
      labelExternal.setTextColor(mActivity.getTextColor(colorIcon));
      labelExternal.setMaxWidth(coverWidth * 25 / 10);
      viewExternal.setOnClickListener(v -> {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        mActivity.mOpenDocumentTreeCommand = mActivity.ODT_CMD_OPEN_FILE;
        mActivity.startActivityForResult(intent, mActivity.REQUEST_CODE_OPEN_DOCUMENT_TREE);
      });
      viewExternal.setTag(R.id.item_name, "fsorder:3");
      mFilesystemContainer.addView(viewExternal);
      addTextViewSpacing(mFilesystemContainer);
      reflowFilesystemGrid();
      mFilesystemContainer.invalidate();
    }
  }

  private void ensureOTGStorageEntries(List<FileInfo> dirs) {
    ArrayList<StorageDirectory> arrStorages = mActivity.getStorageDirectories();
    for (StorageDirectory storageDirectory : arrStorages) {
      //			fi.usbDeviceName = key;
      //			fi.usbDevice = device;
      boolean bFound = false;
      for (FileInfo fi1 : dirs)
        if (fi1.pathname.equals(storageDirectory.mPath)) {
          bFound = true;
          break;
        }
      if (!bFound) {
        FileInfo fi = new FileInfo();
        fi.setFilename("OTG:" + FileUtils.getFileName(storageDirectory.mPath));
        fi.setTitle("OTG:" + FileUtils.getFileName(storageDirectory.mPath));
        fi.pathname = FileInfo.OTG_DIR_PREFIX + storageDirectory.mPath;
        dirs.add(fi);
      }
    }
  }

  private void addStorageDirectoryItems(
      LayoutInflater inflater, int itemLayout, int colorIcon, List<FileInfo> dirs) {
    ImageView icon;
    TextView label;
    View view;
    for (final FileInfo item : dirs) {
      if (item == null) continue;
      view = inflater.inflate(itemLayout, null);
      icon = view.findViewById(R.id.item_icon);
      label = view.findViewById(R.id.item_name);
      if (item.getType() == FileInfo.TYPE_DOWNLOAD_DIR) {
        setImageResource(
            icon,
            Utils.resolveResourceIdByAttr(
                mActivity, R.attr.folder_big_bookmark_drawable, R.drawable.folder_bookmark),
            fsType == 2);
      } else if (item.getType() == FileInfo.TYPE_FS_ROOT) {
        setImageResource(
            icon,
            Utils.resolveResourceIdByAttr(
                mActivity, R.attr.media_flash_microsd_drawable, R.drawable.media_flash_sd_mmc),
            fsType == 2);
      } else {
        setImageResource(
            icon,
            Utils.resolveResourceIdByAttr(
                mActivity, R.attr.folder_big_drawable, R.drawable.folder_blue),
            fsType == 2);
      }
      mActivity.tintViewIcons(icon, true);
      String labText = "";

      if (item.title != null) labText = item.title; //  filename
      else if (item.getType() == FileInfo.TYPE_FS_ROOT
          || item.getType() == FileInfo.TYPE_DOWNLOAD_DIR)
        labText = item.getFilename(); //  filename
      else labText = item.pathname; //  filename
      label.setMaxWidth(coverWidth * 25 / 10);
      label.setTextColor(mActivity.getTextColor(colorIcon));
      view.setTag(item);
      // if (labText.startsWith("OTG:"))
      View finalView = view;
      view.setOnClickListener(v -> {
        Uri uri = mActivity.usbDevices.get(item.pathname);
        if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) && (item.isOTGDir())) {
          if (uri == null) {
            ArrayList<String> sButtons = new ArrayList<>();
            sButtons.add(mActivity.getString(R.string.str_yes));
            sButtons.add(mActivity.getString(R.string.str_no));
            sButtons.add(0, "*" + mActivity.getString(R.string.saf_otg_explanation));
            SomeButtonsToolbarDlg.showDialog(
                mActivity,
                finalView,
                10,
                true,
                "",
                sButtons,
                null,
                (o22, btnPressed) -> {
                  if (btnPressed.equals(mActivity.getString(R.string.str_yes))
                      || (btnPressed.equals("{{timeout}}"))) {
                    Intent safIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    mActivity.mOpenDocumentTreeArg = item;
                    mActivity.mOpenDocumentTreeCommand = mActivity.ODT_CMD_SELECT_OTG;
                    mActivity.startActivityForResult(
                        safIntent, mActivity.REQUEST_CODE_OPEN_DOCUMENT_TREE);
                  }
                });
          } else {
            mActivity.showDirectory(item, "");
          }
        } else mActivity.showDirectory(item, "");
      });
      String[] arrLab = labText.split("/");
      if (arrLab.length > 2) {
        if (!labText.startsWith("OTG:"))
          labText = "../" + arrLab[arrLab.length - 2] + "/" + arrLab[arrLab.length - 1];
        else labText = "OTG:../" + arrLab[arrLab.length - 2] + "/" + arrLab[arrLab.length - 1];
      }
      label.setText(labText);
      label.setTextColor(mActivity.getTextColor(colorIcon));
      view.setOnLongClickListener(view1 -> {
        registerFoldersContextMenu(item);
        return false;
      });
      mFilesystemContainer.addView(view);
      addTextViewSpacing(mFilesystemContainer);
    }
  }

  private void registerFoldersContextMenu(final FileInfo folder) {
    mActivity.registerForContextMenu(mFilesystemContainer);
    mFilesystemContainer.setOnCreateContextMenuListener((contextMenu, view, contextMenuInfo) -> {
      MenuInflater inflater = mActivity.getMenuInflater();
      inflater.inflate(R.menu.cr3_favorite_folder_context_menu, contextMenu);
      boolean isFavorite = folder.getType() == FileInfo.TYPE_NOT_SET;
      final FileSystemFolders service = Services.getFileSystemFolders();
      for (int idx = 0; idx < contextMenu.size(); ++idx) {
        MenuItem item = contextMenu.getItem(idx);
        boolean enabled = isFavorite;
        if (item.getItemId() == R.id.folder_left) {
          enabled = enabled && service.canMove(folder, true);
          if (enabled)
            item.setOnMenuItemClickListener(menuItem -> {
              service.moveFavoriteFolder(mActivity.getDB(), folder, true);
              return true;
            });
        } else if (item.getItemId() == R.id.folder_right) {
          enabled = enabled && service.canMove(folder, false);
          if (enabled)
            item.setOnMenuItemClickListener(menuItem -> {
              service.moveFavoriteFolder(mActivity.getDB(), folder, false);
              return true;
            });
        } else if (item.getItemId() == R.id.folder_remove) {
          if (enabled)
            item.setOnMenuItemClickListener(menuItem -> {
              service.removeFavoriteFolder(mActivity.getDB(), folder);
              return true;
            });
        }
        item.setEnabled(enabled);
      }
    });
  }

  private void setImageResource(ImageView image, int resId, boolean big) {
    if (big) {
      image.setImageResource(resId);
    } else {
      setImageResourceSmall(image, resId);
    }
  }

  private void setImageResourceSmall(ImageView image, int resId) {
    if (resId > 0) {
      Drawable fakeIcon = mActivity.getResources().getDrawable(resId);
      final Bitmap bmp =
          Bitmap.createBitmap(
              fakeIcon.getIntrinsicWidth() * 3 / 4,
              fakeIcon.getIntrinsicHeight() * 3 / 4,
              Bitmap.Config.ARGB_8888);
      final Canvas canvas = new Canvas(bmp);
      fakeIcon.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
      fakeIcon.draw(canvas);
      Bitmap resizedBitmap =
          Bitmap.createScaledBitmap(
              bmp,
              fakeIcon.getIntrinsicWidth() * 3 / 4,
              fakeIcon.getIntrinsicHeight() * 3 / 4,
              false);
      image.setImageBitmap(resizedBitmap);
    }
  }

  private void findIconForCatalog(FileInfo item, ImageView icon) {
    if (!StrUtils.isEmptyStr(item.pathname)) {
      String path = item.pathname.replace(FileInfo.OPDS_DIR_PREFIX, "");
      CRC32 crc = new CRC32();
      crc.update(path.getBytes());
      final String sFName = crc.getValue() + "_icon.png";
      String sDir = "";
      ArrayList<String> tDirs = Engine.getDataDirsExt(Engine.DataDirType.IconDirs, true);
      if (tDirs.size() > 0) sDir = tDirs.get(0);
      if (!StrUtils.isEmptyStr(sDir))
        if ((!sDir.endsWith("/")) && (!sDir.endsWith("\\"))) sDir = sDir + "/";
      if (!StrUtils.isEmptyStr(sDir)) {
        try {
          File f = new File(sDir + sFName);
          if (f.exists()) {
            Bitmap bitmap = BitmapFactory.decodeFile(sDir + sFName);
            icon.setColorFilter(null);
            Bitmap resizedBitmap =
                Bitmap.createScaledBitmap(
                    bitmap,
                    icon.getDrawable().getIntrinsicWidth(),
                    icon.getDrawable().getIntrinsicHeight(),
                    false);
            icon.setImageBitmap(resizedBitmap);
          }
        } catch (Exception e) {
          log.e("Catalog custom icon error: " + e.getMessage());
        }
      }
    }
    //		if (label.getText().toString().toLowerCase().contains("webnovel"))
    //			setImageResourceSmall(icon, R.drawable.webnovel); else
    //			mActivity.tintViewIcons(icon,true);

  }

  private View createLibraryFilterItem(LayoutInflater inflater, int textRes, Button source) {
    View view = inflater.inflate(R.layout.root_item_library_h, null);
    if (view instanceof LinearLayout) {
      LinearLayout ll = (LinearLayout) view;
      ll.setBaselineAligned(false);
      ll.setGravity(android.view.Gravity.CENTER_VERTICAL);
    }
    ImageView icon = view.findViewById(R.id.item_icon);
    TextView label = view.findViewById(R.id.item_name);
    int size = (int) (34 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
    icon.setLayoutParams(new LinearLayout.LayoutParams(size, size));
    icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
    icon.setTranslationX(-2 * mActivity.getResources().getDisplayMetrics().density);
    icon.setImageResource(R.drawable.icons8_toc_item_normal);
    mActivity.tintViewIcons(icon, true);
    label.setText(textRes);
    label.setTextSize(16);
    label.setTextColor(source.getCurrentTextColor());
    label.setSingleLine(true);
    label.setIncludeFontPadding(false);
    label.setGravity(android.view.Gravity.LEFT | android.view.Gravity.CENTER_VERTICAL);
    label.setLayoutParams(new LinearLayout.LayoutParams(0,
        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    label.setTranslationX(-2 * mActivity.getResources().getDisplayMetrics().density);
    view.setOnClickListener(v -> source.performClick());
    return view;
  }

  private void updateLibraryItems(ArrayList<FileInfo> dirs, boolean readSetting) {
    if (mLibraryContainer == null) return;
    int colorIcon = themeColors.get(R.attr.colorIcon);
    int libType = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_LIBRARY_SECTION_TYPE, 1);
    int itemLayout = R.layout.root_item_library_h;
    LayoutInflater inflater = LayoutInflater.from(mActivity);
    mLibraryContainer.removeAllViews();
    ArrayList<View> items = new ArrayList<>();
    ArrayList<FileInfo> maintenance = new ArrayList<>();
    ArrayList<View> regular = new ArrayList<>();
    FileInfo findItem = null;
    for (final FileInfo item : dirs) {
      if (item.isRescanShortcut() || item.isCalcLibraryStatsShortcut())
        maintenance.add(item);
      else if (item.isSearchShortcut())
        findItem = item;
      else
        regular.add(createLibraryItem(inflater, item, itemLayout, libType, colorIcon));
    }
    // Filters and Find are ordinary cells of the same grid, in the requested order.
    if (btnStateToRead != null)
      items.add(createLibraryFilterItem(inflater, R.string.book_state_toread,
          btnStateToRead));
    if (btnStateReading != null)
      items.add(createLibraryFilterItem(inflater, R.string.book_state_reading,
          btnStateReading));
    if (btnStateFinished != null)
      items.add(createLibraryFilterItem(inflater, R.string.book_state_finished,
          btnStateFinished));
    if (findItem != null)
      items.add(createLibraryItem(inflater, findItem, itemLayout, libType, colorIcon));
    items.addAll(regular);

    // Fill the left column first, then the right: both columns have the same number
    // of entries (for an even list), instead of interleaving rows.
    int half = (items.size() + 1) / 2;
    for (int i = 0; i < half; i++) {
      LinearLayout row = new LinearLayout(mActivity);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setWeightSum(2f);
      row.setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
      View left = items.get(i);
      left.setLayoutParams(new LinearLayout.LayoutParams(0,
          LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
      row.addView(left);
      int rightIndex = i + half;
      if (rightIndex < items.size()) {
        View right = items.get(rightIndex);
        right.setLayoutParams(new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(right);
      } else {
        View spacer = new View(mActivity);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(spacer);
      }
      mLibraryContainer.addView(row);
    }
    if (!maintenance.isEmpty()) {
      View gap = new View(mActivity);
      gap.setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT,
          (int) (12 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
      mLibraryContainer.addView(gap);
      TextView maintTitle = new TextView(mActivity);
      maintTitle.setText(R.string.library_maintenance);
      maintTitle.setTextSize(14);
      maintTitle.setTypeface(null, android.graphics.Typeface.BOLD);
      maintTitle.setGravity(android.view.Gravity.CENTER_VERTICAL);
      int mp = (int) (12 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
      maintTitle.setPadding(mp, 0, mp, 0);
      if (isEInk) {
        maintTitle.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
        maintTitle.setTextColor(Color.BLACK);
      } else {
        int c = themeColors.get(R.attr.colorThemeGray2Contrast);
        maintTitle.setBackgroundColor(Color.argb(200, Color.red(c), Color.green(c), Color.blue(c)));
        maintTitle.setTextColor(mActivity.getTextColor(themeColors.get(R.attr.colorIcon)));
      }
      maintTitle.setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT, (int) (36 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
      mLibraryContainer.addView(maintTitle);
      View maintGap = new View(mActivity);
      maintGap.setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT,
          (int) (6 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
      mLibraryContainer.addView(maintGap);
      LinearLayout maintRow = new LinearLayout(mActivity);
      maintRow.setOrientation(LinearLayout.HORIZONTAL);
      for (int i = 0; i < maintenance.size(); i++) {
        View v = createLibraryItem(inflater, maintenance.get(i), itemLayout, libType, colorIcon);
        v.setLayoutParams(new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        maintRow.addView(v);
      }
      if (maintenance.size() == 1) {
        View spacer = new View(mActivity);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        maintRow.addView(spacer);
      }
      mLibraryContainer.addView(maintRow);
      View bottomGap = new View(mActivity);
      bottomGap.setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT,
          (int) (12 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
      mLibraryContainer.addView(bottomGap);
    }
    mLibraryContainer.invalidate();
    applyLibraryHiddenState(readSetting, libType);
  }

  private void applyLibraryItemIcon(ImageView image, FileInfo item, int libType) {
    if (item.isRescanShortcut())
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_folder_scan, R.drawable.icons8_folder_scan),
          libType == 2);
    if (item.isCalcLibraryStatsShortcut())
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_db_stats, R.drawable.icons8_db_stats),
          libType == 2);
    if (item.isSearchShortcut()) {
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.cr3_browser_find_drawable, R.drawable.cr3_browser_find),
          libType == 2);
    } else if (item.isBooksByRatingRoot())
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_folder_stars, R.drawable.icons8_folder_stars),
          libType == 2);
    else if (item.isBooksByTitleRoot()
        || item.isBooksByLitresCollectionDir()
        || item.isBooksByLitresCollectionRoot()
        || item.isLitresCollection())
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(
              mActivity,
              R.attr.cr3_browser_folder_authors_drawable,
              R.drawable.cr3_browser_folder_authors),
          libType == 2);
    else if (item.isBooksBySeriesRoot())
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_folder_hash, R.drawable.icons8_folder_hash),
          libType == 2);
    else if (item.isBooksByAuthorRoot())
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_folder_author, R.drawable.icons8_folder_author),
          libType == 2);
    else if (item.isBooksByGenreRoot())
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_theatre_mask, R.drawable.icons8_theatre_mask),
          libType == 2);
    else if (item.isBooksByTagRoot())
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(mActivity, R.attr.attr_icons8_tag, R.drawable.icons8_tag),
          libType == 2);
    // else if (item.isBooksByGenreRoot() // CR implementation
    else if (item.isBooksByBookdateRoot()
        || item.isBooksByDocdateRoot()
        || item.isBooksByPublyearRoot()
        || item.isBooksByFiledateRoot())
      setImageResource(
          image,
          Utils.resolveResourceIdByAttr(
              mActivity, R.attr.attr_icons8_folder_year, R.drawable.icons8_folder_year),
          libType == 2);
  }

  private View createLibraryItem(
      LayoutInflater inflater, final FileInfo item, int itemLayout, int libType, int colorIcon) {
    final View view = inflater.inflate(itemLayout, null);
    if (view instanceof LinearLayout)
      ((LinearLayout) view).setGravity(android.view.Gravity.CENTER_VERTICAL);
    ImageView image = view.findViewById(R.id.item_icon);
    TextView label = view.findViewById(R.id.item_name);
    int libIconSize = (int) (34 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
    image.setLayoutParams(new LinearLayout.LayoutParams(libIconSize, libIconSize));
    image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
    setImageResource(
        image,
        Utils.resolveResourceIdByAttr(
            mActivity,
            R.attr.cr3_browser_folder_authors_drawable,
            R.drawable.cr3_browser_folder_authors),
        true);
    applyLibraryItemIcon(image, item, libType);
    mActivity.tintViewIcons(image, true);
    if (label != null) {
      label.setText(item.getFilename());
      label.setTextColor(mActivity.getTextColor(colorIcon));
      label.setSingleLine(true);
      label.setIncludeFontPadding(false);
      label.setGravity(android.view.Gravity.LEFT | android.view.Gravity.CENTER_VERTICAL);
      label.setMinWidth(0);
      label.setMaxWidth(Integer.MAX_VALUE);
      label.setLayoutParams(new LinearLayout.LayoutParams(0,
          LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    }
    // new behavior
    view.setOnClickListener(v -> {
      if (item.isRescanShortcut()) {
        ScanLibraryDialog sld = new ScanLibraryDialog(mActivity);
        sld.show();
      } else if (item.isCalcLibraryStatsShortcut()) {
        mActivity
            .getDB()
            .getLibraryCategStats(o -> {
              mActivity.showToast(R.string.succ_finished);
            });
      } else mActivity.showDirectory(item, "");
    });
    if (item.isBooksByTagRoot())
      view.setOnLongClickListener(v -> {
        TagsEditDialog dlg1 = new TagsEditDialog(mActivity, null, true, null);
        dlg1.show();
        return true;
      });
    return view;
  }

  private void applyLibraryHiddenState(boolean readSetting, int libType) {
    bLibraryHidden = false;
    if (libType == 1)
      if (readSetting)
        bLibraryHidden =
            mActivity.settings().getBool(Settings.PROP_APP_ROOT_VIEW_LIB_SECTION_HIDE, false);
    if (bLibraryHidden) {
      mLibraryContainer.removeAllViews();
      Drawable d = mActivity.getResources().getDrawable(R.drawable.icons8_toc_item_collapsed);
      mImgLibrary.setImageDrawable(d);
      mActivity.tintViewIcons(mImgLibrary);
    }
  }

  private void updateDelimiterTheme(int viewId) {
    View view = mView.findViewById(viewId);
    updateDelimiterTheme(view);
  }

  private void updateDelimiterTheme(View view) {
    if (view != null) {
      InterfaceTheme theme = mActivity.getCurrentTheme();
      view.setBackgroundResource(theme.getRootDelimiterResourceId());
      view.setMinimumHeight(theme.getRootDelimiterHeight());
      view.setLayoutParams(
          new LinearLayout.LayoutParams(
              LinearLayout.LayoutParams.FILL_PARENT, theme.getRootDelimiterHeight()));
    }
  }

  private void paintRecentButtons() {
    int colorGrayC = themeColors.get(R.attr.colorThemeGray2Contrast);
    int colorGrayCT =
        Color.argb(30, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    int colorGrayCT2 =
        Color.argb(200, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    paintRecentButton(btnRecentToRead, bRecentToRead, colorGrayCT, colorGrayCT2);
    paintRecentButton(btnRecentReading, bRecentReading, colorGrayCT, colorGrayCT2);
    paintRecentButton(btnRecentFinished, bRecentFinished, colorGrayCT, colorGrayCT2);
  }

  private void paintRecentButton(Button btn, boolean active, int colorGrayCT, int colorGrayCT2) {
    mActivity.tintViewIcons(btn, PorterDuff.Mode.CLEAR, true);
    if (active) {
      btn.setBackgroundColor(colorGrayCT2);
      mActivity.tintViewIcons(btn, true);
      if (isEInk) Utils.setSolidButtonEink(btn);
    } else btn.setBackgroundColor(colorGrayCT);
  }

  public void createViews() {
    LayoutInflater inflater = LayoutInflater.from(mActivity);
    LinearLayout llMain = inflateRootLayout(inflater);
    int curBookPos =
        mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_CURRENT_BOOK_SECTION_POS, 1);
    int recentPos = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_RECENT_SECTION_POS, 2);
    int fsPos = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_FS_SECTION_POS, 3);
    int libPos = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_LIBRARY_SECTION_POS, 4);
    int opdsPos = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_OPDS_SECTION_POS, 5);

    fsType = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_FS_SECTION_TYPE, 1);
    libType = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_LIBRARY_SECTION_TYPE, 1);
    opdsType = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_OPDS_SECTION_TYPE, 1);

    inflateSectionViews(inflater);
    addTabbedSections(llMain);
    mRecentBooksContainer = mView.findViewById(R.id.scroll_recent_books);

    initFilesystemHeader();
    if (mFilesystemHead != null) mFilesystemHead.setVisibility(View.GONE);
    initLibraryHeader();
    if (mLibraryHead != null) mLibraryHead.setVisibility(View.GONE);
    initOnlineCatalogsHeader();
    moveSortToPlate();
    initHeadButtons();
    initQuickSearch();
    initRootActions();
    moveCurrentBookButtonsToBottom();
    wireRootRefreshes();
  }

  private LinearLayout inflateRootLayout(LayoutInflater inflater) {
    View view = inflater.inflate(R.layout.root_window_new, null);
    LinearLayout llMain = view.findViewById(R.id.ll_main_rootwindow);
    LayoutParams lp = llMain.getLayoutParams();
    int globalMargins = mActivity.settings().getInt(Settings.PROP_GLOBAL_MARGIN, 0);
    if (globalMargins > 0)
      if (lp instanceof MarginLayoutParams) {
        ((MarginLayoutParams) lp).topMargin = globalMargins;
        ((MarginLayoutParams) lp).bottomMargin = globalMargins;
        ((MarginLayoutParams) lp).leftMargin = globalMargins;
        ((MarginLayoutParams) lp).rightMargin = globalMargins;
      }

    mView = (ViewGroup) view;

    return llMain;
  }

  private void inflateSectionViews(LayoutInflater inflater) {
    mCurrentBook = (LinearLayout) inflater.inflate(R.layout.root_window_current_book, null);
    mDelimitier1 = inflater.inflate(R.layout.root_window_delim, null);
    mRecentHead = (TableLayout) inflater.inflate(R.layout.root_window_recent_head, null);
    mRecentScrl = (LinearLayout) inflater.inflate(R.layout.root_window_recent_scroll, null);
    mDelimitier2 = inflater.inflate(R.layout.root_window_delim, null);
    mFilesystemHead = (LinearLayout) inflater.inflate(R.layout.root_window_filesystem_head, null);
    mFilesystemFl = (FlowLayout) inflater.inflate(R.layout.root_window_filesystem_fl, null);
    mFilesystemScrl =
        (HorizontalScrollView) inflater.inflate(R.layout.root_window_filesystem_scroll, null);
    mDelimitier3 = inflater.inflate(R.layout.root_window_delim, null);
    mLibraryHead = (TableLayout) inflater.inflate(R.layout.root_window_library_head, null);
    mLibraryFl = (LinearLayout) inflater.inflate(R.layout.root_window_library_fl, null);
    mLibraryScrl =
        (HorizontalScrollView) inflater.inflate(R.layout.root_window_library_scroll, null);
    mLibraryQSearch = (TableLayout) inflater.inflate(R.layout.root_window_library_qsearch, null);
    mDelimitier4 = inflater.inflate(R.layout.root_window_delim, null);
    mOpdsHead = (TableLayout) inflater.inflate(R.layout.root_window_opds_head, null);
    mOpdsFl = (LinearLayout) inflater.inflate(R.layout.root_window_opds_fl, null);
    mOpdsScrl = (HorizontalScrollView) inflater.inflate(R.layout.root_window_opds_scroll, null);
    mDelimitier5 = inflater.inflate(R.layout.root_window_delim, null);
  }

  private void addSectionsToRoot(
      LinearLayout llMain, int curBookPos, int recentPos, int fsPos, int libPos, int opdsPos) {
    for (int i = 1; i <= 5; i++) {
      if (curBookPos == i) {
        llMain.addView(mCurrentBook);
        llMain.addView(mDelimitier1);
        updateDelimiterTheme(mDelimitier1);
      }
      if (recentPos == i) {
        llMain.addView(mRecentHead);
        llMain.addView(mRecentScrl);
        llMain.addView(mDelimitier2);
        updateDelimiterTheme(mDelimitier2);
      }
      if (fsPos == i) {
        llMain.addView(mFilesystemHead);
        if (fsType == 1) {
          llMain.addView(mFilesystemFl);
          mFilesystemContainer = mFilesystemFl;
        } else {
          llMain.addView(mFilesystemScrl);
          mFilesystemContainer = mFilesystemScrl.findViewById(R.id.scroll_filesystem);
        }
        llMain.addView(mDelimitier3);
        updateDelimiterTheme(mDelimitier3);
      }
      if (libPos == i) {
        llMain.addView(mLibraryHead);
        if (libType == 1) {
          llMain.addView(mLibraryFl);
          mLibraryContainer = mLibraryFl;
        } else {
          llMain.addView(mLibraryScrl);
          mLibraryContainer = mLibraryScrl.findViewById(R.id.scroll_library);
        }
        llMain.addView(mLibraryQSearch);
        llMain.addView(mDelimitier4);
        updateDelimiterTheme(mDelimitier4);
      }
      if (opdsPos == i) {
        llMain.addView(mOpdsHead);
        if (opdsType == 1) {
          llMain.addView(mOpdsFl);
          mOnlineCatalogsContainer = mOpdsFl;
        } else {
          llMain.addView(mOpdsScrl);
          mOnlineCatalogsContainer = mOpdsScrl.findViewById(R.id.scroll_online_catalogs);
        }
        llMain.addView(mDelimitier5);
        updateDelimiterTheme(mDelimitier5);
      }
    }
  }

  private void addTabbedSections(LinearLayout llMain) {
    LinearLayout header = mView.findViewById(R.id.ll_root_header);
    int colorNow = themeColors.get(R.attr.colorThemeGray2Contrast);
    int nowReadingBg =
        Color.argb(200, Color.red(colorNow), Color.green(colorNow), Color.blue(colorNow));
    TextView nowReading = new TextView(mActivity);
    nowReading.setText(R.string.now_reading);
    nowReading.setTextSize(14);
    nowReading.setTypeface(null, android.graphics.Typeface.BOLD);
    nowReading.setGravity(android.view.Gravity.CENTER_VERTICAL);
    nowReading.setPadding((int) (12 * mActivity.getResources().getDisplayMetrics().density),
        0, (int) (12 * mActivity.getResources().getDisplayMetrics().density), 0);
    if (isEInk) {
      nowReading.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
      nowReading.setTextColor(Color.BLACK);
    } else {
      nowReading.setBackgroundColor(nowReadingBg);
      nowReading.setTextColor(mActivity.getTextColor(colorNow));
    }
    nowReading.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (40 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    header.addView(nowReading);
    View nowReadingGap = new View(mActivity);
    nowReadingGap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (8 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    header.addView(nowReadingGap);
    if (mCurrentBook != null) header.addView(mCurrentBook);
    View blankPlate = new View(mActivity);
    if (isEInk) blankPlate.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
    else blankPlate.setBackgroundColor(nowReadingBg);
    blankPlate.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (15 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    header.addView(blankPlate);

    LinearLayout tabBar = new LinearLayout(mActivity);
    tabBar.setOrientation(LinearLayout.HORIZONTAL);
    tabBar.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    int tabEdge = (int) (4 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
    tabBar.setPadding(tabEdge,
        (int) (8 * mActivity.getResources().getDisplayMetrics().density + 0.5f), tabEdge, 0);
    int[] labels = {
      R.string.root_item_recent,
      R.string.root_item_library,
      R.string.root_item_filesystem,
      R.string.root_item_online_catalogs
    };
    int[] icons = {
      R.drawable.icons8_tear_off_calendar,
      R.drawable.icons8_library,
      R.drawable.icons8_folder,
      R.drawable.icons8_opds
    };
    int colorGrayC = themeColors.get(R.attr.colorThemeGray2Contrast);
    int colorGrayCT =
        Color.argb(30, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    int colorGrayCT2 =
        Color.argb(200, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    float density = mActivity.getResources().getDisplayMetrics().density;
    android.content.res.TypedArray iconTa =
        mActivity.getTheme().obtainStyledAttributes(new int[] {R.attr.colorIcon});
    int tabIconColor = iconTa.getColor(0, Color.WHITE);
    iconTa.recycle();
    for (int i = 0; i < 4; i++) {
      LinearLayout tab = new LinearLayout(mActivity);
      tab.setOrientation(LinearLayout.VERTICAL);
      tab.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
      tab.setPadding(6, 6, 6, 6);
      tab.setClickable(true);
      tab.setBackgroundResource(i == 0 ? R.drawable.button_bg_transparent_border : 0);

      ImageView icon = new ImageView(mActivity);
      icon.setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT, (int) (26 * density + 0.5f)));
      icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
      icon.setImageResource(icons[i]);
      icon.setColorFilter(tabIconColor, android.graphics.PorterDuff.Mode.SRC_IN);
      tab.addView(icon);

      TextView label = new TextView(mActivity);
      label.setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT, (int) (34 * density + 0.5f)));
      label.setText(labels[i]);
      label.setTextSize(12);
      label.setMaxLines(2);
      label.setEllipsize(android.text.TextUtils.TruncateAt.END);
      label.setGravity(android.view.Gravity.CENTER);
      label.setIncludeFontPadding(false);
      label.setTextAlignment(android.view.View.TEXT_ALIGNMENT_CENTER);
      tab.addView(label);

      final int idx = i;
      tab.setOnClickListener(v -> showTab(idx));
      tab.setLayoutParams(new LinearLayout.LayoutParams(0,
          (int) (72 * density + 0.5f), 1f));
      tabButtons[i] = tab;
      tabLabels[i] = label;
      tabIcons[i] = icon;
      tabBar.addView(tab);
    }
    header.addView(tabBar);
    android.content.res.TypedArray lineTa =
        mActivity.getTheme().obtainStyledAttributes(new int[] {R.attr.colorIcon});
    int tabLineColor = lineTa.getColor(0, Color.GRAY);
    lineTa.recycle();
    View tabLine = new View(mActivity);
    tabLine.setBackgroundColor(tabLineColor);
    tabLine.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        Math.max(1, (int) (mActivity.getResources().getDisplayMetrics().density + 0.5f))));
    header.addView(tabLine);
    View tabLineGap = new View(mActivity);
    tabLineGap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (15 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    header.addView(tabLineGap);

    LinearLayout[] panels = new LinearLayout[4];
    for (int i = 0; i < 4; i++) {
      panels[i] = new LinearLayout(mActivity);
      panels[i].setOrientation(LinearLayout.VERTICAL);
      panels[i].setLayoutParams(new LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
      tabPanels[i] = panels[i];
      llMain.addView(panels[i]);
    }

    panels[0].addView(mRecentHead);
    View recentGap = new View(mActivity);
    recentGap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (15 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    panels[0].addView(recentGap);
    panels[0].addView(mRecentScrl);

    panels[1].addView(mLibraryQSearch);
    View libBlankPlate = new View(mActivity);
    libBlankPlate.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (15 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    panels[1].addView(libBlankPlate);
    panels[1].addView(mLibraryHead);
    if (libType == 1) {
      panels[1].addView(mLibraryFl);
      mLibraryContainer = mLibraryFl;
    } else {
      panels[1].addView(mLibraryScrl);
      mLibraryContainer = mLibraryScrl.findViewById(R.id.scroll_library);
    }

    panels[2].addView(mFilesystemHead);
    if (fsType == 1) {
      panels[2].addView(mFilesystemFl);
      mFilesystemContainer = mFilesystemFl;
    } else {
      panels[2].addView(mFilesystemScrl);
      mFilesystemContainer = mFilesystemScrl.findViewById(R.id.scroll_filesystem);
    }

    addOnlineManagePlate(panels[3]);
    mOpdsPanel = panels[3];
    panels[3].addView(mOpdsHead);
    if (opdsType == 1) {
      panels[3].addView(mOpdsFl);
      mOnlineCatalogsContainer = mOpdsFl;
    } else {
      panels[3].addView(mOpdsScrl);
      mOnlineCatalogsContainer = mOpdsScrl.findViewById(R.id.scroll_online_catalogs);
    }
    int savedTab = mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_ACTIVE_TAB, 0);
    if (savedTab < 0 || savedTab > 3) savedTab = 0;
    showTab(savedTab);
  }

  private void showTab(int index) {
    int colorGrayC = themeColors.get(R.attr.colorThemeGray2Contrast);
    int colorGrayCT =
        Color.argb(30, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    int colorGrayCT2 =
        Color.argb(200, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    currentTab = index;
    for (int i = 0; i < 4; i++) {
      if (tabPanels[i] != null)
        tabPanels[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
      if (tabButtons[i] != null) {
        tabButtons[i].setSelected(i == index);
        tabButtons[i].setBackgroundResource(i == index
            ? R.drawable.button_bg_transparent_border : 0);
      }
      if (tabLabels[i] != null) {
        tabLabels[i].setTypeface(null, i == index ? android.graphics.Typeface.BOLD
            : android.graphics.Typeface.NORMAL);
        tabLabels[i].setAlpha(i == index ? 1f : 0.5f);
      }
      if (tabIcons[i] != null) tabIcons[i].setAlpha(i == index ? 1f : 0.5f);
    }
    if (mActivity != null
        && mActivity.settings().getInt(Settings.PROP_APP_ROOT_VIEW_ACTIVE_TAB, 0) != index) {
      mActivity.settings().setProperty(
          Settings.PROP_APP_ROOT_VIEW_ACTIVE_TAB, String.valueOf(index));
      mActivity.saveSettings(0, null);
    }
  }

  private void initFilesystemHeader() {
    mTextFilesystem = mView.findViewById(R.id.tv_item_filesystem);
    if (mTextFilesystem != null) {
      mTextFilesystem.setPaintFlags(mTextFilesystem.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      mImgFilesystem = mView.findViewById(R.id.iv_item_filesystem);
      mActivity.tintViewIcons(mImgFilesystem);

      OnClickListener lstnr3 =
          v -> {
            bFilesystemHidden = !bFilesystemHidden;
            if (bFilesystemHidden) {
              mFilesystemContainer.removeAllViews();
              Drawable d =
                  mActivity.getResources().getDrawable(R.drawable.icons8_toc_item_collapsed);
              mImgFilesystem.setImageDrawable(d);
              // boolean bVis =
              // mActivity.settings().getBool(Settings.PROP_APP_ROOT_VIEW_FS_SECTION_HIDE, false);
              mActivity.tintViewIcons(mImgFilesystem);
            } else {
              mFilesystemContainer.removeAllViews();
              refreshFileSystemFolders(false);
              Drawable d =
                  mActivity.getResources().getDrawable(R.drawable.icons8_toc_item_expanded);
              mImgFilesystem.setImageDrawable(d);
              mActivity.tintViewIcons(mImgFilesystem);
            }
            Properties props = new Properties(mActivity.settings());
            props.setProperty(
                Settings.PROP_APP_ROOT_VIEW_FS_SECTION_HIDE, bFilesystemHidden ? "1" : "0");
            mActivity.setSettings(props, -1, false);
          };
      if (fsType == 1) {
        mTextFilesystem.setOnClickListener(lstnr3);
        mImgFilesystem.setOnClickListener(lstnr3);
      } else {
        Utils.removeView(mImgFilesystem);
      }
    } else {
      mFilesystemContainer = null;
    }
  }

  private void initLibraryHeader() {
    mTextLibrary = mView.findViewById(R.id.tv_item_library);
    if (mTextLibrary != null) {
      mTextLibrary.setPaintFlags(mTextLibrary.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      mImgLibrary = mView.findViewById(R.id.iv_item_library);
      mActivity.tintViewIcons(mImgLibrary);

      OnClickListener lstnr =
          v -> {
            bLibraryHidden = !bLibraryHidden;
            if (bLibraryHidden) {
              mLibraryContainer.removeAllViews();
              Drawable d =
                  mActivity.getResources().getDrawable(R.drawable.icons8_toc_item_collapsed);
              mImgLibrary.setImageDrawable(d);
              mActivity.tintViewIcons(mImgLibrary);
            } else {
              mLibraryContainer.removeAllViews();
              BackgroundThread.instance()
                  .postGUI(() -> {
                    if (Services.getScanner() != null)
                      updateLibraryItems(Services.getScanner().getLibraryItems(), false);
                    bLibraryHidden = false;
                    Drawable d =
                        mActivity.getResources().getDrawable(R.drawable.icons8_toc_item_expanded);
                    mImgLibrary.setImageDrawable(d);
                    mActivity.tintViewIcons(mImgLibrary);
                  });
            }
            Properties props = new Properties(mActivity.settings());
            props.setProperty(
                Settings.PROP_APP_ROOT_VIEW_LIB_SECTION_HIDE, bLibraryHidden ? "1" : "0");
            mActivity.setSettings(props, -1, false);
          };
      if (libType == 1) {
        mTextLibrary.setOnClickListener(lstnr);
        mImgLibrary.setOnClickListener(lstnr);
      } else {
        Utils.removeView(mImgLibrary);
      }
    } else {
      mLibraryContainer = null;
    }
  }

  private void initOnlineCatalogsHeader() {
    mTextOnlineCatalogs = mView.findViewById(R.id.tv_item_online_catalogs);
    if (mTextOnlineCatalogs != null) {
      mTextOnlineCatalogs.setVisibility(View.GONE);
      mImgOnlineCatalogs = mView.findViewById(R.id.iv_item_online_catalogs);
      if (mImgOnlineCatalogs != null) mImgOnlineCatalogs.setVisibility(View.GONE);
      mActivity.tintViewIcons(mImgOnlineCatalogs);

      OnClickListener lstnr2 =
          v -> {
            bOnlineCatalogsHidden = !bOnlineCatalogsHidden;
            Properties props = new Properties(mActivity.settings());
            props.setProperty(
                Settings.PROP_APP_ROOT_VIEW_OPDS_SECTION_HIDE, bOnlineCatalogsHidden ? "1" : "0");
            mActivity.setSettings(props, -1, false);
            if (bOnlineCatalogsHidden) {
              mOnlineCatalogsContainer.removeAllViews();
              Drawable d =
                  mActivity.getResources().getDrawable(R.drawable.icons8_toc_item_collapsed);
              mImgOnlineCatalogs.setImageDrawable(d);
              mActivity.tintViewIcons(mImgOnlineCatalogs);
            } else {
              mOnlineCatalogsContainer.removeAllViews();
              mActivity.waitForCRDBService(() ->
                  mActivity
                      .getDB()
                      .loadOPDSCatalogs(catalogs -> {
                        updateOnlineCatalogs(catalogs, false);
                        bOnlineCatalogsHidden = false;
                        Drawable d =
                            mActivity
                                .getResources()
                                .getDrawable(R.drawable.icons8_toc_item_expanded);
                        mImgOnlineCatalogs.setImageDrawable(d);
                        mActivity.tintViewIcons(mImgOnlineCatalogs);
                      }));
            }
            mTextSortAZ.setVisibility(bOnlineCatalogsHidden ? View.INVISIBLE : View.VISIBLE);
            mImgSortAZ.setVisibility(bOnlineCatalogsHidden ? View.INVISIBLE : View.VISIBLE);
          };
      if (opdsType == 1) {
        mTextOnlineCatalogs.setOnClickListener(lstnr2);
        mImgOnlineCatalogs.setOnClickListener(lstnr2);
      } else {
        Utils.removeView(mImgOnlineCatalogs);
      }

      OnClickListener lstnrAZ =
          v -> {
            bOnlineCatalogsSortAZ = !bOnlineCatalogsSortAZ;
            Properties props = new Properties(mActivity.settings());
            props.setProperty(
                Settings.PROP_APP_ROOT_VIEW_OPDS_SECTION_SORT_AZ,
                bOnlineCatalogsSortAZ ? "1" : "0");
            mActivity.setSettings(props, -1, false);
            if ((bOnlineCatalogsSortAZ) && (!bOnlineCatalogsHidden)) {
              Drawable d = mActivity.getResources().getDrawable(R.drawable.icons8_check_no_frame);
              mImgSortAZ.setImageDrawable(d);
              mActivity.tintViewIcons(mImgSortAZ);
            } else {
              mImgSortAZ.setImageDrawable(null);
            }
            if (!bOnlineCatalogsHidden) {
              mOnlineCatalogsContainer.removeAllViews();
              mActivity.waitForCRDBService(() ->
                  mActivity
                      .getDB()
                      .loadOPDSCatalogs(catalogs -> {
                        updateOnlineCatalogs(catalogs, false);
                      }));
            }
          };

      mTextSortAZ = mView.findViewById(R.id.tv_sort_a_z);
      mTextSortAZ.setPaintFlags(mTextSortAZ.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      mImgSortAZ = mView.findViewById(R.id.iv_sort_a_z);

      mTextSortAZ.setOnClickListener(lstnrAZ);
      mImgSortAZ.setOnClickListener(lstnrAZ);
    } else {
      mOnlineCatalogsContainer = null;
    }
  }

  private void moveSortToPlate() {
    if (mOpdsPanel == null) return;
    if (mTextSortAZ != null && mTextSortAZ.getParent() instanceof ViewGroup)
      ((ViewGroup) mTextSortAZ.getParent()).removeView(mTextSortAZ);
    if (mImgSortAZ != null && mImgSortAZ.getParent() instanceof ViewGroup)
      ((ViewGroup) mImgSortAZ.getParent()).removeView(mImgSortAZ);
    TextView title = new TextView(mActivity);
    title.setText(R.string.opds_sort);
    title.setTextSize(14);
    title.setTypeface(null, android.graphics.Typeface.BOLD);
    title.setGravity(android.view.Gravity.CENTER_VERTICAL);
    int pad = (int) (12 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
    title.setPadding(pad, 0, pad, 0);
    if (isEInk) {
      title.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
      title.setTextColor(Color.BLACK);
    } else {
      int c = themeColors.get(R.attr.colorThemeGray2Contrast);
      title.setBackgroundColor(Color.argb(200, Color.red(c), Color.green(c), Color.blue(c)));
      title.setTextColor(mActivity.getTextColor(themeColors.get(R.attr.colorIcon)));
    }
    title.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (36 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    mOpdsPanel.addView(title, 3);

    LinearLayout row = new LinearLayout(mActivity);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setWeightSum(2f);
    row.setPadding(pad, (int) (4 * mActivity.getResources().getDisplayMetrics().density), pad,
        (int) (4 * mActivity.getResources().getDisplayMetrics().density));
    mSortAzButton = createOpdsSortButton(R.string.opds_sort_az);
    mSortAzButton.setOnClickListener(v -> setOpdsSortMode(0));
    mSortRecentButton = createOpdsSortButton(R.string.opds_sort_recent);
    mSortRecentButton.setOnClickListener(v -> setOpdsSortMode(1));
    row.addView(mSortAzButton, new LinearLayout.LayoutParams(0,
        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    row.addView(mSortRecentButton, new LinearLayout.LayoutParams(0,
        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    mOpdsPanel.addView(row, 4);
    View sortGap = new View(mActivity);
    sortGap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (8 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    mOpdsPanel.addView(sortGap, 5);
    TextView networkTitle = new TextView(mActivity);
    networkTitle.setText(R.string.opds_network_catalogs);
    networkTitle.setTextSize(14);
    networkTitle.setTypeface(null, android.graphics.Typeface.BOLD);
    networkTitle.setGravity(android.view.Gravity.CENTER_VERTICAL);
    networkTitle.setPadding(pad, 0, pad, 0);
    if (isEInk) {
      networkTitle.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
      networkTitle.setTextColor(Color.BLACK);
    } else {
      int c = themeColors.get(R.attr.colorThemeGray2Contrast);
      networkTitle.setBackgroundColor(Color.argb(200, Color.red(c), Color.green(c), Color.blue(c)));
      networkTitle.setTextColor(mActivity.getTextColor(themeColors.get(R.attr.colorIcon)));
    }
    networkTitle.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (36 * mActivity.getResources().getDisplayMetrics().density + 0.5f)));
    mOpdsPanel.addView(networkTitle, 6);
    mOpdsHead.setVisibility(View.GONE);
    updateSortButtons();
  }

  private Button createOpdsSortButton(int textRes) {
    Button b = new Button(mActivity);
    b.setText(textRes);
    b.setTextSize(12);
    b.setAllCaps(false);
    b.setBackgroundResource(0);
    b.setGravity(android.view.Gravity.LEFT | android.view.Gravity.CENTER_VERTICAL);
    int padH = (int) (8 * mActivity.getResources().getDisplayMetrics().density);
    int padV = (int) (2 * mActivity.getResources().getDisplayMetrics().density);
    b.setPadding(padH, padV, 0, padV);
    b.setMinHeight((int) (38 * mActivity.getResources().getDisplayMetrics().density + 0.5f));
    b.setCompoundDrawablePadding((int) (6 * mActivity.getResources().getDisplayMetrics().density));
    return b;
  }

  private void setOpdsSortMode(int mode) {
    opdsSortMode = mode;
    mActivity.settings().setProperty(
        Settings.PROP_APP_ROOT_VIEW_OPDS_SORT, String.valueOf(mode));
    mActivity.saveSettings(0, null);
    updateSortButtons();
    if (mActivity.getDB() != null)
      mActivity.getDB().loadOPDSCatalogs(catalogs -> updateOnlineCatalogs(catalogs, false));
  }

  private void updateSortButtons() {
    if (mSortAzButton == null || mSortRecentButton == null) return;
    for (Button b : new Button[] {mSortAzButton, mSortRecentButton}) {
      boolean active = (b == mSortAzButton) == (opdsSortMode == 0);
      b.setTypeface(null, android.graphics.Typeface.NORMAL);
      b.setAlpha(active ? 1f : 0.5f);
      b.setBackgroundResource(0);
      if (active) {
        Drawable icon =
            mActivity.getResources().getDrawable(R.drawable.icons8_toc_item_normal).mutate();
        icon.setTint(mActivity.getTextColor(themeColors.get(R.attr.colorIcon)));
        int iconSize = (int) (20 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
        icon.setBounds(0, 0, iconSize, iconSize);
        b.setCompoundDrawables(icon, null, null, null);
      } else {
        b.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
      }
    }
  }

  private void initHeadButtons() {
    btnCalendar = mRecentHead.findViewById(R.id.btn_calendar);
    android.view.ViewGroup calOldParent = (android.view.ViewGroup) btnCalendar.getParent();
    calOldParent.removeView(btnCalendar);
    if (calOldParent instanceof android.widget.TableRow
        && calOldParent.getChildCount() == 0) mRecentHead.removeView(calOldParent);
    android.widget.TableRow calRow = new android.widget.TableRow(mActivity);
    View calLeft = new View(mActivity);
    View calRight = new View(mActivity);
    calRow.addView(calLeft, new android.widget.TableRow.LayoutParams(0, 1, 1f));
    btnCalendar.setLayoutParams(new android.widget.TableRow.LayoutParams(0,
        android.widget.TableRow.LayoutParams.WRAP_CONTENT, 2f));
    calRow.addView(btnCalendar);
    calRow.addView(calRight, new android.widget.TableRow.LayoutParams(0, 1, 1f));
    mRecentHead.addView(calRow, 0);
    btnCalendar.setOnClickListener(v -> {
      ReadCalendarDlg dlgCalendar = new ReadCalendarDlg(mActivity);
      dlgCalendar.show();
    });
    TextView tvRecentBooks = mRecentHead.findViewById(R.id.recent_books_tv);
    tvRecentBooks.setVisibility(View.GONE);
    int filterBgC = themeColors.get(R.attr.colorThemeGray2Contrast);
    int filterBg =
        Color.argb(200, Color.red(filterBgC), Color.green(filterBgC), Color.blue(filterBgC));
    mRecentHead.setStretchAllColumns(true);
    android.widget.TableRow filterRow = new android.widget.TableRow(mActivity);
    filterRow.setPadding(0, (int) (12 * mActivity.getResources().getDisplayMetrics().density), 0, 0);
    filterRow.setLayoutParams(new android.widget.TableLayout.LayoutParams(
        android.widget.TableLayout.LayoutParams.MATCH_PARENT,
        android.widget.TableLayout.LayoutParams.WRAP_CONTENT));
    TextView filterTitle = new TextView(mActivity);
    filterTitle.setText(R.string.recent_filters);
    filterTitle.setTextSize(14);
    filterTitle.setTypeface(null, android.graphics.Typeface.BOLD);
    filterTitle.setGravity(android.view.Gravity.CENTER_VERTICAL);
    filterTitle.setPadding((int) (12 * mActivity.getResources().getDisplayMetrics().density),
        0, 0, 0);
    if (isEInk) {
      filterTitle.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
      filterTitle.setTextColor(Color.BLACK);
    } else {
      filterTitle.setBackgroundColor(filterBg);
      filterTitle.setTextColor(mActivity.getTextColor(filterBgC));
    }
    filterRow.addView(filterTitle, new android.widget.TableRow.LayoutParams(
        0, (int) (36 * mActivity.getResources().getDisplayMetrics().density + 0.5f), 1f));
    mRecentHead.addView(filterRow, 1);
    tvRecentBooks.setPaintFlags(tvRecentBooks.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
    tvRecentBooks.setOnClickListener(v -> {
      mActivity.showRecentBooks();
    });
    btnStateToRead = mLibraryHead.findViewById(R.id.book_state_toread);
    btnStateToRead.setOnClickListener(v -> {
      FileInfo dir = new FileInfo();
      dir.isDirectory = true;
      dir.pathname = FileInfo.STATE_TO_READ_TAG;
      dir.setFilename(mActivity.getString(R.string.folder_name_books_by_state_to_read));
      dir.isListed = true;
      dir.isScanned = true;
      mActivity.showDirectory(dir, "");
    });
    btnStateReading = mLibraryHead.findViewById(R.id.book_state_reading);
    btnStateReading.setOnClickListener(v -> {
      FileInfo dir = new FileInfo();
      dir.isDirectory = true;
      dir.pathname = FileInfo.STATE_READING_TAG;
      dir.setFilename(mActivity.getString(R.string.folder_name_books_by_state_reading));
      dir.isListed = true;
      dir.isScanned = true;
      mActivity.showDirectory(dir, "");
    });
    btnStateFinished = mLibraryHead.findViewById(R.id.book_state_finished);
    btnStateFinished.setOnClickListener(v -> {
      FileInfo dir = new FileInfo();
      dir.isDirectory = true;
      dir.pathname = FileInfo.STATE_FINISHED_TAG;
      dir.setFilename(mActivity.getString(R.string.folder_name_books_by_state_finished));
      dir.isListed = true;
      dir.isScanned = true;
      mActivity.showDirectory(dir, "");
    });
    View libTitle = mLibraryHead.findViewById(R.id.tv_item_library);
    if (libTitle != null) libTitle.setVisibility(View.GONE);
    btnStateToRead.setVisibility(View.GONE);
    btnStateReading.setVisibility(View.GONE);
    btnStateFinished.setVisibility(View.GONE);
    btnRecentToRead = mRecentHead.findViewById(R.id.book_recent_toread);
    btnRecentToRead.setOnClickListener(v -> {
      bRecentToRead = !bRecentToRead;
      paintRecentButtons();
      refreshRecentBooks(false);
    });
    btnRecentReading = mRecentHead.findViewById(R.id.book_recent_reading);
    btnRecentReading.setOnClickListener(v -> {
      bRecentReading = !bRecentReading;
      paintRecentButtons();
      refreshRecentBooks(false);
    });
    btnRecentFinished = mRecentHead.findViewById(R.id.book_recent_finished);
    btnRecentFinished.setOnClickListener(v -> {
      bRecentFinished = !bRecentFinished;
      paintRecentButtons();
      refreshRecentBooks(false);
    });
    Drawable img = getContext().getResources().getDrawable(R.drawable.icons8_toc_item_normal);
    Drawable img1 = img.getConstantState().newDrawable().mutate();
    Drawable img2 = img.getConstantState().newDrawable().mutate();
    Drawable img3 = img.getConstantState().newDrawable().mutate();
    btnRecentToRead.setCompoundDrawablesWithIntrinsicBounds(img1, null, null, null);
    btnRecentReading.setCompoundDrawablesWithIntrinsicBounds(img2, null, null, null);
    btnRecentFinished.setCompoundDrawablesWithIntrinsicBounds(img3, null, null, null);
  }

  private void initQuickSearch() {
    ImageButton btnQuickSearch = mLibraryQSearch.findViewById(R.id.btn_quick_search);
    mActivity.tintViewIcons(btnQuickSearch, true);
    final EditText edQuickSearch = mLibraryQSearch.findViewById(R.id.quick_search);
    btnQuickSearch.setOnClickListener(v -> {
      try {
        btnQuickSearch.requestFocus();
        View view1 = mActivity.findViewById(android.R.id.content);
        if (view1 != null) {
          InputMethodManager imm =
              (InputMethodManager) mActivity.getSystemService(Context.INPUT_METHOD_SERVICE);
          imm.hideSoftInputFromWindow(view1.getWindowToken(), 0);
        }
      } catch (Exception e) {
        log.e(e.getMessage());
      }
      String sText = edQuickSearch.getText().toString();
      if (!StrUtils.isEmptyStr(sText)) {
        FileInfo dir = new FileInfo();
        dir.isDirectory = true;
        dir.pathname = FileInfo.QSEARCH_SHORTCUT_TAG;
        dir.setFilename(sText);
        dir.isListed = true;
        dir.isScanned = true;
        edQuickSearch.setText("");
        mActivity.showDirectory(dir, "");
      }
    });
    int colorBlue = themeColors.get(R.attr.colorThemeBlue);
    int colorGreen = themeColors.get(R.attr.colorThemeGreen);
    int colorGray = themeColors.get(R.attr.colorThemeGray);
    int colorGrayC = themeColors.get(R.attr.colorThemeGray2Contrast);

    btnStateReading.setTextColor(colorGreen);
    btnStateToRead.setTextColor(colorBlue);
    btnStateFinished.setTextColor(colorGray);
    btnRecentReading.setTextColor(colorGreen);
    btnRecentToRead.setTextColor(colorBlue);
    btnRecentFinished.setTextColor(colorGray);
    int colorGrayCT =
        Color.argb(128, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    btnCalendar.setBackgroundColor(colorGrayCT);
    btnCalendar.setBackgroundResource(R.drawable.button_bg_transparent_border);
    int calPad = (int) (6 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
    int calDensity = (int) mActivity.getResources().getDisplayMetrics().density;
    btnCalendar.setPadding(calPad, (int) (8 * calDensity), calPad, (int) (8 * calDensity));
    btnCalendar.setMinHeight((int) (44 * calDensity + 0.5f));
    btnStateToRead.setBackgroundColor(colorGrayCT);
    btnStateReading.setBackgroundColor(colorGrayCT);
    btnStateFinished.setBackgroundColor(colorGrayCT);
    if (isEInk) Utils.setSolidButtonEink(btnStateToRead);
    if (isEInk) Utils.setSolidButtonEink(btnStateReading);
    if (isEInk) Utils.setSolidButtonEink(btnStateFinished);
    if (isEInk) Utils.setSolidButtonEink(btnCalendar);
    paintRecentButtons();
    edQuickSearch.setBackgroundColor(colorGrayCT);
    edQuickSearch.setPadding(8, 8, 8, 8);
    if (isEInk) Utils.setSolidEditEink(edQuickSearch);
  }

  private void initRootActions() {
    updateCurrentBook(Services.getHistory().getLastBook());

    mView
        .findViewById(R.id.btn_menu)
        .setOnClickListener(v -> showMenu(mView.findViewById(R.id.btn_menu), mView));
    mView
        .findViewById(R.id.btn_dic)
        .setOnClickListener(v -> {
          DictsDlg dlg = new DictsDlg(mActivity, mActivity.getmReaderView(), "", null, true);
          dlg.show();
        });
    mActivity.tintViewIcons(mView.findViewById(R.id.btn_menu), true);
    mActivity.tintViewIcons(mView.findViewById(R.id.btn_dic), true);

    mView
        .findViewById(R.id.current_book)
        .setOnClickListener(v -> {
          if (currentBook != null) {
            mActivity.loadDocument(currentBook.getFileInfo(), true);
          }
        });
    mView
        .findViewById(R.id.current_book)
        .setOnLongClickListener(v -> {
          if (currentBook != null)
            mActivity.editBookInfo(
                Services.getScanner().createRecentRoot(), currentBook.getFileInfo());
          return true;
        });
  }

  private void moveCurrentBookButtonsToBottom() {
    View menu = mView.findViewById(R.id.btn_menu);
    View dic = mView.findViewById(R.id.btn_dic);
    if (menu == null || dic == null) return;
    ViewGroup menuParent = (ViewGroup) menu.getParent();
    if (menuParent != null) {
      menuParent.removeView(menu);
      menuParent.removeView(dic);
      if (menuParent.getChildCount() == 0 && menuParent.getParent() instanceof ViewGroup)
        ((ViewGroup) menuParent.getParent()).removeView(menuParent);
    }
    LinearLayout bar = new LinearLayout(mActivity);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setGravity(android.view.Gravity.CENTER);
    int height = (int) (52 * mActivity.getResources().getDisplayMetrics().density + 0.5f);
    bar.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, height));
    int c = themeColors.get(R.attr.colorThemeGray2Contrast);
    bar.setBackgroundColor(Color.argb(220, Color.red(c), Color.green(c), Color.blue(c)));
    for (View v : new View[] {menu, dic}) {
      v.setLayoutParams(new LinearLayout.LayoutParams(0,
          LinearLayout.LayoutParams.MATCH_PARENT, 1f));
      bar.addView(v);
      mActivity.tintViewIcons(v, true);
    }
    ((ViewGroup) mView).addView(bar);
  }

  private void wireRootRefreshes() {
    refreshRecentBooks();

    // Must be initialized FileSystemFolders.favoriteFolders firstly to exclude
    // NullPointerException.
    mActivity.waitForCRDBService(
        () -> Services.getFileSystemFolders().loadFavoriteFolders(mActivity.getDB()));

    Services.getFileSystemFolders()
        .addListener((object, onlyProperties) ->
            BackgroundThread.instance().postGUI(() -> refreshFileSystemFolders(true)));

    BackgroundThread.instance().postGUI(() -> refreshOnlineCatalogs(true));

    BackgroundThread.instance()
        .postGUI(() -> {
          if (Services.getScanner() != null)
            updateLibraryItems(Services.getScanner().getLibraryItems(), true);
        });

    removeAllViews();
    addView(mView);
    mActivity.tintViewIcons(mView);
    // setFocusable(false);
    // setFocusableInTouchMode(false);
    //		requestFocus();
    //		setOnTouchListener(new OnTouchListener() {
    //			@Override
    //			public boolean onTouch(View v, MotionEvent event) {
    //				return true;
    //			}
    //		});
  }

  // called after user grant permissions for external storage
  public void refreshView() {
    updateDelimiterTheme(mDelimitier1);
    updateDelimiterTheme(mDelimitier2);
    updateDelimiterTheme(mDelimitier3);
    updateDelimiterTheme(mDelimitier4);
    updateDelimiterTheme(mDelimitier5);

    // Must be initialized FileSystemFolders.favoriteFolders firstly to exclude
    // NullPointerException.
    mActivity.waitForCRDBService(
        () -> Services.getFileSystemFolders().loadFavoriteFolders(mActivity.getDB()));

    updateCurrentBook(Services.getHistory().getLastBook());
    refreshRecentBooks();

    BackgroundThread.instance().postGUI(() -> refreshFileSystemFolders(true));

    BackgroundThread.instance()
        .postGUI(() -> {
          refreshOnlineCatalogs(true);
          if (Services.getScanner() != null)
            updateLibraryItems(Services.getScanner().getLibraryItems(), true);
        });
  }

  @Override
  public boolean onTouchEvent(MotionEvent event) {
    log.d("CRRootView.onTouchEvent(" + event.getAction() + ")");
    return false;
  }

  @Override
  public void onWindowFocusChanged(boolean hasWindowFocus) {
    log.d("CRRootView.onWindowFocusChanged(" + hasWindowFocus + ")");
    super.onWindowFocusChanged(hasWindowFocus);
  }

  public void onCoverpagesReady(ArrayList<CoverpageManager.ImageItem> files) {
    // invalidate();
    log.d("CRRootView.onCoverpagesReady(" + files + ")");
    CoverpageManager.invalidateChildImages(mView, files);
    //		for (int i=0; i<mRecentBooksScroll.getChildCount(); i++) {
    //			mRecentBooksScroll.getChildAt(i).invalidate();
    //		}
    //		//mRecentBooksScroll.invalidate();
    // ImageView cover = (ImageView)mView.findViewById(R.id.book_cover);
    // cover.invalidate();
    //		//mView.invalidate();
  }

  @Override
  protected void onLayout(boolean changed, int l, int t, int r, int b) {
    r -= l;
    b -= t;
    t = 0;
    l = 0;
    mView.layout(l, t, r, b);
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    mView.measure(widthMeasureSpec, heightMeasureSpec);
    setMeasuredDimension(mView.getMeasuredWidth(), mView.getMeasuredHeight());
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
  }

  public void showMenu() {
    showMenu(null, null);
  }

  public void showMenu(View anchor, View parentAnchor) {
    ReaderAction[] actions = {
      ReaderAction.ABOUT,
      ReaderAction.SHOW_DICTIONARY,
      ReaderAction.CURRENT_BOOK,
      ReaderAction.RECENT_BOOKS,
      ReaderAction.USER_MANUAL,
      ReaderAction.OPTIONS,
      ReaderAction.SAVE_LOGCAT,
      ReaderAction.INIT_APP_DIALOG,
      ReaderAction.HIDE,
      ReaderAction.EXIT,
    };
    mActivity.showActionsToolbarMenu(
        actions, anchor, parentAnchor, item -> handleRootMenuAction(item));
  }

  public void showAddCatalogMenu(View anchor, View parentAnchor) {
    ReaderAction[] actions = {ReaderAction.ADD_OPDS_CATALOG};
    mActivity.showActionsToolbarMenu(
        actions, anchor, parentAnchor, item -> handleAddCatalogMenuAction(item));
  }

  public void showCalibreMenu(View anchor, View parentAnchor, FileInfo calibreCatalog) {
    ReaderAction[] actions = {
      ReaderAction.CALIBRE_SEARCH,
      ReaderAction.CALIBRE_SHOW_AUTHORS,
      ReaderAction.CALIBRE_SHOW_TITLES,
      ReaderAction.CALIBRE_SHOW_SERIES,
      ReaderAction.CALIBRE_SHOW_RATING,
      ReaderAction.CALIBRE_SHOW_PUB_DATES,
      ReaderAction.CALIBRE_SHOW_TAGS
    };
    mActivity.showActionsToolbarMenu(
        actions, anchor, parentAnchor, item -> handleCalibreMenuAction(item, calibreCatalog));
  }

  private boolean handleCalibreMenuAction(ReaderAction item, FileInfo calibreCatalog) {
    if (item == ReaderAction.CALIBRE_SHOW_AUTHORS) {
      FileInfo fi = new FileInfo();
      fi.isDirectory = true;
      fi.isScanned = true;
      fi.isListed = true;
      fi.id = -1L;
      fi.pathname = calibreCatalog.pathname;
      fi.setFilename(AUTHORS_TAG);
      mActivity.showDirectory(fi, "");
      return true;
    }
    //			else if (item == ReaderAction.ADD_LITRES_CATALOG) {
    //				mActivity.showToast("Coming soon...");
    //				return true;
    //			} else if (item == ReaderAction.ADD_CALIBRE_CATALOG_LOCAL) {
    //				mActivity.editCalibreCatalog(null);
    //				return true;
    //			} else if (item == ReaderAction.ADD_CALIBRE_CATALOG_YD) {
    //				mActivity.editCalibreCatalog(null);
    //				return true;
    //			}
    return false;
  }

  private boolean handleAddCatalogMenuAction(ReaderAction item) {
    if (item == ReaderAction.ADD_OPDS_CATALOG) {
      mActivity.editOPDSCatalog(null);
      return true;
    } else if (item == ReaderAction.ADD_REMOVE_LITRES_CATALOG) {
      bLitresHidden = !bLitresHidden;
      Properties props = new Properties(mActivity.settings());
      props.setProperty(Settings.PROP_CLOUD_LITRES_DISABLED, bLitresHidden ? "1" : "0");
      mActivity.setSettings(props, -1, false);
      mActivity
          .settings()
          .setProperty(Settings.PROP_CLOUD_LITRES_DISABLED, bLitresHidden ? "1" : "0");
      mOnlineCatalogsContainer.removeAllViews();
      mActivity.waitForCRDBService(() ->
          mActivity
              .getDB()
              .loadOPDSCatalogs(catalogs -> {
                updateOnlineCatalogs(catalogs, false);
              }));
      return true;
    } else if (item == ReaderAction.ADD_CALIBRE_CATALOG_LOCAL) {
      // mActivity.showToast("Work in progress...");
      // return false;
      mActivity.addOrEditCalibreCatalog(null, true, "");
      return true;
    } else if (item == ReaderAction.ADD_CALIBRE_CATALOG_YD) {
      mActivity.showToast(R.string.create_remote_calibre_msg);
      // return false;
      // mActivity.addOrEditCalibreCatalog(null, true, "");
      return true;
    } else if (item == ReaderAction.SAVE_LOGCAT) {
      mActivity.createLogcatFile();
    }
    return false;
  }

  private boolean handleRootMenuAction(ReaderAction item) {
    if (item == ReaderAction.EXIT) {
      mActivity.finish();
      return true;
    } else if (item == ReaderAction.HIDE) {
      mActivity.onBackPressed();
      return true;
    } else if (item == ReaderAction.ABOUT) {
      mActivity.showAboutDialog();
      return true;
    } else if (item == ReaderAction.SHOW_DICTIONARY) {
      DictsDlg dlg = new DictsDlg(mActivity, mActivity.getmReaderView(), "", null, true);
      dlg.show();
      return true;
    } else if (item == ReaderAction.RECENT_BOOKS) {
      mActivity.showRecentBooks();
      return true;
    } else if (item == ReaderAction.CURRENT_BOOK) {
      mActivity.showCurrentBook();
      return true;
    } else if (item == ReaderAction.USER_MANUAL) {
      mActivity.showManual();
      return true;
    } else if (item == ReaderAction.OPTIONS) {
      mActivity.showOptionsDialog(OptionsDialog.Mode.READER);
      return true;
    } else if (item == ReaderAction.SAVE_LOGCAT) {
      mActivity.createLogcatFile();
      return true;
    } else if (item == ReaderAction.INIT_APP_DIALOG) {
      InitAppDialog iad = new InitAppDialog(mActivity);
      iad.show();
      return true;
    }
    return false;
  }
}
