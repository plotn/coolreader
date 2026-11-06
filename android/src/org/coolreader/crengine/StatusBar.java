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

import android.util.TypedValue;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.utils.Utils;

public class StatusBar extends LinearLayout implements Settings {
  private CoolReader activity;
  private LinearLayout content;
  private TextView lblTitle;
  private TextView lblPosition;
  private PositionIndicator indicator;
  private int textSize = 14;
  private int color = 0;
  private boolean showBookAuthor;
  private boolean showBookTitle;
  private boolean showBattery;
  private boolean showTime;
  private int showBattery2;
  private int showTime2;
  private boolean showPageNumber;
  private boolean showPosPercent;
  private boolean fullscreen;
  private boolean nightMode;

  FileInfo book;
  Bookmark position;
  PositionProperties props;

  public void updateFullscreen(boolean fullscreen) {
    if (this.fullscreen == fullscreen) return;
    this.fullscreen = fullscreen;
    requestLayout();
  }

  public boolean updateSettings(Properties props) {
    int newTextSize = props.getInt(Settings.PROP_STATUS_FONT_SIZE, 16);
    boolean needRelayout = (textSize != newTextSize);
    this.textSize = newTextSize;
    showBookTitle = props.getBool(PROP_SHOW_TITLE, true);
    boolean flg = props.getBool(PROP_APP_FULLSCREEN, false);
    showBattery2 = props.getInt(PROP_SHOW_BATTERY_2, 0);
    showTime2 = props.getInt(PROP_SHOW_TIME_2, 0);
    showBattery = (showBattery2 == 1) || (flg && (showBattery2 == 0));
    showTime = (showTime2 == 1) || (flg && (showTime2 == 0));
    showPageNumber = props.getBool(PROP_SHOW_PAGE_NUMBER, true);
    showPosPercent = props.getBool(PROP_SHOW_POS_PERCENT, true);
    nightMode = props.getBool(PROP_NIGHT_MODE, false);
    this.color = props.getColor(Settings.PROP_STATUS_FONT_COLOR, 0);
    lblTitle.setTextColor(0xFF000000 | color);
    lblPosition.setTextColor(0xFF000000 | color);
    indicator.setColor(this.color);
    lblTitle.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
    lblPosition.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
    if (needRelayout) {
      CoolReader.log.d("changing status bar layout");
      lblPosition.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
      lblTitle.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
      content.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
      content.forceLayout();
      forceLayout();
      //				content.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
      //				measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
      //				content.forceLayout();
      //				requestLayout();
      //				removeAllViews();
      //				addView(content);
      //				addView(indicator);
    }
    invalidate();
    return needRelayout;
  }

  public StatusBar(CoolReader context) {
    super(context);
    this.activity = context;
    setOrientation(VERTICAL);

    this.color = context.settings().getColor(Settings.PROP_STATUS_FONT_COLOR, 0);

    LayoutInflater inflater = LayoutInflater.from(activity);
    content = (LinearLayout) inflater.inflate(R.layout.reader_status_bar, null);
    lblTitle = (TextView) content.findViewById(R.id.title);
    lblPosition = (TextView) content.findViewById(R.id.position);

    lblTitle.setText("Cool Reader " + activity.getVersion());
    lblTitle.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
    lblTitle.setTextColor(0xFF000000 | color);

    lblPosition.setText("");
    lblPosition.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
    lblPosition.setTextColor(0xFF000000 | color);

    addView(content);
    indicator = new PositionIndicator(activity);
    addView(indicator);
    // content.addView(indicator);
    onThemeChanged(context.getCurrentTheme());
    updateSettings(context.settings());
  }

  public void onThemeChanged(InterfaceTheme theme) {
    //			//color = nightMode ? 0x606060 : theme.getStatusTextColor();
    //			lblTitle.setTextColor(0xFF000000 | color);
    //			lblPosition.setTextColor(0xFF000000 | color);
    ////			if (DeviceInfo.EINK_SCREEN)
    ////				setBackgroundColor(0xFFFFFFFF);
    ////			else if (nightMode)
    ////				setBackgroundColor(0xFF000000);
    ////			else
    ////				setBackgroundResource(theme.getReaderStatusBackground());
    //			indicator.setColor(color);
    //			if (isShown())
    //				invalidate();
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    content.measure(widthMeasureSpec, heightMeasureSpec);
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
  }

  private static boolean empty(String s) {
    return s == null || s.length() == 0;
  }

  private static void append(StringBuilder buf, String text, String delimiter) {
    if (!Utils.empty(text)) {
      if (buf.length() != 0 && !empty(delimiter)) {
        buf.append(delimiter);
      }
      buf.append(text);
    }
  }

  public void updateCurrentPositionStatus(
      FileInfo book, Bookmark position, PositionProperties props) {
    this.book = book != null ? new FileInfo(book) : null;
    this.position = position != null ? new Bookmark(position) : null;
    this.props = props != null ? new PositionProperties(props) : null;
    updateViews();
  }

  private void updateViews() {
    StringBuilder title = new StringBuilder();
    StringBuilder pos = new StringBuilder();
    if (book != null) {
      String authors = Utils.formatAuthorsNormalNames(book.getAuthors());
      append(title, book.title, null);
      append(title, authors, " - ");
      if (title.length() == 0) append(title, book.getFileNameToDisplay(), null);
      if (props != null) {
        if (showPageNumber) append(pos, (props.pageNumber + 1) + "/" + props.pageCount, " ");
        if (showPosPercent) {
          String percent = props.getPercent() > 0 ? Utils.formatPercent(props.getPercent()) : "0%";
          append(pos, percent, " ");
        }
      }
      //				if (position != null) {
      //					if (showPosPercent) {
      //						String percent = position.getPercent() > 0 ?
      // Utils.formatPercent(position.getPercent()) : "0%";
      //						append(pos, percent, " ");
      //					}
      //				}
    }
    if ((showTime2 == 1) || ((showTime2 == 0) && fullscreen)) {
      append(pos, Utils.formatTime(activity, System.currentTimeMillis()), " ");
    }
    if ((showBattery2 == 1) || ((showBattery2 == 0) && fullscreen)) {
      int batteryLevel =
          activity.getReaderView() != null ? activity.getReaderView().getBatteryChargeLevel() : 0;
      append(pos, "[" + (batteryLevel < 10 ? "0" : "") + batteryLevel + "%]", " ");
    }
    // In page header/footer modes this view is GONE: changing its texts still triggers a full
    // window layout, and on e-ink that adds a second full-screen refresh after every page turn.
    if (!isShown()) return;
    boolean updated = false;
    if (!lblPosition.getText().equals(pos)) {
      this.lblPosition.setText(pos);
      updated = true;
    }
    if (!lblTitle.getText().equals(title)) {
      this.lblTitle.setText(title);
      updated = true;
    }
    if (position != null) indicator.setPosition(position.getPercent());
    else indicator.setPosition(0);
    if (updated && isShown()) {
      CoolReader.log.d("changing status bar layout");
      measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
      forceLayout();
    }
  }
}
