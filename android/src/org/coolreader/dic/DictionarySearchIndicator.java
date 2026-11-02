package org.coolreader.dic;

import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.HashMap;
import org.coolreader.R;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.utils.Utils;

/**
 * Small "searching in dictionary" plate shown at the bottom of the screen while an online (or slow)
 * dictionary lookup is running.
 *
 * <p>Not shown on e-ink screens to avoid extra refreshes; appears only if the lookup takes longer
 * than a moment, so fast dictionaries do not make it flicker, and is hidden when the result (or an
 * error) arrives.
 */
public class DictionarySearchIndicator {

  private static final Logger log = L.create("ba");

  private static final long SHOW_DELAY = 400;
  private static final long SAFETY_TIMEOUT = 10000;

  private final BaseActivity activity;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private View indicatorView;
  private Runnable showTask;
  private Runnable hideTask;

  public DictionarySearchIndicator(BaseActivity activity) {
    this.activity = activity;
  }

  public void show() {
    if (activity.isEInk) return;
    cancelTasks();
    showTask =
        () -> {
          showTask = null;
          addView();
        };
    handler.postDelayed(showTask, SHOW_DELAY);
    // safety timeout, so the plate never stays on screen forever
    hideTask =
        () -> {
          hideTask = null;
          hide();
        };
    handler.postDelayed(hideTask, SAFETY_TIMEOUT);
  }

  public void hide() {
    cancelTasks();
    if (indicatorView != null) {
      try {
        ViewGroup parent = (ViewGroup) indicatorView.getParent();
        if (parent != null) parent.removeView(indicatorView);
      } catch (Exception e) {
        log.e("hideDicSearchIndicator", e);
      }
      indicatorView = null;
    }
  }

  private void cancelTasks() {
    if (showTask != null) {
      handler.removeCallbacks(showTask);
      showTask = null;
    }
    if (hideTask != null) {
      handler.removeCallbacks(hideTask);
      hideTask = null;
    }
  }

  private void addView() {
    if (indicatorView != null || activity.isFinishing() || activity.isDestroyed()) return;
    try {
      ViewGroup root = activity.findViewById(android.R.id.content);
      if (root == null) return;
      float density = activity.getResources().getDisplayMetrics().density;
      HashMap<Integer, Integer> colors =
          Utils.getThemeColors(activity.asCoolReader(), activity.isEInk);
      android.widget.LinearLayout panel = new android.widget.LinearLayout(activity);
      panel.setOrientation(android.widget.LinearLayout.VERTICAL);
      panel.setBackgroundColor(colors.get(R.attr.colorThemeGray2));
      int lineH = Math.max(1, (int) density);
      View topLine = new View(activity);
      topLine.setBackgroundColor(colors.get(R.attr.colorIcon));
      panel.addView(topLine, new android.widget.LinearLayout.LayoutParams(-1, lineH));
      TextView tv = new TextView(activity);
      tv.setText(R.string.dic_search_in_progress);
      tv.setTextSize(14);
      tv.setTextColor(activity.getTextColor(colors.get(R.attr.colorIcon)));
      int padH = (int) (16 * density);
      int padV = (int) (10 * density);
      tv.setPadding(padH, padV, padH, padV);
      panel.addView(
          tv, new android.widget.LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
      View bottomLine = new View(activity);
      bottomLine.setBackgroundColor(colors.get(R.attr.colorIcon));
      panel.addView(bottomLine, new android.widget.LinearLayout.LayoutParams(-1, lineH));
      FrameLayout.LayoutParams lp =
          new FrameLayout.LayoutParams(
              FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
      lp.gravity = android.view.Gravity.BOTTOM;
      lp.bottomMargin = (int) (72 * density);
      root.addView(panel, lp);
      indicatorView = panel;
    } catch (Exception e) {
      log.e("addDicSearchIndicatorView", e);
    }
  }

}
