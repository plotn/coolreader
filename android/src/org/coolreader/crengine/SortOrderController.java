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
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.options.ListOption;
import org.coolreader.readerview.ReaderView;

/**
 * Book sort-order selection dialog for the file browser.
 *
 * <p>Phase F4 of the refactoring; FileBrowser keeps a thin delegate.
 */
public class SortOrderController {

  private static final Logger log = L.create("cr");

  private final FileBrowser fb;
  private final CoolReader mActivity;
  private final LayoutInflater mInflater;

  public SortOrderController(FileBrowser fb) {
    this.fb = fb;
    this.mActivity = fb.mActivity;
    this.mInflater = fb.mInflater;
  }

  public void showSortOrderMenu() {
    final Properties properties = new Properties();
    properties.setProperty(
        ReaderView.PROP_APP_BOOK_SORT_ORDER,
        mActivity.settings().getProperty(ReaderView.PROP_APP_BOOK_SORT_ORDER));
    final String oldValue = properties.getProperty(ReaderView.PROP_APP_BOOK_SORT_ORDER);
    int[] optionLabels = {
      FileInfo.SortOrder.FILENAME.resourceId,
      FileInfo.SortOrder.FILENAME_DESC.resourceId,
      FileInfo.SortOrder.AUTHOR_TITLE.resourceId,
      FileInfo.SortOrder.AUTHOR_TITLE_DESC.resourceId,
      FileInfo.SortOrder.TITLE_AUTHOR.resourceId,
      FileInfo.SortOrder.TITLE_AUTHOR_DESC.resourceId,
      FileInfo.SortOrder.SERIES_AUTHOR.resourceId,
      FileInfo.SortOrder.SERIES_AUTHOR_DESC.resourceId,
      FileInfo.SortOrder.TIMESTAMP.resourceId,
      FileInfo.SortOrder.TIMESTAMP_DESC.resourceId,
    };
    String[] optionValues = {
      FileInfo.SortOrder.FILENAME.name(),
      FileInfo.SortOrder.FILENAME_DESC.name(),
      FileInfo.SortOrder.AUTHOR_TITLE.name(),
      FileInfo.SortOrder.AUTHOR_TITLE_DESC.name(),
      FileInfo.SortOrder.TITLE_AUTHOR.name(),
      FileInfo.SortOrder.TITLE_AUTHOR_DESC.name(),
      FileInfo.SortOrder.SERIES_AUTHOR.name(),
      FileInfo.SortOrder.SERIES_AUTHOR_DESC.name(),
      FileInfo.SortOrder.TIMESTAMP.name(),
      FileInfo.SortOrder.TIMESTAMP_DESC.name(),
    };
    int[] optionAddInfos = {
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
      R.string.option_add_info_empty_text,
    };
    ListOption dlg =
        new ListOption(
                new OptionOwner() {
                  public BaseActivity getActivity() {
                    return mActivity;
                  }

                  public Properties getProperties() {
                    return properties;
                  }

                  public LayoutInflater getInflater() {
                    return mInflater;
                  }
                },
                mActivity.getString(R.string.mi_book_sort_order),
                ReaderView.PROP_APP_BOOK_SORT_ORDER,
                mActivity.getString(R.string.option_add_info_empty_text),
                "")
            .add(optionValues, optionLabels, optionAddInfos);
    dlg.setOnChangeHandler(() -> {
      final String newValue = properties.getProperty(ReaderView.PROP_APP_BOOK_SORT_ORDER);
      if (newValue != null && oldValue != null && !newValue.equals(oldValue)) {
        log.d("New sort order: " + newValue);
        fb.setSortOrder(newValue);
      }
    });
    dlg.onSelect();
  }
}
