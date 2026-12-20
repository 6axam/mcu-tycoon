package games.mcutycoon.studio;
import android.media.AudioManager;
import android.media.ToneGenerator;
import app.cash.quickjs.QuickJs;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.utils.Align;
import java.util.*;
import org.json.*;

final class Studio extends ApplicationAdapter {
  final GameActivity activity;
  final android.os.Handler clock = new android.os.Handler(android.os.Looper.getMainLooper());
  final Runnable redraw = () -> Gdx.graphics.requestRendering();
  String initial;
  boolean editing;
  QuickJs js;
  SpriteBatch batch;
  BitmapFont font;
  final GlyphLayout glyph = new GlyphLayout();
  final Map<String, Texture> images = new HashMap<>();
  Texture tile, solid;
  NinePatch panel;
  JSONObject ui;
  ToneGenerator tone;
  float W, H, scale, scroll, maxScroll, acc, toast;
  String message = "";
  static final int INK = 0x0c1b30ff, BASE = 0x172d47ff, BTN = 0x294864ff, TEAL = 0x52ebd1ff,
                   GOLD = 0xffce60ff, TEXT = 0xf3f8ffff, MUTED = 0xbed3e9ff;
  private static final int DESIGN_CELL = 4;
  private static final float HUD_HEIGHT = 56f, NAV_HEIGHT = 66f, WORKSHOP_STRIP = 52f;
  static class Hit extends Rectangle {
    JSONObject item;
    Hit(JSONObject o, float x, float y, float w, float h) {
      super(x, y, w, h);
      item = o;
    }
  }
  final ArrayList<Hit> hits = new ArrayList<>();
  Studio(GameActivity owner) {
    activity = owner;
  }
  @Override
  public void create() {
    Gdx.graphics.setContinuousRendering(false);
    batch = new SpriteBatch();
    Pixmap p = new Pixmap(24, 24, Pixmap.Format.RGBA8888);
    p.setColor(Color.WHITE);
    p.fillRectangle(0, 7, 24, 10);
    p.fillRectangle(7, 0, 10, 24);
    for (int x : new int[] {7, 16})
      for (int y : new int[] {7, 16}) p.fillCircle(x, y, 7);
    tile = new Texture(p);
    panel = new NinePatch(tile, 8, 8, 8, 8);
    p.fill();
    solid = new Texture(p);
    p.dispose();
    FreeTypeFontGenerator gen = new FreeTypeFontGenerator(Gdx.files.internal("russo.ttf"));
    FreeTypeFontGenerator.FreeTypeFontParameter fp =
        new FreeTypeFontGenerator.FreeTypeFontParameter();
    fp.size = 42;
    fp.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "Ёё₽×−°²³→←↑↓•·…—–«»›≈±№✓µΩ";
    for (char c = 'А'; c <= 'я'; c++) fp.characters += c;
    fp.minFilter = fp.magFilter = Texture.TextureFilter.Linear;
    font = gen.generateFont(fp);
    gen.dispose();
    font.setUseIntegerPositions(false);
    try {
      tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 20);
    } catch (RuntimeException ignored) {
    }
    js = QuickJs.create();
    js.evaluate(Gdx.files.internal("tycoon.js").readString("UTF-8"), "tycoon.js");
    if (initial != null)
      load(initial);
    Gdx.input.setCatchKey(Input.Keys.BACK, true);
    Gdx.input.setInputProcessor(new Controls());
  }
  void load(String state) {
    if (js == null)
      initial = state;
    else
      run("load", state);
  }
  void run(String a, String v) {
    try {
      String result =
          (String) js.evaluate("run(" + JSONObject.quote(a) + "," + JSONObject.quote(v) + ")");
      ui = new JSONObject(result);
      Gdx.graphics.requestRendering();
      if (ui.optBoolean("reset"))
        scroll = 0;
      if (!ui.optString("message").isEmpty()) {
        message = ui.optString("message");
        toast = 2.6f;
      } else if (ui.optBoolean("reset"))
        toast = 0;
      if (!ui.optString("page").equals("title") || a.equals("new"))
        activity.getSharedPreferences("studio", 0)
            .edit()
            .putString("save", (String) js.evaluate("JSON.stringify(s)"))
            .apply();
    } catch (Exception e) {
      Gdx.app.error("Studio", "Action " + a, e);
      toast = 4;
      message = "Ошибка действия · " + a;
    }
  }
  @Override
  public void resize(int w, int h) {
    scale = Math.min(w / 920f, h / 540f);
    W = w / scale;
    H = h / scale;
    batch.setProjectionMatrix(new Matrix4().setToOrtho2D(0, 0, W, H));
  }
  Texture image(String name) {
    Texture t = images.get(name);
    if (t == null) {
      t = new Texture(name + ".png");
      t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
      images.put(name, t);
    }
    return t;
  }
  void color(int c) {
    batch.setColor(new Color(c));
  }
  void rect(float x, float y, float w, float h, int c) {
    color(c);
    batch.draw(solid, x, H - y - h, w, h);
  }
  void box(float x, float y, float w, float h, int c) {
    color(c);
    panel.draw(batch, x, H - y - h, w, h);
  }
  void icon(String k, float x, float y, float size) {
    batch.setColor(Color.WHITE);
    batch.draw(image("icons/" + k), x, H - y - size, size, size);
  }
  void text(String str, float x, float y, float w, float h, float size, int c) {
    if (str.isEmpty() || w < 1)
      return;
    font.setColor(new Color(c));
    font.getData().setScale(size / 42);
    glyph.setText(font, str);
    if (glyph.width > w)
      font.getData().setScale(size / 42 * w / glyph.width);
    glyph.setText(font, str);
    font.draw(batch, glyph, x + (w - glyph.width) / 2, H - y - (h - glyph.height) / 2);
  }
  void cell(JSONObject o, float x, float y, float w, float h, int style) {
    if (o == null)
      return;
    boolean on = o.optBoolean("on"), action = o.has("a"), design = style == DESIGN_CELL;
    String k = o.optString("icon"), t = o.optString("t");
    if (action) {
      float hitTop = design ? Math.max(y, HUD_HEIGHT) : y;
      float hitBottom = design ? Math.min(y + h, H - NAV_HEIGHT) : y + h;
      if (hitBottom > hitTop)
        hits.add(new Hit(o, x, hitTop, w, hitBottom - hitTop));
    }
    int bg = on ? GOLD : style == 1 ? BASE : action ? BTN : 0x1a334eff;
    int fg = on ? INK : action ? TEXT : MUTED;
    if (design) {
      String command = o.optString("a");
      boolean launch = command.equals("d-start"), step = command.equals("d-step");
      bg = launch ? GOLD : on ? (step ? 0x17515bff : 0x9debdfff)
          : step ? 0x223850ff : action ? 0x2d4e6fff : 0x1d324aff;
      fg = launch || (on && !step) ? INK : on || action ? TEXT : MUTED;
      box(x, y + 2, w, h, INK);
      box(x, y, w, h, bg);
      if (on && step)
        rect(x + 9, y + 10, 3, h - 20, TEAL);
      if (!k.isEmpty()) {
        icon(k, x + 12, y + (h - 24) / 2, 24);
        x += 34;
        w -= 34;
      }
      text(t, x + 12, y, w - 24, h, launch ? 21 : step ? 17 : 18, fg);
      return;
    }
    if (style == 2) {
      rect(x, y, w, h, on ? BTN : BASE);
      if (on)
        rect(x, y, w, 4, GOLD);
      icon(k, x + w / 2 - 15, y + 8, 30);
      text(t, x + 3, y + 40, w - 6, 22, 14, on ? GOLD : TEXT);
      return;
    }
    boolean emblem = o.optString("a").equals("logo");
    if (emblem || style == 3) {
      box(x, y, w, h, on ? TEAL : 0x547491ff);
      box(x + 2, y + 2, w - 4, h - 4, on ? 0x0a3845ff : BASE);
    } else {
      box(x, y + 2, w, h, INK);
      box(x, y, w, h, bg);
    }
    if (!k.isEmpty()) {
      float size = t.isEmpty() ? Math.min(32, h - 13) : 24;
      icon(k, t.isEmpty() ? x + (w - size) / 2 : x + 7, y + (h - size) / 2, size);
      if (!t.isEmpty()) {
        x += 32;
        w -= 32;
      }
    }
    text(t, x + 6, y, w - 12, h, style == 1 ? 16 : 18, fg);
  }
  void start(JSONArray rows) {
    float x = W * .05f, y = (H - 420) / 2;
    rect(0, 0, W, H, 0x07112438);
    text("MCU", x, y, 142, 60, 50, TEXT);
    text("TYCOON", x + 145, y, 228, 60, 50, GOLD);
    box(x, y + 72, 390, 340, 0x091729f8);
    box(x + 3, y + 75, 384, 334, 0x1a314bfa);
    text("Новая компания", x + 21, y + 91, 220, 36, 24, TEXT);
    cell(rows.optJSONArray(0).optJSONObject(0), x + 22, y + 140, 346, 51, 0);
    text("Логотип", x + 22, y + 199, 85, 30, 17, MUTED);
    for (int i = 0; i < 5; i++)
      cell(rows.optJSONArray(1).optJSONObject(i), x + 22 + i * 70, y + 235, 65, 51, 0);
    cell(rows.optJSONArray(2).optJSONObject(0), x + 22, y + 302, 346, 52, 0);
    text("Январь 2005   ·   Капитал $85 000", x, y + 365, 390, 30, 16, MUTED);
  }
  void home(JSONArray rows) {
    JSONArray r = rows.optJSONArray(0);
    cell(r.optJSONObject(0), 18, 72, 166, 44, 1);
    cell(r.optJSONObject(1), W - 225, 72, 207, 44, 1);
    cell(r.optJSONObject(2), 18, H - 139, 310, 52, 0);
    cell(r.optJSONObject(3), W * .34f - 25, H * .29f, 50, 50, 3);
    cell(r.optJSONObject(4), W * .68f - 25, H * .33f, 50, 50, 3);
    if (rows.length() > 1)
      cell(rows.optJSONArray(1).optJSONObject(0), 193, 72, 270, 44, 1);
  }
  void workshopStrip(JSONArray rows, float top) {
    rect(0, top, W, WORKSHOP_STRIP, BASE);
    rect(0, top, W, 1, 0x385469ff);
    if (rows == null)
      return;
    JSONArray actions = rows.optJSONArray(0), statuses = rows.optJSONArray(1);
    if (actions == null)
      return;
    JSONObject research = statuses == null ? null : statuses.optJSONObject(0);
    float skip = Math.min(210f, W * .24f), extra = research == null ? 0 : Math.min(250f, W * .28f);
    float right = W - 16 - skip;
    cell(actions.optJSONObject(2), 16, top + 6, right - extra - 24, 39, 0);
    if (research != null)
      cell(research, right - extra, top + 6, extra - 8, 39, 1);
    cell(actions.optJSONObject(1), right, top + 6, skip, 39, 0);
  }
  void chart(JSONArray points, float x, float y, float w) {
    double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY;
    for (int j = 0; j < points.length(); j++) {
      double n = points.optDouble(j, 0);
      lo = Math.min(lo, n);
      hi = Math.max(hi, n);
    }
    box(x, y, w, 103, INK);
    float px = 0, py = 0;
    for (int j = 0; j < points.length(); j++) {
      float ax = x + 12 + (w - 24) * j / Math.max(1, points.length() - 1),
            ay = H - y - 88
          + 72 * (float) ((points.optDouble(j, 0) - lo) / Math.max(.000001, hi - lo));
      if (j > 0) {
        color(TEAL);
        batch.draw(solid, px, py, 0, 1, Vector2.dst(px, py, ax, ay), 2, 1, 1,
            MathUtils.atan2(ay - py, ax - px) * MathUtils.radiansToDegrees, 0, 0, 1, 1, false,
            false);
      }
      px = ax;
      py = ay;
    }
  }
  void content(JSONArray rows) {
    float w = Math.min(W - 40, 1100), x = (W - w) / 2, y = 68 - scroll;
    boolean design = ui.optString("page").equals("design");
    rect(0, 0, W, H, design ? 0x101f34ff : 0x09182af4);
    for (int i = 0; i < rows.length(); i++) {
      JSONArray r = rows.optJSONArray(i);
      if (r != null) {
        float cw = (w + 6) / Math.max(1, r.length());
        float rowHeight = design ? 48 : 44;
        if (y + rowHeight > HUD_HEIGHT && y < H - NAV_HEIGHT)
          for (int j = 0; j < r.length(); j++)
            cell(r.optJSONObject(j), x + j * cw, y, cw - 6, rowHeight, design ? DESIGN_CELL : 0);
        y += rowHeight + 7;
      } else {
        JSONObject o = rows.optJSONObject(i);
        if (o.has("plot")) {
          if (y + 104 > 56 && y < H - 66)
            chart(o.optJSONArray("plot"), x, y, w);
          y += 112;
        } else if (o.has("title")) {
          if (design) {
            box(x, y, w, 44, 0x1c344dff);
            rect(x + 10, y + 10, 3, 24, TEAL);
          }
          text(o.optString("title"), x + (design ? 18 : 0), y, w - (design ? 36 : 0), 43, 21, TEAL);
          y += design ? 51 : 45;
        } else {
          font.getData().setScale(17 / 42f);
          float inner = design ? 18 : 11;
          glyph.setText(font, o.optString("note"), new Color(design ? TEXT : MUTED), w - 2 * inner, Align.left, true);
          if (design)
            box(x, y + 1, w, glyph.height + 19, 0x192f47ff);
          font.draw(batch, glyph, x + inner, H - y - 10);
          y += glyph.height + 23;
        }
      }
    }
    maxScroll = Math.max(0, y + scroll - H + 76);
    if (scroll > maxScroll) {
      scroll = maxScroll;
      Gdx.graphics.requestRendering();
    }
    if (maxScroll > 0) {
      float track = H - 136, len = track * track / (track + maxScroll);
      rect(W - 9, 62 + (track - len) * scroll / maxScroll, 4, len, TEAL);
    }
  }
  void bars() {
    rect(0, 0, W, 56, INK);
    rect(0, H - 66, W, 66, INK);
    JSONArray hud = ui.optJSONArray("hud"), nav = ui.optJSONArray("nav");
    float x = 5;
    float[] widths = {W - 748, 154, 92, 87, 153, 50, 50, 50, 50, 52};
    for (int i = 0; i < widths.length; i++) {
      cell(hud.optJSONObject(i), x, 5, widths[i] - 4, 44, 1);
      x += widths[i];
    }
    for (int i = 0; i < nav.length(); i++)
      cell(nav.optJSONObject(i), i * W / 9, H - 66, W / 9 - 1, 66, 2);
  }
  @Override
  public void render() {
    Gdx.gl.glClearColor(.04f, .1f, .18f, 1);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    if (ui == null)
      return;
    float dt = Math.min(.2f, Gdx.graphics.getDeltaTime());
    if (!editing && !Gdx.input.isTouched())
      acc += dt * ui.optInt("speed");
    if (acc >= 1) {
      acc--;
      run("tick", "");
    }
    hits.clear();
    batch.begin();
    JSONArray rows = ui.optJSONArray("rows");
    String page = ui.optString("page");
    JSONObject workshop = page.equals("home") ? ui.optJSONObject("workshop") : null;
    if (workshop == null) {
      Texture bg = image(ui.optInt("office") == 0 ? "garage" : "office");
      float f = Math.max(W / bg.getWidth(), H / bg.getHeight()), w = bg.getWidth() * f,
            h = bg.getHeight() * f;
      batch.setColor(Color.WHITE);
      batch.draw(bg, (W - w) / 2, (H - h) / 2, w, h);
    }
    if (page.equals("title"))
      start(rows);
    else {
      if (workshop != null) {
        float stripTop = H - NAV_HEIGHT - WORKSHOP_STRIP;
        Workshop.draw(this, workshop, HUD_HEIGHT, stripTop);
        workshopStrip(rows, stripTop);
      } else if (page.equals("home"))
        home(rows);
      else
        content(rows);
      bars();
    }
    if (toast > 0) {
      toast -= dt;
      float tw = Math.min(680, W - 100);
      box((W - tw) / 2, 61, tw, 40, 0x071629f8);
      text(message, (W - tw) / 2 + 10, 61, tw - 20, 40, 17, GOLD);
    }
    batch.end();
    clock.removeCallbacks(redraw);
    if (toast > 0 || ui.optInt("speed") > 0)
      clock.postDelayed(redraw, 80);
  }
  class Controls extends InputAdapter {
    float down, old;
    boolean drag;
    Hit pressed;
    public boolean touchDown(int x, int y, int pointer, int button) {
      if (pointer != 0)
        return false;
      down = y / scale;
      old = scroll;
      drag = false;
      pressed = null;
      for (int i = hits.size() - 1; i >= 0; i--)
        if (hits.get(i).contains(x / scale, down)) {
          pressed = hits.get(i);
          break;
        }
      return true;
    }
    public boolean touchDragged(int x, int y, int pointer) {
      if (pointer != 0)
        return false;
      if (Math.abs(down - y / scale) > 9)
        drag = true;
      if (drag && down > HUD_HEIGHT && down < H - NAV_HEIGHT) {
        scroll = MathUtils.clamp(old + down - y / scale, 0, maxScroll);
        Gdx.graphics.requestRendering();
      }
      return true;
    }
    public boolean touchUp(int x, int y, int pointer, int button) {
      if (pointer != 0 || drag || pressed == null || !pressed.contains(x / scale, y / scale))
        return false;
      JSONObject o = pressed.item;
      pressed = null;
      if (tone != null && !ui.optBoolean("muted"))
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 35);
      if (o.has("edit")) {
        editing = true;
        activity.editor(Studio.this, o.optString("edit"), o.optString("v"), o.optString("a"));
      } else
        run(o.optString("a"), o.optString("v"));
      return true;
    }
    public boolean keyDown(int k) {
      if (k != Input.Keys.BACK || ui == null)
        return false;
      String p = ui.optString("page");
      if (p.equals("title") || p.equals("menu") || p.equals("over"))
        activity.runOnUiThread(() -> activity.moveTaskToBack(true));
      else
        run("go", p.equals("home") ? "menu" : "home");
      return true;
    }
  }
  @Override
  public void pause() {
    if (ui != null)
      run("time", "0");
  }
  @Override
  public void dispose() {
    clock.removeCallbacks(redraw);
    if (tone != null)
      tone.release();
    js.close();
    batch.dispose();
    font.dispose();
    tile.dispose();
    solid.dispose();
    for (Texture t : images.values()) t.dispose();
  }
}
