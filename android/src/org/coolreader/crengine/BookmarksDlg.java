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

import android.content.Context;
import android.database.DataSetObserver;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.readerview.ReaderView;
import org.coolreader.userdic.UserDicDlg;
import org.coolreader.utils.Exports;
import org.coolreader.utils.FileUtils;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

public class BookmarksDlg extends BaseDialog {
  CoolReader mCoolReader;
  ReaderView mReaderView;
  private LayoutInflater mInflater;
  BookInfo mBookInfo;
  boolean mNotOpenedBook;
  BookmarkList mList;
  BookmarksDlg mThis;
  boolean mOnlyChoose;
  Object mObj;
  public Bookmark chosenBmk = null;
  public boolean chosenBmkIsSet = false;

  public static final int ITEM_POSITION = 0;
  public static final int ITEM_COMMENT = 1;
  public static final int ITEM_CORRECTION = 2;
  public static final int ITEM_SHORTCUT = 3;

  class BookmarkListAdapter extends BaseAdapter {
    public boolean areAllItemsEnabled() {
      return true;
    }

    public boolean isEnabled(int arg0) {
      return true;
    }

    public int getCount() {
      return mBookInfo.getBookmarkCount();
    }

    public Object getItem(int position) {
      if (position < 0 || position >= mBookInfo.getBookmarkCount()) return null;
      return mBookInfo.getBookmark(position);
    }

    public long getItemId(int position) {
      return position;
    }

    public int getItemViewType(int position) {
      Bookmark bm = (Bookmark) getItem(position);
      if (bm == null) return ITEM_POSITION;
      switch (bm.getType()) {
        case Bookmark.TYPE_COMMENT:
          return ITEM_COMMENT;
        case Bookmark.TYPE_CORRECTION:
          return ITEM_CORRECTION;
        default:
          if (bm.getShortcut() > 0) return ITEM_SHORTCUT;
          return ITEM_POSITION;
      }
    }

    public int getViewTypeCount() {
      return 4;
    }

    public View getView(int position, View convertView, ViewGroup parent) {
      View view;
      int type = getItemViewType(position);
      if (convertView == null) {
        // view = new TextView(getContext());
        int res = R.layout.bookmark_position_item;
        switch (type) {
          case ITEM_COMMENT:
            res = R.layout.bookmark_comment_item;
            break;
          case ITEM_CORRECTION:
            res = R.layout.bookmark_correction_item;
            break;
          case ITEM_SHORTCUT:
            res = R.layout.bookmark_shortcut_item;
            break;
        }
        view = mInflater.inflate(res, null);
      } else {
        view = (View) convertView;
      }
      View colorCell = view.findViewById(R.id.color_cell);
      TextView labelView = view.findViewById(R.id.bookmark_item_shortcut);
      if (labelView != null) labelView.setTextColor(mActivity.getTextColor(colorIcon));
      TextView posTextView = view.findViewById(R.id.bookmark_item_pos_text);
      if (posTextView != null) posTextView.setTextColor(mActivity.getTextColor(colorIcon));
      TextView titleTextView = view.findViewById(R.id.bookmark_item_title);
      if (titleTextView != null) titleTextView.setTextColor(mActivity.getTextColor(colorIcon));
      TextView commentTextView = view.findViewById(R.id.bookmark_item_comment_text);
      if (commentTextView != null) commentTextView.setTextColor(mActivity.getTextColor(colorIcon));
      if (type == ITEM_CORRECTION && posTextView != null)
        posTextView.setPaintFlags(posTextView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

      Bookmark b = (Bookmark) getItem(position);
      if (labelView != null) {
        if (b != null && b.getShortcut() > 0) labelView.setText(String.valueOf(b.getShortcut()));
        else labelView.setText(String.valueOf(position + 1));
      }
      if (b != null) {
        if (colorCell != null) {
          if (b.isCustomColor != 0) colorCell.setBackgroundColor(b.icustomColor);
          else
            colorCell.setBackgroundColor(
                Color.argb(
                    0, Color.red(Color.GRAY), Color.green(Color.GRAY), Color.blue(Color.GRAY)));
        }
        String percentString = Utils.formatPercent(b.getPercent());
        String s1 = b.getTitleText();
        String s2 = b.getPosText();
        String s3 = b.getCommentText();
        String s4 =
            Utils.formatDateFixed(b.getTimeStamp())
                + " "
                + Utils.formatTime(mActivity, b.getTimeStamp());
        if (s1 != null && s2 != null) {
          s1 = percentString + "   " + s1 + " (" + s4 + ")";
        } else if (s1 != null) {
          s2 = s1;
          s1 = percentString + " (" + s4 + ")";
        } else if (s2 != null) {
          s1 = percentString + " (" + s4 + ")";
        } else {
          s1 = s2 = "";
        }
        if (titleTextView != null) titleTextView.setText(s1);
        if (posTextView != null) posTextView.setText(s2);
        if (commentTextView != null) commentTextView.setText(s3);
      } else {
        if (commentTextView != null) commentTextView.setText("");
        if (titleTextView != null) titleTextView.setText("");
        if (posTextView != null) posTextView.setText("");
      }
      mActivity.tintViewIcons(view);
      return view;
    }

    public boolean hasStableIds() {
      return true;
    }

    public boolean isEmpty() {
      return mBookInfo.getBookmarkCount() == 0;
    }

    private ArrayList<DataSetObserver> observers = new ArrayList<DataSetObserver>();

    public void registerDataSetObserver(DataSetObserver observer) {
      observers.add(observer);
    }

    public void unregisterDataSetObserver(DataSetObserver observer) {
      observers.remove(observer);
    }
  }

  class ShortcutBookmarkListAdapter extends BookmarkListAdapter {
    public int getCount() {
      return SHORTCUT_COUNT;
    }

    public Object getItem(int position) {
      return mBookInfo.findShortcutBookmark(position + 1);
    }

    public int getItemViewType(int position) {
      return ITEM_SHORTCUT;
    }
  }

  class BookmarkList extends BaseListView {
    private ListAdapter mAdapter;
    private boolean mShortcutMode = false;

    public boolean isShortcutMode() {
      return mShortcutMode;
    }

    public void setShortcutMode(boolean shortcutMode) {
      if (mBookInfo == null) {
        L.e("BookmarkList - mBookInfo is null");
        return;
      }
      if (!shortcutMode) mBookInfo.sortBookmarks();
      updateAdapter(shortcutMode ? new ShortcutBookmarkListAdapter() : new BookmarkListAdapter());
    }

    public void updateAdapter(BookmarkListAdapter adapter) {
      mAdapter = adapter;
      setAdapter(mAdapter);
    }

    public BookmarkList(Context context, boolean shortcutMode) {
      super(context, true);
      setChoiceMode(ListView.CHOICE_MODE_SINGLE);
      setShortcutMode(shortcutMode);
      setLongClickable(!mOnlyChoose);
      setOnItemLongClickListener((arg0, arg1, position, arg3) -> {
        selectedItem = position;
        selectedItemLong = position;
        if (!mNotOpenedBook) openContextMenu(BookmarkList.this);
        return true;
      });
    }

    public Bookmark getSelectedBookmark() {
      return (Bookmark) mAdapter.getItem(selectedItem);
    }

    @Override
    public boolean performItemClick(View view, int position, long id) {
      // asdf
      if (mNotOpenedBook) {
        mActivity.loadDocumentExt(mBookInfo.getFileInfo(), (Bookmark) mAdapter.getItem(position));
        dismiss();
      } else {
        if (mShortcutMode) {
          Bookmark b = mBookInfo.findShortcutBookmark(position + 1);
          if (b == null) {
            mReaderView.addBookmark(position + 1);
            mThis.dismiss();
            return true;
          }
          selectedItem = position;
          openContextMenu(this);
        } else {
          Bookmark bm = (Bookmark) mAdapter.getItem(position);
          if (bm != null) {
            chosenBmk = bm;
            chosenBmkIsSet = true;
            if (!mOnlyChoose) mReaderView.goToBookmark(bm);
            if (mObj != null) {
              if (mObj instanceof BookmarkEditDialog) {
                BookmarkEditDialog bed = ((BookmarkEditDialog) mObj);
                if (bed.isShowing()) {
                  bed.BookmarkChooseCallback(bm);
                }
              }
            }
            dismiss();
          }
        }
      }
      return true;
    }
  }

  static final int SHORTCUT_COUNT = 10;

  public BookmarksDlg(
      CoolReader activity,
      ReaderView readerView,
      BookInfo bi,
      final boolean bOnlyChoose,
      final Object obj) {
    super(
        activity,
        bOnlyChoose
            ? activity.getResources().getString(R.string.win_title_bookmarks_choose)
            : activity.getResources().getString(R.string.win_title_bookmarks),
        true,
        false);
    mThis = this; // for inner classes
    mInflater = LayoutInflater.from(getContext());
    mCoolReader = activity;
    mReaderView = readerView;
    mBookInfo = bi;
    mNotOpenedBook = false;
    if (mBookInfo != null) {
      mNotOpenedBook = true;
      mActivity
          .getDB()
          .loadBookInfo(
              mBookInfo.getFileInfo(),
              bookInfo -> {
                mBookInfo.setBookmarks(bookInfo.getAllBookmarks());
              });
    } else mBookInfo = mReaderView.getBookInfo();
    mOnlyChoose = bOnlyChoose;
    mObj = obj;
    setPositiveButtonImage(
        Utils.resolveResourceIdByAttr(
            activity, R.attr.cr3_button_add_drawable, R.drawable.cr3_button_add),
        R.string.mi_bookmark_add);
    View frame = mInflater.inflate(R.layout.bookmark_list_dialog, null);
    ViewGroup body = frame.findViewById(R.id.bookmark_list);
    frame
        .findViewById(R.id.btn_user_dic)
        .setOnClickListener(v -> {
          cancel();
          UserDicDlg dlg = new UserDicDlg(activity, 0);
          dlg.show();
        });
    int colorGrayCT =
        Color.argb(30, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    int colorGrayCT2 =
        Color.argb(200, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));

    Button btnBookmarkExport = frame.findViewById(R.id.btn_bookmark_export_new);
    styleToolButton(btnBookmarkExport, colorGrayCT2);
    btnBookmarkExport.setOnClickListener(v -> showBookmarkExportMenu(btnBookmarkExport));
    Button btnUserDic = frame.findViewById(R.id.btn_user_dic);
    styleToolButton(btnUserDic, colorGrayCT2);

    setThirdButtonImage(
        Utils.resolveResourceIdByAttr(
            activity, R.attr.attr_icons8_save_ell, R.drawable.icons8_save_ell),
        R.string.mi_bookmark_save);

    mList = new BookmarkList(activity, false);
    body.addView(mList);
    setView(frame);
    setFlingHandlers(mList, null, null);
  }

  /** The old .bmk.txt export, kept for users who are used to the format. */
  private void exportBookmarksLegacy(View anchor) {
    if (mBookInfo.getBookmarkCount() > 0) {
      FileInfo fi = mBookInfo.getFileInfo();
      String s = fi.getPathName();
      s = s.replace(FileInfo.ARC_SEPARATOR, "_");
      s = s + ".bmk.txt";
      String sDir = "";
      ArrayList<String> tDirs = Engine.getDataDirsExt(Engine.DataDirType.BookmarksDirs, true);
      if (tDirs.size() > 0) sDir = tDirs.get(0);
      if (!StrUtils.isEmptyStr(sDir))
        if ((!sDir.endsWith("/")) && (!sDir.endsWith("\\"))) sDir = sDir + "/";
      boolean saved1 = mBookInfo.exportBookmarks(s);
      boolean saved2 = mBookInfo.exportBookmarks(sDir + FileUtils.getFileName(s));
      String savedMsg = getContext().getString(R.string.toast_bookmark_export_ok);
      if (saved1) savedMsg = savedMsg + " " + s;
      if (saved1 && saved2) savedMsg = savedMsg + "; " + sDir + FileUtils.getFileName(s);
      if ((!saved1) && saved2) savedMsg = savedMsg + " " + sDir + FileUtils.getFileName(s);
      if (saved1 || saved2) {
        SomeButtonsToolbarDlg.showMessage(mCoolReader, anchor, savedMsg);
      } else {
        mCoolReader.showToast(
            getContext().getString(R.string.toast_bookmark_export_failed)
                + " "
                + s
                + "; "
                + sDir
                + FileUtils.getFileName(s));
      }
    }
  }

  private static final int EXPORT_LEGACY = 100;

  /** Both buttons get one icon size and one height: the bundled icons differ in size. */
  private void styleToolButton(Button button, int backgroundColor) {
    button.setBackgroundColor(isEInk ? Color.WHITE : backgroundColor);
    if (isEInk) Utils.setSolidButtonEink(button);
    float density = mActivity.getResources().getDisplayMetrics().density;
    int iconSize = (int) (20 * density + 0.5f);
    Drawable[] compound = button.getCompoundDrawables();
    if (compound[0] != null) {
      compound[0].setBounds(0, 0, iconSize, iconSize);
      button.setCompoundDrawables(compound[0], compound[1], compound[2], compound[3]);
    }
    button.setMinHeight((int) (44 * density + 0.5f));
    button.setMinWidth(0);
    mActivity.tintViewIcons(button, true);
  }

  private void showBookmarkExportMenu(View anchor) {
    if (mBookInfo == null || mBookInfo.getBookmarkCount() == 0) {
      SomeButtonsToolbarDlg.showMessage(
          mCoolReader, anchor, mCoolReader.getString(R.string.bookmark_export_empty));
      return;
    }
    PopupMenu menu = new PopupMenu(mActivity, anchor);
    menu.getMenu().add(Menu.NONE, Exports.CSV, 0, "CSV");
    menu.getMenu().add(Menu.NONE, Exports.MARKDOWN, 1, "Markdown");
    menu.getMenu().add(Menu.NONE, Exports.HTML, 2, "HTML");
    menu.getMenu()
        .add(Menu.NONE, EXPORT_LEGACY, 3, mActivity.getString(R.string.mi_bookmark_export_legacy));
    menu.setOnMenuItemClickListener(
        item -> {
          if (item.getItemId() == EXPORT_LEGACY) exportBookmarksLegacy(anchor);
          else exportBookmarksAs(item.getItemId(), anchor);
          return true;
        });
    menu.show();
  }

  private void exportBookmarksAs(int format, View anchor) {
    ArrayList<Bookmark> bookmarks = mBookInfo.getAllBookmarks();
    FileInfo fileInfo = mBookInfo.getFileInfo();
    String bookTitle = StrUtils.getNonEmptyStr(fileInfo.title, true);
    String bookFile = StrUtils.getNonEmptyStr(fileInfo.getFilename(), true);
    String bookAuthors = Utils.formatAuthors(fileInfo.getAuthors());
    SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
    String[] headers = {
      "Type", "Percent", "Title", "Comment", "Context", "Position", "Location", "Created",
      "Book", "File", "Author"
    };
    ArrayList<String[]> rows = new ArrayList<>();
    for (Bookmark bm : bookmarks)
      rows.add(
          new String[] {
            bookmarkTypeName(bm.getType()),
            percentText(bm.getPercent()),
            StrUtils.getNonEmptyStr(bm.getTitleText(), true),
            StrUtils.getNonEmptyStr(bm.getCommentText(), true),
            StrUtils.getNonEmptyStr(bm.getShortContext(), true),
            StrUtils.getNonEmptyStr(bm.getPosText(), true),
            StrUtils.getNonEmptyStr(bm.getStartPos(), true),
            dateFormat.format(new Date(bm.getTimeStamp())),
            bookTitle,
            bookFile,
            bookAuthors
          });
    String subtitle =
        bookTitle
            + "; "
            + bookFile
            + (StrUtils.isEmptyStr(bookAuthors) ? "" : "; " + bookAuthors)
            + "; records: "
            + rows.size();
    try {
      File file =
          Exports.write(
              Engine.getExportDirectory(),
              "bookmarks",
              format,
              mActivity.getString(R.string.win_title_bookmarks),
              subtitle,
              headers,
              rows);
      SomeButtonsToolbarDlg.showMessage(
          mCoolReader, anchor, mCoolReader.getString(R.string.export_done, file.getAbsolutePath()));
    } catch (Exception e) {
      Log.e("cr3", "bookmark export failed", e);
      SomeButtonsToolbarDlg.showMessage(
          mCoolReader, anchor, mCoolReader.getString(R.string.export_failed));
    }
  }

  private static String percentText(int percent) {
    String ps = String.valueOf(percent % 100);
    if (ps.length() < 2) ps = "0" + ps;
    return percent / 100 + "." + ps + "%";
  }

  private static String bookmarkTypeName(int type) {
    switch (type) {
      case Bookmark.TYPE_COMMENT:
        return "comment";
      case Bookmark.TYPE_CORRECTION:
        return "correction";
      case Bookmark.TYPE_LAST_POSITION:
        return "last position";
      case Bookmark.TYPE_POSITION:
        return "position";
      case Bookmark.TYPE_USER_DIC:
        return "user dic";
      case Bookmark.TYPE_INTERNAL_LINK:
        return "internal link";
      case Bookmark.TYPE_CITATION:
        return "citation";
      default:
        return "unknown";
    }
  }

  @Override
  protected void onPositiveButtonClick() {
    // add bookmark
    if (!mOnlyChoose) {
      mReaderView.addBookmark(0);
      dismiss();
    } else {
      mActivity.showToast("Not in selection mode");
    }
  }

  @Override
  protected void onNegativeButtonClick() {
    if (!chosenBmkIsSet) chosenBmk = null;
    if (mObj != null) {
      if (mObj instanceof BookmarkEditDialog) {
        BookmarkEditDialog bed = ((BookmarkEditDialog) mObj);
        if (bed.isShowing()) {
          bed.BookmarkChooseCallback(chosenBmk);
        }
      }
    }
    chosenBmkIsSet = false;
    dismiss();
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    Log.v("cr3", "creating BookmarksDlg");
    // setTitle(mCoolReader.getResources().getString(R.string.win_title_bookmarks));
    setCancelable(true);
    super.onCreate(savedInstanceState);
    if (!mOnlyChoose) registerForContextMenu(mList);
  }

  private void listUpdated() {
    mList.setShortcutMode(mList.isShortcutMode());
  }

  @Override
  public boolean onContextItemSelected(MenuItem item) {
    selectedItem = selectedItemLong;
    int shortcut = selectedItem; // mList.getSelectedItemPosition();
    Bookmark bm = mList.getSelectedBookmark();
    int itemId = item.getItemId();
    if (mList.isShortcutMode()) {
      if (shortcut >= 0 && shortcut < SHORTCUT_COUNT) {
        if (itemId == R.id.bookmark_shortcut_add) {
          mReaderView.addBookmark(shortcut + 1);
          listUpdated();
          dismiss();
          return true;
        } else if (itemId == R.id.bookmark_delete) {
          if (mReaderView.removeBookmark(bm) != null) listUpdated();
          return true;
        } else if (itemId == R.id.bookmark_delete_all) {
          mCoolReader.askQuestion(
              R.string.mi_bookmark_delete_all,
              R.string.mi_bookmark_delete_all_q,
              () -> {
                mReaderView.removeAllBookmarks();
                listUpdated();
              },
              null);
          return true;
        } else if (itemId == R.id.bookmark_shortcut_goto) {
          mReaderView.goToBookmark(shortcut + 1);
          dismiss();
          return true;
        }
      }
      return super.onContextItemSelected(item);
    }
    if (itemId == R.id.bookmark_add) {
      mReaderView.addBookmark(0);
      listUpdated();
      dismiss();
      return true;
    } else if (itemId == R.id.bookmark_delete) {
      if (mReaderView.removeBookmark(bm) != null) listUpdated();
      return true;
    } else if (itemId == R.id.bookmark_delete_all) {
      mCoolReader.askQuestion(
          R.string.mi_bookmark_delete_all,
          R.string.mi_bookmark_delete_all_q,
          () -> {
            mReaderView.removeAllBookmarks();
            listUpdated();
          },
          null);
      return true;
    } else if (itemId == R.id.bookmark_goto) {
      if (bm != null) mReaderView.goToBookmark(bm);
      dismiss();
      return true;
    } else if (itemId == R.id.bookmark_edit) {
      if (bm != null
          && (bm.getType() == Bookmark.TYPE_COMMENT || bm.getType() == Bookmark.TYPE_CORRECTION)) {
        BookmarkEditDialog dlg =
            new BookmarkEditDialog(mCoolReader, mReaderView, bm, false, Bookmark.TYPE_COMMENT, "");
        dlg.show();
      }
      dismiss();
      return true;
    } else if (itemId == R.id.bookmark_to_cloud) {
      mReaderView.onCommand(ReaderCommand.DCMD_SAVE_BOOKMARKS, 0, null);
      dismiss();
      return true;
    } else if (itemId == R.id.bookmark_from_cloud) {
      mReaderView.onCommand(ReaderCommand.DCMD_LOAD_BOOKMARKS, 0, null);
      dismiss();
      return true;
    } else if (itemId == R.id.bookmark_export) {
      exportBookmarksLegacy(mList);
      return true;
    } else if (itemId == R.id.bookmark_send) {
      if (mBookInfo.getBookmarkCount() > 0) {
        String s = mBookInfo.getBookmarksExportText();
        mCoolReader.sendBookFragment(mBookInfo, "", s);
      }
      dismiss();
      return true;
    }
    return super.onContextItemSelected(item);
  }

  private int selectedItem;
  private int selectedItemLong;

  @Override
  public void onCreateContextMenu(ContextMenu menu, View v, ContextMenuInfo menuInfo) {
    MenuInflater inflater = mCoolReader.getMenuInflater();
    menu.clear();
    inflater.inflate(
        mList.isShortcutMode()
            ? R.menu.cr3_bookmark_shortcut_context_menu
            : R.menu.cr3_bookmark_context_menu,
        menu);
    // AdapterContextMenuInfo mi = (AdapterContextMenuInfo)menuInfo;
    // if ( mi!=null )
    //	selectedItem = mi.position;
    // in this function menuInfo is always first item,
    // but selectedItem is already set in BookmarkList's OnItemLongClickListener
    Bookmark bm = mList.getSelectedBookmark();
    String bookmarkText = "";
    if (bm != null) bookmarkText = bm.getPosText();
    if (bookmarkText == null || bookmarkText.length() == 0) {
      if (bm != null) bookmarkText = bm.getTitleText();
    }
    if (bookmarkText != null && bookmarkText.length() > 0) {
      menu.setHeaderTitle(
          getContext().getString(R.string.context_menu_title_bookmark) + ": " + bookmarkText);
    } else {
      menu.setHeaderTitle(getContext().getString(R.string.context_menu_title_bookmark));
    }
    for (int i = 0; i < menu.size(); i++) {
      MenuItem menuItem = menu.getItem(i);
      if (menuItem.getItemId() == R.id.bookmark_shortcut_goto
          || menuItem.getItemId() == R.id.bookmark_goto
          || menuItem.getItemId() == R.id.bookmark_edit
          || menuItem.getItemId() == R.id.bookmark_delete) menuItem.setEnabled(bm != null);
      if (menuItem.getItemId() == R.id.bookmark_edit)
        menuItem.setEnabled(
            bm != null
                && (bm.getType() == Bookmark.TYPE_COMMENT
                    || bm.getType() == Bookmark.TYPE_CORRECTION));
      menuItem.setOnMenuItemClickListener(item -> {
        onContextItemSelected(item);
        return true;
      });
    }
  }

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    if (keyCode == KeyEvent.KEYCODE_MENU) {
      openContextMenu(mList);
      return true;
    }
    return super.onKeyDown(keyCode, event);
  }

  @Override
  protected void onThirdButtonClick() {
    openContextMenu(mList);
  }
}
