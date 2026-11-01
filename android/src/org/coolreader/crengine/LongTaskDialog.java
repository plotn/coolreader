package org.coolreader.crengine;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import org.coolreader.R;

/** Simple determinate progress dialog with an explicit Cancel button. */
public class LongTaskDialog extends AlertDialog {
  private ProgressBar bar;
  private TextView messageView;
  private String baseMessage = "";

  public LongTaskDialog(Context context) {
    super(context);
  }

  public static LongTaskDialog show(
      Context context, String title, String message, final Runnable onCancel) {
    LongTaskDialog d = new LongTaskDialog(context);
    d.setTitle(title);
    d.baseMessage = message;
    LinearLayout ll = new LinearLayout(context);
    ll.setOrientation(LinearLayout.VERTICAL);
    int pad = Math.round(16 * context.getResources().getDisplayMetrics().density);
    ll.setPadding(pad, pad, pad, pad);
    d.bar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
    d.bar.setMax(100);
    d.bar.setIndeterminate(false);
    ll.addView(
        d.bar,
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    d.messageView = new TextView(context);
    d.messageView.setText(message);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.topMargin = pad / 2;
    ll.addView(d.messageView, lp);
    d.setView(ll);
    d.setCancelable(true);
    d.setButton(
        DialogInterface.BUTTON_NEGATIVE,
        context.getString(R.string.dlg_button_cancel),
        (dialog, which) -> {
          if (onCancel != null) onCancel.run();
        });
    d.show();
    return d;
  }

  public void setPercent(int percent) {
    setPercent(percent, baseMessage);
  }

  public void setPercent(int percent, String base) {
    if (base != null) baseMessage = base;
    if (bar != null) {
      bar.setIndeterminate(false);
      bar.setProgress(percent);
    }
    if (messageView != null) messageView.setText(baseMessage + " " + percent + "%");
  }
}
