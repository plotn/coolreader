package org.coolreader.layouts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;

/**
 * Fixed-height, line-limited user-dictionary word strip.
 *
 * The view always reserves exactly lineCount lines so the reader page does not jump when the
 * number of matched words changes. The header (words: N) is the first token of the first line;
 * wrapped lines start at the left edge.
 */
public class UserDicWordsView extends View {
  public interface Listener {
    void onWordClick(String fullWord);
    void onHeaderClick();
  }

  private static class Token {
    String full;
    String shown;
    int x, y, w;
    boolean header;
  }

  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final ArrayList<Token> tokens = new ArrayList<>();
  private final ArrayList<Token> hitTokens = new ArrayList<>();
  private String header = "";
  private ArrayList<String> words = new ArrayList<>();
  private ArrayList<Boolean> italics = new ArrayList<>();
  private int lineCount = 2;
  private int textSize = 24;
  private int color = 0xFF000000;
  private int lineHeight;
  private Listener listener;

  public UserDicWordsView(Context context) {
    super(context);
    setClickable(true);
    paint.setStyle(Paint.Style.FILL);
  }

  public void setListener(Listener l) { listener = l; }

  public void setLineCount(int lines) {
    lineCount = Math.max(1, lines);
    updateLineHeight();
    requestLayout();
    invalidate();
  }

  public void setTextSize(int px) {
    textSize = Math.max(8, px);
    updateLineHeight();
    requestLayout();
    invalidate();
  }

  public void setTextColor(int c) { color = c; invalidate(); }

  public void setTypeface(Typeface tf) { paint.setTypeface(tf); invalidate(); }

  private void updateLineHeight() { lineHeight = (int) (textSize * 1.35f) + 4; }

  public void setContent(String header, ArrayList<String> words, ArrayList<Boolean> italics) {
    this.header = header == null ? "" : header;
    this.words = words == null ? new ArrayList<>() : words;
    this.italics = italics == null ? new ArrayList<>() : italics;
    relayoutTokens();
    invalidate();
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    int width = MeasureSpec.getSize(widthMeasureSpec);
    if (lineHeight == 0) updateLineHeight();
    int height = lineHeight * lineCount + getPaddingTop() + getPaddingBottom();
    setMeasuredDimension(width, resolveSize(height, heightMeasureSpec));
    relayoutTokens();
  }

  private static String trim(String s) {
    while (!s.isEmpty()) {
      char c = s.charAt(s.length() - 1);
      if (c == ' ' || c == '\t' || c == '\n' || c == '\r') s = s.substring(0, s.length() - 1);
      else break;
    }
    return s;
  }

  private void relayoutTokens() {
    tokens.clear();
    hitTokens.clear();
    if (getWidth() == 0) return;
    int maxWidth = getWidth() - getPaddingLeft() - getPaddingRight();
    int x = 0;
    int line = 0;
    int y = getPaddingTop();
    if (!header.isEmpty()) {
      Token t = new Token();
      t.header = true;
      t.full = header;
      t.shown = header;
      t.w = (int) Math.ceil(paint.measureText(t.shown));
      t.x = x;
      t.y = y;
      tokens.add(t);
      x += t.w + 10;
    }
    for (int i = 0; i < words.size(); i++) {
      String full = words.get(i);
      if (full == null || full.isEmpty()) continue;
      String shown = full.length() > 40 ? full.substring(0, 40) + "›" : full;
      boolean italic = i < italics.size() && Boolean.TRUE.equals(italics.get(i));
      int w;
      Typeface old = paint.getTypeface();
      if (italic) {
        paint.setTypeface(Typeface.create(old, Typeface.ITALIC));
        shown = shown + "\u200A";
      }
      w = (int) Math.ceil(paint.measureText(shown)) + 6;
      paint.setTypeface(old);
      if (x > 0 && x + w > maxWidth) {
        line++;
        x = 0;
        y += lineHeight;
      }
      if (line >= lineCount) break;
      Token t = new Token();
      t.full = full;
      t.shown = shown;
      t.w = w;
      t.x = x;
      t.y = y;
      tokens.add(t);
      hitTokens.add(t);
      x += w + 8;
    }
  }

  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    paint.setTextSize(textSize);
    paint.setColor(color);
    for (Token t : tokens) {
      Typeface old = paint.getTypeface();
      if (!t.header && t.full != null) {
        int idx = words.indexOf(t.full);
        if (idx >= 0 && idx < italics.size() && Boolean.TRUE.equals(italics.get(idx)))
          paint.setTypeface(Typeface.create(old, Typeface.ITALIC));
      }
      if (t.header) paint.setFakeBoldText(true);
      float baseline = t.y + textSize;
      canvas.drawText(t.shown, t.x + getPaddingLeft(), baseline, paint);
      float w = paint.measureText(t.shown);
      canvas.drawLine(t.x + getPaddingLeft(), t.y + textSize + 2,
          t.x + getPaddingLeft() + w, t.y + textSize + 2, paint);
      paint.setFakeBoldText(false);
      paint.setTypeface(old);
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent event) {
    if (event.getAction() != MotionEvent.ACTION_UP) return true;
    float x = event.getX() - getPaddingLeft();
    float y = event.getY();
    for (Token t : tokens) {
      if (t.header) {
        if (x >= t.x && x <= t.x + t.w && y >= t.y && y <= t.y + lineHeight) {
          if (listener != null) listener.onHeaderClick();
          return true;
        }
      } else if (x >= t.x && x <= t.x + t.w && y >= t.y && y <= t.y + lineHeight) {
        if (listener != null) listener.onWordClick(t.full);
        return true;
      }
    }
    return true;
  }
}
