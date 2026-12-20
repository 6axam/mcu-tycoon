package games.mcutycoon.studio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.ShortArray;
import java.util.ArrayList;
import org.json.JSONException;
import org.json.JSONObject;

/** Drawing and input map for the new independent scene implementations. */
final class ScreenCanvas {
  static final class Target {
    final JSONObject item;
    final float x, y, w, h;
    Target(JSONObject item, float x, float y, float w, float h) {
      this.item = item; this.x = x; this.y = y; this.w = w; this.h = h;
    }
    boolean contains(float xx, float yy) {
      return xx >= x && xx < x + w && yy >= y && yy < y + h;
    }
  }

  final SpriteBatch batch = new SpriteBatch();
  final Texture pixel, mask;
  final Pixmap basePixel, baseMask;
  final NinePatch rounded;
  final BitmapFont face, display;
  final GlyphLayout glyph = new GlyphLayout();
  final Color tint = new Color();
  final ArrayList<Target> targets = new ArrayList<>();
  final EarClippingTriangulator triangles = new EarClippingTriangulator();
  final float[] triangle = new float[20];
  float w, h, scale, scroll, maxScroll;
  private int clips;

  ScreenCanvas() {
    Pixmap dots = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
    dots.setColor(Color.WHITE);
    dots.fill();
    basePixel = dots;
    pixel = new Texture(new PixmapTextureData(dots, dots.getFormat(), false, false, true));
    Pixmap corners = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
    corners.setBlending(Pixmap.Blending.None);
    for (int yy = 0; yy < 64; yy++) {
      for (int xx = 0; xx < 64; xx++) {
        float dx = Math.max(0, Math.abs(xx + .5f - 32) - 9);
        float dy = Math.max(0, Math.abs(yy + .5f - 32) - 9);
        float alpha = Math.max(0, Math.min(1, 23.5f - (float)Math.sqrt(dx*dx + dy*dy)));
        corners.drawPixel(xx, yy, 0xffffff00 | Math.round(alpha * 255));
      }
    }
    baseMask = corners;
    mask = new Texture(new PixmapTextureData(corners, corners.getFormat(), false, false, true));
    mask.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    rounded = new NinePatch(mask, 24, 24, 24, 24);
    face = font("/system/fonts/Roboto-Regular.ttf");
    display = font("/system/fonts/Roboto-Bold.ttf");
  }

  private static BitmapFont font(String path) {
    com.badlogic.gdx.files.FileHandle file = Gdx.files.absolute(path);
    if (!file.exists()) file = Gdx.files.internal("russo.ttf");
    FreeTypeFontGenerator gen = new FreeTypeFontGenerator(file);
    FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
    p.size = 51;
    p.characters = FreeTypeFontGenerator.DEFAULT_CHARS
        + "ЁёЇїЄєІіҐґ₽×−°²³→←↑↓•·…—–«»›‹≈±№✓µΩ✕";
    for (char a = 'А'; a <= 'я'; ++a) p.characters += a;
    p.minFilter = p.magFilter = Texture.TextureFilter.Linear;
    BitmapFont result = gen.generateFont(p);
    gen.dispose();
    result.setUseIntegerPositions(false);
    return result;
  }

  void resize(int width, int height) {
    if (width < 1 || height < 1) return;
    scale = Math.min(width / 920f, height / 540f);
    w = width / scale;
    h = height / scale;
    batch.setProjectionMatrix(new Matrix4().setToOrtho2D(0, 0, w, h));
  }
  void begin() {
    targets.clear();
    batch.begin();
  }
  void end() {
    while (clips > 0) unclip();
    batch.end();
  }
  private void color(int rgba) {
    Color.rgba8888ToColor(tint, rgba);
    batch.setColor(tint);
  }
  void texture(Texture texture, float x, float y, float width, float height) {
    batch.setColor(Color.WHITE);
    batch.draw(texture, x, h - y - height, width, height);
  }
  void rect(float x, float y, float width, float height, int rgba) {
    if (width <= 0 || height <= 0) return;
    color(rgba);
    batch.draw(pixel, x, h - y - height, width, height);
  }
  void round(float x, float y, float width, float height, int rgba) {
    round(x, y, width, height, 13, rgba);
  }
  void round(float x, float y, float width, float height, float radius, int rgba) {
    if (width <= 0 || height <= 0) return;
    float r = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
    if (r < 1) { rect(x, y, width, height, rgba); return; }
    rounded.setLeftWidth(r);
    rounded.setRightWidth(r);
    rounded.setTopHeight(r);
    rounded.setBottomHeight(r);
    color(rgba);
    rounded.draw(batch, x, h - y - height, width, height);
  }
  void line(float x1, float y1, float x2, float y2, float thickness, int rgba) {
    float dx = x2 - x1, dy = y1 - y2;
    float length = (float)Math.sqrt(dx * dx + dy * dy);
    if (length < .01f || thickness <= 0) return;
    color(rgba);
    batch.draw(pixel, x1, h - y1 - thickness / 2, 0, thickness / 2,
        length, thickness, 1, 1, (float)Math.toDegrees(Math.atan2(dy, dx)),
        0, 0, 1, 1, false, false);
  }
  void stroke(float x, float y, float width, float height, int rgba) {
    stroke(x, y, width, height, 13, 1.7f, rgba);
  }
  void stroke(float x, float y, float width, float height, float radius, float weight, int rgba) {
    if (width <= 0 || height <= 0) return;
    float r = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
    float ox = x + r, oy = y;
    for (int corner = 0; corner < 4; corner++) {
      float cx = (corner < 2 ? x + width - r : x + r);
      float cy = (corner == 1 || corner == 2 ? y + height - r : y + r);
      for (int i = 0; i <= 6; i++) {
        double angle = Math.toRadians(-90 + corner * 90 + i * 15);
        float xx = cx + r * (float)Math.cos(angle), yy = cy + r * (float)Math.sin(angle);
        line(ox, oy, xx, yy, weight, rgba);
        ox = xx; oy = yy;
      }
    }
  }
  void poly(float[] xy, int rgba) {
    if (xy == null || xy.length < 6 || xy.length % 2 != 0) return;
    Color.rgba8888ToColor(tint, rgba);
    float packed = tint.toFloatBits();
    ShortArray inds = triangles.computeTriangles(xy);
    for (int i = 0; i + 2 < inds.size; i += 3) {
      for (int v = 0; v < 4; ++v) {
        int src = inds.get(i + Math.min(v, 2)) * 2;
        int dest = v * 5;
        triangle[dest] = xy[src];
        triangle[dest+1] = h - xy[src+1];
        triangle[dest+2] = packed;
        triangle[dest+3] = triangle[dest+4] = .5f;
      }
      batch.draw(pixel, triangle, 0, 20);
    }
  }
  void icon(String key, float x, float y, float size) {
    if (key != null && !key.isEmpty() && size >= 1) IconGlyphs.draw(this,key,x,y,size);
  }
  private void print(String value,float x,float y,float width,float height,float size,int rgba,boolean centered) {
    if (value == null || value.isEmpty() || width <= 0 || height <= 0 || size <= 0) return;
    BitmapFont f = size >= 41 ? display : face;
    Color.rgba8888ToColor(tint, rgba);
    f.setColor(tint);
    f.getData().setScale(size / 51f);
    glyph.setText(f, value);
    if (glyph.width > width) {
      f.getData().setScale(size / 51f * width / glyph.width);
      glyph.setText(f, value);
    }
    f.draw(batch, glyph, x + (centered ? (width - glyph.width) / 2 : 0),
        h - y - (height - glyph.height) / 2);
  }
  void text(String value,float x,float y,float width,float height,float size,int rgba) {
    print(value,x,y,width,height,size,rgba,true);
  }
  void left(String value,float x,float y,float width,float height,float size,int rgba) {
    print(value,x,y,width,height,size,rgba,false);
  }
  void hit(JSONObject item,float x,float y,float width,float height) {
    if (item != null && !item.optString("a").isEmpty() && width > 0 && height > 0)
      targets.add(new Target(item,x,y,width,height));
  }
  void hitClipped(JSONObject item,float x,float y,float width,float height,float top,float bottom) {
    float a = Math.max(y,top), b = Math.min(y + height,bottom);
    if (b > a) hit(item,x,a,width,b-a);
  }
  boolean clip(float x,float y,float width,float height) {
    batch.flush();
    if (!ScissorStack.pushScissors(new Rectangle(x * scale, (h-y-height) * scale,
        width * scale, height * scale))) return false;
    clips++;
    return true;
  }
  void unclip() {
    if (clips == 0) return;
    batch.flush();
    ScissorStack.popScissors();
    clips--;
  }
  static JSONObject action(String a,String v) {
    JSONObject result = new JSONObject();
    try { result.put("a",a); result.put("v",v); } catch (JSONException ignored) {}
    return result;
  }
  void dispose() {
    face.dispose(); display.dispose(); pixel.dispose(); mask.dispose();
    basePixel.dispose(); baseMask.dispose();
    batch.dispose();
  }
}
