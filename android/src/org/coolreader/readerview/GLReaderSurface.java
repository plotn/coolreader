package org.coolreader.readerview;

import android.content.Context;
import android.graphics.Bitmap;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.util.Log;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import org.coolreader.CoolReader;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;

/**
 * Experimental OpenGL presentation of the reader page. The page is still rendered by crengine into
 * a bitmap as usual; this view only uploads that bitmap into a texture and draws it with GLES2.
 *
 * <p>It exists as a first step towards a native GL renderer (cr3gl): it does not change the page
 * pipeline, keeps the existing animations/overlays untouched and is never used on e-ink screens.
 */
public class GLReaderSurface extends GLSurfaceView implements ReaderView.BookView {

  public static final Logger log = L.create("rvgl", Log.VERBOSE);

  private final ReaderView mReaderView;
  private final CoolReader mActivity;
  private RendererImpl mRenderer;
  private volatile boolean textureDirty = true;
  private boolean loadingOverlayHidden = false;

  public GLReaderSurface(ReaderView rv, Context context) {
    super(context);
    mReaderView = rv;
    mActivity = rv.getActivity();
    setEGLContextClientVersion(2);
    mRenderer = new RendererImpl();
    setRenderer(mRenderer);
    setRenderMode(RENDERMODE_WHEN_DIRTY);
  }

  @Override
  public void draw() {
    textureDirty = true;
    requestRender();
  }

  @Override
  public void draw(boolean isPartially) {
    textureDirty = true;
    requestRender();
  }

  @Override
  public void draw(boolean isPartially, boolean isBlack) {
    textureDirty = true;
    requestRender();
  }

  @Override
  public void invalidate() {
    textureDirty = true;
    requestRender();
  }

  @Override
  public void onPause() {
    super.onPause();
  }

  @Override
  public void onResume() {
    super.onResume();
    requestRender();
  }

  private static int loadShader(int type, String source) {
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

  private class RendererImpl implements Renderer {

    private static final String VERTEX_SHADER =
        "attribute vec4 aPosition;\n"
            + "attribute vec2 aTexCoord;\n"
            + "varying vec2 vTexCoord;\n"
            + "void main() {\n"
            + "  gl_Position = aPosition;\n"
            + "  vTexCoord = aTexCoord;\n"
            + "}\n";

    private static final String FRAGMENT_SHADER =
        "precision mediump float;\n"
            + "varying vec2 vTexCoord;\n"
            + "uniform sampler2D uTexture;\n"
            + "uniform vec4 uColor;\n"
            + "void main() {\n"
            + "  vec4 tex = texture2D(uTexture, vTexCoord);\n"
            + "  gl_FragColor = uColor * tex;\n"
            + "}\n";

    private int program;
    private int aPosition;
    private int aTexCoord;
    private int uTexture;
    private int uColor;
    private int textureId;
    private Bitmap lastBitmap;
    private int lastWidth;
    private int lastHeight;

    private FloatBuffer quad;
    private FloatBuffer texCoords;

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
      int vs = loadShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER);
      int fs = loadShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER);
      program = GLES20.glCreateProgram();
      GLES20.glAttachShader(program, vs);
      GLES20.glAttachShader(program, fs);
      GLES20.glLinkProgram(program);
      int[] linked = new int[1];
      GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0);
      if (linked[0] == 0) log.e("program link failed: " + GLES20.glGetProgramInfoLog(program));
      aPosition = GLES20.glGetAttribLocation(program, "aPosition");
      aTexCoord = GLES20.glGetAttribLocation(program, "aTexCoord");
      uTexture = GLES20.glGetUniformLocation(program, "uTexture");
      uColor = GLES20.glGetUniformLocation(program, "uColor");
      int[] textures = new int[1];
      GLES20.glGenTextures(1, textures, 0);
      textureId = textures[0];
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId);
      GLES20.glTexParameteri(
          GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
      GLES20.glTexParameteri(
          GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
      GLES20.glTexParameteri(
          GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
      GLES20.glTexParameteri(
          GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
      quad =
          ByteBuffer.allocateDirect(4 * 2 * 4)
              .order(ByteOrder.nativeOrder())
              .asFloatBuffer()
              .put(
                  new float[] {
                    -1f, -1f,
                    1f, -1f,
                    -1f, 1f,
                    1f, 1f
                  });
      quad.position(0);
      texCoords =
          ByteBuffer.allocateDirect(4 * 2 * 4)
              .order(ByteOrder.nativeOrder())
              .asFloatBuffer()
              .put(
                  new float[] {
                    0f, 1f,
                    1f, 1f,
                    0f, 0f,
                    1f, 0f
                  });
      texCoords.position(0);
      log.i("GL surface created, program=" + program + " aPos=" + aPosition + " aTex=" + aTexCoord
          + " uTex=" + uTexture + " uColor=" + uColor);
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
      GLES20.glViewport(0, 0, width, height);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
      int bg = 0xFF000000 | mReaderView.currentBackgroundColor;
      GLES20.glClearColor(
          ((bg >> 16) & 0xFF) / 255f, ((bg >> 8) & 0xFF) / 255f, (bg & 0xFF) / 255f, 1f);
      GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
      BitmapInfo info = mReaderView.mCurrentPageInfo;
      Bitmap bmp = info != null ? info.bitmap : null;
      if (bmp == null || bmp.isRecycled()) return;
      // The paper-coloured loading overlay is normally hidden by ReaderSurface.doDraw; GL does not
      // call it, so hide it here once there is a page to show. Views may only be touched on the UI
      // thread, and this runs on the GL thread.
      if (!loadingOverlayHidden) {
        loadingOverlayHidden = true;
        post(() -> mReaderView.hideLoadingOverlay());
      }
      if (textureDirty || bmp != lastBitmap || bmp.getWidth() != lastWidth
          || bmp.getHeight() != lastHeight) {
        lastBitmap = bmp;
        lastWidth = bmp.getWidth();
        lastHeight = bmp.getHeight();
        textureDirty = false;
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId);
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0);
        log.d("page texture uploaded " + lastWidth + "x" + lastHeight);
      }
      GLES20.glUseProgram(program);
      GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId);
      GLES20.glUniform1i(uTexture, 0);
      GLES20.glUniform4f(uColor, 1f, 1f, 1f, 1f);
      GLES20.glEnableVertexAttribArray(aPosition);
      GLES20.glVertexAttribPointer(aPosition, 2, GLES20.GL_FLOAT, false, 0, quad);
      GLES20.glEnableVertexAttribArray(aTexCoord);
      GLES20.glVertexAttribPointer(aTexCoord, 2, GLES20.GL_FLOAT, false, 0, texCoords);
      GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
      int err = GLES20.glGetError();
      if (err != 0) log.e("gl error " + err);
      GLES20.glDisableVertexAttribArray(aPosition);
      GLES20.glDisableVertexAttribArray(aTexCoord);
    }
  }
}
