package games.mcutycoon.studio;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Fullscreen component creator. Rendering is purely a projection of the JS wizard state. */
final class Creator {
  private static final int TEXT = 0xf5fbffff, DIM = 0xc0cbe9ff, CYAN = 0x64f5ffff,
      PINK = 0xffb5fbff, ROSE = 0xff9babff, STEEL = 0x7494c7ff;
  private static final float TOP = 110, BOTTOM = 82, ROW_PITCH = 47, GROUP_HEAD = 24;
  private static final JSONObject OFFICE = officeAction();

  private Creator() {}

  static void draw(Studio s, JSONObject c) {
    int step = c.optInt("step");
    boolean price = "price".equals(c.optString("stage")) || step >= 4;
    JSONObject actions = c.optJSONObject("actions");
    int accent = price ? PINK : CYAN;
    Look.backdrop(s, price ? "price" : step == 0 ? "creator" : "options");
    header(s, c);
    if (price) {
      clearScroll(s);
      pricing(s, c, actions);
    } else if (step == 0) {
      clearScroll(s);
      identity(s, c, actions);
    } else {
      options(s, c);
    }
    footer(s, c, actions, accent, price);
  }

  static boolean canScroll(Studio s, float x, float y) {
    return s.maxScroll > 0 && x >= paneX(s) && x <= right(s) && y >= TOP && y <= s.H - BOTTOM;
  }

  private static float left(Studio s) { return Math.max(28, (s.W - 1112) / 2); }
  private static float right(Studio s) { return s.W - left(s); }
  private static float paneX(Studio s) { return left(s) + (right(s) - left(s)) * .49f; }

  private static void clearScroll(Studio s) { s.maxScroll = 0; s.scroll = 0; }

  private static JSONObject officeAction() {
    JSONObject item = new JSONObject();
    try {
      item.put("a", "go");
      item.put("v", "home");
    } catch (JSONException ignored) { }
    return item;
  }

  private static JSONObject action(JSONObject actions, String key) {
    return actions == null ? null : actions.optJSONObject(key);
  }

  private static boolean hasAction(JSONObject item) {
    return item != null && !item.optString("a").isEmpty();
  }

  private static void hit(Studio s, JSONObject item, float x, float y, float w, float h) {
    if (hasAction(item) && w > 0 && h > 0)
      s.hits.add(new Studio.Hit(item, x, y, w, h));
  }

  private static void clippedHit(Studio s, JSONObject item, float x, float y, float w, float h) {
    float a = Math.max(TOP, y), b = Math.min(s.H - BOTTOM, y + h);
    hit(s, item, x, a, w, b - a);
  }

  private static void header(Studio s, JSONObject c) {
    JSONArray tabs = c.optJSONArray("tabs");
    if (tabs == null || tabs.length() == 0) return;
    float pitch = 84, start = (s.W - pitch * tabs.length()) / 2;
    for (int i = 0; i < tabs.length(); i++) {
      JSONObject tab = tabs.optJSONObject(i);
      if (tab == null) continue;
      boolean selected = i == c.optInt("step");
      float x = start + i * pitch, bx = x + (pitch - 49) / 2;
      if (selected) s.box(bx - 3, 19, 55, 55, 0x69eaff75);
      Look.glass(s, bx, 22, 49, 49, selected ? 0x286ba8ef : 0x203054bc);
      String icon = tab.optString("icon");
      if (!icon.isEmpty()) s.icon(icon, bx + 11, 33, 27);
      s.text(tab.optString("t"), x + 2, 72, pitch - 4, 23, 12, selected ? CYAN : DIM);
      if (selected) s.rect(bx + 14, 96, 21, 2, CYAN);
      hit(s, tab, x + 2, 18, pitch - 4, 82);
    }
  }

  private static void identity(Studio s, JSONObject c, JSONObject actions) {
    float bottom = s.H - BOTTOM, y = TOP + Math.max(0, (bottom - TOP - 304) / 2);
    float x = (s.W - 580) / 2, cardY = y + 65, cardW = 176, cardH = 119;
    s.text("ПАСПОРТ ЧИПА", x, y, 580, 40, 31, TEXT);
    s.text("Выбери корпус, серию и название микроконтроллера", x, y + 39, 580, 20, 14, DIM);

    JSONArray packages = c.optJSONArray("packages");
    int count = packages == null ? 0 : Math.min(3, packages.length());
    int shown = Math.max(1, count);
    float cardX = (s.W - shown * cardW - (shown - 1) * 16) / 2;
    for (int i = 0; i < shown; i++) {
      JSONObject item = count == 0 ? null : packages.optJSONObject(i);
      String pkg = item == null ? c.optString("pkg") : item.optString("v", item.optString("t"));
      boolean active = item == null || item.optBoolean("on");
      float bx = cardX + i * (cardW + 16);
      if (active) s.box(bx - 2, cardY - 2, cardW + 4, cardH + 4, 0x69eaff9e);
      Look.glass(s, bx, cardY, cardW, cardH, active ? 0x214672f5 : 0x253650cf);
      chip(s, "", pkg, bx + 17, cardY + 4, cardW - 34, 75, active ? CYAN : STEEL);
      s.text(item == null ? pkg : item.optString("t"), bx + 8, cardY + 74, cardW - 16, 26, 18, TEXT);
      s.text(packageHint(pkg), bx + 9, cardY + 98, cardW - 18, 17, 10, active ? CYAN : DIM);
      hit(s, item, bx, cardY, cardW, cardH);
    }

    JSONArray fields = c.optJSONArray("fields");
    for (int i = 0; i < 2; i++) {
      JSONObject f = identityField(fields, i == 0 ? "d-edit-series" : "d-edit-name");
      if (f == null) f = fields == null ? null : fields.optJSONObject(i);
      if (f == null) continue;
      float bx = x + i * 296, fy = y + 198, fw = 284;
      JSONObject edit = f.optJSONObject("current");
      Look.glass(s, bx, fy, fw, 51, 0x1a3154e8);
      s.text(f.optString("label"), bx + 10, fy + 2, 88, 47, 13, DIM);
      s.rect(bx + 101, fy + 12, 1, 27, 0x6ca4c8a0);
      s.text(f.optString("value"), bx + 109, fy + 2, fw - 143, 47, 17, TEXT);
      if (hasAction(edit)) {
        s.text("›", bx + fw - 29, fy + 2, 18, 47, 19, CYAN);
        hit(s, edit, bx, fy, fw, 51);
      }
    }
    outline(s, action(actions, "next"), "ДАЛЕЕ   →", (s.W - 248) / 2, y + 261, 248, 43, CYAN);
  }

  private static JSONObject identityField(JSONArray fields, String name) {
    if (fields == null) return null;
    for (int i = 0; i < fields.length(); i++) {
      JSONObject f = fields.optJSONObject(i), item = f == null ? null : f.optJSONObject("current");
      if (item != null && name.equals(item.optString("a"))) return f;
    }
    return null;
  }

  private static String packageHint(String pkg) {
    if ("DIP".equalsIgnoreCase(pkg)) return "ДВА РЯДА ВЫВОДОВ";
    if ("QFN".equalsIgnoreCase(pkg)) return "КОНТАКТЫ ПО КРАЯМ";
    if ("BGA".equalsIgnoreCase(pkg)) return "ШАРИКОВЫЕ КОНТАКТЫ";
    return "КОРПУС";
  }

  private static void options(Studio s, JSONObject c) {
    float x = left(s), split = paneX(s), rx = split + 16, rr = right(s), bottom = s.H - BOTTOM;
    float previewW = split - x - 18, bodyH = bottom - TOP;
    s.rect(split - 5, TOP + 4, 1, bodyH - 8, 0xbad3ffaa);
    Look.glass(s, x, TOP + 4, previewW, bodyH - 8, 0x102347a0);
    s.text(c.optString("series"), x + 13, TOP + 14, previewW - 26, 22, 14, DIM);
    s.text(c.optString("name"), x + 14, TOP + 35, previewW - 28, 41, 29, TEXT);
    float aW = Math.min(previewW - 58, 300), aH = Math.min(174, bodyH - 148);
    chip(s, c, x + (previewW - aW) / 2, TOP + 76 + (bodyH - 148 - aH) / 2, aW, aH, CYAN);
    float statY = bottom - 62, tileW = (previewW - 38) / 3;
    previewStat(s, x + 11, statY, tileW, "ЯДРО", number(c, "perf", 1) + " MIPS");
    previewStat(s, x + 19 + tileW, statY, tileW, "МОЩНОСТЬ", number(c, "power", 1) + " мВт");
    previewStat(s, x + 27 + 2 * tileW, statY, tileW, "КОРПУС", c.optString("pkg"));
    drawFields(s, c, rx, rr - rx, bottom);
  }

  private static void previewStat(Studio s, float x, float y, float w, String label, String val) {
    Look.glass(s, x, y, w, 48, 0x243861e0);
    s.text(label, x + 4, y + 2, w - 8, 17, 10, DIM);
    s.text(val, x + 4, y + 17, w - 8, 25, 15, CYAN);
  }

  private static void drawFields(Studio s, JSONObject c, float x, float w, float bottom) {
    JSONArray groups = c.optJSONArray("groups");
    int groupsCount = groups == null ? 0 : groups.length();
    float contentH = 5;
    for (int i = 0; i < groupsCount; i++) {
      JSONObject group = groups.optJSONObject(i);
      JSONArray fields = group == null ? null : group.optJSONArray("fields");
      if (fields != null && fields.length() > 0) contentH += GROUP_HEAD + fields.length() * ROW_PITCH + 6;
    }
    float available = bottom - TOP;
    s.maxScroll = Math.max(0, contentH - available);
    s.scroll = Math.max(0, Math.min(s.scroll, s.maxScroll));
    float useW = w - (s.maxScroll > 0 ? 10 : 0);
    s.batch.flush();
    Rectangle clip = new Rectangle(x * s.scale, (s.H - bottom) * s.scale,
        w * s.scale, available * s.scale);
    if (!ScissorStack.pushScissors(clip)) return;
    try {
      float y = TOP + 5 - s.scroll;
      for (int i = 0; i < groupsCount; i++) {
        JSONObject group = groups.optJSONObject(i);
        JSONArray fields = group == null ? null : group.optJSONArray("fields");
        if (fields == null || fields.length() == 0) continue;
        if (y + GROUP_HEAD > TOP && y < bottom) {
          s.rect(x + 2, y + 8, 12, 2, CYAN);
          s.text(group.optString("title"), x + 20, y, Math.min(216, useW - 24), GROUP_HEAD - 4, 12, DIM);
        }
        y += GROUP_HEAD;
        for (int j = 0; j < fields.length(); j++) {
          JSONObject f = fields.optJSONObject(j);
          if (f != null && y + ROW_PITCH > TOP && y < bottom)
            option(s, f, x, y, useW);
          y += ROW_PITCH;
        }
        y += 6;
      }
      s.batch.flush();
    } finally {
      ScissorStack.popScissors();
    }
    if (s.maxScroll > 0) {
      float track = available - 8, bar = Math.max(22, track * available / contentH);
      s.rect(x + w - 4, TOP + 4, 2, track, 0x82a1ce52);
      s.rect(x + w - 4, TOP + 4 + (track - bar) * s.scroll / s.maxScroll, 2, bar, CYAN);
    }
  }

  private static void option(Studio s, JSONObject f, float x, float y, float w) {
    JSONObject prev = f.optJSONObject("prev"), next = f.optJSONObject("next"), current = f.optJSONObject("current");
    float h = 42, labelW = w * .42f, arrow = 43;
    Look.glass(s, x, y, w, h, 0x233b65e2);
    s.text(f.optString("label"), x + 10, y, labelW - 18, h, 14, DIM);
    s.rect(x + labelW, y + 9, 1, h - 18, 0x809ac465);
    float valueX = x + labelW + arrow, valueW = w - labelW - arrow * 2;
    if (hasAction(prev)) stepper(s, prev, "←", x + labelW + 5, y + 4, arrow - 9, h - 8, CYAN, true);
    if (hasAction(next)) stepper(s, next, "→", x + w - arrow + 4, y + 4, arrow - 9, h - 8, CYAN, true);
    boolean edit = hasAction(current) && current.has("edit");
    s.text(f.optString("value"), valueX, y + 1, valueW, h - 2, 16, TEXT);
    if (edit) clippedHit(s, current, valueX, y, valueW, h);
  }

  private static void pricing(Studio s, JSONObject c, JSONObject actions) {
    float x = (s.W - 482) / 2, bottom = s.H - BOTTOM;
    float y = TOP + Math.max(0, (bottom - TOP - 330) / 2);
    s.text("ЦЕНА И ЗАПУСК", x, y, 482, 42, 30, TEXT);
    s.text(c.optString("series") + "  /  " + c.optString("name"), x + 10, y + 43, 462, 21, 14, DIM);
    float pillX = x + 38, pillY = y + 72, pillW = 406;
    Look.glass(s, pillX, pillY, pillW, 74, 0x4b325edd);
    boolean large = actions != null && (actions.has("priceDownLarge") || actions.has("priceUpLarge"));
    float middleX, middleW;
    if (large) {
      stepper(s, action(actions, "priceDownLarge"), "−1.00", pillX + 10, pillY + 11, 58, 52, PINK, false);
      stepper(s, action(actions, "priceDown"), "−0.10", pillX + 74, pillY + 11, 58, 52, PINK, false);
      stepper(s, action(actions, "priceUp"), "+0.10", pillX + pillW - 132, pillY + 11, 58, 52, PINK, false);
      stepper(s, action(actions, "priceUpLarge"), "+1.00", pillX + pillW - 68, pillY + 11, 58, 52, PINK, false);
      middleX = pillX + 143;
      middleW = pillW - 286;
    } else {
      stepper(s, action(actions, "priceDown"), "−", pillX + 10, pillY + 11, 53, 52, PINK, false);
      stepper(s, action(actions, "priceUp"), "+", pillX + pillW - 63, pillY + 11, 53, 52, PINK, false);
      middleX = pillX + 73;
      middleW = pillW - 146;
    }
    JSONObject edit = action(actions, "priceEdit");
    boolean editable = hasAction(edit) && edit.has("edit");
    s.text(dollars(c, "price", 2), middleX, pillY + 1, middleW, 44, 31, TEXT);
    if (editable) {
      s.rect(middleX + 9, pillY + 44, middleW - 18, 1, 0xffb7ffd0);
      hit(s, edit, middleX - 5, pillY + 6, middleW + 10, 62);
    }
    s.text(editable ? "ВВЕСТИ ЦЕНУ  ›" : "ЦЕНА ЗА ЧИП", middleX, pillY + 46, middleW, 21, 10, PINK);
    double margin = c.optDouble("margin", Double.NaN);
    s.text("Себестоимость  " + dollars(c, "cost", 2)
        + "  ·  Мин. цена  " + dollars(c, "minPrice", 2),
        x, y + 153, 482, 30, 15, DIM);
    s.text("Маржа за чип  " + dollars(c, "margin", 2), x, y + 182, 482, 29, 17, margin < 0 ? ROSE : PINK);
    String issue = c.optString("issue");
    JSONObject start = action(actions, "start"), fix = action(actions, "fix");
    if (issue.isEmpty() && hasAction(start)) {
      outline(s, start, "СОЗДАТЬ", x + 112, y + 236, 258, 49, PINK);
    } else {
      s.text(issue, x + 12, y + 213, 458, 30, 14, ROSE);
      if (hasAction(fix)) outline(s, fix, fix.optString("t", "ИСПРАВИТЬ"), x + 94, y + 253, 294, 47, PINK);
    }
  }

  private static void footer(Studio s, JSONObject c, JSONObject actions, int accent, boolean price) {
    float base = s.H - 68, left = left(s), right = right(s);
    s.rect(0, base - 2, s.W, 1, 0xb4cee075);
    s.rect(0, base - 1, s.W, 69, 0x0a1234e3);
    JSONObject back = action(actions, "back");
    boolean exits = hasAction(back) && !"d-step".equals(back.optString("a"));
    outline(s, exits ? back : OFFICE, "×", left, base + 12, 49, 43, accent);
    if (hasAction(back) && !exits) outline(s, back, "←", left + 59, base + 12, 49, 43, accent);
    if (!price) outline(s, action(actions, "next"), "Далее   →", right - 120, base + 12, 120, 43, accent);
    float center = s.W / 2;
    summary(s, center - 173, base + 12, 165, "БЮДЖЕТ", dollars(c, "budget", 0), accent);
    summary(s, center + 8, base + 12, 165, "СРОК", number(c, "days", 0) + " дн.", accent);
  }

  private static void summary(Studio s, float x, float y, float w, String label, String val, int accent) {
    Look.glass(s, x, y, w, 43, 0x263655d8);
    s.text(label, x + 4, y + 2, 67, 39, 10, DIM);
    s.text(val, x + 69, y + 2, w - 76, 39, 15, accent);
  }

  private static void outline(Studio s, JSONObject item, String label, float x, float y, float w, float h, int accent) {
    if (!hasAction(item)) return;
    s.box(x, y, w, h, accent);
    s.box(x + 2, y + 2, w - 4, h - 4, 0x152549ff);
    s.text(label, x + 7, y, w - 14, h, 17, TEXT);
    hit(s, item, x, y, w, h);
  }

  private static void stepper(Studio s, JSONObject item, String label, float x, float y, float w, float h,
      int accent, boolean clipped) {
    boolean enabled = hasAction(item);
    Look.glass(s, x, y, w, h, enabled ? 0x48619ae0 : 0x2e355680);
    s.text(label, x, y, w, h, 20, enabled ? accent : 0x9ca6ba97);
    if (clipped) clippedHit(s, item, x - 1, y - 3, w + 2, h + 6);
    else hit(s, item, x, y, w, h);
  }

  private static String number(JSONObject c, String key, int decimals) {
    double n = c.optDouble(key, Double.NaN);
    if (Double.isNaN(n) || Double.isInfinite(n)) return "—";
    return String.format(Locale.US, "%,." + decimals + "f", n).replace(',', ' ');
  }

  private static String dollars(JSONObject c, String key, int decimals) {
    String value = number(c, key, decimals);
    if (value.equals("—")) return value;
    if (value.startsWith("-")) return "−$" + value.substring(1);
    return "$" + value;
  }

  /** Stylized original package. It illustrates package family, not actual pin counts. */
  private static void chip(Studio s, JSONObject c, float x, float y, float w, float h, int accent) {
    chip(s, c.optString("name"), c.optString("pkg"), x, y, w, h, accent);
  }

  private static void chip(Studio s, String name, String pkg, float x, float y, float w, float h, int accent) {
    boolean dip = "DIP".equalsIgnoreCase(pkg), bga = "BGA".equalsIgnoreCase(pkg);
    float bw = w * (dip ? .78f : .61f), bh = h * (dip ? .53f : .66f);
    float xx = x + (w - bw) / 2, yy = y + (h - bh) / 2;
    s.box(x + w * .04f, y + h * .10f, w * .92f, h * .80f, 0x507bc628);
    s.box(xx - w * .07f, yy + h * .13f, bw + w * .14f, bh, 0x080d265e);
    int pins = dip ? 8 : 7;
    if (bga) {
      for (int i = 0; i < 9; i++) {
        s.box(xx + bw / 12 + i * bw / 10, yy + bh * .99f, w * .027f, h * .038f, 0xb6c7ddff);
      }
    } else {
      for (int i = 0; i < pins; i++) {
        float p = xx + bw * .11f + i * bw * .78f / pins, pw = bw / (pins * 2.2f);
        s.rect(p, yy - h * .10f, pw, h * .15f, STEEL);
        s.rect(p, yy + bh - h * .04f, pw, h * .16f, 0xb7c8deff);
        if (!dip) {
          float z = yy + bh * .10f + i * bh * .79f / pins;
          s.rect(xx - w * .075f, z, w * .091f, Math.max(2, h * .029f), STEEL);
          s.rect(xx + bw - w * .012f, z, w * .088f, Math.max(2, h * .029f), 0xb7c8deff);
        }
      }
    }
    s.box(xx, yy, bw, bh, 0x4a6591ff);
    s.box(xx + 2, yy + 2, bw - 4, bh - 4, 0x132442ff);
    s.rect(xx + bw * .14f, yy + bh * .13f, bw * .72f, 1, 0x8cb3df9a);
    s.rect(xx + bw * .12f, yy + bh * .24f, Math.max(3, h * .044f), Math.max(3, h * .044f), accent);
    if (name.isEmpty()) {
      s.rect(xx + bw * .33f, yy + bh * .48f, bw * .34f, 2, accent);
      s.rect(xx + bw * .41f, yy + bh * .62f, bw * .18f, 1, STEEL);
    } else {
      s.text(name, xx + 7, yy + bh * .25f, bw - 14, bh * .48f, Math.min(23, h * .15f), TEXT);
      s.text(pkg, xx + 6, yy + bh * .68f, bw - 12, bh * .22f, Math.min(11, h * .105f), accent);
    }
  }
}
