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

import android.annotation.TargetApi;
import android.content.Context;
import android.content.res.TypedArray;
import android.os.Build;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import org.coolreader.R;

public class MaxHeightLinearLayout extends LinearLayout {

  private int maxHeight;

  public int getMaxHeight() {
    return maxHeight;
  }

  public void setMaxHeight(int h) {
    maxHeight = h;
  }

  private final int defaultHeight = 200;

  public MaxHeightLinearLayout(Context context) {
    super(context);
  }

  public MaxHeightLinearLayout(Context context, AttributeSet attrs) {
    super(context, attrs);
    if (!isInEditMode()) {
      init(context, attrs);
    }
  }

  public MaxHeightLinearLayout(Context context, AttributeSet attrs, int defStyleAttr) {
    super(context, attrs, defStyleAttr);
    if (!isInEditMode()) {
      init(context, attrs);
    }
  }

  @TargetApi(Build.VERSION_CODES.LOLLIPOP)
  public MaxHeightLinearLayout(
      Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
    super(context, attrs, defStyleAttr, defStyleRes);
    if (!isInEditMode()) {
      init(context, attrs);
    }
  }

  private void init(Context context, AttributeSet attrs) {
    if (attrs != null) {
      TypedArray styledAttrs =
          context.obtainStyledAttributes(attrs, R.styleable.MaxHeightScrollView);
      // 200 is a default value
      maxHeight =
          styledAttrs.getDimensionPixelSize(
              R.styleable.MaxHeightScrollView_maxHeight, defaultHeight);

      styledAttrs.recycle();
    }
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    heightMeasureSpec = MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST);
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
  }
}
