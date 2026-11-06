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

import static org.coolreader.crengine.FileInfo.OPDS_DIR_PREFIX;

import android.app.SearchManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.ClipboardManager;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.util.Linkify;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.cloud.CloudAction;
import org.coolreader.cloud.litres.LitresConfig;
import org.coolreader.cloud.litres.LitresSearchParams;
import org.coolreader.dic.TranslationDirectionDialog;
import org.coolreader.layouts.FlowLayout;
import org.coolreader.readerview.ReaderView;
import org.coolreader.utils.FileUtils;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;
import uk.co.deanwild.flowtextview.FlowTextView;

public class BookInfoDialog extends BaseDialog {

  public static ProgressDialog progressDlg;

  public static final int BOOK_INFO = 0;
  public static final int OPDS_INFO = 1;
  public static final int OPDS_FINAL_INFO = 2;

  private final CoolReader mCoolReader;
  private final BookInfo mBookInfo;
  private int mActionType;
  private FileInfo mFileInfoCloud;
  boolean isLitres = false;
  boolean isCalibreBook = false;
  boolean isPerson = false;
  private FileBrowser mFileBrowser;
  private FileInfo mCurrDir;
  private final LayoutInflater mInflater;
  private FileInfo mFileInfoSearchDir = null;
  private String mAuthors = "";
  private int mWindowSize;
  private Bitmap mBookCover;
  private String sAuthors = "";
  private String sBookTitle = "";
  private String sFileName = "";
  private boolean mPurchased = false;
  ImageButton btnBack;
  ImageButton btnOpenBook;
  ImageButton btnBookFolderOpen;
  ImageButton btnBookShortcut;
  ImageButton btnBookEdit;
  Button btnSetAddMarks;
  TableLayout tlLitresDownl;
  LinearLayout llLitresPurchase;
  Button btnFragment;
  Button btnDownloadLitresBook;
  Button btnDownloadFB2;
  Button btnDownloadFB3;
  public Button btnPurchase;
  ImageButton btnBookDownload;
  String annot2 = "";
  ImageButton btnFindAuthors;
  ImageButton btnSendByEmail;
  ImageButton btnSendByYnd;
  ImageButton btnDeleteBook;
  ImageButton btnCustomCover;
  TableLayout table;
  ImageView image;
  final FlowLayout mViewTags;
  boolean bSetAddMarks;
  TextView tvWC;
  TextView tvSC;
  TextView tvSSI;
  TextView tvML;
  Button btnCalc;
  Button btnSaveSentenceInfo;
  ScrollView mainView;
  ArrayList<BookTag> mBookTagsList;

  private static int DM_FRAGMENT = 1;
  private static int DM_FULL = 2;

  int curDownloadMode = DM_FRAGMENT;

  public BookInfo getmBookInfo() {
    return mBookInfo;
  }

  private void setLitresDownloadModeChecked(Button btn) {
    if (btn != null) {
      if (btn == btnFragment) {
        curDownloadMode = DM_FRAGMENT;
      }
      if (btn == btnDownloadLitresBook) {
        curDownloadMode = DM_FULL;
      }
    }
    mCoolReader.tintViewIcons(btnFragment, PorterDuff.Mode.CLEAR, true);
    mCoolReader.tintViewIcons(btnDownloadLitresBook, PorterDuff.Mode.CLEAR, true);
    btnFragment.setBackgroundColor(colorGrayCT);
    btnDownloadLitresBook.setBackgroundColor(colorGrayCT);
    if (curDownloadMode == DM_FRAGMENT) {
      btnFragment.setBackgroundColor(colorGrayCT2);
      mCoolReader.tintViewIcons(btnFragment, true);
    }
    if (curDownloadMode == DM_FULL) {
      btnDownloadLitresBook.setBackgroundColor(colorGrayCT2);
      mCoolReader.tintViewIcons(btnDownloadLitresBook, true);
    }
  }

  public void litresSetPurchased(String errorMsg, boolean excep) {
    if (btnPurchase != null) {
      btnPurchase.setEnabled(true);
      btnPurchase.setVisibility(View.VISIBLE);
      if (excep) return; // exception will be shown in toast
      if (StrUtils.isEmptyStr(errorMsg)) {
        btnPurchase.setText(mCoolReader.getString(R.string.online_store_purchase_success));
        setLitresDownloadModeChecked(btnDownloadLitresBook);
        Utils.removeView(btnFragment);
        mPurchased = true;
        if (LitresConfig.litresAccountInfo != null)
          LitresConfig.litresAccountInfo.needRefresh = true;
      } else {
        String s = mCoolReader.getString(R.string.error) + ": " + errorMsg;
        s = StrUtils.getNonEmptyStr(s, true).replace("Error: Error", "Error:");
        s = StrUtils.getNonEmptyStr(s, true).replace("Ошибка: Ошибка", "Ошибка:");
        s = s.replace("::", ":");
        if (s.contains("already exists")) {
          s = mCoolReader.getString(R.string.already_purchased);
          setLitresDownloadModeChecked(btnDownloadLitresBook);
          Utils.removeView(btnFragment);
          mPurchased = true;
        }
        btnPurchase.setText(s);
      }
    }
  }

  private Map<String, Integer> mLabelMap;

  private void fillMap() {
    mLabelMap = new HashMap<String, Integer>();
    mLabelMap.put("section.system", R.string.book_info_section_system);
    mLabelMap.put("system.version", R.string.book_info_system_version);
    mLabelMap.put("system.battery", R.string.book_info_system_battery);
    mLabelMap.put("system.time", R.string.book_info_system_time);
    mLabelMap.put("system.resolution", R.string.book_info_system_resolution);
    mLabelMap.put("section.file", R.string.book_info_section_file_properties);
    mLabelMap.put("file.name", R.string.book_info_file_name);
    mLabelMap.put("file.path", R.string.book_info_file_path);
    mLabelMap.put("file.arcname", R.string.book_info_file_arcname);
    mLabelMap.put("file.arcpath", R.string.book_info_file_arcpath);
    mLabelMap.put("file.arcsize", R.string.book_info_file_arcsize);
    mLabelMap.put("file.size", R.string.book_info_file_size);
    mLabelMap.put("file.format", R.string.book_info_file_format);
    mLabelMap.put("file.opds_link", R.string.book_info_opds_link);
    mLabelMap.put("section.position", R.string.book_info_section_current_position);
    mLabelMap.put("position.percent", R.string.book_info_position_percent);
    mLabelMap.put("position.page", R.string.book_info_position_page);
    mLabelMap.put("position.chapter", R.string.book_info_position_chapter);
    mLabelMap.put("position.calendar", R.string.book_info_position_calendar);
    mLabelMap.put("section.book", R.string.book_info_section_book_properties);
    mLabelMap.put("book.authors", R.string.book_info_book_authors);
    mLabelMap.put("book.title", R.string.book_info_book_title);
    mLabelMap.put("book.date", R.string.book_info_book_date);
    mLabelMap.put("book.series", R.string.book_info_book_series_name);
    mLabelMap.put("book.status", R.string.book_info_book_status);
    // mLabelMap.put("book.genres", R.string.book_info_genres); // CR implementation
    mLabelMap.put("book.language", R.string.book_info_book_language);
    mLabelMap.put("book.genre", R.string.book_info_book_genre);
    mLabelMap.put("book.srclang", R.string.book_info_book_srclang);
    mLabelMap.put("book.translator", R.string.book_info_book_translator);
    mLabelMap.put("book.keywords", R.string.book_info_book_keywords);
    mLabelMap.put("book.docid", R.string.book_info_book_docid);
    mLabelMap.put("book.symcount", R.string.book_info_book_symcount);
    mLabelMap.put("book.wordcount", R.string.book_info_book_wordcount);
    mLabelMap.put("book.sentenceinfo", R.string.book_info_save_sentence_info);
    mLabelMap.put("book.minleft", R.string.book_info_stats_minutes_left);
    mLabelMap.put("book.minlefttochapter", R.string.book_info_stats_minutes_left_to_chapter);
    mLabelMap.put("section.book_document", R.string.book_info_section_book_document);
    mLabelMap.put("book.docauthor", R.string.book_info_book_docauthor);
    mLabelMap.put("book.docprogram", R.string.book_info_book_docprogram);
    mLabelMap.put("book.docdate", R.string.book_info_book_docdate);
    mLabelMap.put("book.docsrcurl", R.string.book_info_book_docsrcurl);
    mLabelMap.put("book.docsrcocr", R.string.book_info_book_docsrcocr);
    mLabelMap.put("book.docversion", R.string.book_info_book_docversion);
    mLabelMap.put("section.book_publisher", R.string.book_info_section_book_publisher);
    mLabelMap.put("book.publname", R.string.book_info_book_publname);
    mLabelMap.put("book.publisher", R.string.book_info_book_publisher);
    mLabelMap.put("book.publcity", R.string.book_info_book_publcity);
    mLabelMap.put("book.publyear", R.string.book_info_book_publyear);
    mLabelMap.put("book.publisbn", R.string.book_info_book_publisbn);
    mLabelMap.put("book.publseries", R.string.book_info_book_publseries_name);
    mLabelMap.put("book.translation", R.string.book_info_book_translation);
    mLabelMap.put("section.book_translation", R.string.book_info_section_book_translation);
    mLabelMap.put("system.device_model", R.string.book_info_system_device_model);
    mLabelMap.put("system.device_flags", R.string.book_info_system_device_flags);
  }

  protected void updateGlobalMargin(
      ViewGroup v, boolean left, boolean top, boolean right, boolean bottom) {
    if (v == null) return;
    ViewGroup.LayoutParams lp = v.getLayoutParams();
    int globalMargins = mActivity.settings().getInt(Settings.PROP_GLOBAL_MARGIN, 0);
    if (globalMargins > 0)
      if (lp instanceof ViewGroup.MarginLayoutParams) {
        if (top) ((ViewGroup.MarginLayoutParams) lp).topMargin = globalMargins;
        if (bottom) ((ViewGroup.MarginLayoutParams) lp).bottomMargin = globalMargins;
        if (left) ((ViewGroup.MarginLayoutParams) lp).leftMargin = globalMargins;
        if (right) ((ViewGroup.MarginLayoutParams) lp).rightMargin = globalMargins;
      }
  }

  private void addItem(TableLayout table, BookInfoEntry item) {
    ItemRow r = createItemRow(item);
    if (r == null) return;
    String name = r.name;
    String value = r.value;
    String typ = r.typ;
    TextView valueView = r.valueView;
    ReaderView rv = mCoolReader.getReaderView();
    setupCalcStatsButton(valueView, name, value, rv);
    setupSentenceInfoButton(valueView, name, rv);
    setupTranslationButton(valueView, name);
    setupValueClickHandler(valueView, typ);
    table.addView(r.row);
  }

  private void paintMarkButton() {
    int colorGrayCT =
        Color.argb(30, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    int colorGrayCT2 =
        Color.argb(200, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
    mCoolReader.tintViewIcons(btnSetAddMarks, PorterDuff.Mode.CLEAR, true);
    if (bSetAddMarks) {
      btnSetAddMarks.setBackgroundColor(colorGrayCT2);
      mCoolReader.tintViewIcons(btnSetAddMarks, true);
      btnSetAddMarks.setPaintFlags(btnSetAddMarks.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      Utils.setDashedButton(btnSetAddMarks);
      if (isEInk) Utils.setDashedButtonEink(btnSetAddMarks);
    } else {
      btnSetAddMarks.setBackgroundColor(colorGrayCT);
      btnSetAddMarks.setPaintFlags(btnSetAddMarks.getPaintFlags() & (~Paint.UNDERLINE_TEXT_FLAG));
      Utils.setDashedButton(btnSetAddMarks);
      if (isEInk) Utils.setDashedButtonEink(btnSetAddMarks);
    }
    /*if (bMarkToRead) setDashedButton(btnMarkToRead);
    else {
    	btnMarkToRead.setBackgroundColor(colorGrayCT);
    	btnMarkToRead.setPaintFlags( btnMarkToRead.getPaintFlags() & (~ Paint.UNDERLINE_TEXT_FLAG));
    }*/
  }

  private void downloadFragment(String format) {
    final FileInfo downloadDir1 = Services.getScanner().getDownloadDirectory();
    final FileInfo downloadDir = new FileInfo(downloadDir1.pathname + "/fragments");
    downloadDir.parent = downloadDir1;
    final String fName =
        downloadDir1.pathname
            + "/fragments/"
            + Utils.transcribeFileName(mFileInfoCloud.getFilename())
            + "_fragment"
            + format;
    final File fPath = new File(downloadDir1.pathname + "/fragments");
    if (!fPath.exists()) fPath.mkdir();
    progressDlg =
        ProgressDialog.show(
            mCoolReader,
            mCoolReader.getString(R.string.network_op),
            mCoolReader.getString(R.string.network_op),
            true,
            false,
            null);
    BackgroundThread.instance()
        .postBackground(() -> {
          FileOutputStream fos;
          try {
            InputStream in;
            String redir_url =
                Utils.getUrlLoc(new java.net.URL(mFileInfoCloud.fragment_href + format));
            if (StrUtils.isEmptyStr(redir_url))
              in = new java.net.URL(mFileInfoCloud.fragment_href + format).openStream();
            else in = new java.net.URL(redir_url).openStream();
            final File fBook = new File(fName);
            fos = new FileOutputStream(fBook);
            BufferedOutputStream out = new BufferedOutputStream(fos);
            Utils.copyStreamContent(out, in);
            out.flush();
            fos.getFD().sync();
            BackgroundThread.instance()
                .postGUI(() -> {
                  onPositiveButtonClick();
                  if (progressDlg != null) if (progressDlg.isShowing()) progressDlg.dismiss();
                  FileUtils.fileDownloadEndThenOpen(
                      "litres",
                      mFileInfoCloud.fragment_href + format,
                      redir_url,
                      fBook,
                      mCoolReader,
                      Services.getEngine(),
                      "",
                      Services.getScanner(),
                      downloadDir,
                      mFileInfoCloud,
                      mFileInfoCloud.parent,
                      mFileInfoCloud.annotation);
                });
            // BackgroundThread.instance().postBackground(() ->
            // BackgroundThread.instance().postGUI(() -> ((CoolReader) activity).
            //		loadDocumentExt(fBook.getPath(), mFileInfoCloud.fragment_href + format), 500));
          } catch (Exception e) {
            BackgroundThread.instance()
                .postGUI(() -> {
                  onPositiveButtonClick();
                  if (progressDlg != null) if (progressDlg.isShowing()) progressDlg.dismiss();
                  mActivity.showToast(
                      mActivity.getString(R.string.not_exists_on_server)
                          + " "
                          + e.getLocalizedMessage());
                });
          }
        });
  }

  private void refreshBookTags() {
    mViewTags.removeAllViews();
    if (mBookInfo != null) {
      mActivity.waitForCRDBService(() ->
          mActivity
              .getDB()
              .loadTags(
                  mBookInfo.getFileInfo(),
                  tags -> {
                    String stags = "";
                    mBookTagsList = tags;
                    for (BookTag bookTag : mBookTagsList) {
                      if (bookTag.isSelected) {
                        addTagButton(bookTag, false);
                        stags = stags + '|' + bookTag.name;
                      }
                    }
                    addTagButton(null, true);
                    if (!StrUtils.isEmptyStr(stags))
                      mBookInfo.getFileInfo().setTags(stags.substring(1));
                    else mBookInfo.getFileInfo().setTags("");
                  }));
    }
  }

  private void addTagButton(BookTag bookTag, boolean isEditButton) {
    // LinearLayout dicButton = new LinearLayout(mActivity);
    View buttonView = mInflater.inflate(R.layout.tag_flow_item, null);
    LinearLayout dicButton = buttonView.findViewById(R.id.tag_flow_item_body);
    String txt = mActivity.getString(R.string.edit_tags);
    if (!isEditButton) txt = bookTag.name;
    TextView tvText = buttonView.findViewById(R.id.tag_flow_item_text);
    tvText.setText(txt);
    if (!isEditButton)
      dicButton.setBackgroundColor(CoverpageManager.randomColor((bookTag.name).hashCode()));
    else {
      Utils.setDashedView(dicButton);
      tvText.setTypeface(null, Typeface.BOLD);
    }
    dicButton.setPadding(5, 5, 5, 5);
    if (isEditButton) {
      dicButton.setOnClickListener(v -> {
        FileInfo fiTED = mBookInfo.getFileInfo();
        TagsEditDialog dlgTagsEditDialog =
            new TagsEditDialog(
                mActivity,
                fiTED,
                true,
                new TagsEditDialog.TagsEditDialogCloseCallback() {
                  @Override
                  public void onOk() {
                    refreshBookTags();
                  }

                  @Override
                  public void onCancel() {}
                });
        dlgTagsEditDialog.show();
      });
    }
    ImageView btnDel = buttonView.findViewById(R.id.tag_flow_value_del);
    Utils.removeView(btnDel);
    TextView tv = new TextView(mActivity);
    tv.setText(" ");
    tv.setPadding(5, 0, 0, 0);
    tv.setBackgroundColor(
        Color.argb(0, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC)));
    tv.setTextColor(mActivity.getTextColor(colorIcon));
    mActivity.tintViewIcons(dicButton);
    mViewTags.addView(dicButton);
    mViewTags.addView(tv);
  }

  public BookInfoDialog(
      final BaseActivity activity,
      Collection<BookInfoEntry> items,
      BookInfo bi,
      final String annt,
      int actionType,
      FileInfo fiOPDS,
      FileBrowser fb,
      FileInfo currDir) {
    super(activity, null, false, false);
    String annot = annt;
    if (StrUtils.isEmptyStr(annt))
      if (fiOPDS != null) {
        if (!StrUtils.isEmptyStr(fiOPDS.annotation)) annot = fiOPDS.annotation;
        try {
          annot = android.text.Html.fromHtml(fiOPDS.annotation).toString();
        } catch (Exception e) {
          annot = fiOPDS.annotation;
        }
      }
    mCoolReader = (CoolReader) activity;
    mBookInfo = bi;
    mActionType = actionType;
    mFileInfoCloud = fiOPDS;
    if (mFileInfoCloud != null) {
      if ((mFileInfoCloud.isLitresBook()) || (mFileInfoCloud.isLitresSpecialDir())) isLitres = true;
      if ((mFileInfoCloud.isLitresPerson())) isPerson = true;
    }
    if (mBookInfo != null)
      if (mBookInfo.getFileInfo() != null)
        if (mBookInfo.getFileInfo().isCalibrePrefix()) isCalibreBook = true;
    mFileBrowser = fb;
    mCurrDir = currDir;
    FileInfo file;
    if (mBookInfo != null) file = mBookInfo.getFileInfo();
    else file = fiOPDS;
    mFileInfoSearchDir = null;
    if (currDir != null) {
      if (currDir.isOPDSDir()) {
        FileInfo par = currDir;
        while (par.parent != null) par = par.parent;
        for (int i = 0; i < par.dirCount(); i++)
          if (par.getDir(i).pathname.startsWith(OPDS_DIR_PREFIX + "search:")) {
            mFileInfoSearchDir = par.getDir(i);
            break;
          }
      }
    }
    for (BookInfoEntry s : items) {
      if (s.infoTitle.equals("book.authors")) {
        mAuthors = s.infoValue;
      }
    }
    DisplayMetrics outMetrics = new DisplayMetrics();
    activity.getWindowManager().getDefaultDisplay().getMetrics(outMetrics);
    this.mWindowSize =
        outMetrics.widthPixels < outMetrics.heightPixels
            ? outMetrics.widthPixels
            : outMetrics.heightPixels;
    // setTitle(mCoolReader.getString(R.string.dlg_book_info));
    fillMap();
    mInflater = LayoutInflater.from(getContext());
    mainView = (ScrollView) mInflater.inflate(R.layout.book_info_dialog, null);
    image = mainView.findViewById(R.id.book_cover);
    image.setOnClickListener(v -> {
      if ((mActionType == OPDS_INFO) && (isLitres)) return;
      openCurrentBookOrDownload();
    });
    btnBack = mainView.findViewById(R.id.base_dlg_btn_back);
    btnBack.setOnClickListener(v -> onNegativeButtonClick());

    btnOpenBook = mainView.findViewById(R.id.btn_open_book);
    btnOpenBook.setOnClickListener(v -> {
      openCurrentBookOrDownload();
    });

    Drawable img = getContext().getResources().getDrawable(R.drawable.icons8_check_no_frame);
    setupBookActionButtons(img, annot);
    mViewTags = mainView.findViewById(R.id.tagsFlowList);
    setupCoverAndInfo(file, annot);
    setupLitresButtons(img);

    if ((StrUtils.isEmptyStr(mAuthors)) || (mFileInfoSearchDir == null)) {
      Utils.removeView(btnFindAuthors);
    }
    if (actionType == BOOK_INFO) {
      Utils.removeView(btnBookDownload);
      Utils.removeView(btnSetAddMarks);
    }
    if (actionType == OPDS_INFO) {
      Utils.removeView(btnOpenBook);
      Utils.removeView(btnBookFolderOpen);
      Utils.removeView(btnBookShortcut);
      Utils.removeView(btnBookEdit);
      Utils.removeView(btnSendByEmail);
      Utils.removeView(btnDeleteBook);
      Utils.removeView(btnCustomCover);
      Utils.removeView(btnSendByYnd);
    }
    if (isCalibreBook) {
      Utils.removeView(btnBookFolderOpen);
      Utils.removeView(btnBookShortcut);
      Utils.removeView(btnBookEdit);
      Utils.removeView(btnSendByEmail);
      Utils.removeView(btnDeleteBook);
      Utils.removeView(btnCustomCover);
      Utils.removeView(btnSendByYnd);
    }
    if (actionType == OPDS_FINAL_INFO) {
      Utils.removeView(btnBookDownload);
      Utils.removeView(btnSetAddMarks);
      Utils.removeView(btnFindAuthors);
    }
    if (isLitres) Utils.removeView(btnBookDownload);
    for (BookInfoEntry item : items) {
      String name = item.infoTitle;
      String value = item.infoValue;
      if (name.equals("file.name")) sFileName = value;
      if (name.equals("book.authors")) sAuthors = value.replace("|", ", ");
      if (name.equals("book.title")) sBookTitle = value;
    }
    for (BookInfoEntry item : items) {
      addItem(table, item);
    }
    buttonsLayout = mainView.findViewById(R.id.base_dlg_button_panel);
    updateGlobalMargin(buttonsLayout, true, true, true, false);
    setView(mainView);
  }

  private void setupBookActionButtons(Drawable img, String annot) {
    btnBookFolderOpen = mainView.findViewById(R.id.book_folder_open);

    btnBookFolderOpen.setOnClickListener(v -> {
      CoolReader cr = (CoolReader) mCoolReader;
      if (mBookInfo != null) {
        FileInfo fileInfo = mBookInfo.getFileInfo();
        // Use the parent path, archive-aware: a non-canonical stored path (/sdcard vs
        // /storage/emulated/0) or an archive member path otherwise resolves to an empty list.
        String parent = fileInfo != null ? fileInfo.getFolderPath() : null;
        if (parent != null) cr.showBrowser(parent);
        else cr.showDirectory(fileInfo, "");
        dismiss();
      }
    });

    btnBookShortcut = mainView.findViewById(R.id.book_create_shortcut);

    btnBookShortcut.setOnClickListener(v -> {
      CoolReader cr = (CoolReader) mCoolReader;
      if (mBookInfo != null) {
        FileInfo fi = mBookInfo.getFileInfo();
        cr.createBookShortcut(fi, mBookCover);
      } else cr.showToast(R.string.book_info_action_unavailable);
    });

    btnBookEdit = mainView.findViewById(R.id.book_edit);
    btnBookEdit.setOnClickListener(v -> {
      CoolReader cr = (CoolReader) mCoolReader;
      if (mBookInfo != null) {
        FileInfo fi = mBookInfo.getFileInfo();
        FileInfo dfi = fi.parent;
        if (dfi == null) {
          dfi = Services.getScanner().findParent(fi, Services.getScanner().getRoot());
        }
        if (dfi != null) {
          cr.editBookInfo(dfi, fi);
          dismiss();
        } else cr.showToast("Cannot find parent for file, contact the developer");
      } else cr.showToast(R.string.book_info_action_unavailable);
    });

    btnSendByEmail = mainView.findViewById(R.id.save_to_email);

    btnSendByEmail.setOnClickListener(
        v -> CloudAction.emailSendBook((CoolReader) mCoolReader, mBookInfo));

    btnSendByYnd = mainView.findViewById(R.id.save_to_ynd);

    btnSendByYnd.setOnClickListener(v ->
        CloudAction.yndOpenBookDialog((CoolReader) mCoolReader, mBookInfo.getFileInfo(), true));

    btnDeleteBook = mainView.findViewById(R.id.book_delete);
    btnDeleteBook.setOnClickListener(v -> {
      ((CoolReader) mActivity).askDeleteBook(mBookInfo.getFileInfo(), null);
      dismiss();
    });

    btnCustomCover = mainView.findViewById(R.id.book_custom_cover);
    btnCustomCover.setOnClickListener(
        (View.OnClickListener)
            v -> {
              if (((CoolReader) mActivity).picReceived != null) {
                if (((CoolReader) mActivity).picReceived.bmpReceived != null) {
                  PictureCameDialog dlg =
                      new PictureCameDialog(((CoolReader) mActivity), mBookInfo, "", "");
                  dlg.show();
                }
              } else {
                ((CoolReader) mActivity).showToast(R.string.pic_no_pic);
              }
            });

    btnSetAddMarks = mainView.findViewById(R.id.btn_set_add_marks);

    Drawable img1 = img.getConstantState().newDrawable().mutate();
    if (btnSetAddMarks != null)
      btnSetAddMarks.setCompoundDrawablesWithIntrinsicBounds(img1, null, null, null);
    bSetAddMarks = mActivity.settings().getBool(Settings.PROP_APP_DOWNLOADED_SET_ADD_MARKS, false);

    btnSetAddMarks.setOnClickListener(v -> {
      bSetAddMarks = !bSetAddMarks;
      Properties props = new Properties(mActivity.settings());
      props.setProperty(Settings.PROP_APP_DOWNLOADED_SET_ADD_MARKS, bSetAddMarks ? "1" : "0");
      mActivity.setSettings(props, -1, true);
      paintMarkButton();
    });
    Utils.setDashedButton(btnSetAddMarks);
    paintMarkButton();
    btnBookDownload = mainView.findViewById(R.id.book_download);
    annot2 = annot;
    btnBookDownload.setOnClickListener(v -> {
      if (mFileBrowser != null) mFileBrowser.showOPDSDir(mFileInfoCloud, mFileInfoCloud, annot2);
      dismiss();
    });
    btnFindAuthors = mainView.findViewById(R.id.btn_find_authors);
    btnFindAuthors.setOnClickListener(v -> {
      if ((mFileBrowser != null) && (mFileInfoSearchDir != null))
        mFileBrowser.showFindBookDialog(false, mAuthors, mFileInfoSearchDir);
      dismiss();
    });
    Button btnBmk = mainView.findViewById(R.id.btn_bookmarks);
    btnBmk.setTextColor(mActivity.getTextColor(colorIcon));
    btnBmk.setBackgroundColor(colorGrayC);
    btnBmk.setOnClickListener(v -> {
      BookmarksDlg dlg =
          new BookmarksDlg(mActivity, mActivity.getReaderView(), mBookInfo, false, null);
      dlg.show();
      dismiss();
    });
  }

  private void setupCoverAndInfo(FileInfo file, String annot) {
    refreshBookTags();
    int w = mWindowSize * 4 / 10;
    int h = w * 4 / 3;
    image.setMinimumHeight(h);
    image.setMaxHeight(h);
    image.setMinimumWidth(w);
    image.setMaxWidth(w);
    Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
    if (file != null) {
      if (mFileInfoCloud != null) {
        String sTitle = StrUtils.getNonEmptyStr(file.title, true);
        String sAuthors = StrUtils.getNonEmptyStr(file.authors, true).replace("\\|", "\n");
        if (StrUtils.isEmptyStr(sTitle)) sTitle = StrUtils.stripExtension(file.getFilename());
        Bitmap bmp2 =
            Services.getCoverpageManager().getBookCoverWithTitleBitmap(sTitle, sAuthors, 150, 200);
        image.setImageBitmap(bmp2);
        if ((!StrUtils.isEmptyStr(mFileInfoCloud.cover_href))
            || (!StrUtils.isEmptyStr(mFileInfoCloud.cover_href2))) {
          if (!StrUtils.isEmptyStr(mFileInfoCloud.cover_href))
            new DownloadImageTask(image).execute(mFileInfoCloud.cover_href);
          if (!StrUtils.isEmptyStr(mFileInfoCloud.cover_href2))
            new DownloadImageTask(image).execute(mFileInfoCloud.cover_href2);
        } else
          for (OPDSUtil.LinkInfo link : mFileInfoCloud.links) {
            if (link.type.contains("image")) {
              new DownloadImageTask(image).execute(link.href);
              break;
            }
          }
      } else {
        Services.getCoverpageManager()
            .drawCoverpageFor(
                mCoolReader.getDB(),
                file,
                bmp,
                false,
                (file1, bitmap) -> {
                  mBookCover = bitmap;
                  BitmapDrawable drawable = new BitmapDrawable(bitmap);
                  image.setImageDrawable(drawable);
                });
      }
    }
    table = mainView.findViewById(R.id.table);
    FlowTextView txtAnnot = mainView.findViewById(R.id.lbl_annotation);
    LinearLayout infoPanel = mainView.findViewById(R.id.info_panel);
    TextView infoText = mainView.findViewById(R.id.tv_info_mess);
    txtAnnot.setOnClickListener(v -> {
      String text = ((FlowTextView) v).getText().toString();
      if (text != null && text.length() > 0) {
        ClipboardManager cm = mActivity.getClipboardmanager();
        cm.setText(text);
        L.i("Setting clipboard text: " + text);
        mActivity.showToast(mActivity.getString(R.string.copied_to_clipboard) + ": " + text, v);
      }
    });
    File f = mActivity.getSettingsFileF(mActivity.getCurrentProfile());
    String sF = f.getAbsolutePath();
    sF = sF.replace("/storage/", "/s/").replace("/emulated/", "/e/");
    TextView prof = (TextView) mainView.findViewById(R.id.lbl_profile);
    String sprof = mActivity.getCurrentProfileName();
    if (!StrUtils.isEmptyStr(sprof)) sprof = sprof + " - ";
    prof.setText(mActivity.getString(R.string.settings_profile) + ": " + sprof + sF);
    String sss = "";
    if ((mActionType == OPDS_INFO) && (!isLitres))
      sss = mCoolReader.getString(R.string.book_info_action_download1);
    if (mActionType == OPDS_FINAL_INFO)
      sss = mCoolReader.getString(R.string.book_info_action_download2);
    if (StrUtils.isEmptyStr(sss)) Utils.removeView(infoPanel);
    else infoText.setText(sss);
    SpannableString ss = new SpannableString(annot);
    txtAnnot.setText(ss);
    txtAnnot.setTextColor(mActivity.getTextColor(colorIcon));
    txtAnnot.setTextSize(txtAnnot.getTextsize() / 4f * 3f);
  }

  private void openCurrentBookOrDownload() {
    CoolReader cr = mCoolReader;
    if (mBookInfo != null) {
      if (isCalibreBook) {
        FileInfo fi = mBookInfo.getFileInfo();
        String fname =
            fi.remote_folder.replace(FileInfo.CALIBRE_DIR_PREFIX, "")
                + "/"
                + fi.pathname.replace(FileInfo.CALIBRE_BOOKS_PREFIX, "");
        File f = new File(fname);
        if (f.exists())
          BackgroundThread.instance()
              .postGUI(
                  () -> {
                    cr.loadDocument(new FileInfo(fname), true);
                  },
                  300);
        else cr.showToast(cr.getString(R.string.not_exists) + ": " + fname);
        dismiss();
        return;
      }
      FileInfo fi = mBookInfo.getFileInfo();
      BackgroundThread.instance()
          .postGUI(
              () -> {
                cr.loadDocument(fi, true);
              },
              300);
      dismiss();
    } else {
      // cr.showToast(R.string.book_info_action_unavailable);
      cr.showToast(R.string.book_info_action_downloading);
      if (mFileBrowser != null) mFileBrowser.showOPDSDir(mFileInfoCloud, mFileInfoCloud, annot2);
      dismiss();
    }
  }

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    if (KeyEvent.KEYCODE_PAGE_DOWN == keyCode) {
      mainView.pageScroll(View.FOCUS_DOWN);
      return true;
    } else if (KeyEvent.KEYCODE_PAGE_UP == keyCode) {
      mainView.pageScroll(View.FOCUS_UP);
      return true;
    } else if (KeyEvent.KEYCODE_BACK == keyCode) {
      return true;
    }
    return super.onKeyDown(keyCode, event);
  }

  @Override
  public boolean onKeyUp(int keyCode, KeyEvent event) {
    if (KeyEvent.KEYCODE_BACK == keyCode) {
      dismiss();
      return true;
    }
    return super.onKeyUp(keyCode, event);
  }

  private void setupValueClickHandler(TextView valueView, String typ) {
    if (typ.startsWith("link")) {
      valueView.setPaintFlags(valueView.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      if (typ.contains("application/")) {
        valueView.setOnClickListener(
            (View.OnClickListener)
                v -> {
                  String text = ((TextView) v).getText().toString();
                  if (text != null && text.length() > 0)
                    if (mFileBrowser != null) {
                      FileInfo item1 = new FileInfo();
                      item1.pathname = OPDS_DIR_PREFIX + text;
                      item1.parent = mCurrDir;
                      if (((TextView) v).getTag() != null) {
                        item1.title = ((TextView) v).getTag().toString();
                        item1.setFilename(item1.title);
                      }
                      BackgroundThread.instance()
                          .postBackground(() ->
                              BackgroundThread.instance()
                                  .postGUI(() -> mFileBrowser.showOPDSDir(item1, null, ""), 200));
                      dismiss();
                    }
                });
      } else {
        Linkify.addLinks(valueView, Linkify.WEB_URLS | Linkify.EMAIL_ADDRESSES);
        valueView.setLinksClickable(true);
        valueView.setLinkTextColor(colorIcon);
        valueView.setTextColor(mActivity.getTextColor(colorIcon));
      }
    } else if (typ.startsWith("series_authors")) {
      valueView.setPaintFlags(valueView.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      valueView.setOnClickListener(v -> {
        String text = typ.replace("series_authors:", "").trim();
        if (!StrUtils.isEmptyStr(text)) {
          FileInfo dir = new FileInfo();
          dir.isDirectory = true;
          dir.pathname = FileInfo.AUTHORS_TAG;
          dir.setFilename(mCoolReader.getString(R.string.folder_name_books_by_author));
          dir.isListed = true;
          dir.isScanned = true;
          ((CoolReader) mCoolReader).showDirectory(dir, "series:" + text);
          dismiss();
        }
      });
    } else if (typ.startsWith("series_books")) {
      valueView.setPaintFlags(valueView.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      valueView.setOnClickListener(v -> {
        String text = typ.replace("series_books:", "").trim();
        if (!StrUtils.isEmptyStr(text)) {
          FileInfo dir = new FileInfo();
          dir.isDirectory = true;
          dir.pathname = FileInfo.SERIES_PREFIX;
          dir.setFilename(mCoolReader.getString(R.string.folder_name_books_by_series));
          dir.isListed = true;
          dir.isScanned = true;
          dir.id = 0L;
          ((CoolReader) mCoolReader).showDirectory(dir, "series:" + text);
          dismiss();
        }
      });
    } else if (typ.startsWith("author_series")) {
      valueView.setPaintFlags(valueView.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      valueView.setOnClickListener(v -> {
        String text = typ.replace("author_series:", "").trim();
        if (!StrUtils.isEmptyStr(text)) {
          FileInfo dir = new FileInfo();
          dir.isDirectory = true;
          dir.pathname = FileInfo.SERIES_TAG;
          dir.setFilename(mCoolReader.getString(R.string.folder_name_books_by_series));
          dir.isListed = true;
          dir.isScanned = true;
          ((CoolReader) mCoolReader).showDirectory(dir, "author:" + text);
          dismiss();
        }
      });
    } else if (typ.startsWith("author_books")) {
      valueView.setPaintFlags(valueView.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      valueView.setOnClickListener(v -> {
        String text = typ.replace("author_books:", "").trim();
        if (!StrUtils.isEmptyStr(text)) {
          FileInfo dir = new FileInfo();
          dir.isDirectory = true;
          dir.pathname = FileInfo.AUTHOR_PREFIX;
          dir.setFilename(mCoolReader.getString(R.string.folder_name_books_by_author));
          dir.isListed = true;
          dir.isScanned = true;
          dir.id = 0L;
          ((CoolReader) mCoolReader).showDirectory(dir, "author:" + text);
          dismiss();
        }
      });
    } else if (typ.equals("text")) {
      valueView.setOnClickListener(v -> {
        String text = ((TextView) v).getText().toString();
        if (text != null && text.length() > 0) {
          ClipboardManager cm = mActivity.getClipboardmanager();
          cm.setText(text);
          L.i("Setting clipboard text: " + text);
          mActivity.showToast(mActivity.getString(R.string.copied_to_clipboard) + ": " + text, v);
        }
      });
    }
  }

  private void setupCalcStatsButton(TextView valueView, String name, String value, ReaderView rv) {
    if ((name.equals(mActivity.getString(R.string.book_info_book_symcount)))
        && (value.equals("0"))
        && (rv != null))
      if ((mBookInfo != null) && (rv.mBookInfo != null))
        if (rv.mBookInfo
            .getFileInfo()
            .getFilename()
            .equals(mBookInfo.getFileInfo().getFilename())) {
          Button countButton = new Button(mCoolReader);
          btnCalc = countButton;
          countButton.setText(mActivity.getString(R.string.calc_stats));
          countButton.setTextColor(mActivity.getTextColor(colorIcon));
          countButton.setBackgroundColor(colorGrayC);
          LinearLayout.LayoutParams llp =
              new LinearLayout.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
          llp.setMargins(20, 0, 8, 0);
          countButton.setLayoutParams(llp);
          countButton.setMaxLines(3);
          countButton.setEllipsize(TextUtils.TruncateAt.END);
          final ViewGroup vg = (ViewGroup) valueView.getParent();
          vg.addView(countButton);
          countButton.setOnClickListener(v -> startBookStatsCalculation(countButton));
        }
  }


  /** Calculates symbol/word counts in the background; the UI thread only shows progress/result. */
  private void startBookStatsCalculation(Button countButton) {
    final ReaderView rv1 = mCoolReader.getReaderView();
    if (rv1 == null || mBookInfo == null || rv1.getDoc() == null) return;
    final Scanner.ScanControl control = new Scanner.ScanControl();
    final ProgressDialog pd =
        ProgressDialog.show(
            mCoolReader,
            mCoolReader.getString(R.string.long_op),
            mCoolReader.getString(R.string.long_op),
            true,
            true,
            (dialog) -> control.stop());
    BackgroundThread.instance()
        .postBackground(
            () -> {
              int iSymCnt = 0;
              int iWordCnt = 0;
              int iPageCnt = rv1.getDoc().getPageCount();
              for (int i = 0; i < iPageCnt; i++) {
                if (control.isStopped()) break;
                String sPage = "";
                try {
                  sPage = rv1.getDoc().getPageText(false, i);
                } catch (Exception ignored) {
                }
                if (sPage == null) sPage = "";
                sPage = sPage.replace("\\n", " ").replace("\\r", " ");
                iSymCnt += sPage.replaceAll("\\s+", " ").length();
                iWordCnt +=
                    sPage
                        .replaceAll("\\p{Punct}", " ")
                        .replaceAll("\\s+", " ")
                        .split("\\s")
                        .length;
              }
              final int sym = iSymCnt;
              final int word = iWordCnt;
              BackgroundThread.instance()
                  .postGUI(
                      () -> {
                        if (pd != null && pd.isShowing()) pd.dismiss();
                        if (control.isStopped()) {
                          mCoolReader.showToast(mCoolReader.getString(R.string.cancelled_op));
                          return;
                        }
                        mBookInfo.getFileInfo().symCount = sym;
                        mBookInfo.getFileInfo().wordCount = word;
                        BookInfo bi = new BookInfo(mBookInfo.getFileInfo());
                        bi.getFileInfo().symCount = sym;
                        bi.getFileInfo().wordCount = word;
                        mCoolReader.getDB().saveBookInfo(bi);
                        mCoolReader.getDB().flush();
                        Utils.removeView(countButton);
                        if (tvSC != null) tvSC.setText("" + sym);
                        if (tvWC != null) tvWC.setText("" + word);
                        ReadingStatRes sres =
                            mCoolReader.getReaderView().getBookInfo().getFileInfo().calcStats();
                        double speedKoef = sres.val;
                        double msecLeft;
                        double msecFivePages;
                        PositionProperties currpos =
                            mCoolReader.getReaderView().getDoc().getPositionProps(null, true);
                        if ((sym > 0) && (speedKoef > 0.000001)) {
                          int pagesLeft =
                              mCoolReader.getReaderView().getDoc().getPageCount()
                                  - currpos.pageNumber;
                          double msecAllPages = speedKoef * (double) sym;
                          msecFivePages =
                              msecAllPages
                                  / ((double)
                                      mCoolReader
                                          .getReaderView()
                                          .getDoc()
                                          .getPageCount())
                                  * 5.0;
                          msecLeft = (((double) pagesLeft) / 5.0) * msecFivePages;
                          String sLeft = " ";
                          int minutes = (int) ((msecLeft / 1000) / 60);
                          int hours = (int) ((msecLeft / 1000) / 60 / 60);
                          if (hours > 0) {
                            minutes = minutes - (hours * 60);
                            sLeft =
                                sLeft
                                    + hours
                                    + "h "
                                    + minutes
                                    + "min (calc count: "
                                    + sres.cnt
                                    + ")";
                          } else {
                            sLeft = sLeft + minutes + "min (calc count: " + sres.cnt + ")";
                          }
                          if (tvML != null) tvML.setText(sLeft);
                        }
                      });
            });
  }

  private void setupSentenceInfoButton(TextView valueView, String name, ReaderView rv) {
    if ((name.equals(mActivity.getString(R.string.book_info_save_sentence_info))) && (rv != null))
      if ((mBookInfo != null) && (rv.mBookInfo != null))
        if (rv.mBookInfo
            .getFileInfo()
            .getFilename()
            .equals(mBookInfo.getFileInfo().getFilename())) {
          Button saveButton = new Button(mCoolReader);
          btnSaveSentenceInfo = saveButton;
          saveButton.setText(mActivity.getString(R.string.save_to_file));
          saveButton.setTextColor(mActivity.getTextColor(colorIcon));
          saveButton.setBackgroundColor(colorGrayC);
          LinearLayout.LayoutParams llp =
              new LinearLayout.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
          llp.setMargins(20, 0, 8, 0);
          saveButton.setLayoutParams(llp);
          saveButton.setMaxLines(3);
          saveButton.setEllipsize(TextUtils.TruncateAt.END);
          final ViewGroup vg = (ViewGroup) valueView.getParent();
          vg.addView(saveButton);
          saveButton.setOnClickListener(
              v -> {
                final Scanner.ScanControl control = new Scanner.ScanControl();
                final ProgressDialog pd =
                    ProgressDialog.show(
                        mCoolReader,
                        mCoolReader.getString(R.string.long_op),
                        mCoolReader.getString(R.string.long_op),
                        true,
                        true,
                        (dialog) -> control.stop());
                BackgroundThread.instance()
                    .postBackground(
                        () -> {
                          String message;
                          boolean isError = false;
                          try {
                            List<SentenceInfo> allSentences = rv.getAllSentences();
                            if (allSentences == null || allSentences.isEmpty()) {
                              message =
                                  mCoolReader.getString(R.string.error)
                                      + ": could not get sentences";
                              isError = true;
                            } else {
                              String pathName = mBookInfo.getFileInfo().getPathName();
                              String sentenceInfoPath =
                                  pathName.replaceAll("\\.\\w+$", ".sentenceinfo");
                              File sentenceInfoCacheFile = new File(sentenceInfoPath);
                              String res =
                                  SentenceInfoCache.writeCache(
                                      sentenceInfoCacheFile, allSentences);
                              if (StrUtils.isEmptyStr(res)) {
                                message =
                                    mCoolReader.getString(R.string.saved_to)
                                        + ": "
                                        + sentenceInfoPath;
                              } else {
                                message = mCoolReader.getString(R.string.error) + ": " + res;
                                isError = true;
                              }
                            }
                          } catch (Exception e) {
                            message =
                                mCoolReader.getString(R.string.error) + ": " + e.getMessage();
                            isError = true;
                          }
                          final String msg = message;
                          final boolean err = isError;
                          BackgroundThread.instance()
                              .postGUI(
                                  () -> {
                                    if (pd != null && pd.isShowing()) pd.dismiss();
                                    if (control.isStopped()) {
                                      mCoolReader.showToast(
                                          mCoolReader.getString(R.string.cancelled_op));
                                    } else if (err) {
                                      mCoolReader.showToast(msg);
                                    } else {
                                      mCoolReader.showToast(msg);
                                    }
                                  });
                        });
              });
        }
  }

  private void setupTranslationButton(TextView valueView, String name) {
    if ((name.equals(mActivity.getString(R.string.book_info_book_translation)))) {
      Button translButton = new Button(mCoolReader);
      translButton.setText(mActivity.getString(R.string.specify_translation_dir));
      translButton.setTextColor(mActivity.getTextColor(colorIcon));
      translButton.setBackgroundColor(colorGrayC);
      LinearLayout.LayoutParams llp =
          new LinearLayout.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      llp.setMargins(20, 0, 8, 0);
      translButton.setLayoutParams(llp);
      translButton.setMaxLines(3);
      translButton.setEllipsize(TextUtils.TruncateAt.END);
      final CoolReader cr = mCoolReader;
      translButton.setOnClickListener(v -> {
        String lang = StrUtils.getNonEmptyStr(mBookInfo.getFileInfo().lang_to, true);
        String langf = StrUtils.getNonEmptyStr(mBookInfo.getFileInfo().lang_from, true);
        FileInfo fi = mBookInfo.getFileInfo();
        FileInfo dfi = fi.parent;
        if (dfi == null) {
          dfi = Services.getScanner().findParent(fi, Services.getScanner().getRoot());
        }
        if (dfi != null) {
          FileInfo finalDfi = dfi;
          BackgroundThread.instance()
              .postBackground(() ->
                  BackgroundThread.instance()
                      .postGUI(
                          () ->
                              cr.editBookTransl(
                                  CoolReader.EDIT_BOOK_TRANSL_NORMAL,
                                  true,
                                  translButton,
                                  finalDfi,
                                  fi,
                                  langf,
                                  lang,
                                  "",
                                  null,
                                  TranslationDirectionDialog.FOR_COMMON,
                                  null),
                          200));
        }
        dismiss();
      });
      final ViewGroup vg = (ViewGroup) valueView.getParent();
      vg.addView(translButton);
    }
  }

  private static class ItemRow {
    TableRow row;
    TextView valueView;
    String name;
    String value;
    String typ;
  }

  private ItemRow createItemRow(BookInfoEntry item) {
    String name = item.infoTitle;
    String name1 = name;
    String value = item.infoValue;
    String typ = item.infoType;
    if (name.length() == 0 || value.length() == 0) return null;
    boolean isSection = false;
    if ("section".equals(name)) {
      name = "";
      Integer id = mLabelMap.get(value);
      if (id == null) return null;
      String section = getContext().getString(id);
      if (section != null) value = section;
      isSection = true;
      // 		CR implementation
      //		} else if ("book.genres".equals(name)) {
      //			// genres ids separated by "|", see MainDB.READ_FILEINFO_FIELDS:
      //			StringBuilder genres = new StringBuilder();
      //			String[] parts = value.split("\\|");
      //			for (String code : parts) {
      //				code = code.trim();
      //				if (code.length() > 0) {
      //					if (genres.length() > 0)
      //						genres.append("\n");
      //					genres.append(Services.getGenresCollection().translate(code));
      //				}
      //			}
      //			value = genres.toString();
      //			Integer id = mLabelMap.get(name);
      //			String title = id!=null ? getContext().getString(id) : name;
      //			if ( title!=null )
      //				name = title;
    } else {
      if ("book.language".equals(name)) value = Engine.getHumanReadableLocaleName(value);
      Integer id = mLabelMap.get(name);
      String title = id != null ? getContext().getString(id) : name;
      if (title != null) name = title;
    }
    TableRow tableRow =
        (TableRow)
            mInflater.inflate(
                isSection ? R.layout.book_info_section : R.layout.book_info_item, null);
    ImageView btnOptionAddInfo = null;
    if (isSection) btnOptionAddInfo = (ImageView) tableRow.findViewById(R.id.btn_book_add_info);
    if ((!item.infoValue.equals("section.book"))
        || ((StrUtils.isEmptyStr(sBookTitle)) && (StrUtils.isEmptyStr(sFileName)))) {
      // if (name.equals("section=section.book")) {
      if (btnOptionAddInfo != null) btnOptionAddInfo.setVisibility(View.INVISIBLE);
    } else {
      if (btnOptionAddInfo != null) {
        String sFind = sBookTitle;
        if (StrUtils.isEmptyStr(sBookTitle)) sFind = StrUtils.stripExtension(sFileName);
        if (!StrUtils.isEmptyStr(sAuthors)) sFind = sFind + ", " + sAuthors;
        btnOptionAddInfo.setImageDrawable(
            mActivity
                .getResources()
                .getDrawable(
                    Utils.resolveResourceIdByAttr(
                        mActivity,
                        R.attr.attr_icons8_option_info,
                        R.drawable.icons8_ask_question)));
        final String sFind1 = sFind;
        if (btnOptionAddInfo != null)
          btnOptionAddInfo.setOnClickListener(v -> {
            final Intent emailIntent = new Intent(Intent.ACTION_WEB_SEARCH);
            emailIntent.putExtra(SearchManager.QUERY, sFind1.trim());
            mCoolReader.startActivity(emailIntent);
          });
      }
    }
    TextView nameView = tableRow.findViewById(R.id.name);
    TextView valueView = tableRow.findViewById(R.id.value);
    nameView.setText(name);
    valueView.setText(value);
    if (item.infoTitle.equals("book.status")) {
      valueView.setTextColor(mActivity.getTextColor(colorIcon));
      if (StrUtils.getNonEmptyStr(valueView.getText().toString(), true)
          .contains("[" + mCoolReader.getString(R.string.book_state_reading) + "]")) {
        valueView.setTag("notint");
        valueView.setTextColor(colorGreen);
      } else if (StrUtils.getNonEmptyStr(valueView.getText().toString(), true)
          .contains("[" + mCoolReader.getString(R.string.book_state_toread) + "]")) {
        valueView.setTag("notint");
        valueView.setTextColor(colorBlue);
      } else if (StrUtils.getNonEmptyStr(valueView.getText().toString(), true)
          .contains("[" + mCoolReader.getString(R.string.book_state_finished) + "]")) {
        valueView.setTag("notint");
        valueView.setTextColor(colorGray);
      }
    }
    String ttag = "";
    if (valueView.getTag() != null) ttag = valueView.getTag().toString();
    if (StrUtils.isEmptyStr(ttag)) valueView.setTag(name);
    if (name.equals(mActivity.getString(R.string.book_info_book_symcount))) tvSC = valueView;
    if (name.equals(mActivity.getString(R.string.book_info_book_wordcount))) tvWC = valueView;
    if (name.equals(mActivity.getString(R.string.book_info_save_sentence_info))) tvSSI = valueView;
    if (name.equals(mActivity.getString(R.string.book_info_stats_minutes_left))) tvML = valueView;
    ItemRow r = new ItemRow();
    r.row = tableRow;
    r.valueView = valueView;
    r.name = name;
    r.value = value;
    r.typ = typ;
    return r;
  }

  private void setupLitresButtons(Drawable img) {
    tlLitresDownl = mainView.findViewById(R.id.tl_downl_book);
    llLitresPurchase = mainView.findViewById(R.id.ll_litres_purchase);

    if (mFileInfoCloud != null) {
      btnFragment = mainView.findViewById(R.id.btn_fragment);
      btnFragment.setOnClickListener(v -> {
        setLitresDownloadModeChecked(btnFragment);
      });
      btnDownloadLitresBook = mainView.findViewById(R.id.btn_downl);
      btnDownloadLitresBook.setOnClickListener(v -> {
        setLitresDownloadModeChecked(btnDownloadLitresBook);
      });
      Drawable img0 = getContext().getResources().getDrawable(R.drawable.icons8_toc_item_normal);
      Drawable img11 = img.getConstantState().newDrawable().mutate();
      Drawable img22 = img.getConstantState().newDrawable().mutate();
      btnFragment.setCompoundDrawablesWithIntrinsicBounds(img11, null, null, null);
      btnDownloadLitresBook.setCompoundDrawablesWithIntrinsicBounds(img22, null, null, null);

      setLitresDownloadModeChecked(null);
      btnDownloadFB2 = mainView.findViewById(R.id.btn_fb2);
      btnDownloadFB3 = mainView.findViewById(R.id.btn_fb3);

      btnDownloadFB2.setOnClickListener(v -> {
        btnDownloadFB2.setEnabled(false);
        btnDownloadFB2.setVisibility(View.INVISIBLE);
        BackgroundThread.instance()
            .postGUI(
                () -> {
                  try {
                    if (btnDownloadFB2 != null) {
                      btnDownloadFB2.setEnabled(true);
                      btnDownloadFB2.setVisibility(View.VISIBLE);
                    }
                  } catch (Exception e) {

                  }
                },
                5000);
        if (curDownloadMode == DM_FRAGMENT) {
          downloadFragment(".fb2.zip");
        } else {
          mFileInfoCloud.format_chosen = "fb2.zip";
          CloudAction.litresDownloadBook((CoolReader) mCoolReader, mFileInfoCloud, this);
        }
      });

      btnDownloadFB3.setOnClickListener(v -> {
        btnDownloadFB3.setEnabled(false);
        btnDownloadFB3.setVisibility(View.INVISIBLE);
        BackgroundThread.instance()
            .postGUI(
                () -> {
                  try {
                    if (btnDownloadFB3 != null) {
                      btnDownloadFB3.setEnabled(true);
                      btnDownloadFB3.setVisibility(View.VISIBLE);
                    }
                  } catch (Exception e) {

                  }
                },
                5000);
        if (curDownloadMode == DM_FRAGMENT) {
          downloadFragment(".fb3");
        } else {
          mFileInfoCloud.format_chosen = "fb3";
          CloudAction.litresDownloadBook((CoolReader) mCoolReader, mFileInfoCloud, this);
        }
      });
      int colorGrayCT =
          Color.argb(128, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
      btnDownloadFB2.setBackgroundColor(colorGrayCT);
      btnDownloadFB3.setBackgroundColor(colorGrayCT);
      if (mFileInfoCloud.type != 0) {
        Utils.removeView(tlLitresDownl);
      }
      btnPurchase = mainView.findViewById(R.id.btn_purchase);
      btnPurchase.setBackgroundColor(colorGrayCT);
      TextView tvLvl = mainView.findViewById(R.id.lbl_purchase);
      if (mFileInfoCloud.lvl > 0)
        tvLvl.setText(
            tvLvl.getText()
                + " ("
                + mCoolReader.getString(R.string.online_store_book_rating)
                + ": "
                + mFileInfoCloud.lvl
                + ")");
      else tvLvl.setText("");
      btnPurchase.setOnClickListener(v -> {
        if (mPurchased) return;
        if (mFileInfoCloud.available != 1) return;
        if (mFileInfoCloud.type != 0) return;
        if (btnPurchase
            .getText()
            .toString()
            .equals(mCoolReader.getString(R.string.online_store_purchase_success))) return;
        mCoolReader.askConfirmation(
            mCoolReader.getString(R.string.online_store_confirm_purchase),
            () -> {
              CloudAction.litresPurchaseBook(mCoolReader, mFileInfoCloud, this);
              btnPurchase.setEnabled(false);
              btnPurchase.setVisibility(View.INVISIBLE);
              BackgroundThread.instance()
                  .postGUI(
                      () -> {
                        try {
                          if (btnPurchase != null) {
                            btnPurchase.setEnabled(true);
                            btnPurchase.setVisibility(View.VISIBLE);
                          }
                        } catch (Exception e) {

                        }
                      },
                      20000);
            });
      });

      if (mFileInfoCloud.available == 1)
        btnPurchase.setText(
            String.format("%.2f", mFileInfoCloud.finalPrice) + " " + LitresConfig.currency);
      else if (mFileInfoCloud.available == 2)
        btnPurchase.setText(mCoolReader.getString(R.string.online_store_book_soon));
      else if (mFileInfoCloud.available == 6)
        btnPurchase.setText(
            mCoolReader.getString(R.string.online_store_book_soon)
                + ": "
                + mFileInfoCloud.availDate);
      else btnPurchase.setText(mCoolReader.getString(R.string.online_store_book_unavailable));
      if (mFileInfoCloud.type == 4)
        btnPurchase.setText(
            mCoolReader.getString(R.string.online_store_book_not_supported) + ": PDF");
      if (mFileInfoCloud.type == 1)
        btnPurchase.setText(
            mCoolReader.getString(R.string.online_store_book_not_supported) + ": AudioBook");
      if (mFileInfoCloud.type == 11)
        btnPurchase.setText(
            mCoolReader.getString(R.string.online_store_book_not_supported) + ": Gardner books");
      if (isLitres)
        if (mFileInfoCloud.lsp.searchType == LitresSearchParams.SEARCH_TYPE_MY_BOOKS) {
          // Utils.hideView(tlLitresDownl);
          Utils.removeView(llLitresPurchase);
        }
    }
    if ((!isLitres) || (isPerson)) {
      if (isPerson) Utils.removeView(btnSetAddMarks);
      Utils.removeView(tlLitresDownl);
      Utils.removeView(llLitresPurchase);
    }
  }
}
