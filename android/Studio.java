package games.mcutycoon.studio;
import android.media.AudioManager;
import android.media.ToneGenerator;
import app.cash.quickjs.QuickJs;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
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
  private static final int ROW_CELL = 0, HUD_CELL = 1, DOCK_CELL = 2, TITLE_CELL = 4;
  private static final float HUD_HEIGHT = 58f, NAV_HEIGHT = 74f, WORKSHOP_STRIP = 48f;
  private static final int UI_INK = 0x203651ff, UI_MUTED = 0x49627cff, UI_BLUE = 0x2466a7ff,
                           UI_TEAL = 0x198374ff, UI_GOLD = 0xffd27aff, UI_PAPER = 0xf7fcffdf;
  private static final int[] DOCK_COLORS = {
      0x76aee8ff, 0x76cbbfff, 0xf0ad65ff, 0xb9a2eaff, 0x78c6e9ff,
      0x9bc873ff, 0xe7a8caff, 0xe3bf6dff, 0x98a9d5ff
  };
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
    fp.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "ЁёІіЇїЄєҐґ₽×−°²³→←↑↓•·…—–«»›≈±№✓µΩ";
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
      run("launch", state);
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
  void leftText(String str, float x, float y, float w, float h, float size, int c) {
    if (str.isEmpty() || w < 1)
      return;
    font.setColor(new Color(c));
    font.getData().setScale(size / 42f);
    glyph.setText(font, str);
    if (glyph.width > w) {
      font.getData().setScale(size / 42f * w / glyph.width);
      glyph.setText(font, str);
    }
    font.draw(batch, glyph, x, H - y - (h - glyph.height) / 2);
  }
  private void hit(JSONObject o, float x, float y, float w, float h, boolean clip) {
    if (o == null || !o.has("a") || w <= 0)
      return;
    float top = clip ? Math.max(y, HUD_HEIGHT) : y;
    float bottom = clip ? Math.min(y + h, H - NAV_HEIGHT) : y + h;
    if (bottom > top)
      hits.add(new Hit(o, x, top, w, bottom - top));
  }
  void cell(JSONObject o, float x, float y, float w, float h, int style) {
    if (o == null || w < 4 || h < 4)
      return;
    boolean on = o.optBoolean("on"), action = o.has("a");
    String k = o.optString("icon"), t = o.optString("t"), a = o.optString("a");
    hit(o, x, y, w, h, false);
    if (style == DOCK_CELL) {
      drawDockItem(o, x, y, w, h, 0);
      return;
    }
    if (style == TITLE_CELL) {
      box(x, y, w, h, on ? UI_BLUE : 0x6685a6ff);
      box(x + 2, y + 2, w - 4, h - 4, on ? 0xd1e7fdff : UI_PAPER);
    } else if (style == HUD_CELL) {
      if (on)
        box(x + 2, y + 3, w - 4, h - 6, 0xcee7ffff);
    } else if (on) {
      box(x, y, w, h, a.equals("d-start") ? UI_GOLD : 0xc5e7faff);
      rect(x + 10, y + 9, 3, h - 18, a.equals("d-start") ? 0xbb7224ff : UI_BLUE);
    } else if (action) {
      Look.glass(this, x, y, w, h, 0xeaf5ffed);
    } else {
      box(x, y, w, h, 0xeff8fce5);
    }
    if (!k.isEmpty()) {
      float size = t.isEmpty() ? Math.min(31, h - 10) : Math.min(23, h - 10);
      icon(k, t.isEmpty() ? x + (w - size) / 2 : x + 7, y + (h - size) / 2, size);
      if (!t.isEmpty()) {
        x += size + 11;
        w -= size + 11;
      }
    }
    int fg = on || action ? UI_INK : UI_MUTED;
    if (style == HUD_CELL && k.equals("cash"))
      fg = 0x216749ff;
    text(t, x + 6, y, w - 12, h, style == HUD_CELL ? 15 : 17, fg);
  }
  void brand(String caption) {
    float x = W * .065f, y = (H - 460) * .5f + 8;
    leftText("MCU TYCOON", x + 2, y + 4, W * .49f, 87, 69, 0x0d0d2cff);
    leftText("MCU TYCOON", x, y, W * .49f, 87, 69, 0xf5f0ffff);
    leftText(caption, x + 2, y + 84, W * .46f, 25, 18, 0xdac2ffff);
    Look.chip(this, W * .545f, (H - 350) / 2, W * .42f, 350, "MCU", 0xb784ffff);
  }
  private JSONObject rowItem(JSONArray rows, int row, int col) {
    JSONArray r = rows == null ? null : rows.optJSONArray(row);
    return r == null ? null : r.optJSONObject(col);
  }
  void start(JSONArray rows) {
    brand("СОЗДАНИЕ КОМПАНИИ");
    float x = W * .065f, y = (H - 460) * .5f + 128;
    float w = Math.min(442, W * .45f);
    Look.glass(this, x, y, w, 311, UI_PAPER);
    float inner = w - 32;
    leftText("Новая компания", x + 16, y + 9, inner, 34, 23, UI_INK);
    cell(rowItem(rows, 0, 0), x + 16, y + 53, inner, 42, TITLE_CELL);
    leftText("Логотип", x + 16, y + 104, inner, 29, 15, UI_MUTED);
    float logo = (inner - 4 * 6) / 5;
    for (int i = 0; i < 5; i++)
      cell(rowItem(rows, 1, i), x + 16 + i * (logo + 6), y + 135, logo, 43, TITLE_CELL);
    cell(rowItem(rows, 2, 0), x + 16, y + 190, inner, 46, TITLE_CELL);
    cell(rowItem(rows, 3, 0), x + 16, y + 244, inner, 35, TITLE_CELL);
    text("Январь 2005 · Капитал $85 000", x + 16, y + 281, inner, 21, 14, UI_MUTED);
  }
  void front(JSONArray rows, JSONObject info) {
    String kind = info == null ? "main" : info.optString("kind", "main");
    String caption = kind.equals("settings") ? "НАСТРОЙКИ" : kind.equals("save") ? "СОХРАНЕНИЕ"
        : kind.equals("reset") ? "НОВАЯ ИГРА" : "СТУДИЯ МИКРОКОНТРОЛЛЕРОВ";
    brand(caption);
    float x = W * .065f, y = (H - 460) * .5f + 124;
    float w = Math.min(442, W * .45f);
    int n = rows == null ? 0 : rows.length();
    boolean hasSave = info != null && info.optBoolean("hasSave");
    boolean showSummary = (hasSave && !kind.equals("settings")) || kind.equals("save");
    float header = showSummary ? 56 : 14;
    float rh = MathUtils.clamp((H - y - header - 34) / Math.max(1, n) - 7, 33, 44);
    Look.glass(this, x, y, w, header + n * (rh + 7) + 8, UI_PAPER);
    if (showSummary) {
      leftText(hasSave ? info.optString("name") : "Нет сохранения", x + 16, y + 7, w - 32, 25, 20, UI_INK);
      leftText(hasSave ? info.optString("detail") : "Прогресс сохраняется после начала игры",
          x + 16, y + 30, w - 32, 19, 13, UI_MUTED);
    }
    for (int i = 0; i < n; i++) {
      JSONArray row = rows.optJSONArray(i);
      float yy = y + header + i * (rh + 7);
      if (row != null) {
        float cw = (w - 32 + 6) / Math.max(1, row.length());
        for (int j = 0; j < row.length(); j++)
          cell(row.optJSONObject(j), x + 16 + j * cw, yy, cw - 6, rh, TITLE_CELL);
      } else {
        JSONObject note = rows.optJSONObject(i);
        if (note != null)
          leftText(note.optString("note", note.optString("title")), x + 16, yy, w - 32, rh, 16, UI_MUTED);
      }
    }
  }
  void legacyHome(JSONArray rows) {
    cell(rowItem(rows, 0, 0), 18, 72, 166, 44, HUD_CELL);
    cell(rowItem(rows, 0, 1), W - 225, 72, 207, 44, TITLE_CELL);
    cell(rowItem(rows, 0, 2), 18, H - 139, 310, 52, TITLE_CELL);
    cell(rowItem(rows, 0, 3), W * .34f - 25, H * .29f, 50, 50, ROW_CELL);
    cell(rowItem(rows, 0, 4), W * .68f - 25, H * .33f, 50, 50, ROW_CELL);
    cell(rowItem(rows, 1, 0), 193, 72, 270, 44, HUD_CELL);
  }
  void workshopStrip(JSONArray rows, float top) {
    JSONObject research = rowItem(rows, 1, 0);
    float width = W * .75f - 28;
    float skip = Math.min(170f, width * .25f);
    float extra = research == null ? 0 : Math.min(190f, width * .29f);
    float right = 14 + width - skip;
    float y = top + 4;
    cell(rowItem(rows, 0, 2), 14, y, right - 14 - extra - 7, 33, TITLE_CELL);
    if (research != null)
      cell(research, right - extra, y, extra - 7, 33, ROW_CELL);
    cell(rowItem(rows, 0, 1), right, y, skip, 33, TITLE_CELL);
  }
  private void line(float x0, float y0, float x1, float y1, float size, int c) {
    float dy = y0 - y1, dx = x1 - x0;
    color(c);
    batch.draw(solid, x0, H - y0, 0, size / 2, Vector2.len(dx, dy), size, 1, 1,
        MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees, 0, 0, 1, 1, false, false);
  }
  private void plot(JSONArray points, float x, float y, float w, float h, int c) {
    if (points == null || points.length() < 2 || h < 4)
      return;
    double lo = points.optDouble(0, 0), hi = lo;
    for (int i = 1; i < points.length(); i++) {
      double value = points.optDouble(i, 0);
      lo = Math.min(value, lo);
      hi = Math.max(value, hi);
    }
    float px = x, py = y + h;
    for (int i = 0; i < points.length(); i++) {
      float xx = x + w * i / (points.length() - 1);
      float yy = y + h * (hi == lo ? .5f : (1f - (float)((points.optDouble(i, 0) - lo) / (hi - lo))));
      if (i > 0)
        line(px, py, xx, yy, 2f, c);
      px = xx;
      py = yy;
    }
    rect(px - 2, py - 2, 4, 4, c);
  }
  void salesRail(JSONArray sales, float top, float bottom) {
    float x = W * .75f + 4, w = W - x - 14, y = top + 5;
    Look.glass(this, x, y, w, bottom - y, 0xebf6ffdf);
    leftText("ПРОДАЖИ", x + 12, y + 7, w - 24, 28, 19, UI_INK);
    int total = sales == null ? 0 : sales.length();
    leftText(total == 0 ? "Выпущенные модели" : "Чипы на рынке", x + 12, y + 32, w - 24, 23, 13, UI_MUTED);
    if (total == 0) {
      box(x + 8, y + 60, w - 16, 76, 0xf5fbffed);
      leftText("Пока нет чипов", x + 16, y + 68, w - 32, 24, 16, UI_INK);
      leftText("Выпусти первую модель", x + 16, y + 94, w - 32, 25, 13, UI_MUTED);
      return;
    }
    float cardW = w - 16, cy = y + 58;
    int shown = Math.min(total, Math.max(1, (int)((bottom - cy - 26) / 101)));
    for (int i = 0; i < shown; i++) {
      JSONObject item = sales.optJSONObject(i);
      if (item == null)
        continue;
      float cx = x + 8;
      Look.glass(this, cx, cy, cardW, 94, 0xf9fcffef);
      hit(item, cx, cy, cardW, 94, false);
      String name = item.optString("name", "MCU"), series = item.optString("series", "");
      String price = item.optString("price", "");
      if (item.opt("price") instanceof Number)
        price = "$" + price;
      leftText(name, cx + 9, cy + 4, cardW * .62f - 9, 23, 16, UI_INK);
      text(price, cx + cardW * .65f, cy + 4, cardW * .35f - 5, 23, 15, UI_BLUE);
      leftText(series, cx + 9, cy + 27, cardW - 18, 18, 12, UI_MUTED);
      float cw = cardW - 18;
      plot(item.optJSONArray("points"), cx + 10, cy + 48, cw - 4, 18, UI_TEAL);
      leftText("Склад: " + item.optString("stock"), cx + 9, cy + 68, cw * .45f, 20, 12, UI_MUTED);
      text("Продано: " + item.optString("units"), cx + cw * .46f + 9, cy + 68, cw * .54f, 20, 12, UI_MUTED);
      cy += 101;
    }
    if (shown < total) {
      JSONObject item = sales.optJSONObject(0);
      text("Ещё " + (total - shown) + " · Рынок ›", x + 8, cy, w - 16, 24, 13, UI_BLUE);
      hit(item, x + 8, cy, w - 16, 24, false);
    }
  }
  void content(JSONArray rows, String page) {
    float w = Math.min(W - 74, 1120), x = (W - w) / 2, y = HUD_HEIGHT + 12 - scroll;
    boolean research = page.equals("research");
    boolean design = page.equals("design");
    batch.flush();
    boolean clipping = ScissorStack.pushScissors(new Rectangle(0, NAV_HEIGHT * scale, W * scale,
        (H - NAV_HEIGHT - HUD_HEIGHT) * scale));
    try {
      if (rows != null)
        for (int i = 0; i < rows.length(); i++) {
          JSONArray r = rows.optJSONArray(i);
          if (r != null) {
            JSONObject first = r.optJSONObject(0);
            boolean branch = research && first != null && first.optString("a").equals("d-branch");
            int cap = branch ? (W >= 1080 ? 5 : 4) : Math.max(1, r.length());
            float h = branch ? 49 : design ? 46 : 44;
            for (int offset = 0; offset < r.length(); offset += cap) {
              int count = Math.min(cap, r.length() - offset);
              float cw = (w + 8) / (branch ? cap : count);
              if (y + h > HUD_HEIGHT && y < H - NAV_HEIGHT)
                for (int j = 0; j < count; j++) {
                  final int hitIndex = hits.size();
                  JSONObject item = r.optJSONObject(offset + j);
                  float cx = x + j * cw;
                  cell(item, cx, y, cw - 8, h, branch ? TITLE_CELL : ROW_CELL);
                  if (hits.size() > hitIndex) {
                    hits.remove(hitIndex);
                    hit(item, cx, y, cw - 8, h, true);
                  }
                }
              y += h + 8;
            }
          } else {
            JSONObject o = rows.optJSONObject(i);
            if (o == null)
              continue;
            if (o.has("plot")) {
              if (y + 99 > HUD_HEIGHT && y < H - NAV_HEIGHT) {
                Look.glass(this, x, y, w, 99, UI_PAPER);
                plot(o.optJSONArray("plot"), x + 14, y + 15, w - 28, 69, UI_TEAL);
              }
              y += 109;
            } else if (o.has("title")) {
              if (y + 45 > HUD_HEIGHT && y < H - NAV_HEIGHT) {
                Look.glass(this, x, y, w, 45, 0xe1f2ffdb);
                rect(x + 12, y + 10, 3, 25, UI_TEAL);
                leftText(o.optString("title"), x + 23, y, w - 46, 45, 22, UI_INK);
              }
              y += 53;
            } else {
              float inner = 15;
              font.getData().setScale(16 / 42f);
              glyph.setText(font, o.optString("note"), new Color(UI_MUTED), w - 2 * inner, Align.left, true);
              float textHeight = glyph.height;
              if (y + textHeight + 19 > HUD_HEIGHT && y < H - NAV_HEIGHT) {
                Look.glass(this, x, y, w, textHeight + 19, 0xf8fcffe2);
                glyph.setText(font, o.optString("note"), new Color(UI_MUTED), w - 2 * inner, Align.left, true);
                font.draw(batch, glyph, x + inner, H - y - 10);
              }
              y += textHeight + 24;
            }
          }
        }
      maxScroll = Math.max(0, y + scroll - H + NAV_HEIGHT + 6);
      if (scroll > maxScroll) {
        scroll = maxScroll;
        Gdx.graphics.requestRendering();
      }
      if (maxScroll > 0) {
        float track = H - HUD_HEIGHT - NAV_HEIGHT - 16;
        float len = track * track / (track + maxScroll);
        rect(W - 15, HUD_HEIGHT + 8 + (track - len) * scroll / maxScroll, 4, len, 0x6392b9da);
      }
    } finally {
      if (clipping) {
        batch.flush();
        ScissorStack.popScissors();
      }
    }
  }
  private void drawDockItem(JSONObject item, float x, float y, float w, float h, int index) {
    boolean on = item.optBoolean("on");
    if (on)
      box(x + 3, y + 1, w - 6, h - 2, 0xe1efffff);
    float iconSize = 30, cx = x + w / 2;
    box(cx - 18, y + 3, 36, 36, DOCK_COLORS[index % DOCK_COLORS.length]);
    String k = item.optString("icon");
    if (!k.isEmpty())
      icon(k, cx - iconSize / 2, y + 6, iconSize);
    text(item.optString("t"), x + 2, y + 42, w - 4, 17, 12, UI_INK);
    if (on)
      rect(cx - 10, y + h - 5, 20, 3, UI_BLUE);
  }
  void bars() {
    JSONArray hud = ui.optJSONArray("hud"), nav = ui.optJSONArray("nav");
    if (hud != null && hud.length() > 0) {
      Look.glass(this, 8, 6, W - 16, 45, 0xf6fbffe9);
      float x = 12, available = W - 24;
      float[] units = {2.23f, 1.59f, .92f, .87f, 1.46f, .56f, .56f, .56f, .56f, .58f};
      float sum = 0;
      for (float unit : units) sum += unit;
      for (int i = 0; i < hud.length(); i++) {
        float width = available * (hud.length() == units.length ? units[i] / sum : 1f / hud.length());
        cell(hud.optJSONObject(i), x, 8, width - 2, 41, HUD_CELL);
        x += width;
      }
    }
    if (nav == null || nav.length() == 0)
      return;
    float dw = Math.min(W - 28, 784), dx = (W - dw) / 2;
    float y = H - NAV_HEIGHT + 6, dh = NAV_HEIGHT - 9;
    Look.glass(this, dx, y, dw, dh, 0xf5faffec);
    float slot = (dw - 12) / nav.length();
    for (int i = 0; i < nav.length(); i++) {
      JSONObject item = nav.optJSONObject(i);
      if (item == null)
        continue;
      float x = dx + 6 + slot * i;
      hit(item, x, y, slot, dh, false);
      drawDockItem(item, x, y, slot, dh, i);
    }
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
    JSONObject creator = page.equals("design") ? ui.optJSONObject("creator") : null;
    JSONObject science = page.equals("research") ? ui.optJSONObject("science") : null;
    JSONObject workshop = page.equals("home") ? ui.optJSONObject("workshop") : null;
    if (creator != null) {
      Creator.draw(this, creator);
    } else if (science != null) {
      maxScroll = 0;
      Research.draw(this, science);
    } else if (page.equals("title")) {
      maxScroll = 0;
      Look.backdrop(this, "title");
      start(rows);
    } else if (page.equals("front")) {
      maxScroll = 0;
      Look.backdrop(this, "title");
      front(rows, ui.optJSONObject("front"));
    } else if (page.equals("home")) {
      maxScroll = 0;
      Look.backdrop(this, "home");
      if (workshop == null) {
        legacyHome(rows);
      } else {
        float stripTop = H - NAV_HEIGHT - WORKSHOP_STRIP;
        Workshop.draw(this, workshop, HUD_HEIGHT, stripTop);
        salesRail(ui.optJSONArray("sales"), HUD_HEIGHT, stripTop + 39);
        workshopStrip(rows, stripTop);
      }
      bars();
    } else {
      Look.backdrop(this, page.equals("research") ? "research"
          : page.equals("menu") || page.equals("reset") ? "options" : "normal");
      content(rows, page);
      bars();
    }
    if (toast > 0) {
      toast -= dt;
      float tw = Math.min(680, W - 100);
      float ty = creator == null ? HUD_HEIGHT + 4 : H - 110;
      Look.glass(this, (W - tw) / 2, ty, tw, 40, 0xffe9adfa);
      text(message, (W - tw) / 2 + 10, ty, tw - 20, 40, 17, UI_INK);
    }
    batch.end();
    clock.removeCallbacks(redraw);
    if (toast > 0 || ui.optInt("speed") > 0)
      clock.postDelayed(redraw, 80);
  }
  class Controls extends InputAdapter {
    float down, old;
    boolean drag, scrollable;
    Hit pressed;
    public boolean touchDown(int x, int y, int pointer, int button) {
      if (pointer != 0)
        return false;
      down = y / scale;
      old = scroll;
      boolean creator = ui != null && ui.optString("page").equals("design") && ui.optJSONObject("creator") != null;
      scrollable = creator ? Creator.canScroll(Studio.this, x / scale, down)
          : down > HUD_HEIGHT && down < H - NAV_HEIGHT;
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
      if (drag && scrollable) {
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
      if (p.equals("front")) {
        JSONObject front = ui.optJSONObject("front");
        if (front != null && !front.optString("kind", "main").equals("main"))
          run("front", "");
      } else if (p.equals("title") || p.equals("menu") || p.equals("over")) {
        run("front", "");
      } else if (p.equals("reset")) {
        run("go", "menu");
      } else {
        run("go", p.equals("home") ? "menu" : "home");
      }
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
    Look.dispose();
    js.close();
    batch.dispose();
    font.dispose();
    tile.dispose();
    solid.dispose();
    for (Texture t : images.values()) t.dispose();
  }
}
