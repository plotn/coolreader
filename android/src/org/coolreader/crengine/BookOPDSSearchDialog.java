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

import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.utils.StrUtils;

public class BookOPDSSearchDialog extends BaseDialog {

  public static final Logger log = L.create("bosd");

  private final CoolReader mCoolReader;
  private final LayoutInflater mInflater;
  final EditText termsEdit;
  private FileInfo fInfo;
  public final BookSearchDialog.SearchCallback callback;

  public BookOPDSSearchDialog(
      CoolReader activity, String sText, FileInfo fi, BookSearchDialog.SearchCallback callback) {
    super(activity, activity.getString(R.string.dlg_book_search), true, false);
    mCoolReader = activity;
    fInfo = fi;
    setTitle(mCoolReader.getString(R.string.dlg_book_search));
    this.callback = callback;
    mInflater = LayoutInflater.from(getContext());
    View view = mInflater.inflate(R.layout.book_opds_search_dialog, null);
    termsEdit = (EditText) view.findViewById(R.id.search_text_terms);
    if (!StrUtils.isEmptyStr(sText)) termsEdit.setText(sText);
    setView(view);
  }

  @Override
  protected void onPositiveButtonClick() {
    super.onPositiveButtonClick();
    FileInfo fi2 = new FileInfo(fInfo);
    String encoded = "";
    try {
      encoded =
          URLEncoder.encode(StrUtils.getNonEmptyStr(termsEdit.getText().toString(), true), "UTF-8");
    } catch (UnsupportedEncodingException e) {
      log.e("Failed to urlencode: " + termsEdit.getText().toString() + " : " + e.toString());
    }
    if (fi2.pathname.contains("{searchTerms}"))
      fi2.pathname = fi2.pathname.replace("{searchTerms}", encoded);
    else fi2.pathname = fi2.pathname + encoded;
    fi2.setFilename(
        mActivity.getString(R.string.dlg_book_search)
            + ": "
            + StrUtils.getNonEmptyStr(termsEdit.getText().toString(), true));
    FileInfo[] arrFi = {fi2};
    callback.done(arrFi);
  }

  @Override
  protected void onNegativeButtonClick() {
    super.onNegativeButtonClick();
    callback.done(null);
  }
}
