package org.coolreader.crengine;

import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import org.coolreader.R;

/** Determinate progress dialog in the app dialog style, with a Cancel button. */
public class LongTaskDialog extends BaseDialog {
  private ProgressBar bar;
  private TextView messageView;
  private String baseMessage = "";
  private final Runnable onCancel;

  private LongTaskDialog(BaseActivity activity, String title, String message, Runnable onCancel) {
    super("LongTaskDialog", activity, title, true, false);
    this.onCancel = onCancel;
    this.baseMessage = message;
    LinearLayout ll = new LinearLayout(activity);
    ll.setOrientation(LinearLayout.VERTICAL);
    int pad = Math.round(16 * activity.getResources().getDisplayMetrics().density);
    ll.setPadding(pad, pad, pad, pad);
    bar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    bar.setIndeterminate(false);
    ll.addView(
        bar,
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    messageView = new TextView(activity);
    messageView.setText(message);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.topMargin = pad / 2;
    ll.addView(messageView, lp);
    setView(ll);
  }

  public static LongTaskDialog show(
      BaseActivity activity, String title, String message, Runnable onCancel) {
    LongTaskDialog d = new LongTaskDialog(activity, title, message, onCancel);
    d.show();
    return d;
  }

  public void setPercent(int percent) {
    setPercent(percent, baseMessage);
  }

  public void setPercent(int percent, String base) {
    if (base != null) baseMessage = base;
    if (bar != null) bar.setProgress(percent);
    if (messageView != null) messageView.setText(baseMessage + " " + percent + "%");
  }

  @Override
  protected void onNegativeButtonClick() {
    if (onCancel != null) onCancel.run();
    dismiss();
  }
}
