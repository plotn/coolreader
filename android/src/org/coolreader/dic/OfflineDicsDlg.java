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

import org.coolreader.crengine.LongTaskDialog;
import android.content.Context;
import android.database.DataSetObserver;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.RequiresApi;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import tokyo.northside.dsl4j.DslDictionary;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.RandomAccessFile;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.db.LongTaskService;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseDialog;
import org.coolreader.crengine.BaseListView;
import org.coolreader.crengine.Engine;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.ProgressDialog;
import org.coolreader.crengine.Scanner;
import org.coolreader.crengine.SomeButtonsToolbarDlg;
import org.coolreader.utils.FileUtils;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;
import org.dict.zip.DictZipInputStream;
import org.dict.zip.RandomAccessInputStream;
import org.dict.zip.RandomAccessOutputStream;

public class OfflineDicsDlg extends BaseDialog {
  CoolReader mCoolReader;
  private LayoutInflater mInflater;
  View mDialogView;
  ArrayList<OfflineDicInfo> mDics;
  private DictList mList;
  Scanner.ScanControl mScanControl;

  public static ProgressDialog progressDlg;

  public static final Logger log = L.create("odd");

  @Override
  protected void onPositiveButtonClick() {
    log.d("Starting save dic_conf.json");
    try {
      mDics = groupSlobVolumes(mDics);
      final Gson gson =
          new GsonBuilder().excludeFieldsWithoutExposeAnnotation().setPrettyPrinting().create();
      final String prettyJson = gson.toJson(mDics);
      ArrayList<String> tDirs = Engine.getDataDirsExt(Engine.DataDirType.OfflineDicsDirs, true);
      if (tDirs.size() > 0) {
        for (String dir : tDirs) {
          Utils.saveStringToFileSafe(prettyJson, dir + "/dic_conf.json");
        }
      }
    } catch (Exception e) {
    }
    cancel();
  }

  @Override
  protected void onNegativeButtonClick() {
    cancel();
  }

  public static final int ITEM_POSITION = 0;

  public void setCheckedOption(ImageView v, boolean checked) {
    if (checked) {
      Drawable d = mActivity.getResources().getDrawable(R.drawable.icons8_checked_checkbox);
      v.setImageDrawable(d);
      v.setTag("1");
      mActivity.tintViewIconsForce(v);
    } else {
      Drawable d = mActivity.getResources().getDrawable(R.drawable.icons8_unchecked_checkbox);
      v.setImageDrawable(d);
      v.setTag("0");
      mActivity.tintViewIcons(v, PorterDuff.Mode.CLEAR, true);
    }
  }

  class DictListAdapter extends BaseAdapter {

    public boolean areAllItemsEnabled() {
      return true;
    }

    public boolean isEnabled(int arg0) {
      return true;
    }

    public int getCount() {
      return mDics.size();
    }

    public Object getItem(int position) {
      if (position < 0 || position >= mDics.size()) return null;
      return mDics.get(position);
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

    private void paintFormatButtons() {
      //			int
      // colorGrayE=Color.argb(100,Color.red(colorGrayC),Color.green(colorGrayC),Color.blue(colorGrayC));
      //			mCoolReader.tintViewIcons(btnPage2, PorterDuff.Mode.CLEAR,true);
      //			mCoolReader.tintViewIcons(btnBook2, PorterDuff.Mode.CLEAR,true);
      //			mCoolReader.tintViewIcons(btnAll2, PorterDuff.Mode.CLEAR,true);
      //			if (getCheckedFromTag(btnPage2.getTag())) {
      //				btnPage2.setBackgroundColor(isEInk? colorGrayE: colorGrayCT2);
      //				mCoolReader.tintViewIcons(btnPage2,true);
      //				if (isEInk) Utils.setSolidButtonEink(btnPage2);
      //			} else btnPage2.setBackgroundColor(isEInk? Color.WHITE: colorGrayCT);
      //			if (getCheckedFromTag(btnBook2.getTag())) {
      //				btnBook2.setBackgroundColor(isEInk? colorGrayE: colorGrayCT2);
      //				mCoolReader.tintViewIcons(btnBook2,true);
      //				if (isEInk) Utils.setSolidButtonEink(btnBook2);
      //			} else btnBook2.setBackgroundColor(isEInk? Color.WHITE:colorGrayCT);
      //			if (getCheckedFromTag(btnAll2.getTag())) {
      //				btnAll2.setBackgroundColor(isEInk? colorGrayE: colorGrayCT2);
      //				mCoolReader.tintViewIcons(btnAll2,true);
      //				if (isEInk) Utils.setSolidButtonEink(btnAll2);
      //			} else btnAll2.setBackgroundColor(isEInk? Color.WHITE: colorGrayCT);
    }

    public View getView(int position, View convertView, ViewGroup parent) {
      View view;
      int res = R.layout.offline_dict_item;
      view = mInflater.inflate(res, null);
      int evenRowColor = Color.argb(26, 255, 255, 255);
      view.setBackgroundColor(position % 2 == 0 ? evenRowColor : Color.TRANSPARENT);
      ImageView valueView = view.findViewById(R.id.option_value_cb);
      TextView tvTitle = view.findViewById(R.id.dict_item_title);
      TextView tvFilepath = view.findViewById(R.id.dict_item_filepath);
      TextView tvDesc = view.findViewById(R.id.dict_item_desc);
      TextView tvVersion = view.findViewById(R.id.dict_item_version);
      Button btnConvert = view.findViewById(R.id.btn_convert);
      Button btnAsText = view.findViewById(R.id.btn_text);
      Button btnAsHtml = view.findViewById(R.id.btn_html);
      EditText langFrom = view.findViewById(R.id.lang_from);
            EditText langTo = view.findViewById(R.id.lang_to);
            // TextView tvConverted = view.findViewById(R.id.tv_converted);
      OfflineDicInfo sdi = (OfflineDicInfo) getItem(position);
      setCheckedOption(valueView, sdi.dicEnabled);
      valueView.setOnClickListener(v -> {
        sdi.dicEnabled = !sdi.dicEnabled;
        setCheckedOption(valueView, sdi.dicEnabled);
      });
      langFrom.setText(sdi.langFrom);
      langTo.setText(sdi.langTo);
      ImageView btnUp = view.findViewById(R.id.btn_up);
      ImageView btnDown = view.findViewById(R.id.btn_down);
      btnUp.setOnClickListener(v -> {
        int idx = mDics.indexOf(sdi);
        if (idx > 0) {
          mDics.remove(sdi);
          mDics.add(idx - 1, sdi);
          ((DictListAdapter) mList.adapter).notifyDataSetChanged();
          mList.adapter = new DictListAdapter();
          mList.setAdapter(mList.adapter);
        }
      });
      btnDown.setOnClickListener(v -> {
        int idx = mDics.indexOf(sdi);
        if (idx < mDics.size() - 1) {
          mDics.remove(sdi);
          mDics.add(idx + 1, sdi);
          ((DictListAdapter) mList.adapter).notifyDataSetChanged();
          mList.adapter = new DictListAdapter();
          mList.setAdapter(mList.adapter);
        }
      });
      tvTitle.setText(sdi.dicName);
      int volumes = sdi.getVolumeCount();
      tvFilepath.setText(
          "[" + sdi.getFormatName() + "] " + sdi.dicNameWOExt
              + (volumes > 1 ? " (" + volumes + " volumes)" : ""));
      String wcnt = mActivity.getString(R.string.word_count) + ": " + sdi.wordCount;
      if (sdi.wordCount == 0) wcnt = "";
      if (StrUtils.isEmptyStr(sdi.dicVersion)) tvVersion.setText(wcnt);
      else tvVersion.setText(sdi.dicVersion + "; " + wcnt);
      String desc = StrUtils.getNonEmptyStr(sdi.dicDescription, true);
      desc = Utils.cleanupHtmlTags(desc).trim();
      if (StrUtils.isEmptyStr(desc)) tvDesc.setVisibility(View.GONE);
      else {
        tvDesc.setVisibility(View.VISIBLE);
        tvDesc.setText(desc);
      }
      boolean directStarDict =
          (!sdi.dbExists) && (sdi.dictExists || sdi.dictDzExists) && sdi.idxExists;
      boolean canConvert =
          !directStarDict
              && (sdi.dbExists
                  || sdi.dictExists
                  || sdi.dictDzExists
                  || sdi.dslExists
                  || sdi.dslDzExists);
      btnConvert.setVisibility(canConvert ? View.VISIBLE : View.GONE);
      btnConvert.setText(R.string.convert_dic);
      btnConvert.setBackgroundColor(
          Color.argb(150, Color.red(colorGray), Color.green(colorGray), Color.blue(colorGray)));
      if (isEInk) Utils.setSolidButtonEink(btnConvert);
      btnConvert.setPadding(10, 20, 10, 20);
      // tvConverted.setPadding(10, 20, 10, 20);
      mActivity.tintViewIcons(view);
      btnConvert.setOnClickListener(v -> {
        // StarDict
        if ((sdi.dbExists) || (sdi.dictExists) || (sdi.dictDzExists)) {
          if (sdi.dbExists) {
            mActivity.askConfirmation(
                R.string.dict_was_converted,
                () -> {
                  File dicDBFile = new File(sdi.dicPath + "/" + sdi.dicName + ".db");
                  File dicDBFileJ = new File(sdi.dicPath + "/" + sdi.dicName + ".db-journal");
                  boolean deleted = true;
                  if (dicDBFile.exists()) deleted = deleted && dicDBFile.delete();
                  if (dicDBFileJ.exists()) deleted = deleted && dicDBFileJ.delete();
                  if (deleted) convertStarDictDic(sdi, btnConvert);
                  else {
                    mActivity.showToast(mActivity.getString(R.string.dict_was_not_deleted));
                    mDics = fillOfflineDics();
                    mList = new DictList(mActivity, false);
                    mList.setAdapter(mList.adapter);
                  }
                });
          } else convertStarDictDic(sdi, btnConvert);
        }
        // Lingvo DSL
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
          if ((sdi.dslExists) || (sdi.dslDzExists)) {
            if (sdi.idxExists) {
              mActivity.askConfirmation(
                  R.string.dict_was_converted,
                  () -> {
                    File dicIdxFile = new File(sdi.dicPath + "/" + sdi.dicNameWOExt + ".idx");
                    boolean deleted = true;
                    if (dicIdxFile.exists()) deleted = deleted && dicIdxFile.delete();
                    if (deleted) convertLingvoDslDic(sdi, btnConvert);
                    else {
                      mActivity.showToast(mActivity.getString(R.string.dict_was_not_deleted));
                      mDics = fillOfflineDics();
                      mList = new DictList(mActivity, false);
                      mList.setAdapter(mList.adapter);
                    }
                  });
            } else convertLingvoDslDic(sdi, btnConvert);
          }
      });
      TextWatcher watcher =
          new TextWatcher() {

            @Override
            public void afterTextChanged(Editable s) {}

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
              sdi.langFrom = StrUtils.getNonEmptyStr(langFrom.getText().toString(), true);
              sdi.langTo = StrUtils.getNonEmptyStr(langTo.getText().toString(), true);
            }
          };
      if (langFrom != null) langFrom.addTextChangedListener(watcher);
      if (langTo != null) langTo.addTextChangedListener(watcher);
      if ((sdi.dbExists) || (sdi.idxExists && (sdi.dslDzExists || sdi.dslExists))) {
        btnConvert.setText(R.string.converted_dic);
        btnConvert.setPaintFlags(btnConvert.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
      } else {
        btnConvert.setPaintFlags(btnConvert.getPaintFlags() & (~Paint.UNDERLINE_TEXT_FLAG));
      }
      int colorGrayE =
          Color.argb(100, Color.red(colorGrayC), Color.green(colorGrayC), Color.blue(colorGrayC));
      mCoolReader.tintViewIcons(btnAsHtml, PorterDuff.Mode.CLEAR, true);
      mCoolReader.tintViewIcons(btnAsText, PorterDuff.Mode.CLEAR, true);
      Drawable img = getContext().getResources().getDrawable(R.drawable.icons8_toc_item_normal);
      Drawable img1 = img.getConstantState().newDrawable().mutate();
      Drawable img2 = img.getConstantState().newDrawable().mutate();
      btnAsText.setCompoundDrawablesWithIntrinsicBounds(img1, null, null, null);
      btnAsHtml.setCompoundDrawablesWithIntrinsicBounds(img2, null, null, null);
      btnAsText.setBackgroundColor(isEInk ? Color.WHITE : colorGrayCT);
      btnAsText.setPadding(15, 10, 15, 10);
      mCoolReader.tintViewIcons(btnAsText, true);
      if (isEInk) Utils.setSolidButtonEink(btnAsText);
      btnAsHtml.setBackgroundColor(isEInk ? Color.WHITE : colorGrayCT);
      btnAsHtml.setPadding(15, 10, 15, 10);
      mCoolReader.tintViewIcons(btnAsHtml, true);
      if (isEInk) Utils.setSolidButtonEink(btnAsHtml);
      if (StrUtils.getNonEmptyStr(sdi.displayFormat, true).equals("html")) {
        btnAsHtml.setBackgroundColor(isEInk ? colorGrayE : colorGrayCT2);
        mCoolReader.tintViewIcons(btnAsHtml, true);
        if (isEInk) Utils.setSolidButtonEink(btnAsHtml);
        mCoolReader.tintViewIcons(btnAsText, PorterDuff.Mode.CLEAR, true);
      } else {
        btnAsText.setBackgroundColor(isEInk ? colorGrayE : colorGrayCT2);
        mCoolReader.tintViewIcons(btnAsText, true);
        if (isEInk) Utils.setSolidButtonEink(btnAsText);
        mCoolReader.tintViewIcons(btnAsHtml, PorterDuff.Mode.CLEAR, true);
      }
      btnAsText.setOnClickListener(v -> {
        sdi.displayFormat = "text";
        btnAsText.setBackgroundColor(isEInk ? colorGrayE : colorGrayCT2);
        btnAsHtml.setBackgroundColor(isEInk ? Color.WHITE : colorGrayCT);
        mCoolReader.tintViewIcons(btnAsText, true);
        if (isEInk) Utils.setSolidButtonEink(btnAsText);
        mCoolReader.tintViewIcons(btnAsHtml, PorterDuff.Mode.CLEAR, true);
      });
      btnAsHtml.setOnClickListener(v -> {
        sdi.displayFormat = "html";
        btnAsHtml.setBackgroundColor(isEInk ? colorGrayE : colorGrayCT2);
        btnAsText.setBackgroundColor(isEInk ? Color.WHITE : colorGrayCT);
        mCoolReader.tintViewIcons(btnAsHtml, true);
        if (isEInk) Utils.setSolidButtonEink(btnAsHtml);
        mCoolReader.tintViewIcons(btnAsText, PorterDuff.Mode.CLEAR, true);
      });
      btnAsText.setVisibility(View.GONE);
      btnAsHtml.setVisibility(View.GONE);
      return view;
    }

    public boolean hasStableIds() {
      return true;
    }

    public boolean isEmpty() {
      return mDics.size() == 0;
    }

    private ArrayList<DataSetObserver> observers = new ArrayList<>();

    public void registerDataSetObserver(DataSetObserver observer) {
      observers.add(observer);
    }

    public void unregisterDataSetObserver(DataSetObserver observer) {
      observers.remove(observer);
    }
  }

  private void convertStarDictDic(OfflineDicInfo sdi, Button btnConvert) {
    if ((!sdi.dictExists) && (sdi.dictDzExists)) {
      final Scanner.ScanControl control = new Scanner.ScanControl();
      mScanControl = control;
      progressDlg =
          ProgressDialog.show(
              mCoolReader,
              mCoolReader.getString(R.string.unpack_dic),
              mCoolReader.getString(R.string.unpack_dic),
              true,
              true,
              (dialog) -> control.stop());
      BackgroundThread.instance()
          .postBackground(
              () -> {
                String s = doUnzip(sdi, control);
                BackgroundThread.instance()
                    .postGUI(
                        () -> {
                          if (progressDlg != null && progressDlg.isShowing()) progressDlg.dismiss();
                          if (control.isStopped()) {
                            mActivity.showToast(mActivity.getString(R.string.cancelled_op));
                            return;
                          }
                          sdi.fillMarks();
                          convertDicInternal(sdi, btnConvert, true);
                        });
              });
    } else convertDicInternal(sdi, btnConvert, false);
  }

  @RequiresApi(api = Build.VERSION_CODES.O)
  private void convertLingvoDslDic(OfflineDicInfo sdi, Button btnConvert) {
    if ((!sdi.dslExists) && (sdi.dslDzExists)) {
      final Scanner.ScanControl control = new Scanner.ScanControl();
      mScanControl = control;
      progressDlg =
          ProgressDialog.show(
              mCoolReader,
              mCoolReader.getString(R.string.unpack_dic),
              mCoolReader.getString(R.string.unpack_dic),
              true,
              true,
              (dialog) -> control.stop());
      BackgroundThread.instance()
          .postBackground(
              () -> {
                String s = doUnzip(sdi, control);
                BackgroundThread.instance()
                    .postGUI(
                        () -> {
                          if (progressDlg != null && progressDlg.isShowing()) progressDlg.dismiss();
                          if (control.isStopped()) {
                            mActivity.showToast(mActivity.getString(R.string.cancelled_op));
                            return;
                          }
                          sdi.fillMarks();
                          convertLingvoDslDicInternal(sdi, btnConvert);
                        });
              });
    } else convertLingvoDslDicInternal(sdi, btnConvert);
  }

  private void convertLingvoDslFileEncoding(
      OfflineDicInfo sdi, String enc, boolean abrv, Button btnConvert) {
    try {
      Reader in =
          new InputStreamReader(
              new FileInputStream(
                  sdi.dicPath + "/" + sdi.dicNameWOExt + (abrv ? "_abrv" : "") + ".dsl.original"),
              enc);
      // StandardCharsets.UTF_16);
      Writer out =
          new OutputStreamWriter(
              new FileOutputStream(
                  sdi.dicPath + "/" + sdi.dicNameWOExt + (abrv ? "_abrv" : "") + ".dsl"),
              StandardCharsets.UTF_8);
      char cbuf[] = new char[2048];
      int len;
      while ((len = in.read(cbuf, 0, cbuf.length)) != -1) {
        out.write(cbuf, 0, len);
      }
    } catch (IOException e) {
      BackgroundThread.instance()
          .postGUI(() -> {
            ArrayList<String> sButtons = new ArrayList<>();
            sButtons.add(
                0, "*" + mActivity.getString(R.string.unhandled_error) + ": " + e.getMessage());
            SomeButtonsToolbarDlg.showDialog(
                mCoolReader, btnConvert, 0, true, "", sButtons, null, (o22, btnPressed) -> {});
            mActivity.showToast(mActivity.getString(R.string.unhandled_error));
            log.e("Lingvo DSL encoding change problem: " + e.getMessage());
          });
    }
  }

  @RequiresApi(api = Build.VERSION_CODES.O)
  private void convertLingvoDslDicInternal(OfflineDicInfo sdi, Button btnConvert) {
    String enc = FileUtils.fileGuessEncoding(sdi.dicPath + "/" + sdi.dicNameWOExt + ".dsl");
    if ((!"UTF-8".equals(enc)) && (enc != null)) {
      if (StrUtils.isEmptyStr(enc)) enc = "???";
      progressDlg =
          ProgressDialog.show(
              mCoolReader,
              mCoolReader.getString(R.string.cnange_encoding),
              mCoolReader.getString(R.string.cnange_encoding) + " (" + enc + " -> UTF-8)",
              true,
              false,
              null);
      File f = new File(sdi.dicPath + "/" + sdi.dicNameWOExt + ".dsl");
      if (f.renameTo(new File(sdi.dicPath + "/" + sdi.dicNameWOExt + ".dsl.original"))) {
        convertLingvoDslFileEncoding(sdi, enc, false, btnConvert);
        if (sdi.abrvExists) {
          File dzFile = new File(sdi.dicPath + "/" + sdi.dicNameWOExt + "_abrv.dsl");
          if (dzFile.exists()) {
            if (dzFile.renameTo(
                new File(sdi.dicPath + "/" + sdi.dicNameWOExt + "_abrv.dsl.original"))) {
              convertLingvoDslFileEncoding(sdi, enc, true, btnConvert);
            } else {
              BackgroundThread.instance()
                  .postGUI(() -> {
                    ArrayList<String> sButtons = new ArrayList<>();
                    sButtons.add(
                        0,
                        "*"
                            + mActivity.getString(R.string.unhandled_error)
                            + ": "
                            + mActivity.getString(R.string.cannot_rename_file)
                            + " - "
                            + sdi.dicNameWOExt
                            + "_abrv.dsl");
                    SomeButtonsToolbarDlg.showDialog(
                        mCoolReader,
                        btnConvert,
                        0,
                        true,
                        "",
                        sButtons,
                        null,
                        (o22, btnPressed) -> {});
                    mActivity.showToast(
                        mActivity.getString(R.string.unhandled_error)
                            + ": "
                            + mActivity.getString(R.string.cannot_rename_file)
                            + " - "
                            + sdi.dicNameWOExt
                            + "_abrv.dsl");
                    log.e(
                        "Lingvo DSL file rename problem: "
                            + ": cannot rename file - "
                            + sdi.dicNameWOExt
                            + "_abrv.dsl");
                  });
              if (progressDlg != null) if (progressDlg.isShowing()) progressDlg.dismiss();
              return;
            }
          }
        }
      } else {
        BackgroundThread.instance()
            .postGUI(() -> {
              ArrayList<String> sButtons = new ArrayList<>();
              sButtons.add(
                  0,
                  "*"
                      + mActivity.getString(R.string.unhandled_error)
                      + ": "
                      + mActivity.getString(R.string.cannot_rename_file)
                      + " - "
                      + sdi.dicNameWOExt
                      + ".dsl");
              SomeButtonsToolbarDlg.showDialog(
                  mCoolReader, btnConvert, 0, true, "", sButtons, null, (o22, btnPressed) -> {});
              mActivity.showToast(
                  mActivity.getString(R.string.unhandled_error)
                      + ": "
                      + mActivity.getString(R.string.cannot_rename_file)
                      + " - "
                      + sdi.dicNameWOExt
                      + ".dsl");
              log.e(
                  "Lingvo DSL file rename problem: "
                      + ": cannot rename file - "
                      + sdi.dicNameWOExt
                      + ".dsl");
            });
        if (progressDlg != null) if (progressDlg.isShowing()) progressDlg.dismiss();
        return;
      }
      if (progressDlg != null) if (progressDlg.isShowing()) progressDlg.dismiss();
    }
    ArrayList<String> sButtons = new ArrayList<>();
    sButtons.add(mActivity.getString(R.string.ok));
    final String lDicPath = sdi.dicPath;
    final String lDicName = sdi.dicNameWOExt;
    final LongTaskDialog lpd =
        LongTaskDialog.show(
            mCoolReader,
            mCoolReader.getString(R.string.dic_index_create),
            mCoolReader.getString(R.string.dic_index_create),
            () -> LongTaskService.cancel(mActivity));
    LongTaskService.Listener listener =
        new LongTaskService.Listener() {
          @Override
          public void onLongTaskProgress(String type, int percent) {
            if (!LongTaskService.TYPE_DSL.equals(type)) return;
            log.i("ui dsl progress " + percent);
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      if (lpd != null && lpd.isShowing())
                        lpd.setPercent(
                            percent, mCoolReader.getString(R.string.dic_index_create));
                    });
          }

          @Override
          public void onLongTaskFinished(
              String type, boolean cancelled, long cnt, String result, String error) {
            if (!LongTaskService.TYPE_DSL.equals(type)) return;
            LongTaskService.removeListener(this);
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      if (lpd != null && lpd.isShowing()) lpd.dismiss();
                      if (cancelled) {
                        mActivity.showToast(mActivity.getString(R.string.cancelled_op));
                        return;
                      }
                      if (error != null) {
                        sButtons.add(
                            0,
                            "*"
                                + mActivity.getString(R.string.unhandled_error)
                                + ": "
                                + error);
                        SomeButtonsToolbarDlg.showDialog(
                            mCoolReader,
                            btnConvert,
                            0,
                            true,
                            "",
                            sButtons,
                            null,
                            (o22, btnPressed) -> {});
                        mActivity.showToast(mActivity.getString(R.string.unhandled_error));
                        File dicIdxFile = new File(lDicPath + "/" + lDicName + ".idx");
                        if (dicIdxFile.exists()) dicIdxFile.delete();
                      } else {
                        btnConvert.setText(R.string.converted_dic);
                        sButtons.add(0, "*" + mActivity.getString(R.string.success_ext));
                        SomeButtonsToolbarDlg.showDialog(
                            mCoolReader,
                            btnConvert,
                            0,
                            true,
                            "",
                            sButtons,
                            null,
                            (o22, btnPressed) -> {});
                        btnConvert.setPaintFlags(
                            btnConvert.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
                      }
                      sdi.fillMarks();
                      mDics = fillOfflineDics();
                      mList = new DictList(mActivity, false);
                    });
          }
        };
    LongTaskService.addListener(listener);
    LongTaskService.startDslConvert(mActivity, lDicPath, lDicName);
  }

  private void convertDicInternal(OfflineDicInfo sdi, Button btnConvert, boolean tempCreated) {
    final String dicPath = sdi.dicPath;
    final String dicName = sdi.dicNameWOExt;
    final ArrayList<String> sButtons = new ArrayList<>();
    sButtons.add(mActivity.getString(R.string.ok));
    final LongTaskDialog pd =
        LongTaskDialog.show(
            mCoolReader,
            mCoolReader.getString(R.string.dic_converting),
            mCoolReader.getString(R.string.dic_converting),
            () -> LongTaskService.cancel(mActivity));
    LongTaskService.Listener listener =
        new LongTaskService.Listener() {
          @Override
          public void onLongTaskProgress(String type, int percent) {
            if (!LongTaskService.TYPE_DICT.equals(type)) return;
            log.i("ui dict progress " + percent);
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      if (pd != null && pd.isShowing())
                        pd.setPercent(
                            percent, mCoolReader.getString(R.string.dic_converting));
                    });
          }

          @Override
          public void onLongTaskFinished(
              String type, boolean cancelled, long cnt, String result, String error) {
            if (!LongTaskService.TYPE_DICT.equals(type)) return;
            LongTaskService.removeListener(this);
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      if (pd != null && pd.isShowing()) pd.dismiss();
                      if (cancelled) {
                        mActivity.showToast(mActivity.getString(R.string.cancelled_op));
                        return;
                      }
                      if (error != null) {
                        mActivity.showToast(mActivity.getString(R.string.unhandled_error) + ": " + error);
                        return;
                      }
                      String resS = result == null ? "" : result;
                      if ("".equals(resS)) {
                        mActivity.showToast(mActivity.getString(R.string.success_ext));
                        btnConvert.setText(R.string.converted_dic);
                        sButtons.add(0, "*" + mActivity.getString(R.string.success_ext));
                        btnConvert.setPaintFlags(
                            btnConvert.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
                        SomeButtonsToolbarDlg.showDialog(
                            mCoolReader,
                            btnConvert,
                            0,
                            true,
                            "",
                            sButtons,
                            null,
                            (o22, btnPressed) -> {});
                      } else if ("[dic_not_exists]".equals(resS)) {
                        mActivity.showToast(mActivity.getString(R.string.dict_not_exists));
                        sButtons.add(0, "*" + mActivity.getString(R.string.dict_not_exists));
                        btnConvert.setPaintFlags(
                            btnConvert.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
                        SomeButtonsToolbarDlg.showDialog(
                            mCoolReader,
                            btnConvert,
                            0,
                            true,
                            "",
                            sButtons,
                            null,
                            (o22, btnPressed) -> {});
                      } else if ("[incomplete]".equals(resS)) {
                        mActivity.showToast(mActivity.getString(R.string.conversion_incomplete));
                        sButtons.add(0, "*" + mActivity.getString(R.string.conversion_incomplete));
                        btnConvert.setPaintFlags(
                            btnConvert.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
                        SomeButtonsToolbarDlg.showDialog(
                            mCoolReader,
                            btnConvert,
                            0,
                            true,
                            "",
                            sButtons,
                            null,
                            (o22, btnPressed) -> {});
                      } else {
                        mActivity.showToast(mActivity.getString(R.string.error) + ": " + resS);
                        sButtons.add(0, "*" + mActivity.getString(R.string.error) + ": " + resS);
                        btnConvert.setPaintFlags(
                            btnConvert.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
                        SomeButtonsToolbarDlg.showDialog(
                            mCoolReader,
                            btnConvert,
                            0,
                            true,
                            "",
                            sButtons,
                            null,
                            (o22, btnPressed) -> {});
                      }
                      sdi.fillMarks();
                      mDics = fillOfflineDics();
                      mList = new DictList(mActivity, false);
                    });
          }
        };
    LongTaskService.addListener(listener);
    LongTaskService.startDictConvert(mActivity, dicPath, dicName);
  }

  private static final int BUF_LEN = 5000;

  public static String doUnzip(OfflineDicInfo odi) {
    return doUnzip(odi, null);
  }

  public static String doUnzip(OfflineDicInfo odi, Scanner.ScanControl control) {
    try {
      File dzFile = null;
      String ext = ".dict";
      if (odi.dictDzExists) dzFile = new File(odi.dicPath + "/" + odi.dicNameWOExt + ".dict.dz");
      if (odi.dslDzExists) {
        dzFile = new File(odi.dicPath + "/" + odi.dicNameWOExt + ".dsl.dz");
        ext = ".dsl";
      }
      try (DictZipInputStream din =
              new DictZipInputStream(
                  new RandomAccessInputStream(new RandomAccessFile(dzFile, "r")));
          OutputStream unzipOut =
              new RandomAccessOutputStream(odi.dicPath + "/" + odi.dicNameWOExt + ext, "rw")) {
        byte[] buf = new byte[BUF_LEN];
        din.seek(0);
        int len;
        while ((len = din.read(buf, 0, BUF_LEN)) > 0) {
          if (control != null && control.isStopped()) return "cancelled";
          unzipOut.write(buf, 0, len);
        }
      }
      if (odi.abrvExists) {
        dzFile = new File(odi.dicPath + "/" + odi.dicNameWOExt + "_abrv.dsl.dz");
        if (dzFile.exists()) {
          try (DictZipInputStream din =
                  new DictZipInputStream(
                      new RandomAccessInputStream(new RandomAccessFile(dzFile, "r")));
              OutputStream unzipOut =
                  new RandomAccessOutputStream(
                      odi.dicPath + "/" + odi.dicNameWOExt + "_abrv" + ext, "rw")) {
            byte[] buf = new byte[BUF_LEN];
            din.seek(0);
            int len;
            while ((len = din.read(buf, 0, BUF_LEN)) > 0) {
              if (control != null && control.isStopped()) return "cancelled";
              unzipOut.write(buf, 0, len);
            }
          }
        }
      }
    } catch (Exception e) {
      return e.getMessage();
    }
    return "";
  }

  private static String slobVolumePrefix(String name) {
    if (StrUtils.isEmptyStr(name)) return "";
    String base = name.toLowerCase(Locale.ROOT);
    Matcher m =
        Pattern.compile(
                "^(.*?)(?:[._\\- ]?(?:vol|volume|part|tom|tome|disk|book)[._\\- ]?0*(\\d+))$")
            .matcher(base);
    if (!m.matches()) return "";
    String prefix = m.group(1).trim();
    return prefix.isEmpty() ? "" : prefix;
  }

  private static int slobVolumeNumber(String name) {
    Matcher m = Pattern.compile("(?:vol|volume|part|tom|tome|disk|book)[._\\- ]?0*(\\d+)$")
        .matcher(StrUtils.getNonEmptyStr(name, true).toLowerCase(Locale.ROOT));
    if (m.find()) {
      try {
        return Integer.parseInt(m.group(1));
      } catch (Exception ignored) {
      }
    }
    return 0;
  }

  /**
   * Group SLOB volumes only when identity is unambiguous: same SLOB uri, same label/source and
   * the same release prefix in the file name (foo-vol-01, foo-vol-02). Anything uncertain stays
   * a separate dictionary.
   */
  public static ArrayList<OfflineDicInfo> groupSlobVolumes(ArrayList<OfflineDicInfo> dics) {
    LinkedHashMap<String, ArrayList<OfflineDicInfo>> groups = new LinkedHashMap<>();
    ArrayList<OfflineDicInfo> singles = new ArrayList<>();
    for (OfflineDicInfo odi : dics) {
      if (!odi.slobExists) {
        singles.add(odi);
        continue;
      }
      String prefix = slobVolumePrefix(odi.dicNameWOExt);
      String uri = StrUtils.getNonEmptyStr(odi.slobUri, true);
      String label = StrUtils.getNonEmptyStr(odi.slobLabel, true);
      if (prefix.isEmpty()) {
        singles.add(odi);
        continue;
      }
      String key = prefix + "\u0000" + StrUtils.getNonEmptyStr(label, true) + "\u0000"
          + StrUtils.getNonEmptyStr(uri, true) + "\u0000"
          + StrUtils.getNonEmptyStr(odi.slobSource, true);
      ArrayList<OfflineDicInfo> list = groups.get(key);
      if (list == null) {
        list = new ArrayList<>();
        groups.put(key, list);
      }
      list.add(odi);
    }
    ArrayList<OfflineDicInfo> out = new ArrayList<>(singles);
    for (Map.Entry<String, ArrayList<OfflineDicInfo>> e : groups.entrySet()) {
      ArrayList<OfflineDicInfo> volumes = e.getValue();
      if (volumes.size() < 2) {
        out.addAll(volumes);
        continue;
      }
      volumes.sort((a, b) -> {
        int na = slobVolumeNumber(a.dicNameWOExt);
        int nb = slobVolumeNumber(b.dicNameWOExt);
        if (na != nb) return Integer.compare(na, nb);
        return a.dicNameWOExt.compareTo(b.dicNameWOExt);
      });
      OfflineDicInfo primary = volumes.get(0);
      ArrayList<String> paths = new ArrayList<>();
      int totalWords = 0;
      for (OfflineDicInfo v : volumes) {
        String p = v.getSlobFullPath();
        if (!paths.contains(p)) paths.add(p);
        totalWords += v.wordCount;
      }
      primary.volumePaths = paths;
      if (totalWords > 0) primary.wordCount = totalWords;
      out.add(primary);
    }
    return out;
  }

  public static ArrayList<OfflineDicInfo> fillOfflineDics() {
    ArrayList<OfflineDicInfo> dicsConf = new ArrayList<>();
    ArrayList<String> tDirs1 = Engine.getDataDirsExt(Engine.DataDirType.OfflineDicsDirs, true);
    for (String confDir : tDirs1) {
      String sdicsConf = Utils.readFileToStringOrEmpty(confDir + "/dic_conf.json");
      if (StrUtils.isEmptyStr(sdicsConf)) continue;
      try {
        for (OfflineDicInfo odi :
            StrUtils.stringToArray(sdicsConf, OfflineDicInfo[].class)) {
          boolean found = false;
          for (OfflineDicInfo ex : dicsConf)
            if (ex.dicPath.equals(odi.dicPath)
                && ex.dicNameWOExt.equals(odi.dicNameWOExt)) {
              found = true;
              break;
            }
          if (!found) dicsConf.add(odi);
        }
      } catch (Exception ignored) {
      }
    }
    ArrayList<OfflineDicInfo> dics = new ArrayList<>();
    ArrayList<String> tDirs = Engine.getDataDirsExt(Engine.DataDirType.OfflineDicsDirs, true);
    for (String dir : tDirs) {
      ArrayList<File> files =
          FileUtils.searchFiles(
              new File(dir),
              ".*\\.dict|.*\\.db|.*\\.dict.dz|.*\\.dsl|.*\\.dsl.dz|.*\\.slob|.*\\.mdx");
      for (File f : files) {
        String dicNameWOExt = Utils.getFileNameWOExtension(f);
        String fileExt = Utils.getFileExtension(f);
        if (StrUtils.getNonEmptyStr(fileExt, true).equals("dz")) {
          String fileExt2 = Utils.getFileExtension(dicNameWOExt);
          if (StrUtils.getNonEmptyStr(fileExt2, true).equals("dict")) {
            fileExt = "dict.dz";
            dicNameWOExt = Utils.getFileNameWOExtension(dicNameWOExt);
          }
          if (StrUtils.getNonEmptyStr(fileExt2, true).equals("dsl")) {
            fileExt = "dsl.dz";
            dicNameWOExt = Utils.getFileNameWOExtension(dicNameWOExt);
          }
        }
        String dicPath = f.getParent();
        boolean dictExists = new File(dicPath + "/" + dicNameWOExt + ".dict").exists();
        boolean dictDzExists = new File(dicPath + "/" + dicNameWOExt + ".dict.dz").exists();
        boolean dslExists = new File(dicPath + "/" + dicNameWOExt + ".dsl").exists();
        boolean dslDzExists = new File(dicPath + "/" + dicNameWOExt + ".dsl.dz").exists();
        boolean starDictExists = (dictExists || dictDzExists);
        boolean isStarDictFile =
            starDictExists && (fileExt.equals("dict") || fileExt.equals("dict.dz"));
        boolean onlyDB = fileExt.equals("db") && (!starDictExists);
        boolean isLingvoDSL =
            (dslExists || dslDzExists) && (fileExt.equals("dsl") || fileExt.equals("dsl.dz"));
        boolean isLingvoDSL_abrv = isLingvoDSL && dicNameWOExt.endsWith("_abrv");
        // if this file is not db or it is db, but no src file exists (dict or dictDz)
        if (isStarDictFile || onlyDB) {
          OfflineDicInfo sdi = new OfflineDicInfo();
          sdi.dicNameWOExt = dicNameWOExt;
          sdi.dicName = dicNameWOExt;
          sdi.dicPath = dicPath;
          sdi.fillMarks();
          File ifo = new File(sdi.dicPath + "/" + sdi.dicNameWOExt + ".ifo");
          // Direct StarDict reader works without converting to .db (Onyx dictionaries).
          sdi.dicEnabled =
              sdi.dbExists || ((sdi.dictExists || sdi.dictDzExists) && sdi.idxExists);
          if (sdi.ifoExists) {
            List<String> allLines =
                Arrays.asList(
                    FileUtils.readFileAsStringGuessEncoding(ifo.getAbsolutePath()).split("\n"));
            for (String s : allLines) {
              if (s.indexOf("=") > 0) {
                String s1 = s.substring(0, s.indexOf("="));
                String s2 = s.substring(s.indexOf("=") + 1);
                if (s1.equals("bookname")) sdi.dicName = s2;
                if (s1.equals("date")) sdi.dicDate = StrUtils.parseDate(s2);
                if (s1.equals("description")) sdi.dicDescription = s2;
                if (s1.equals("version")) sdi.dicVersion = s2;
                try {
                  if (s1.equals("wordcount")) sdi.wordCount = Integer.parseInt(s2);
                } catch (Exception e) {
                  sdi.wordCount = 0;
                }
              }
            }
          }
          dics.add(sdi);
        }
        // Lingvo DSL
        if ((isLingvoDSL) && (!isLingvoDSL_abrv)) {
          OfflineDicInfo sdi = new OfflineDicInfo();
          sdi.dicNameWOExt = dicNameWOExt;
          sdi.dicName = dicNameWOExt;
          sdi.dicPath = dicPath;
          sdi.abrvExists = new File(sdi.dicPath + "/" + sdi.dicNameWOExt + "_abrv.dsl").exists();
          sdi.abrvExists =
              sdi.abrvExists
                  || new File(sdi.dicPath + "/" + sdi.dicNameWOExt + "_abrv.dsl.dz").exists();
          sdi.fillMarks();
          File ann = new File(sdi.dicPath + "/" + sdi.dicNameWOExt + ".ann");
          sdi.dicEnabled = sdi.idxExists;
          if (sdi.annExists) {
            List<String> allLines =
                Arrays.asList(
                    FileUtils.readFileAsStringGuessEncoding(ann.getAbsolutePath()).split("\n"));
            for (String s : allLines) {
              if (!StrUtils.isEmptyStr(s)) {
                if (StrUtils.isEmptyStr(sdi.dicDescription)) sdi.dicDescription = s;
                else sdi.dicDescription += "\n" + s;
              }
            }
          }
          dics.add(sdi);
        }
        // MDict (MDX): single file, random-access index.
        if (fileExt.equals("mdx")) {
          OfflineDicInfo sdi = new OfflineDicInfo();
          sdi.dicNameWOExt = dicNameWOExt;
          sdi.dicName = dicNameWOExt;
          sdi.dicPath = dicPath;
          sdi.fillMarks();
          sdi.dicEnabled = sdi.mdxExists;
          if (sdi.mdxExists) sdi.openMdx();
          dics.add(sdi);
        }
        // SLOB (Aard2) dictionary: single file, metadata comes from slob tags.
        if (fileExt.equals("slob")) {
          OfflineDicInfo sdi = new OfflineDicInfo();
          sdi.dicNameWOExt = dicNameWOExt;
          sdi.dicName = dicNameWOExt;
          sdi.dicPath = dicPath;
          sdi.fillMarks();
          sdi.dicEnabled = sdi.slobExists;
          // Do not open (and read indexes of) every SLOB volume on the UI thread.
          // Metadata and file handles are opened lazily by the first search.
          dics.add(sdi);
        }
      }
    }
    dics = groupSlobVolumes(dics);
    ArrayList<OfflineDicInfo> resDics = new ArrayList<>();
    for (OfflineDicInfo odi : dicsConf) {
      for (OfflineDicInfo odi2 : dics) {
        if ((odi.dicPath + "/" + odi.dicNameWOExt).equals(odi2.dicPath + "/" + odi2.dicNameWOExt)) {
          odi2.dicEnabled = odi.dicEnabled;
          // Migration from the pre-direct-reader config: StarDict entries used to be
          // disabled because only .db was supported.
          if ((!odi2.dbExists) && (odi2.dictExists || odi2.dictDzExists) && odi2.idxExists)
            odi2.dicEnabled = true;
          if ((!odi2.dslDzExists) && (!odi2.dslExists)) {
            if ((!odi2.dbExists) && (!odi2.slobExists)) odi2.dicEnabled = false;
          } else {
            if (!odi2.idxExists) odi2.dicEnabled = false;
          }
          odi2.langFrom = odi.langFrom;
          odi2.langTo = odi.langTo;
          odi2.displayFormat = odi.displayFormat;
          resDics.add(odi2);
          break;
        }
      }
    }
    for (OfflineDicInfo odi : dics) {
      boolean found = false;
      for (OfflineDicInfo odi2 : resDics) {
        if ((odi.dicPath + "/" + odi.dicNameWOExt).equals(odi2.dicPath + "/" + odi2.dicNameWOExt)) {
          found = true;
          break;
        }
      }
      if (!found) resDics.add(odi);
    }
    boolean doScan = true;
    while (doScan) {
      doScan = false;
      for (OfflineDicInfo odi : resDics) {
        odi.fillMarks();
        if ((!odi.dbExists)
            && (!odi.dictExists)
            && (!odi.dictDzExists)
            && (!odi.dslExists)
            && (!odi.dslDzExists)
            && (!odi.slobExists)
            && (!odi.mdxExists)) {
          resDics.remove(odi);
          doScan = true;
          break;
        }
      }
    }
    return resDics;
  }

  public OfflineDicsDlg(CoolReader coolReader) {
    super(coolReader, coolReader.getResources().getString(R.string.offline_dics), true, true);
    setCancelable(true);
    this.mCoolReader = coolReader;
    this.mScanControl = new Scanner.ScanControl();
    mDics = fillOfflineDics();
    mInflater = LayoutInflater.from(getContext());
    mDialogView = mInflater.inflate(R.layout.offline_dicts_dialog, null);

    ViewGroup body = mDialogView.findViewById(R.id.dict_list);
    mList = new DictList(mActivity, false);
    body.addView(mList);
    updateEmptyHint();
    mCoolReader.tintViewIcons(mDialogView);
  }

  // When no dictionaries are found, explain to the user where to put them
  private void updateEmptyHint() {
    TextView tvEmpty = mDialogView.findViewById(R.id.dict_list_empty);
    if (tvEmpty == null) return;
    if (!mDics.isEmpty()) {
      tvEmpty.setVisibility(View.GONE);
      return;
    }
    StringBuilder dirs = new StringBuilder();
    for (String dir : Engine.getDataDirsExt(Engine.DataDirType.OfflineDicsDirs, true)) {
      if (dir.endsWith("[not found]")) continue;
      if (dirs.length() > 0) dirs.append("\n");
      dirs.append(dir);
    }
    if (dirs.length() == 0) dirs.append("KnownReader/dics");
    tvEmpty.setText(mActivity.getString(R.string.offline_dics_empty, dirs.toString()));
    tvEmpty.setVisibility(View.VISIBLE);
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setView(mDialogView);
  }


  class DictList extends BaseListView {

    public void refresh() {
      invalidate();
    }

    public ListAdapter adapter;

    public DictList(Context context, boolean shortcutMode) {
      super(context, true);
      setChoiceMode(ListView.CHOICE_MODE_SINGLE);
      setLongClickable(true);
      adapter = new DictListAdapter();
      setAdapter(adapter);
      setOnItemLongClickListener((arg0, arg1, position, arg3) -> true);
    }

    @Override
    public boolean performItemClick(View view, int position, long id) {
      return false;
    }
  }
}
