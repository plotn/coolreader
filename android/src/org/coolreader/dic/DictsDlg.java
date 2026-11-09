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

import android.content.Context;
import android.database.DataSetObserver;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseDialog;
import org.coolreader.crengine.BaseListView;
import org.coolreader.crengine.Properties;
import org.coolreader.crengine.Settings;
import org.coolreader.layouts.FlowLayout;
import org.coolreader.options.OptionsDialog;
import org.coolreader.readerview.ReaderView;
import org.coolreader.userdic.UserDicDlg;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

public class DictsDlg extends BaseDialog {
  private CoolReader mCoolReader;
  private ReaderView mReaderView;
  private View mCallerView;
  private LayoutInflater mInflater;
  private DictList mList;
  private String mSearchText;
  private EditText selEdit;
  private Button btnDictType0;
  private Button btnDictType1;
  private Button btnDictType2;
  private Button btnDontClose;
  private ImageView picDontClose;
  private ImageButton btnDicOptions;
  private EditText edtLangFrom;
  private EditText edtLangTo;
  private HorizontalScrollView flQuickTransl;
  private LinearLayout flQuickButtons;
  boolean bDictType0 = true;
  boolean bDictType1 = true;
  boolean bDictType2 = false;
  boolean bDontClose = false;

  List<Dictionaries.DictInfo> dictInfoList;

  public void fillDictListInfo() {
    dictInfoList = new ArrayList<>();
    for (final Dictionaries.DictInfo di : mCoolReader.mDictionaries.diRecent) {
      if ((di.isOnline) && (bDictType1)) dictInfoList.add(di);
      if ((di.internal == 4) && (bDictType2)) dictInfoList.add(di);
      else if ((!di.isOnline) && (bDictType0) && (di.internal != 4)) dictInfoList.add(di);
    }
    for (final Dictionaries.DictInfo di : mCoolReader.mDictionaries.getAddDicts()) {
      if (!dictInfoList.contains(di)) {
        if ((di.isOnline) && (bDictType1)) dictInfoList.add(di);
        if ((di.internal == 4) && (bDictType2)) dictInfoList.add(di);
        else if ((!di.isOnline) && (bDictType0) && (di.internal != 4)) dictInfoList.add(di);
      }
    }
    dictInfoList.removeIf(di -> "NONE".equals(di.id));
    for (final Dictionaries.DictInfo di : Dictionaries.getDictListExt(mCoolReader, false)) {
      if (!dictInfoList.contains(di)) {
        if ((di.isOnline) && (bDictType1)) dictInfoList.add(di);
        if ((di.internal == 4) && (bDictType2)) dictInfoList.add(di);
        else if ((!di.isOnline) && (bDictType0) && (di.internal != 4)) dictInfoList.add(di);
      }
    }
    dictInfoList.removeIf(di -> "NONE".equals(di.id));
  }

  // DictsDlg mThis;

  public static final int ITEM_POSITION = 0;

  class DictListAdapter extends BaseAdapter {

    public boolean areAllItemsEnabled() {
      return true;
    }

    public boolean isEnabled(int arg0) {
      return true;
    }

    public int getCount() {
      if (dictInfoList == null) fillDictListInfo();
      return dictInfoList.size();
    }

    public Object getItem(int position) {
      if (dictInfoList == null) fillDictListInfo();
      if (position < 0 || position >= dictInfoList.size()) return null;
      return dictInfoList.get(position);
    }

    public long getItemId(int position) {
      return position;
    }

    public int getItemViewType(int position) {
      return ITEM_POSITION;
    }

    public int getViewTypeCount() {
      return 4;
    }

    public View getView(int position, View convertView, ViewGroup parent) {
      View view;
      int res = R.layout.dict_item;
      view = mInflater.inflate(res, null);
      int dictPad = (int) (6 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f);
      view.setPadding(dictPad, view.getPaddingTop(), view.getPaddingRight(),
          view.getPaddingBottom());
      View shortcutLayout = view.findViewById(R.id.shortcut_dict_item_sc_layout);
      if (shortcutLayout != null) shortcutLayout.setVisibility(View.GONE);
      TextView labelView = view.findViewById(R.id.dict_item_shortcut);
      TextView titleTextView = view.findViewById(R.id.dict_item_title);
      ImageView ivIcon = view.findViewById(R.id.dict_icon);

      Dictionaries.DictInfo b = (Dictionaries.DictInfo) getItem(position);
      if (labelView != null) labelView.setVisibility(View.GONE);
      if (b != null) {
        if (titleTextView != null) {
          String sAdd = b.getAddText(mCoolReader);
          if (StrUtils.isEmptyStr(sAdd)) titleTextView.setText(b.name);
          else titleTextView.setText(b.name + ": " + sAdd);
          if (b.isOnline) titleTextView.setTextColor(colorGreen);
          if (b.internal == 4) titleTextView.setTextColor(colorBlue);
          else if ((!b.isOnline) && (b.internal != 4)) titleTextView.setTextColor(colorIcon);
        }
        if (b.dicIcon != 0)
          ivIcon.setImageDrawable(mCoolReader.getResources().getDrawable(b.dicIcon));
        if (b.icon != null) {
          Drawable fakeIcon = mCoolReader.getResources().getDrawable(R.drawable.lingvo);
          final Bitmap bmp =
              Bitmap.createBitmap(
                  b.icon.getIntrinsicWidth(), b.icon.getIntrinsicHeight(), Bitmap.Config.ARGB_8888);
          final Canvas canvas = new Canvas(bmp);
          b.icon.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
          b.icon.draw(canvas);
          Bitmap resizedBitmap =
              Bitmap.createScaledBitmap(
                  bmp, fakeIcon.getIntrinsicWidth(), fakeIcon.getIntrinsicHeight(), false);
          ivIcon.setImageBitmap(resizedBitmap);
        }
      } else {
        if (titleTextView != null) titleTextView.setText("");
      }
      return view;
    }

    public boolean hasStableIds() {
      return true;
    }

    public boolean isEmpty() {
      return Dictionaries.getDictList(mCoolReader).size() == 0;
    }

    private ArrayList<DataSetObserver> observers = new ArrayList<DataSetObserver>();

    public void registerDataSetObserver(DataSetObserver observer) {
      observers.add(observer);
    }

    public void unregisterDataSetObserver(DataSetObserver observer) {
      observers.remove(observer);
    }
  }

  class DictList extends BaseListView {

    public void updateAdapter() {
      setAdapter(new DictListAdapter());
    }

    public DictList(Context context) {
      super(context, true);
      setChoiceMode(ListView.CHOICE_MODE_SINGLE);
      setLongClickable(true);
      setAdapter(new DictListAdapter());
      setOnItemLongClickListener((arg0, arg1, position, arg3) -> {
        openContextMenu(DictList.this);
        return true;
      });
    }

    @Override
    public boolean performItemClick(View view, int position, long id) {
      if (dictInfoList == null) fillDictListInfo();
      Dictionaries.DictInfo di = dictInfoList.get(position);
      //			boolean dontClose = false;
      //			if (di != null)
      //				if ((!di.isOnline) && (bDontClose)) dontClose = true;
      mCoolReader.mDictionaries.setAdHocDict(dictInfoList.get(position));
      mCoolReader.mDictionaries.setAdHocFromTo(
          edtLangFrom.getText().toString(), edtLangTo.getText().toString());
      String sSText = mSearchText.trim();
      if (selEdit != null) sSText = selEdit.getText().toString().trim();
      mCoolReader.findInDictionaryNoUserDic(sSText, bDontClose, mCallerView);
      if (mReaderView != null)
        if (!mReaderView.getSettings().getBool(mReaderView.PROP_APP_SELECTION_PERSIST, false))
          mReaderView.clearSelection();
      if (!bDontClose) dismiss();
      return true;
    }
  }

  private void paintDictTypeButtons() {
    mCoolReader.tintViewIcons(btnDictType0, PorterDuff.Mode.CLEAR, true);
    mCoolReader.tintViewIcons(btnDictType1, PorterDuff.Mode.CLEAR, true);
    mCoolReader.tintViewIcons(btnDictType2, PorterDuff.Mode.CLEAR, true);
    mCoolReader.tintViewIcons(btnDontClose, PorterDuff.Mode.CLEAR, true);
    if (isEInk) colorGrayCT = Color.WHITE;
    if (bDictType0) {
      btnDictType0.setBackgroundColor(colorGrayCT2);
      mCoolReader.tintViewIcons(btnDictType0, true);
      if (isEInk) Utils.setSolidButtonEink(btnDictType0);
    } else btnDictType0.setBackgroundColor(colorGrayCT);
    if (bDictType1) {
      btnDictType1.setBackgroundColor(colorGrayCT2);
      mCoolReader.tintViewIcons(btnDictType1, true);
      if (isEInk) Utils.setSolidButtonEink(btnDictType1);
    } else btnDictType1.setBackgroundColor(colorGrayCT);
    if (bDictType2) {
      btnDictType2.setBackgroundColor(colorGrayCT2);
      mCoolReader.tintViewIcons(btnDictType2, true);
      if (isEInk) Utils.setSolidButtonEink(btnDictType2);
    } else btnDictType2.setBackgroundColor(colorGrayCT);
    if (bDontClose) {
      btnDontClose.setBackgroundColor(colorGrayCT2);
      mCoolReader.tintViewIcons(btnDontClose, true);
      if (isEInk) Utils.setSolidButtonEink(btnDontClose);
    } else btnDontClose.setBackgroundColor(colorGrayCT);
  }

  private void fillQuickButtons(String quickDirs) {
    String[] sQuickDirsArr = quickDirs.split(";");
    int iCnt = 0;
    ArrayList<String> sButtons = new ArrayList<>();
    for (String s : sQuickDirsArr)
      if (s.contains("=")) {
        sButtons.add(s.replace("=", " -> "));
        iCnt++;
      }
    for (final String button : sButtons) {
      if (button.contains("->")) {
        String from = button.split("->")[0];
        String to = button.split("->")[1];
        String langFrom = edtLangFrom.getText().toString();
        if (StrUtils.isEmptyStr(langFrom)) {
          edtLangFrom.setText(from.trim());
          edtLangTo.setText(to.trim());
        }
      }
      Button dicButton = new Button(mCoolReader);
      dicButton.setText(button);
      int newTextSize = mCoolReader.settings().getInt(Settings.PROP_STATUS_FONT_SIZE, 16);
      dicButton.setTextSize(TypedValue.COMPLEX_UNIT_PX, newTextSize);
      dicButton.setTextColor(mActivity.getTextColor(colorIcon));
      dicButton.setBackgroundColor(
          Color.argb(255, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC)));
      dicButton.setPadding(10, 10, 10, 10);
      if (isEInk) Utils.setSolidButtonEink(dicButton);
      LinearLayout.LayoutParams llp =
          new LinearLayout.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      llp =
          new LinearLayout.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      llp.setMargins(8, 4, 4, 8);
      dicButton.setLayoutParams(llp);
      // dicButton.setMaxWidth((mReaderView.getRequestedWidth() - 20) / iCntRecent); // This is not
      // needed anymore - since we use FlowLayout
      dicButton.setMaxLines(1);
      dicButton.setEllipsize(TextUtils.TruncateAt.END);
      TextView tv = new TextView(mCoolReader);
      tv.setText(" ");
      tv.setPadding(10, 10, 10, 10);
      tv.setLayoutParams(llp);
      tv.setBackgroundColor(
          Color.argb(0, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC)));
      tv.setTextColor(mActivity.getTextColor(colorIcon));
      if (flQuickButtons != null)
        flQuickButtons.addView(dicButton);
      dicButton.setOnClickListener(v -> {
        if (button.contains("->")) {
          String from = button.split("->")[0];
          String to = button.split("->")[1];
          edtLangFrom.setText(from.trim());
          edtLangTo.setText(to.trim());
        }
      });
    }
  }

  public DictsDlg(
      CoolReader activity,
      ReaderView readerView,
      String search_text,
      View view,
      boolean dontClose) {
    super(activity, activity.getResources().getString(R.string.win_title_dicts), true, true);
    mInflater = LayoutInflater.from(getContext());
    mSearchText = StrUtils.updateText(search_text.trim(), false);
    mCoolReader = activity;
    mReaderView = readerView;
    mCallerView = view;
    View frame = mInflater.inflate(R.layout.dict_dialog, null);
    ImageButton btnMinus1 = frame.findViewById(R.id.dict_dlg_minus1_btn);
    ImageButton btnMinus2 = frame.findViewById(R.id.dict_dlg_minus2_btn);
    ImageButton btnClear = frame.findViewById(R.id.dict_dlg_clear_btn);
    btnDictType0 = frame.findViewById(R.id.btn_dic_type_0);
    btnDictType1 = frame.findViewById(R.id.btn_dic_type_1);
    btnDictType2 = frame.findViewById(R.id.btn_dic_type_2);
    btnDontClose = frame.findViewById(R.id.btn_dont_hide);
    picDontClose = frame.findViewById(R.id.pic_dont_hide);
    btnDicOptions = frame.findViewById(R.id.dic_options);
    btnDicOptions.setBackground(null);
    edtLangFrom = frame.findViewById(R.id.lang_from);
    edtLangFrom.setText("");
    edtLangTo = frame.findViewById(R.id.lang_to);
    ((TextView) frame.findViewById(R.id.langs_arrow))
        .setOnClickListener(v -> {
          String s = edtLangTo.getText().toString();
          edtLangTo.setText(edtLangFrom.getText());
          edtLangFrom.setText(s);
        });
    edtLangTo.setText("");
    if (StrUtils.isEmptyStr(edtLangFrom.getText().toString()))
      if (mCoolReader.mDictionaries != null) {
        if (!StrUtils.isEmptyStr(mCoolReader.mDictionaries.currentFromLangTmp)) {
          edtLangFrom.setText(mCoolReader.mDictionaries.currentFromLangTmp);
          edtLangTo.setText(mCoolReader.mDictionaries.currentToLangTmp);
        }
      }
    if (StrUtils.isEmptyStr(edtLangFrom.getText().toString())) {
      if (mReaderView != null)
        if (mReaderView.mBookInfo != null) {
          edtLangFrom.setText(mReaderView.mBookInfo.getFileInfo().lang_from);
          edtLangTo.setText(mReaderView.mBookInfo.getFileInfo().lang_to);
        }
    }
    flQuickTransl = frame.findViewById(R.id.fl_quick_trasl);
    flQuickButtons = frame.findViewById(R.id.fl_quick_buttons);
    String sQuickDirs = mergeQuickTranslationDirs(
        mCoolReader.settings().getProperty(Settings.PROP_APP_QUICK_TRANSLATION_DIRS));
    boolean isEmptyQuick =
        StrUtils.isEmptyStr(StrUtils.getNonEmptyStr(sQuickDirs, true).replace(";", ""));
    if (!isEmptyQuick) fillQuickButtons(sQuickDirs);
    else Utils.removeView(flQuickTransl);
    setupDirectionRow();
    addDirectionGap(frame);
    bDictType0 = mCoolReader.settings().getBool(Settings.PROP_APP_DICT_TYPE_SELECTED0, true);
    bDictType1 = mCoolReader.settings().getBool(Settings.PROP_APP_DICT_TYPE_SELECTED1, true);
    bDictType2 = mCoolReader.settings().getBool(Settings.PROP_APP_DICT_TYPE_SELECTED2, false);
    bDontClose = dontClose;
    btnDictType0.setOnClickListener(v -> {
      bDictType0 = !bDictType0;
      Properties props = new Properties(activity.settings());
      props.setProperty(Settings.PROP_APP_DICT_TYPE_SELECTED0, bDictType0 ? "1" : "0");
      activity.settings().setProperty(Settings.PROP_APP_DICT_TYPE_SELECTED0, bDictType0 ? "1" : "0");
      activity.saveSettings(activity.getCurrentProfile(), null);
      dictInfoList = null;
      listUpdated();
      paintDictTypeButtons();
    });
    btnDictType1.setOnClickListener(v -> {
      bDictType1 = !bDictType1;
      Properties props = new Properties(activity.settings());
      props.setProperty(Settings.PROP_APP_DICT_TYPE_SELECTED1, bDictType1 ? "1" : "0");
      activity.settings().setProperty(Settings.PROP_APP_DICT_TYPE_SELECTED1, bDictType1 ? "1" : "0");
      activity.saveSettings(activity.getCurrentProfile(), null);
      dictInfoList = null;
      listUpdated();
      paintDictTypeButtons();
    });
    btnDictType2.setOnClickListener(v -> {
      bDictType2 = !bDictType2;
      Properties props = new Properties(activity.settings());
      props.setProperty(Settings.PROP_APP_DICT_TYPE_SELECTED2, bDictType2 ? "1" : "0");
      activity.settings().setProperty(Settings.PROP_APP_DICT_TYPE_SELECTED2, bDictType2 ? "1" : "0");
      activity.saveSettings(activity.getCurrentProfile(), null);
      dictInfoList = null;
      listUpdated();
      paintDictTypeButtons();
    });
    Drawable imgC = getContext().getResources().getDrawable(R.drawable.icons8_check_no_frame);
    Drawable imgC1 = imgC.getConstantState().newDrawable().mutate();
    btnDontClose.setCompoundDrawablesWithIntrinsicBounds(imgC1, null, null, null);
    btnDontClose.setOnClickListener(v -> {
      bDontClose = !bDontClose;
      paintDictTypeButtons();
    });
    picDontClose.setOnClickListener(v -> {
      bDontClose = !bDontClose;
      paintDictTypeButtons();
    });
    btnDicOptions.setOnClickListener(v -> {
      dismiss();
      mCoolReader.showOptionsDialogExt(OptionsDialog.Mode.READER, Settings.PROP_DICTIONARY_TITLE);
    });
    ImageButton btnMeSmb = new ImageButton(mCoolReader);
    int meSize = (int) (40 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f);
    LinearLayout.LayoutParams meLp = new LinearLayout.LayoutParams(meSize, meSize);
    int meMargin = (int) (5 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f);
    meLp.setMargins(meMargin, meMargin, meMargin, meMargin);
    btnMeSmb.setLayoutParams(meLp);
    btnMeSmb.setBackgroundResource(0);
    btnMeSmb.setImageResource(Utils.resolveResourceIdByAttr(
        activity, R.attr.attr_icons8_me_smb, R.drawable.icons8_me_smb));
    btnMeSmb.setContentDescription(mCoolReader.getString(R.string.dlg_button_pronoun_replace));
    btnMeSmb.setOnClickListener(v -> onAddButtonClick());
    mCoolReader.tintViewIcons(btnMeSmb, true);
    if (btnMinus2.getParent() instanceof LinearLayout) {
      LinearLayout selRow = (LinearLayout) btnMinus2.getParent();
      int idx = selRow.indexOfChild(btnMinus2);
      selRow.addView(btnMeSmb, idx);
    }
    wrapIconWithLabel(btnMinus1, R.string.dicts_icon_word);
    wrapIconWithLabel(btnMinus2, R.string.dicts_icon_word);
    wrapIconWithLabel(btnClear, R.string.dicts_icon_clear);
    wrapIconWithLabel(btnMeSmb, R.string.dicts_icon_smb);
    Drawable img = getContext().getResources().getDrawable(R.drawable.icons8_toc_item_normal);
    Drawable img1 = img.getConstantState().newDrawable().mutate();
    Drawable img2 = img.getConstantState().newDrawable().mutate();
    Drawable img3 = img.getConstantState().newDrawable().mutate();
    btnDictType0.setCompoundDrawablesWithIntrinsicBounds(img1, null, null, null);
    btnDictType1.setCompoundDrawablesWithIntrinsicBounds(img2, null, null, null);
    btnDictType2.setCompoundDrawablesWithIntrinsicBounds(img3, null, null, null);
    //		BackgroundThread.instance().postBackground(() ->
    //				BackgroundThread.instance().postGUI(() -> paintDictTypeButtons(), 50));
    mCoolReader.tintViewIcons(frame);
    selEdit = frame.findViewById(R.id.selection_text);
    selEdit.setText(mSearchText);
    setPositiveButtonImage(0, 0);
    setThirdButtonImage(
        // R.drawable.icons8_search_history,
        Utils.resolveResourceIdByAttr(
            activity, R.attr.attr_icons8_search_history, R.drawable.icons8_search_history),
        R.string.dlg_button_search_hist);
    setAddButtonImage(
        Utils.resolveResourceIdByAttr(
            activity, R.attr.attr_icons8_me_smb, R.drawable.icons8_me_smb),
        // R.drawable.icons8_me_smb,
        R.string.dlg_button_pronoun_replace);
    btnMinus1.setOnClickListener(v -> {
      String s = StrUtils.replacePuncts(selEdit.getText().toString(), true);
      String res = "";
      String[] arrS = s.split(" ");
      boolean bFirst = true;
      for (String ss : arrS) {
        String repl = StrUtils.replacePuncts(ss.trim().toLowerCase(), false);
        if (!repl.trim().equals("")) {
          if (bFirst) {
            bFirst = false;
          } else {
            res = res.trim() + " " + ss.trim();
          }
        }
      }
      selEdit.setText(res.trim());
    });
    btnMinus2.setOnClickListener(v -> {
      String s = StrUtils.replacePuncts(selEdit.getText().toString(), true);
      String res = "";
      String[] arrS = s.split(" ");
      List<String> list = Arrays.asList(arrS);
      Collections.reverse(list);
      arrS = (String[]) list.toArray();
      boolean bFirst = true;
      for (String ss : arrS) {
        String repl = StrUtils.replacePuncts(ss.trim().toLowerCase(), false);
        if (!repl.trim().equals("")) {
          if (bFirst) {
            bFirst = false;
          } else {
            res = ss.trim() + " " + res.trim();
          }
        }
      }
      selEdit.setText(res.trim());
    });
    btnClear.setOnClickListener(v -> {
      selEdit.setText("");
      selEdit.requestFocus();
    });
    ViewGroup body = frame.findViewById(R.id.dict_list);
    mList = new DictList(activity);
    body.addView(mList);
    paintDictTypeButtons();
    BackgroundThread.instance()
        .postBackground(() ->
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      paintDictTypeButtons();
                    },
                    100));
    setView(frame);
    addDirectionPlate(frame);
    addDictionaryListPlate(frame);
    setupBottomPanel(frame);
    selEdit.clearFocus();
    btnMinus2.requestFocus();
    setFlingHandlers(mList, null, null);
  }

  private void listUpdated() {
    mList.updateAdapter();
  }

  private String mergeQuickTranslationDirs(String current) {
    LinkedHashSet<String> dirs = new LinkedHashSet<>();
    if (current != null)
      for (String s : current.split(";"))
        if (!StrUtils.isEmptyStr(StrUtils.getNonEmptyStr(s, true))) dirs.add(s.trim());
    for (String s : Settings.DEFAULT_QUICK_TRANSLATION_DIRS.split(";"))
      if (!StrUtils.isEmptyStr(StrUtils.getNonEmptyStr(s, true))) dirs.add(s.trim());
    StringBuilder res = new StringBuilder();
    for (String s : dirs) {
      if (res.length() > 0) res.append(';');
      res.append(s);
    }
    String merged = res.toString();
    if (!merged.equals(current)) {
      mCoolReader.settings().setProperty(Settings.PROP_APP_QUICK_TRANSLATION_DIRS, merged);
      mCoolReader.saveSettings(mCoolReader.getCurrentProfile(), null);
    }
    return merged;
  }

  private void setupDirectionRow() {
    if (edtLangFrom == null || edtLangTo == null) return;
    if (!(edtLangFrom.getParent() instanceof LinearLayout)) return;
    LinearLayout cell = (LinearLayout) edtLangFrom.getParent();
    cell.setGravity(android.view.Gravity.LEFT | android.view.Gravity.CENTER_VERTICAL);
    TextView arrow = (TextView) cell.getChildAt(1);
    LinearLayout dirBox = new LinearLayout(mCoolReader);
    dirBox.setOrientation(LinearLayout.HORIZONTAL);
    dirBox.setGravity(android.view.Gravity.CENTER_VERTICAL);
    dirBox.setBackgroundResource(R.drawable.button_bg_transparent_border);
    int dp = (int) mCoolReader.getResources().getDisplayMetrics().density;
    dirBox.setPadding(0, 2 * dp, 4 * dp, 2 * dp);
    for (EditText e : new EditText[] {edtLangFrom, edtLangTo}) {
      e.setTextSize(18);
      e.setMinWidth((int) (46 * mCoolReader.getResources().getDisplayMetrics().density));
      e.setMinHeight((int) (38 * mCoolReader.getResources().getDisplayMetrics().density));
      e.setGravity(android.view.Gravity.CENTER);
      e.setPadding((int) (6 * mCoolReader.getResources().getDisplayMetrics().density),
          (int) (2 * mCoolReader.getResources().getDisplayMetrics().density),
          (int) (6 * mCoolReader.getResources().getDisplayMetrics().density),
          (int) (2 * mCoolReader.getResources().getDisplayMetrics().density));
    }
    arrow.setGravity(android.view.Gravity.CENTER);
    cell.removeAllViews();
    dirBox.addView(edtLangFrom);
    dirBox.addView(arrow);
    dirBox.addView(edtLangTo);
    cell.addView(dirBox, new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    if (flQuickTransl != null) {
      if (flQuickTransl.getParent() instanceof ViewGroup)
        ((ViewGroup) flQuickTransl.getParent()).removeView(flQuickTransl);
      LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0,
          LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
      qlp.leftMargin = 6 * dp;
      cell.addView(flQuickTransl, qlp);
    }
  }

  private void wrapIconWithLabel(ImageButton icon, int labelRes) {
    if (icon == null || !(icon.getParent() instanceof LinearLayout)) return;
    LinearLayout row = (LinearLayout) icon.getParent();
    int idx = row.indexOfChild(icon);
    row.removeView(icon);
    LinearLayout box = new LinearLayout(mCoolReader);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
    int size = (int) (34 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f);
    icon.setLayoutParams(new LinearLayout.LayoutParams(size, size));
    box.addView(icon);
    TextView label = new TextView(mCoolReader);
    label.setText(labelRes);
    label.setTextSize(9);
    label.setSingleLine(true);
    label.setGravity(android.view.Gravity.CENTER);
    label.setTextColor(mCoolReader.getTextColor(themeColors.get(R.attr.colorIcon)));
    box.addView(label);
    row.addView(box, idx, new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
  }

  private void addDirectionGap(View frame) {
    if (!(frame instanceof LinearLayout)) return;
    LinearLayout root = (LinearLayout) frame;
    View direction = frame.findViewById(R.id.tl_dont_hide);
    if (direction == null || direction.getParent() != root) return;
    View gap = new View(mCoolReader);
    gap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (6 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f)));
    root.addView(gap, root.indexOfChild(direction) + 1);
  }

  private void addDirectionPlate(View frame) {
    if (!(frame instanceof LinearLayout)) return;
    LinearLayout root = (LinearLayout) frame;
    TextView plate = new TextView(mCoolReader);
    plate.setText(R.string.dicts_direction_title);
    plate.setTextSize(14);
    plate.setTypeface(null, android.graphics.Typeface.BOLD);
    plate.setGravity(android.view.Gravity.CENTER_VERTICAL);
    int pad = (int) (12 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f);
    plate.setPadding(pad, 0, pad, 0);
    if (isEInk) {
      plate.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
      plate.setTextColor(Color.BLACK);
    } else {
      int c = themeColors.get(R.attr.colorThemeGray2Contrast);
      plate.setBackgroundColor(Color.argb(200, Color.red(c), Color.green(c), Color.blue(c)));
      plate.setTextColor(mCoolReader.getTextColor(themeColors.get(R.attr.colorIcon)));
    }
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (36 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f));
    root.addView(plate, 0, lp);
    View gap = new View(mCoolReader);
    gap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (4 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f)));
    root.addView(gap, 1);
  }

  private void addDictionaryListPlate(View frame) {
    View sel = frame.findViewById(R.id.lay_sel_text);
    if (sel == null || !(sel.getParent() instanceof ViewGroup)) return;
    ViewGroup body = (ViewGroup) sel.getParent();
    TextView plate = new TextView(mCoolReader);
    plate.setText(R.string.dicts_list_title);
    plate.setTextSize(14);
    plate.setTypeface(null, android.graphics.Typeface.BOLD);
    plate.setGravity(android.view.Gravity.CENTER_VERTICAL);
    int pad = (int) (12 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f);
    plate.setPadding(pad, 0, pad, 0);
    if (isEInk) {
      plate.setBackgroundResource(R.drawable.button_bg_solid_border_eink);
      plate.setTextColor(Color.BLACK);
    } else {
      int c = themeColors.get(R.attr.colorThemeGray2Contrast);
      plate.setBackgroundColor(Color.argb(200, Color.red(c), Color.green(c), Color.blue(c)));
      plate.setTextColor(mCoolReader.getTextColor(themeColors.get(R.attr.colorIcon)));
    }
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (36 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f));
    int plateIndex = body.indexOfChild(sel) + 1;
    body.addView(plate, plateIndex, lp);
    View gap = new View(mCoolReader);
    gap.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        (int) (6 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f)));
    body.addView(gap, plateIndex + 1);
  }

  private void setupBottomPanel(View frame) {
    if (!(frame instanceof LinearLayout)) return;
    LinearLayout root = (LinearLayout) frame;
    // The dialog content uses fill_parent; give it weight so the bottom bar is visible.
    if (root.getChildCount() > 0) {
      View body = root.getChildAt(root.getChildCount() - 1);
      ViewGroup.LayoutParams lp = body.getLayoutParams();
      if (lp instanceof LinearLayout.LayoutParams) {
        LinearLayout.LayoutParams llp = (LinearLayout.LayoutParams) lp;
        llp.height = 0;
        llp.weight = 1f;
        body.setLayoutParams(llp);
      }
    }
    LinearLayout bar = new LinearLayout(mCoolReader);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setWeightSum(2f);
    bar.setGravity(android.view.Gravity.CENTER);
    int h = (int) (52 * mCoolReader.getResources().getDisplayMetrics().density + 0.5f);
    bar.setLayoutParams(new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, h));
    int c = themeColors.get(R.attr.colorThemeGray2Contrast);
    if (isEInk) bar.setBackgroundColor(Color.WHITE);
    else bar.setBackgroundColor(Color.argb(220, Color.red(c), Color.green(c), Color.blue(c)));
    int panelTextColor = isEInk ? Color.BLACK
        : mCoolReader.getTextColor(themeColors.get(R.attr.colorIcon));

    Button go = new Button(mCoolReader);
    go.setText(R.string.dicts_go_to);
    go.setTextSize(14);
    go.setAllCaps(false);
    go.setBackgroundResource(0);
    go.setTextColor(panelTextColor);
    go.setOnClickListener(v -> {
      PopupMenu menu = new PopupMenu(mCoolReader, v);
      menu.getMenu().add(0, 1, 0, R.string.dicts_user_dic_hist);
      menu.getMenu().add(0, 2, 1, R.string.dicts_options);
      menu.setOnMenuItemClickListener(item -> {
        if (item.getItemId() == 1) {
          dismiss();
          new UserDicDlg(mCoolReader, 2).show();
        } else {
          dismiss();
          mCoolReader.showOptionsDialogExt(OptionsDialog.Mode.READER,
              Settings.PROP_DICTIONARY_TITLE);
        }
        return true;
      });
      menu.show();
    });
    bar.addView(go, new LinearLayout.LayoutParams(0,
        LinearLayout.LayoutParams.MATCH_PARENT, 1f));

    Button keep = new Button(mCoolReader);
    keep.setText(R.string.dicts_dont_close);
    keep.setTextSize(14);
    keep.setAllCaps(false);
    keep.setBackgroundResource(0);
    keep.setTextColor(panelTextColor);
    keep.setOnClickListener(v -> {
      bDontClose = !bDontClose;
      paintDictTypeButtons();
      updateKeepButton((Button) v);
    });
    bar.addView(keep, new LinearLayout.LayoutParams(0,
        LinearLayout.LayoutParams.MATCH_PARENT, 1f));
    root.addView(bar);
    updateKeepButton(keep);

    // These controls moved to the bottom panel.
    if (btnDontClose != null) btnDontClose.setVisibility(View.GONE);
    if (picDontClose != null) picDontClose.setVisibility(View.GONE);
    if (btnDicOptions != null) btnDicOptions.setVisibility(View.GONE);
    if (buttonsLayout != null) {
      View search = buttonsLayout.findViewById(R.id.base_dlg_btn_negative);
      if (search != null) search.setVisibility(View.GONE);
      View addTop = buttonsLayout.findViewById(R.id.base_dlg_btn_add);
      if (addTop != null) addTop.setVisibility(View.GONE);
    }
  }

  private void updateKeepButton(Button keep) {
    if (keep == null) return;
    if (bDontClose) {
      Drawable d = mCoolReader.getResources().getDrawable(R.drawable.icons8_check_no_frame).mutate();
      d.setTint(mCoolReader.getTextColor(themeColors.get(R.attr.colorIcon)));
      keep.setCompoundDrawablesWithIntrinsicBounds(d, null, null, null);
    } else {
      keep.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
    }
    keep.setCompoundDrawablePadding((int) (8 * mCoolReader.getResources().getDisplayMetrics().density));
    keep.setAlpha(bDontClose ? 1f : 0.6f);
  }

  @Override
  protected void onPositiveButtonClick() {
    // add Dict
    DictsDlg.this.dismiss();
  }

  @Override
  protected void onNegativeButtonClick() {
    DictsDlg.this.dismiss();
  }

  @Override
  public void onClose() {
    super.onClose();
    if (mReaderView != null) {
      // Restore the user-dictionary / translation-history word highlighting.
      BackgroundThread.instance()
          .postGUI(
              () -> {
                mReaderView.cancelPendingSelection();
                if (mCoolReader != null) mCoolReader.forceUpdateUserDicWords();
                mReaderView.redrawPage();
              },
              150);
    }
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    Log.v("cr3", "creating DictsDlg");
    // setTitle(mCoolReader.getResources().getString(R.string.win_title_Dicts));
    setCancelable(true);
    super.onCreate(savedInstanceState);
    registerForContextMenu(mList);
  }

  @Override
  protected void onAddButtonClick() {
    String s = StrUtils.updateDictSelText(selEdit.getText().toString());
    selEdit.setText(s.trim());
  }

  protected void onThirdButtonClick() {
    UserDicDlg dlg = new UserDicDlg(mCoolReader, 2);
    dlg.show();
  }
}
