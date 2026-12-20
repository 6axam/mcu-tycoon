package games.mcutycoon.studio;

import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Standalone screen for designing the chip; JS owns all choices and validation. */
final class ChipDesigner {
  private static final int WHITE = 0xf2f9ffff, ICE = 0xaecdf9ff, SKY = 0x53edffff,
      GREEN = 0x7bf8a9ff, PINK = 0xffa8f3ff, GOLD = 0xf3d694b4, RED = 0xffa3c2ff;
  private static final JSONObject EXIT = exitAction();

  private ChipDesigner() {}

  static void draw(ScreenCanvas c, JSONObject data) {
    int step = data.optInt("step");
    boolean last = "price".equals(data.optString("stage")) || step == data.optInt("total", 5) - 1;
    int lit = last ? PINK : SKY;
    Theme.bg(c, last ? "price" : "creator");
    rail(c, data.optJSONArray("tabs"), step, lit);
    JSONObject a = data.optJSONObject("actions");
    if (last) {
      noScroll(c);
      quote(c, data, a);
    } else if (step == 0) {
      noScroll(c);
      passport(c, data, a);
    } else {
      parameters(c, data, step);
    }
    tray(c, data, a, last, lit);
  }

  static boolean scrollArea(ScreenCanvas c, float x, float y) {
    return c.maxScroll > 0 && x >= paneLeft(c) && x <= paneRight(c)
        && y >= paneTop(c) && y <= paneBottom(c);
  }

  private static float edge(ScreenCanvas c) { return Math.max(24, (c.w - 1320) * .5f); }
  private static float tabsY(ScreenCanvas c) { return Math.max(14, Math.min(26, c.h * .044f)); }
  private static float top(ScreenCanvas c) { return tabsY(c) + 74; }
  private static float bottom(ScreenCanvas c) { return c.h - 72; }
  private static float paneLeft(ScreenCanvas c) { return c.w * .29f + 14; }
  private static float paneRight(ScreenCanvas c) { return c.w - edge(c); }
  private static float paneTop(ScreenCanvas c) { return top(c); }
  private static float paneBottom(ScreenCanvas c) { return bottom(c); }

  private static void noScroll(ScreenCanvas c) { c.scroll = c.maxScroll = 0; }

  private static JSONObject exitAction() {
    JSONObject value = new JSONObject();
    try { value.put("a", "go"); value.put("v", "home"); }
    catch (JSONException ignored) {}
    return value;
  }

  private static JSONObject item(JSONObject set, String key) {
    return set == null ? null : set.optJSONObject(key);
  }

  private static boolean tap(JSONObject o) {
    return o != null && !o.optString("a").isEmpty();
  }

  private static void touch(ScreenCanvas c, JSONObject o, float x, float y, float w, float h) {
    if (tap(o) && w > 0 && h > 0) c.hit(o, x, y, w, h);
  }

  private static void glass(ScreenCanvas c, float x, float y, float w, float h, int tint, int border) {
    c.round(x, y, w, h, border);
    c.round(x + 1, y + 1, w - 2, h - 2, tint);
  }

  private static void rail(ScreenCanvas c, JSONArray tabs, int step, int lit) {
    if (tabs == null || tabs.length() < 1) return;
    float y = tabsY(c), pitch = 75, start = (c.w - pitch * tabs.length()) / 2;
    for (int i = 0; i < tabs.length(); i++) {
      JSONObject t = tabs.optJSONObject(i);
      if (t == null) continue;
      float x = start + i * pitch, iconX = x + (pitch - 46) / 2;
      boolean on = i == step;
      if (on) c.round(iconX - 4, y - 3, 54, 53, lit == PINK ? 0xf596ef42 : 0x50e7ff42);
      glass(c, iconX, y, 46, 46, on ? 0x3461aef6 : 0x202d609c, on ? lit : 0xc5ddff64);
      String k = t.optString("icon");
      if (!k.isEmpty()) c.icon(k, iconX + 10, y + 10, 26);
      c.text(t.optString("t"), x + 1, y + 49, pitch - 2, 18, 11, on ? lit : ICE);
      touch(c, t, x + 2, y, pitch - 4, 67);
    }
  }

  private static void passport(ScreenCanvas c, JSONObject d, JSONObject a) {
    float width = Math.min(604, c.w - 60), x = (c.w - width) / 2;
    float y = top(c) + Math.max(0, (bottom(c) - top(c) - 290) * .44f);
    c.text("НОВЫЙ МИКРОКОНТРОЛЛЕР", x, y, width, 40, 28, WHITE);
    c.text("КОРПУС И ПАСПОРТ МОДЕЛИ", x, y + 39, width, 20, 11, ICE);

    JSONArray packages = d.optJSONArray("packages");
    int n = packages == null ? 0 : packages.length();
    int shown = Math.max(1, n);
    float gap = 17, card = Math.min(173, (width - (shown - 1) * gap) / shown);
    float sx = (c.w - shown * card - (shown - 1) * gap) / 2, cy = y + 65;
    for (int j = 0; j < shown; j++) {
      JSONObject b = n == 0 ? null : packages.optJSONObject(j);
      String pkg = b == null ? d.optString("pkg") : b.optString("v");
      boolean chosen = b == null || b.optBoolean("on");
      float bx = sx + j * (card + gap);
      if (chosen) c.round(bx - 3, cy - 3, card + 6, 118, 0x5fe9ff53);
      glass(c, bx, cy, card, 112, chosen ? 0x254f7cec : 0x1b2962bb,
          chosen ? SKY : 0x9abce068);
      Theme.chip(c, bx + 15, cy + 5, card - 30, 72, pkg, "", chosen ? SKY : ICE);
      c.text(pkg, bx + 4, cy + 76, card - 8, 29, 18, chosen ? SKY : WHITE);
      touch(c, b, bx, cy, card, 112);
    }

    JSONArray fields = d.optJSONArray("fields");
    float field = (width - 12) / 2;
    passportField(c, fieldByAction(fields, "d-edit-series"), x, y + 192, field);
    passportField(c, fieldByAction(fields, "d-edit-name"), x + field + 12, y + 192, field);
    outlined(c, item(a, "next"), "ДАЛЕЕ    →", c.w / 2 - 107, y + 250, 214, 41, SKY);
  }

  private static JSONObject fieldByAction(JSONArray list, String key) {
    if (list != null)
      for (int i = 0; i < list.length(); i++) {
        JSONObject f = list.optJSONObject(i), edit = item(f, "current");
        if (edit != null && key.equals(edit.optString("a"))) return f;
      }
    return null;
  }

  private static void passportField(ScreenCanvas c, JSONObject f, float x, float y, float w) {
    if (f == null) return;
    JSONObject edit = item(f, "current");
    glass(c, x, y, w, 43, 0x182b61de, 0xa9cdff93);
    c.left(f.optString("label"), x + 12, y, w * .32f - 12, 43, 12, ICE);
    c.rect(x + w * .32f, y + 11, 1, 21, 0x93c9e16b);
    c.left(f.optString("value"), x + w * .32f + 11, y, w * .68f - 37, 43, 16, WHITE);
    c.text("›", x + w - 26, y, 18, 43, 20, SKY);
    touch(c, edit, x, y, w, 43);
  }

  private static void parameters(ScreenCanvas c, JSONObject d, int step) {
    float x = edge(c), split = c.w * .29f, w = split - x - 13;
    float y = top(c), space = bottom(c) - y, ship = Math.min(w, space * .53f);
    c.rect(split, y + 7, 1, space - 10, GOLD);
    c.text(d.optString("series"), x, y + 6, w, 23, 13, ICE);
    c.text(d.optString("name"), x, y + 27, w, 43, 29, WHITE);
    Theme.chip(c, x + (w - ship) / 2, y + 68, ship, Math.min(space * .48f, 202),
        d.optString("pkg"), d.optString("name"), SKY);
    float badgeY = bottom(c) - 69, half = (w - 10) / 2;
    badge(c, x, badgeY, half, "ЯДРО", amount(d, "perf", 1) + " MIPS");
    badge(c, x + half + 10, badgeY, half, "МОЩНОСТЬ", amount(d, "power", 1) + " мВт");
    c.text(d.optString("arch") + "  /  " + d.optString("pkg"), x, badgeY + 47, w, 20, 12, ICE);
    fields(c, d.optJSONArray("groups"));
  }

  private static void badge(ScreenCanvas c, float x, float y, float w, String label, String value) {
    glass(c, x, y, w, 43, 0x192b596f, 0x9bc4f071);
    c.text(label, x + 4, y, w - 8, 17, 10, ICE);
    c.text(value, x + 4, y + 16, w - 8, 24, 14, SKY);
  }

  private static void fields(ScreenCanvas c, JSONArray groups) {
    final float head = 23, pitch = 47;
    int n = groups == null ? 0 : groups.length();
    float total = 8;
    for (int i = 0; i < n; i++) {
      JSONObject g = groups.optJSONObject(i);
      JSONArray list = g == null ? null : g.optJSONArray("fields");
      if (list != null && list.length() > 0) total += head + pitch * list.length() + 5;
    }
    float x = paneLeft(c), w = paneRight(c) - x, y = paneTop(c), end = paneBottom(c), h = end - y;
    c.maxScroll = Math.max(0, total - h);
    c.scroll = Math.max(0, Math.min(c.scroll, c.maxScroll));
    float rowW = w - (c.maxScroll > 0 ? 10 : 0);
    if (!c.clip(x, y, w, h)) return;
    try {
      float pos = y + 5 - c.scroll;
      for (int i = 0; i < n; i++) {
        JSONObject g = groups.optJSONObject(i);
        JSONArray list = g == null ? null : g.optJSONArray("fields");
        if (list == null || list.length() == 0) continue;
        if (pos + head > y && pos < end) {
          c.rect(x + 1, pos + 9, 12, 1, SKY);
          c.left(g.optString("title"), x + 20, pos, rowW - 22, head - 3, 12, ICE);
        }
        pos += head;
        for (int j = 0; j < list.length(); j++) {
          JSONObject field = list.optJSONObject(j);
          if (field != null && pos + 42 > y && pos < end) parameter(c, field, x, pos, rowW);
          pos += pitch;
        }
        pos += 5;
      }
    } finally {
      c.unclip();
    }
    if (c.maxScroll > 0) {
      float thumb = Math.max(20, (h - 10) * h / total);
      c.rect(x + w - 4, y + 5, 2, h - 10, 0xadc9ef55);
      c.rect(x + w - 4, y + 5 + (h - 10 - thumb) * c.scroll / c.maxScroll, 2, thumb, SKY);
    }
  }

  private static void parameter(ScreenCanvas c, JSONObject f, float x, float y, float w) {
    glass(c, x, y, w, 42, 0x284180b9, 0xaacdf181);
    c.left(f.optString("label"), x + 14, y, w * .35f - 14, 42, 13, WHITE);
    float vx = x + w * .46f, valueW = w * .54f - 53;
    float cx = vx - 42;
    c.rect(x + w * .37f - 1, y + 10, 1, 22, 0xc9e2ff52);
    turn(c, item(f, "prev"), "←", cx, y + 4, 39, 34, SKY, true);
    turn(c, item(f, "next"), "→", x + w - 45, y + 4, 39, 34, SKY, true);
    c.text(f.optString("value"), vx, y, valueW, 42, 15, GREEN);
    JSONObject curr = item(f, "current");
    if (tap(curr) && curr.has("edit")) rowHit(c, curr, vx, y, valueW, 42);
  }

  private static void quote(ScreenCanvas c, JSONObject d, JSONObject a) {
    float width = Math.min(466, c.w - 52), x = (c.w - width) / 2;
    float y = top(c) + Math.max(0, (bottom(c) - top(c) - 302) * .44f);
    c.text("ЦЕНА И ЗАПУСК", x, y, width, 38, 28, WHITE);
    c.text(d.optString("series") + "  /  " + d.optString("name"), x, y + 37, width, 24, 13, ICE);

    float py = y + 70, bw = 60, inset = 8, midX = x + 142, midW = width - 284;
    glass(c, x, py, width, 72, 0x49245dc5, 0xffb2ff9a);
    turn(c, item(a, "priceDownLarge"), "−$1", x + inset, py + 10, bw, 52, PINK, false);
    turn(c, item(a, "priceDown"), "−$0.10", x + inset + bw + 5, py + 10, bw, 52, PINK, false);
    turn(c, item(a, "priceUp"), "+$0.10", x + width - inset - 2 * bw - 5, py + 10, bw, 52, PINK, false);
    turn(c, item(a, "priceUpLarge"), "+$1", x + width - inset - bw, py + 10, bw, 52, PINK, false);
    c.text(money(d, "price", 2), midX, py + 1, midW, 43, 31, WHITE);
    JSONObject edit = item(a, "priceEdit");
    if (tap(edit)) c.rect(midX + 9, py + 45, midW - 18, 1, PINK);
    c.text(tap(edit) ? "ВВЕСТИ ЦЕНУ  ›" : "ЦЕНА ЗА ЧИП", midX, py + 47, midW, 20, 10, PINK);
    touch(c, edit, midX, py + 5, midW, 62);
    c.text("Себестоимость  " + money(d, "cost", 2) + "  ·  Минимум  " + money(d, "minPrice", 2),
        x, y + 153, width, 24, 13, ICE);
    c.text("Маржа за чип   " + money(d, "margin", 2), x, y + 180, width, 28, 17,
        d.optDouble("margin", 0) < 0 ? RED : GREEN);

    String issue = d.optString("issue");
    JSONObject finish = item(a, "start"), fix = item(a, "fix");
    if (!issue.isEmpty()) c.text(issue, x, y + 211, width, 28, 13, RED);
    if (tap(finish) && issue.isEmpty()) outlined(c, finish, "СОЗДАТЬ", c.w / 2 - 110, y + 247, 220, 46, PINK);
    else if (tap(fix)) outlined(c, fix, fix.optString("t"), c.w / 2 - 128, y + 247, 256, 46, PINK);
  }

  private static void tray(ScreenCanvas c, JSONObject d, JSONObject a, boolean last, int lit) {
    float y = c.h - 59, x = edge(c);
    c.rect(0, y - 1, c.w, 1, 0xc1d9ff62);
    c.rect(0, y, c.w, 59, last ? 0x261837dc : 0x102345e3);
    JSONObject back = item(a, "back"), next = item(a, "next");
    boolean isBack = tap(back) && "d-step".equals(back.optString("a"));
    outlined(c, isBack || !tap(back) ? EXIT : back, "×", x, y + 9, 42, 41, lit);
    if (isBack) outlined(c, back, "←", x + 52, y + 9, 42, 41, lit);
    if (tap(next)) outlined(c, next, "ДАЛЕЕ   →", c.w - x - 112, y + 9, 112, 41, lit);
    float pill = 118, gap = 9, left = c.w / 2 - (3 * pill + 2 * gap) / 2;
    badge(c, left, y + 7, pill, "ЦЕНА", money(d, "price", 2));
    badge(c, left + pill + gap, y + 7, pill, "БЮДЖЕТ", money(d, "budget", 0));
    badge(c, left + 2 * (pill + gap), y + 7, pill, "СРОК", amount(d, "days", 0) + " дн.");
  }

  private static void outlined(ScreenCanvas c, JSONObject o, String text, float x, float y, float w, float h, int lit) {
    if (!tap(o)) return;
    glass(c, x, y, w, h, 0x1a2453f2, lit);
    c.text(text, x + 5, y, w - 10, h, 15, WHITE);
    touch(c, o, x, y, w, h);
  }

  private static void turn(ScreenCanvas c, JSONObject o, String name, float x, float y, float w, float h,
      int lit, boolean clipped) {
    boolean on = tap(o);
    glass(c, x, y, w, h, on ? 0x4a539ed6 : 0x3d406b81, on ? 0xdcf5ff9e : 0xacc6e44f);
    c.text(name, x + 4, y, w - 8, h, name.length() > 3 ? 13 : 18, on ? lit : 0x9fabd494);
    if (clipped) rowHit(c, o, x, y, w, h);
    else touch(c, o, x, y, w, h);
  }

  private static void rowHit(ScreenCanvas c, JSONObject o, float x, float y, float w, float h) {
    float clipTop = Math.max(y, paneTop(c)), clipEnd = Math.min(y + h, paneBottom(c));
    touch(c, o, x, clipTop, w, clipEnd - clipTop);
  }

  private static String amount(JSONObject d, String key, int decimals) {
    double v = d.optDouble(key, Double.NaN);
    return Double.isNaN(v) || Double.isInfinite(v) ? "—"
        : String.format(Locale.US, "%,." + decimals + "f", v).replace(',', ' ');
  }

  private static String money(JSONObject d, String key, int decimals) {
    String v = amount(d, key, decimals);
    return "—".equals(v) ? v : v.startsWith("-") ? "−$" + v.substring(1) : "$" + v;
  }
}
