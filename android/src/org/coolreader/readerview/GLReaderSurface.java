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
package org.coolreader.readerview;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import android.util.Log;
import android.view.View;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import org.coolreader.CoolReader;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;

/**
 * Experimental OpenGL presentation of the reader page.
 *
 * <p>The page, page-turn animation, dimming and selection overlays are composed by the existing
 * canvas code of {@link ReaderSurface#doDraw(Canvas)} into an offscreen bitmap. That bitmap is
 * uploaded as a GL texture, rendered by an offscreen EGL context and read back into a bitmap which
 * this ordinary View draws in the activity window. This keeps the normal window z-order (toolbar,
 * popups and dialogs stay above the page) and avoids the SurfaceView/TextureView presentation
 * problems completely.
 */
public class GLReaderSurface extends View implements ReaderView.BookView {

  public static final Logger log = L.create("rvgl", Log.VERBOSE);

  private final ReaderView mReaderView;
  private final CoolReader mActivity;
  private final Paint paint = new Paint();

  private volatile Bitmap presentBitmap;
  private Bitmap composeBitmap;
  private Canvas composeCanvas;
  private ReaderSurface composer;
  private final Bitmap[] animBitmaps = new Bitmap[3];
  private final Canvas[] animCanvases = new Canvas[3];
  private int animIndex;
  private int animWidth;
  private int animHeight;
  private boolean composePosted = false;
  private int composeWidth;
  private int composeHeight;

  private RenderThread renderThread;
  private final Object renderLock = new Object();
  private volatile Bitmap requestedBitmap;
  private volatile int requestedSeq;
  private volatile int shownSeq;

  public GLReaderSurface(ReaderView rv, Context context) {
    super(context);
    mReaderView = rv;
    mActivity = rv.getActivity();
    setFocusable(true);
    setFocusableInTouchMode(true);
  }

  // ---- BookView ---------------------------------------------------------------------------

  @Override
  public void draw() {
    scheduleCompose(null);
  }

  @Override
  public void draw(boolean isPartially) {
    scheduleCompose(null);
  }

  @Override
  public void draw(boolean isPartially, boolean isBlack) {
    scheduleCompose(null);
  }

  @Override
  public void invalidate() {
    // Do not recompose here: the system invalidates often (menus, highlights) and recomposing on
    // every invalidate interleaves page frames with animation frames, which made the page flicker.
    super.invalidate();
  }

  @Override
  public void onPause() {}

  @Override
  public void onResume() {
    scheduleCompose(null);
  }

  public void drawCallbackFrame(DrawCanvasCallback callback) {
    scheduleCompose(callback);
  }

  private final Runnable settleRunnable = () -> scheduleCompose(null);

  // ---- composition ------------------------------------------------------------------------

  private void scheduleCompose(DrawCanvasCallback callback) {
    if (composePosted) return;
    composePosted = true;
    post(() -> composeNow(callback));
  }

  private int composeRetries = 0;
  private int blankRetries = 0;
  private int lastDarkCount = -1;
  private String animStartPos;
  private boolean afterAnimation;

  private void composeNow(DrawCanvasCallback callback) {
    composePosted = false;
    // While a page-turn animation is running doDraw() would paint partial animation frames, so keep
    // the current frame and compose the final page once the animation has finished.
    if (callback == null
        && (mReaderView.currentAnimation != null
            || (mReaderView.currentAutoScrollAnimation != null
                && !mReaderView.currentAutoScrollAnimation.mIsSimple))) {
      if (composeRetries++ < 60) postDelayed(() -> scheduleCompose(null), 50);
      return;
    }
    composeRetries = 0;
    int w = getWidth();
    int h = getHeight();
    if (w <= 0 || h <= 0) return;
    if (composeWidth != w || composeHeight != h) {
      composeWidth = w;
      composeHeight = h;
      ensureThread();
    }
    int bgColor = 0xFF000000 | mReaderView.currentBackgroundColor;

    if (callback != null) {
      // Animation frames are drawn by the normal canvas code and shown directly: they are smooth
      // and keep their correct colours, while routing them through the GL readback flickered.
      if (animBitmaps[0] == null || animWidth != w || animHeight != h) {
        // Rotate through three buffers: the view may still be drawing one of the previous frames,
        // and reusing a buffer under it showed as a white flash.
        for (int i = 0; i < animBitmaps.length; i++) {
          animBitmaps[i] = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
          animCanvases[i] = new Canvas(animBitmaps[i]);
        }
        animIndex = 0;
        animWidth = w;
        animHeight = h;
      }
      if (animStartPos == null) animStartPos = currentPos();
      animIndex = (animIndex + 1) % animBitmaps.length;
      Bitmap animBitmap = animBitmaps[animIndex];
      Canvas animCanvas = animCanvases[animIndex];
      animCanvas.setBitmap(animBitmap);
      animCanvas.drawColor(bgColor);
      callback.drawTo(animCanvas);
      int animDark = countDark(animBitmap);
      if (isBlank(animBitmap) || !hasBodyText(animBitmap)
          || animDark < Math.max(15, lastDarkCount / 4)) {
        // The animation occasionally produces an empty frame at the very end; showing it looks like
        // a white flash, so keep the previous frame and let the settle draw the page.
        removeCallbacks(settleRunnable);
        postDelayed(settleRunnable, 120);
        return;
      }
      shownSeq = ++requestedSeq;
      afterAnimation = true;
      lastDarkCount = animDark;
      presentBitmap = animBitmap;
      removeCallbacks(settleRunnable);
      postDelayed(settleRunnable, 350);
      GLReaderSurface.super.invalidate();
      return;
    }

    // Page frame. A fresh bitmap is used every time: the GL thread uploads it asynchronously, and
    // reusing one buffer let the next composition overwrite the texture while it was being read.
    Bitmap frame = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas frameCanvas = new Canvas(frame);
    frameCanvas.drawColor(bgColor);
    if (composer == null) composer = new ReaderSurface(mReaderView, mActivity);
    composer.doDraw(frameCanvas);

    // After a page turn mCurrentPageInfo may still hold the old page; presenting it would make the
    // page blink back before the new page arrives.
    String pos = currentPos();
    if (animStartPos != null && animStartPos.equals(pos)) {
      if (blankRetries++ < 100) postDelayed(() -> scheduleCompose(null), 60);
      return;
    }
    animStartPos = null;
    int dark = countDark(frame);
    if (!hasBodyText(frame) || dark == 0
        || (lastDarkCount > 200 && dark * 5 < lastDarkCount)) {
      // Never show an empty page: keep the current frame and retry. If retries run out, simply
      // wait for the next draw request instead of flashing white.
      if (blankRetries++ < 100) postDelayed(() -> scheduleCompose(null), 60);
      return;
    }
    blankRetries = 0;
    lastDarkCount = dark;
    if (afterAnimation) {
      // After a page turn the animation already ends with the settled page; present the composed
      // page directly instead of waiting for the GL readback.
      afterAnimation = false;
      shownSeq = ++requestedSeq;
      presentBitmap = frame;
      GLReaderSurface.super.invalidate();
      return;
    }
    mReaderView.hideLoadingOverlay();
    requestedBitmap = frame;
    requestedSeq++;
    synchronized (renderLock) {
      renderLock.notifyAll();
    }
  }

  private String currentPos() {
    BitmapInfo info = mReaderView.mCurrentPageInfo;
    if (info == null || info.position == null) return null;
    return info.position.pageNumber + ":" + info.position.y;
  }

  /** Number of sampled dark pixels; used to detect empty or half-painted pages. */
  private static int countDark(Bitmap bmp) {
    if (bmp == null) return 0;
    int w = bmp.getWidth();
    int h = bmp.getHeight();
    int stepX = Math.max(1, w / 24);
    int stepY = Math.max(1, h / 32);
    int count = 0;
    for (int y = stepY / 2; y < h; y += stepY) {
      for (int x = stepX / 2; x < w; x += stepX) {
        int c = bmp.getPixel(x, y);
        if ((((c >> 16) & 0xFF) + ((c >> 8) & 0xFF) + (c & 0xFF)) / 3 < 200) count++;
      }
    }
    return count;
  }

  /** True when the page has some text below the header area (not just paper and a header). */
  private static boolean hasBodyText(Bitmap bmp) {
    if (bmp == null) return false;
    int w = bmp.getWidth();
    int h = bmp.getHeight();
    int y0 = Math.min(h - 2, Math.max(1, h * 12 / 100));
    int y1 = Math.max(y0 + 2, h - h / 20);
    int stepX = Math.max(1, w / 24);
    int stepY = Math.max(1, (y1 - y0) / 32);
    for (int y = y0; y < y1; y += stepY) {
      for (int x = stepX / 2; x < w; x += stepX) {
        int c = bmp.getPixel(x, y);
        if ((((c >> 16) & 0xFF) + ((c >> 8) & 0xFF) + (c & 0xFF)) / 3 < 200) return true;
      }
    }
    return false;
  }

  /** True when the bitmap has no dark pixels at all (an empty/white page). */
  private static boolean isBlank(Bitmap bmp) {
    if (bmp == null) return true;
    int w = bmp.getWidth();
    int h = bmp.getHeight();
    int stepX = Math.max(1, w / 24);
    int stepY = Math.max(1, h / 32);
    for (int y = stepY / 2; y < h; y += stepY) {
      for (int x = stepX / 2; x < w; x += stepX) {
        int c = bmp.getPixel(x, y);
        int r = (c >> 16) & 0xFF;
        int g = (c >> 8) & 0xFF;
        int bl = c & 0xFF;
        if ((r + g + bl) / 3 < 200) return false;
      }
    }
    return true;
  }

  private void ensureThread() {
    if (renderThread == null) {
      renderThread = new RenderThread();
      renderThread.start();
    }
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    // The normal reader surface reports its size through SurfaceHolder callbacks; this View must do
    // it explicitly, otherwise the page is rendered for a stale size and touch/selection mapping is
    // off by a few characters.
    if (w > 0 && h > 0) {
      mReaderView.requestResize(w, h);
      scheduleCompose(null);
    }
  }

  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    Bitmap bmp = presentBitmap;
    if (bmp != null && !bmp.isRecycled()) {
      // Draw 1:1: scaling the page bitmap to the view would shift text relative to touch
      // coordinates (and therefore to the selection rectangles).
      canvas.drawBitmap(bmp, 0, 0, paint);
    } else {
      // Never leave the window background (white) visible through the reader area.
      canvas.drawColor(0xFF000000 | mReaderView.currentBackgroundColor);
    }
  }

  // ---- offscreen GL renderer --------------------------------------------------------------

  private class RenderThread extends Thread {
    private volatile boolean running = true;
    private EGLDisplay display = EGL14.EGL_NO_DISPLAY;
    private EGLContext context = EGL14.EGL_NO_CONTEXT;
    private EGLSurface surface = EGL14.EGL_NO_SURFACE;
    private int width;
    private int height;
    private int program;
    private int aPosition;
    private int aTexCoord;
    private int uTexture;
    private int uColor;
    private int textureId;
    private ByteBuffer pixels;
    private FloatBuffer quad;
    private FloatBuffer texCoords;

    RenderThread() {
      super("rvgl-render");
    }

    @Override
    public void run() {
      try {
        while (running) {
          Bitmap input;
          int seq;
          synchronized (renderLock) {
            input = requestedBitmap;
            seq = requestedSeq;
            requestedBitmap = null;
            if (input == null) {
              renderLock.wait(500);
              continue;
            }
          }
          if (input.isRecycled()) continue;
          int w = input.getWidth();
          int h = input.getHeight();
          if (surface == EGL14.EGL_NO_SURFACE || width != w || height != h) {
            if (!init(w, h)) continue;
          }
          if (!ensureCurrent()) continue;
          Bitmap out = render(input);
          if (out != null) {
            final Bitmap result = out;
            final int frameSeq = seq;
            post(
                () -> {
                  if (frameSeq < shownSeq) return; // a newer frame is already on screen
                  if (!hasBodyText(result) || countDark(result) == 0) {
                    // Corrupt/empty readback (for example from a lost GL context): keep the page
                    // that is already on screen instead of flashing a white frame.
                    return;
                  }
                  shownSeq = frameSeq;
                  presentBitmap = result;
                  GLReaderSurface.super.invalidate();
                });
          }
        }
      } catch (Exception t) {
        log.e("GL render thread failed", t);
      } finally {
        cleanup();
      }
    }

    private boolean init(int w, int h) {
      cleanup();
      display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
      if (display == EGL14.EGL_NO_DISPLAY) return false;
      int[] ver = new int[2];
      if (!EGL14.eglInitialize(display, ver, 0, ver, 1)) return false;
      int[] attribs = {
        EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8,
        EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
        EGL14.EGL_NONE
      };
      EGLConfig[] cfg = new EGLConfig[1];
      int[] n = new int[1];
      if (!EGL14.eglChooseConfig(display, attribs, 0, cfg, 0, 1, n, 0) || n[0] == 0) return false;
      int[] ctxAttr = {EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE};
      context = EGL14.eglCreateContext(display, cfg[0], EGL14.EGL_NO_CONTEXT, ctxAttr, 0);
      if (context == EGL14.EGL_NO_CONTEXT) return false;
      int[] surfAttr = {EGL14.EGL_WIDTH, w, EGL14.EGL_HEIGHT, h, EGL14.EGL_NONE};
      surface = EGL14.eglCreatePbufferSurface(display, cfg[0], surfAttr, 0);
      if (surface == EGL14.EGL_NO_SURFACE) return false;
      if (!EGL14.eglMakeCurrent(display, surface, surface, context)) return false;
      width = w;
      height = h;
      initGL();
      log.i("GL pbuffer ready " + w + "x" + h);
      return true;
    }

    private boolean ensureCurrent() {
      if (display == EGL14.EGL_NO_DISPLAY) return false;
      return EGL14.eglMakeCurrent(display, surface, surface, context);
    }

    private void cleanup() {
      if (display != EGL14.EGL_NO_DISPLAY) {
        EGL14.eglMakeCurrent(
            display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
        if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface);
        if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context);
        EGL14.eglTerminate(display);
      }
      display = EGL14.EGL_NO_DISPLAY;
      context = EGL14.EGL_NO_CONTEXT;
      surface = EGL14.EGL_NO_SURFACE;
      program = 0;
      textureId = 0;
    }

    private int loadShader(int type, String source) {
      int shader = GLES20.glCreateShader(type);
      GLES20.glShaderSource(shader, source);
      GLES20.glCompileShader(shader);
      int[] ok = new int[1];
      GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, ok, 0);
      if (ok[0] == 0) {
        log.e("shader compile failed: " + GLES20.glGetShaderInfoLog(shader));
        GLES20.glDeleteShader(shader);
        return 0;
      }
      return shader;
    }

    private void initGL() {
      String vertex =
          "attribute vec4 aPosition;\n"
              + "attribute vec2 aTexCoord;\n"
              + "varying vec2 vTexCoord;\n"
              + "void main() {\n"
              + "  gl_Position = aPosition;\n"
              + "  vTexCoord = aTexCoord;\n"
              + "}\n";
      String fragment =
          "precision mediump float;\n"
              + "varying vec2 vTexCoord;\n"
              + "uniform sampler2D uTexture;\n"
              + "uniform vec4 uColor;\n"
              + "void main() {\n"
              + "  gl_FragColor = uColor * texture2D(uTexture, vTexCoord);\n"
              + "}\n";
      int vs = loadShader(GLES20.GL_VERTEX_SHADER, vertex);
      int fs = loadShader(GLES20.GL_FRAGMENT_SHADER, fragment);
      program = GLES20.glCreateProgram();
      GLES20.glAttachShader(program, vs);
      GLES20.glAttachShader(program, fs);
      GLES20.glLinkProgram(program);
      aPosition = GLES20.glGetAttribLocation(program, "aPosition");
      aTexCoord = GLES20.glGetAttribLocation(program, "aTexCoord");
      uTexture = GLES20.glGetUniformLocation(program, "uTexture");
      uColor = GLES20.glGetUniformLocation(program, "uColor");
      int[] textures = new int[1];
      GLES20.glGenTextures(1, textures, 0);
      textureId = textures[0];
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId);
      // 1:1 pixel mapping: linear filtering shifted the page by half a texel and softened the text.
      GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST);
      GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST);
      GLES20.glTexParameteri(
          GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
      GLES20.glTexParameteri(
          GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
      quad =
          ByteBuffer.allocateDirect(4 * 2 * 4)
              .order(ByteOrder.nativeOrder())
              .asFloatBuffer()
              .put(new float[] {-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f});
      quad.position(0);
      // Flip vertically so the bottom-up FBO readback gives an upright bitmap.
      texCoords =
          ByteBuffer.allocateDirect(4 * 2 * 4)
              .order(ByteOrder.nativeOrder())
              .asFloatBuffer()
              .put(new float[] {0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f});
      texCoords.position(0);
      pixels = ByteBuffer.allocateDirect(width * height * 4);
    }

    private Bitmap render(Bitmap input) {
      GLES20.glViewport(0, 0, width, height);
      GLES20.glClearColor(1f, 1f, 1f, 1f);
      GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
      int tex = textureId;
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
      GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, input, 0);
      // Premultiplied source: composite the (possibly partially transparent) animation frame over
      // the white cleared background instead of showing transparent pixels as black.
      GLES20.glEnable(GLES20.GL_BLEND);
      GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA);
      GLES20.glUseProgram(program);
      GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
      GLES20.glUniform1i(uTexture, 0);
      GLES20.glUniform4f(uColor, 1f, 1f, 1f, 1f);
      GLES20.glEnableVertexAttribArray(aPosition);
      GLES20.glVertexAttribPointer(aPosition, 2, GLES20.GL_FLOAT, false, 0, quad);
      GLES20.glEnableVertexAttribArray(aTexCoord);
      GLES20.glVertexAttribPointer(aTexCoord, 2, GLES20.GL_FLOAT, false, 0, texCoords);
      GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
      GLES20.glDisableVertexAttribArray(aPosition);
      GLES20.glDisableVertexAttribArray(aTexCoord);
      pixels.position(0);
      GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixels);
      pixels.position(0);
      Bitmap out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
      out.copyPixelsFromBuffer(pixels);
      return out;
    }
  }
}
