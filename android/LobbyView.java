package games.mcutycoon.studio;

import org.json.JSONArray;
import org.json.JSONObject;

/** Launch, save and company setup before entering the simulation. */
final class LobbyView {
  private static final int WHITE = 0xfaf6ffff;
  private static final int LAVENDER = 0xd9c5f7ff;
  private static final int STROKE = 0xf1dfffdc;
  private static final int PINK = 0xffb4ceff;

  private LobbyView() {}

  static void draw(ScreenCanvas c, JSONObject frame) {
    c.maxScroll = 0;
    Theme.bg(c, "lobby");
    hero(c);

    float x = c.w * .0547f, y = c.h * .072f, tw = c.w * .58f;
    float unit = Math.min(c.w / 1280f, c.h / 576f);
    c.left("MCU TYCOON", x + 3 * unit, y + 5 * unit, tw, c.h * .213f, 117 * unit, 0x100722c0);
    c.left("MCU TYCOON", x, y, tw, c.h * .213f, 117 * unit, WHITE);

    JSONArray rows = frame.optJSONArray("rows");
    if (frame.optString("page").equals("title")) {
      company(c, rows, x, unit);
    } else {
      front(c, frame.optJSONObject("front"), rows, x, unit);
    }
    c.left("v2.0", x, c.h * .932f, c.w * .1f, c.h * .042f, 16 * unit, LAVENDER);
    c.left("Прогресс сохраняется автоматически", x + c.w * .057f, c.h * .932f,
        c.w * .28f, c.h * .042f, 13 * unit, 0xdcc8f2c4);
  }

  private static JSONObject item(JSONArray rows, int i, int j) {
    JSONArray row = rows == null ? null : rows.optJSONArray(i);
    return row == null ? null : row.optJSONObject(j);
  }

  private static void front(ScreenCanvas c, JSONObject data, JSONArray rows, float x, float u) {
    String kind = data == null ? "main" : data.optString("kind", "main");
    boolean hasSave = data != null && data.optBoolean("hasSave");
    String label = kind.equals("settings") ? "НАСТРОЙКИ"
        : kind.equals("save") ? "СОХРАНЕНИЕ"
        : kind.equals("reset") ? "НАЧАТЬ ЗАНОВО" : "СИМУЛЯТОР МИКРОКОНТРОЛЛЕРОВ";
    c.left(label, x + 1, c.h * .273f, c.w * .46f, c.h * .042f, 18 * u, LAVENDER);
    float y = c.h * .352f, w = c.w * .182f;
    if (kind.equals("save") || kind.equals("reset")) {
      String info = hasSave ? data.optString("name") + " · " + data.optString("detail")
          : "Сохранений пока нет";
      c.left(info, x + 1, c.h * .323f, c.w * .44f, c.h * .039f, 15 * u, WHITE);
      y = c.h * .389f;
    }
    int n = rows == null ? 0 : rows.length();
    float gap = c.h * .014f;
    float h = Math.min(c.h * .086f, (c.h * .91f - y + gap) / Math.max(1, n) - gap);
    for (int i = 0; i < n; i++) {
      JSONArray row = rows.optJSONArray(i);
      if (row != null) {
        for (int j = 0; j < row.length(); j++) {
          JSONObject cell = row.optJSONObject(j);
          float slot = (w + gap) / Math.max(1, row.length());
          if (cell != null)
            button(c, cell, x + j * slot, y, slot - gap, h, u, cell.optString("a").equals("new"));
        }
      } else {
        JSONObject note = rows.optJSONObject(i);
        if (note != null)
          c.left(note.optString("note", note.optString("title")), x, y, w, h, 15 * u, LAVENDER);
      }
      y += h + gap;
    }
  }

  private static void company(ScreenCanvas c, JSONArray rows, float x, float u) {
    float w = c.w * .35f;
    c.left("НОВАЯ КОМПАНИЯ", x + 1, c.h * .270f, w, c.h * .043f, 20 * u, LAVENDER);
    button(c, item(rows, 0, 0), x, c.h * .332f, w, c.h * .078f, u, false);

    c.left("Логотип", x + 1, c.h * .432f, w, c.h * .038f, 17 * u, WHITE);
    float gap = c.w * .007f, tile = (w - gap * 4) / 5f;
    for (int i = 0; i < 5; i++)
      button(c, item(rows, 1, i), x + i * (tile + gap), c.h * .479f, tile, c.h * .075f, u, false);

    button(c, item(rows, 2, 0), x, c.h * .59f, w, c.h * .084f, u, false);
    button(c, item(rows, 3, 0), x, c.h * .698f, w * .47f, c.h * .071f, u, false);
    c.left("Январь 2005   ·   Стартовый капитал $85 000", x + 1, c.h * .796f, w, c.h * .04f,
        15 * u, LAVENDER);
  }

  private static void button(ScreenCanvas c, JSONObject item, float x, float y, float w, float h,
      float unit, boolean danger) {
    if (item == null || w <= 0 || h <= 0)
      return;
    boolean current = item.optBoolean("on");
    int edge = danger ? PINK : current ? WHITE : STROKE;
    int face = danger ? 0x8e214d52 : current ? 0xede1ff2d : 0x170d3b32;
    float chamfer = Math.min(6 * unit, h * .12f), width = Math.max(1.3f, 2.1f * unit);
    float[] outline = {
        x + chamfer, y, x + w - chamfer, y, x + w, y + chamfer, x + w, y + h - chamfer,
        x + w - chamfer, y + h, x + chamfer, y + h, x, y + h - chamfer, x, y + chamfer
    };
    c.poly(outline, face);
    for (int i = 0; i < outline.length; i += 2) {
      int j = (i + 2) % outline.length;
      c.line(outline[i], outline[i + 1], outline[j], outline[j + 1], width, edge);
    }
    String icon = item.optString("icon"), text = item.optString("t");
    if (!icon.isEmpty()) {
      float size = Math.min(h * .57f, 27 * unit);
      c.icon(icon, text.isEmpty() ? x + (w - size) * .5f : x + 11 * unit, y + (h - size) * .5f, size);
    }
    float pad = (!icon.isEmpty() && !text.isEmpty() ? 36 : 10) * unit;
    c.text(text, x + pad, y, w - pad - 10 * unit, h, 22 * unit, danger ? PINK : WHITE);
    if (item.has("a"))
      c.hit(item, x, y, w, h);
  }

  private static void hero(ScreenCanvas c) {
    // Two chip packages in opposite perspectives, drawn from original geometry.
    Plane back = new Plane(c, .842f, .382f, .158f, -.113f, .081f, .154f);
    Plane near = new Plane(c, .758f, .619f, .225f, .094f, -.074f, .216f);
    back.packageArt(false);
    near.packageArt(true);
  }

  private static final class Plane {
    final ScreenCanvas c;
    final float cx, cy, xx, xy, yx, yy, u;

    Plane(ScreenCanvas c, float x, float y, float xx, float xy, float yx, float yy) {
      this.c = c;
      this.cx = x * c.w;
      this.cy = y * c.h;
      this.xx = xx * c.w;
      this.xy = xy * c.h;
      this.yx = yx * c.w;
      this.yy = yy * c.h;
      this.u = Math.min(c.w / 1280f, c.h / 576f);
    }

    float x(float a, float b) { return cx + (a - .5f) * xx + (b - .5f) * yx; }

    float y(float a, float b) { return cy + (a - .5f) * xy + (b - .5f) * yy; }

    void polygon(float[] points, float drop, int color) {
      float[] area = new float[points.length];
      for (int i = 0; i < points.length; i += 2) {
        area[i] = x(points[i], points[i + 1]);
        area[i + 1] = y(points[i], points[i + 1]) + drop;
      }
      c.poly(area, color);
    }

    void surface(float l, float t, float r, float b, float drop, int color) {
      polygon(new float[] {l,t, r,t, r,b, l,b}, drop, color);
    }

    void wire(float a, float b, float d, float e, float width, int color) {
      c.line(x(a,b), y(a,b), x(d,e), y(d,e), width * u, color);
    }

    void packageArt(boolean front) {
      float depth = (front ? 20 : 15) * u;
      int rim = front ? 0x716aabff : 0x925ab5ff, face = front ? 0x22264eff : 0x30214cff;
      int rimGlow = front ? 0x97d7ffff : 0xffb2f4ff, die = front ? 0x23766fff : 0x673893ff;
      int dieGlow = front ? 0x83efd2ff : 0xf8a8e8ff;
      int metal = front ? 0xada9d6ff : 0xba8dbdff;
      surface(-.105f, -.08f, 1.105f, 1.08f, depth + 28 * u, 0x0e06272b);
      surface(-.05f, -.04f, 1.05f, 1.04f, depth + 17 * u, 0x09021f3e);

      polygon(new float[] {0,0, 1,0, 1,1, 0,1}, depth, 0x0f102dff);
      c.poly(new float[] {x(0,1),y(0,1),x(1,1),y(1,1),x(1,1),y(1,1)+depth,x(0,1),y(0,1)+depth},
          front ? 0x15152fff : 0x271436ff);
      c.poly(new float[] {x(1,0),y(1,0),x(1,1),y(1,1),x(1,1),y(1,1)+depth,x(1,0),y(1,0)+depth},
          front ? 0x343963ff : 0x493058ff);
      for (int i = 0; i < 10; i++) {
        float p = .11f + i * .080f, q = p + .036f;
        surface(p, -.105f, q, -.015f, depth * .45f, metal);
        surface(p, 1.006f, q, 1.123f, depth * .45f, metal);
        surface(-.113f, p, -.013f, q, depth * .45f, metal);
        surface(1.011f, p, 1.115f, q, depth * .45f, metal);
        surface(p + .007f, 1.070f, q - .006f, 1.122f, depth * .44f, 0xe7cde1ff);
        surface(1.072f, p + .006f, 1.113f, q - .007f, depth * .44f, 0xe9d3f0ff);
      }

      polygon(new float[] {.058f,0, .942f,0, 1,.058f, 1,.942f, .942f,1, .058f,1, 0,.942f, 0,.058f},
          0, rim);
      polygon(new float[] {.095f,.04f, .905f,.04f, .961f,.095f, .961f,.907f,
          .91f,.96f, .095f,.96f, .04f,.905f, .04f,.095f}, 0, face);
      wire(.12f,.065f,.89f,.065f,1.4f,rimGlow);
      wire(.064f,.14f,.064f,.87f,1.4f,rimGlow);
      surface(.117f,.135f,.16f,.178f,0,rimGlow);

      surface(.264f,.265f,.741f,.744f,0,0x151430ff);
      surface(.286f,.286f,.72f,.72f,0,dieGlow);
      surface(.299f,.302f,.708f,.706f,0,die);
      surface(.322f,.328f,.68f,.676f,0,front ? 0x16414aff : 0x382653ff);
      for (int i = 0; i < 5; i++) {
        float a = .144f + i * .143f, b = .34f + i * .078f;
        wire(a,.19f,b,.275f,1.1f,0xc6b2f994);
        wire(a,.819f,b,.733f,1.0f,0xdcc7f994);
        wire(.19f,a,.273f,b,1.0f,0xc6b2f994);
        wire(.821f,a,.731f,b,1.0f,0xdcc7f994);
      }
      for (int i = 0; i < 4; i++) {
        float d = .353f + i * .068f;
        surface(d,.384f,d + .041f,.613f,0,i % 2 == 0 ? die : dieGlow);
      }
      wire(.34f,.487f,.653f,.487f,1.4f,0xf4e6ffff);
      wire(.34f,.514f,.653f,.514f,1.0f,0xdbc3ecba);
    }
  }
}
