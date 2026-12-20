package games.mcutycoon.studio;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Native control surfaces for research, operations, and business. */
final class ControlDeck {
  private static final int TEXT = 0xeefbffff, DIM = 0xa7c7d5ff, AQUA = 0x7ef4ddff;
  private static final int LOW = 0x476677ff, INK = 0x071b25ff, LINE = 0x739cac66;
  private static final int GOLD = 0xffd787ff, RED = 0xffa291ff;

  private static final int COPY = 0, DATA = 1, ACTIONS = 2, TREND = 3;

  private ControlDeck() {}

  static void draw(ScreenCanvas c, JSONObject frame) {
    String page = frame.optString("page");
    if (page.equals("research")) research(c, frame);
    else business(c, frame, page);
  }

  private static JSONArray array(JSONObject o, String key) {
    JSONArray values = o == null ? null : o.optJSONArray(key);
    return values == null ? new JSONArray() : values;
  }

  private static boolean action(JSONObject o) {
    return o != null && !o.optString("a").isEmpty();
  }

  private static String text(JSONObject o) {
    return o == null ? "" : o.optString("t");
  }

  private static void glass(ScreenCanvas c, float x, float y, float w, float h, int color, int edge) {
    c.round(x, y + 4, w, h, 13, 0x010c1466);
    c.round(x, y, w, h, 13, color);
    c.stroke(x, y, w, h, 13, 1, edge);
  }

  private static void button(
      ScreenCanvas c, JSONObject o, String label, float x, float y, float w, float h,
      boolean hot, boolean destructive, float top, float bottom) {
    if (!action(o) || w <= 0 || h <= 0) return;
    boolean on = o.optBoolean("on");
    int fill = destructive ? 0x7e393cff : hot ? 0x78e3cfff : on ? 0x2b5b64ff : 0x1a3644ff;
    int edge = destructive ? 0xda766aff : hot ? 0xaeffeeff : on ? 0x79e3d2bb : LINE;
    int ink = hot && !destructive ? INK : TEXT;
    c.round(x, y, w, h, 8, fill);
    c.stroke(x, y, w, h, 8, 1, edge);
    String icon = o.optString("icon");
    if (!icon.isEmpty() && label.isEmpty()) {
      float side = Math.min(21, h - 12);
      c.icon(icon, x + (w - side) * .5f, y + (h - side) * .5f, side);
    } else {
      if (on && !hot && w > 64) c.round(x + 5, y + 7, 3, h - 14, 1.5f, AQUA);
      c.text(label, x + 9, y, w - 18, h, h >= 44 ? 17 : 14, ink);
    }
    c.hitClipped(o, x, y, w, h, top, bottom);
  }

  private static void header(
      ScreenCanvas c, String icon, String title, String sub, String target, boolean close) {
    float w = c.w;
    c.rect(0, 0, w, 68, 0x071b26e9);
    c.rect(0, 67, w, 1, 0x8cdbd45c);
    c.round(22, 12, 44, 44, 11, 0x214651dc);
    if (!icon.isEmpty()) c.icon(icon, 34, 24, 20);
    c.left(title, 79, 9, w - 172, 31, 25, TEXT);
    c.left(sub, 80, 41, w - 172, 17, 12, DIM);
    if (close) {
      button(c, ScreenCanvas.action("go", target), "×", w - 66, 13, 44, 41,
          false, false, 0, c.h);
    }
  }

  private static void footer(
      ScreenCanvas c, JSONObject frame, JSONObject science, boolean frozen) {
    float y = c.h - 58;
    c.rect(0, y, c.w, 58, 0x081d27f5);
    c.rect(0, y, c.w, 1, 0x95e5db61);
    JSONArray hud = array(frame, "hud");
    JSONObject cash = hud.optJSONObject(1);
    float x = 24;
    if (science != null) {
      stat(c, "ДЕНЬГИ", science.optString("cash"), x, y + 9, 123, cash);
      stat(c, "ОЧКИ НАУКИ", String.valueOf(science.optInt("rp")), x + 134, y + 9, 115, null);
      String active = science.optString("active");
      c.left(active.isEmpty() ? "Лаборатория свободна" : "В работе: " + active,
          x + 265, y + 10, c.w - 536, 36, 14, active.isEmpty() ? DIM : AQUA);
    } else {
      stat(c, "КАПИТАЛ", text(cash), x, y + 9, 123, frozen ? null : cash);
      JSONObject date = hud.optJSONObject(4);
      stat(c, "ДАТА", text(date), x + 134, y + 9, 140, frozen ? null : date);
      JSONObject rp = hud.optJSONObject(2);
      stat(c, "НАУКА", text(rp) + " ОИ", x + 285, y + 9, 104, frozen ? null : rp);
    }
    if (!frozen) for (int i = 0; i < 4; i++) {
      JSONObject clock = hud.optJSONObject(5 + i);
      button(c, clock, text(clock), c.w - 214 + i * 48, y + 10, 40, 37,
          clock != null && clock.optBoolean("on"), false, y + 1, c.h);
    }
  }

  private static void stat(
      ScreenCanvas c, String label, String value, float x, float y, float w, JSONObject hit) {
    c.round(x, y, w, 40, 8, 0x21434fff);
    c.left(label, x + 10, y + 1, w - 20, 15, 9, DIM);
    c.left(value, x + 10, y + 15, w - 20, 21, 15, AQUA);
    if (action(hit)) c.hit(hit, x, y, w, 40);
  }

  private static void research(ScreenCanvas c, JSONObject frame) {
    JSONObject science = frame.optJSONObject("science");
    if (science == null) science = new JSONObject();
    Theme.bg(c, "research");
    header(c, "research", "Исследования", "НАУЧНО-ТЕХНОЛОГИЧЕСКИЙ КОМПЛЕКС", "home", true);
    float edge = 32, gap = 13, content = c.w - edge * 2, tab = (content - gap * 4) / 5;
    JSONArray branches = array(science, "branches"), cards = array(science, "cards");
    for (int i = 0; i < branches.length(); i++) {
      JSONObject branch = branches.optJSONObject(i);
      if (!action(branch)) continue;
      button(c, branch, text(branch), edge + (i % 5) * (tab + gap), 81 + (i / 5) * 39,
          tab, 33, branch.optBoolean("on"), false, 68, c.h - 58);
    }
    float infoY = 86 + 39 * ((branches.length() + 4) / 5);
    c.round(edge, infoY, content, 25, 8, 0x153c4abb);
    c.left(science.optString("description"), edge + 14, infoY, content - 28, 25, 14, DIM);

    float top = infoY + 38, bottom = c.h - 73, cw = (content - gap * 2) / 3;
    float ch = Math.max(117, Math.min(155, (bottom - top - gap - 2) / 2));
    int count = Math.max(6, cards.length()), rows = (count + 2) / 3;
    c.maxScroll = Math.max(0, rows * (ch + gap) - gap - (bottom - top));
    if (c.clip(edge - 2, top, content + 4, bottom - top)) {
      for (int i = 0; i < count; i++) {
        float x = edge + (i % 3) * (cw + gap), y = top - c.scroll + (i / 3) * (ch + gap);
        if (y + ch <= top || y >= bottom) continue;
        JSONObject item = cards.optJSONObject(i);
        if (item != null) researchCard(c, item, x, y, cw, ch, top, bottom);
        else if (i == cards.length()) {
          glass(c, x, y, cw, ch, 0x183541c4, 0x709a9d62);
          c.left("Состояние лаборатории", x + 17, y + 19, cw - 34, 23, 18, DIM);
          String state = science.optString("active");
          wrap(c, state.isEmpty() ? "Ожидает выбора исследования" : state,
              x + 17, y + 53, cw - 34, 14, DIM, 3);
        }
      }
      c.unclip();
    }
    footer(c, frame, science, false);
  }

  private static void researchCard(
      ScreenCanvas c, JSONObject card, float x, float y, float w, float h,
      float top, float bottom) {
    JSONObject choice = card.optJSONObject("action");
    String status = card.optString("status");
    boolean ready = action(choice), complete = status.equals("Изучено"), busy = status.equals("В работе");
    int edge = ready ? 0x8cf4e2b7 : busy ? 0xf0be7ba6 : 0x719eaa71;
    glass(c, x, y, w, h, ready ? 0x225567e9 : 0x153642e3, edge);
    c.round(x + 14, y + 12, w - 28, 2, 1, ready ? AQUA : busy ? GOLD : LINE);
    String name = card.optString("title");
    int div = name.indexOf(" · ");
    String n = div < 0 ? "•" : name.substring(0, div);
    if (div >= 0) name = name.substring(div + 3);
    c.round(x + 15, y + 20, 26, 26, 7, ready ? 0x377f87ff : 0x294b56ff);
    c.text(n, x + 15, y + 20, 26, 26, 15, ready ? AQUA : DIM);
    wrap(c, name, x + 50, y + 20, w - 65, 15, TEXT, 2);
    c.left(card.optString("meta"), x + 16, y + 54, w - 32, 19, 12, DIM);
    if (ready) {
      button(c, choice, text(choice), x + 15, y + h - 41, w - 30, 31,
          true, false, top, bottom);
    } else {
      c.round(x + 15, y + h - 44, w - 30, 34, 7, 0x102733df);
      wrap(c, status, x + 22, y + h - 39, w - 44, 12, complete ? AQUA : busy ? GOLD : DIM, 2);
    }
  }

  private static String routeName(String page) {
    switch (page) {
      case "factory": return "Контрактные фабрики";
      case "company": return "Компания";
      case "lab": return "Техническая лаборатория";
      case "market": return "Рынок MCU";
      case "shop": return "JadePort";
      case "forum": return "Сообщество";
      case "design": case "design-job": return "Разработка чипа";
      case "menu": return "Управление игрой";
      case "reset": return "Сброс прогресса";
      case "over": return "Компания закрыта";
      default: return "Рабочий стол";
    }
  }

  private static String routeSub(String page) {
    switch (page) {
      case "market": return "СПРОС / СЕГМЕНТЫ / КОНКУРЕНТЫ";
      case "company": return "КОМАНДА / ОФИС / КАПИТАЛ";
      case "factory": return "КОНТРАКТЫ / ПАРТИИ / ПОСТАВКИ";
      case "lab": return "МОНТАЖ / SDK / ДИАГНОСТИКА";
      case "forum": return "ОБСУЖДЕНИЯ / ДОКУМЕНТАЦИЯ";
      case "shop": return "ОБРАЗЦЫ / ПОСТАВЩИКИ";
      case "design": case "design-job": return "СТАТУС ПРОЕКТА";
      default: return "MCU TYCOON / КОМАНДНЫЙ ЦЕНТР";
    }
  }

  private static String routeIcon(String page) {
    if (page.equals("over") || page.equals("reset") || page.equals("menu")) return "menu";
    if (page.equals("design-job")) return "design";
    switch (page) {
      case "market": case "shop": case "forum": case "lab": case "factory":
      case "company": case "design": return page;
      default: return "home";
    }
  }

  private static final class Band {
    final int kind;
    final String copy;
    final JSONArray points;
    final List<JSONObject> items;
    Band(int kind, String copy, JSONArray points, List<JSONObject> items) {
      this.kind = kind;
      this.copy = copy;
      this.points = points;
      this.items = items;
    }
  }

  private static final class Card {
    final String title;
    final List<Band> bands = new ArrayList<>();
    Card(String title) { this.title = title; }
  }

  private static final class Deck {
    final List<Card> cards = new ArrayList<>();
    final List<JSONObject> controls = new ArrayList<>();
    Card current;
    void start(String title) {
      current = new Card(title);
      cards.add(current);
    }
    void add(String page, Band band) {
      if (current == null) start(routeName(page));
      current.bands.add(band);
    }
  }

  private static boolean filter(String a) {
    return a.equals("section") || a.equals("m-segment") || a.equals("m-channel") ||
        a.equals("m-filter") || a.equals("l-tab");
  }

  private static Deck adapt(JSONObject frame, String page) {
    Deck deck = new Deck();
    JSONArray rows = array(frame, "rows");
    for (int i = 0; i < rows.length(); i++) {
      JSONObject entry = rows.optJSONObject(i);
      if (entry != null) {
        if (entry.has("title")) deck.start(entry.optString("title"));
        else if (entry.has("plot"))
          deck.add(page, new Band(TREND, "", entry.optJSONArray("plot"), null));
        else if (entry.has("note")) deck.add(page, new Band(COPY, entry.optString("note"), null, null));
        continue;
      }
      JSONArray group = rows.optJSONArray(i);
      if (group == null) continue;
      JSONObject maybeDate = group.optJSONObject(1);
      if (page.equals("forum") && group.length() == 2 && text(maybeDate).contains(" · день ") &&
          !action(group.optJSONObject(0)) && !action(maybeDate)) {
        deck.start(text(group.optJSONObject(0)));
        deck.add(page, new Band(COPY, text(maybeDate), null, null));
        continue;
      }
      List<JSONObject> info = new ArrayList<>(), controls = new ArrayList<>();
      for (int j = 0; j < group.length(); j++) {
        JSONObject item = group.optJSONObject(j);
        if (item == null) continue;
        if (!action(item)) info.add(item);
        else if (filter(item.optString("a"))) deck.controls.add(item);
        else controls.add(item);
      }
      if (!info.isEmpty()) deck.add(page, new Band(DATA, "", null, info));
      if (!controls.isEmpty()) deck.add(page, new Band(ACTIONS, "", null, controls));
    }
    return deck;
  }

  private static void business(ScreenCanvas c, JSONObject frame, String page) {
    Theme.bg(c, "business");
    boolean over = page.equals("over");
    header(c, routeIcon(page), routeName(page), routeSub(page), page.equals("reset") ? "menu" : "home", !over);
    Deck deck = adapt(frame, page);
    float top = 82, bottom = c.h - 70;
    float railW = Math.min(241, Math.max(182, c.w * .215f)), x = railW + 42, w = c.w - x - 24;
    sidebar(c, deck.controls, page, top, bottom, railW);
    int cols = page.equals("shop") || page.equals("forum") ? 2 : 1;
    float gap = 14, cw = (w - gap * (cols - 1)) / cols;
    List<Card> cards = new ArrayList<>();
    for (Card card : deck.cards) if (!card.bands.isEmpty()) cards.add(card);
    if (cards.isEmpty()) {
      float y = top + 8;
      glass(c, x, y, w, 95, 0x1a3948eb, LINE);
      c.left("Здесь пока нет данных", x + 20, y + 13, w - 40, 28, 21, TEXT);
      c.left("Выбери другой раздел слева или вернись в офис.", x + 20, y + 47, w - 40, 25, 15, DIM);
    }
    float contentY = top + 2 - c.scroll;
    boolean clipped = c.clip(x - 2, top, w + 4, bottom - top);
    for (int i = 0; i < cards.size(); i += cols) {
      float height = 0;
      for (int j = 0; j < cols && i + j < cards.size(); j++) {
        Card card = cards.get(i + j);
        float ch = measure(card, cw);
        height = Math.max(height, ch);
        if (clipped && contentY + ch > top && contentY < bottom)
          paint(c, card, page, x + j * (cw + gap), contentY, cw, ch, top, bottom);
      }
      contentY += height + gap;
    }
    if (clipped) c.unclip();
    float extent = contentY + c.scroll - gap;
    c.maxScroll = Math.max(0, extent - bottom + 3);
    if (c.maxScroll > 0) {
      float lane = bottom - top, thumb = Math.max(28, lane * lane / (lane + c.maxScroll));
      c.round(c.w - 13, top, 4, lane, 2, 0x294c5d99);
      c.round(c.w - 13, top + (lane - thumb) * Math.min(1, c.scroll / c.maxScroll),
          4, thumb, 2, 0x7bc4c4bb);
    }
    footer(c, frame, null, over || page.equals("reset"));
  }

  private static void sidebar(
      ScreenCanvas c, List<JSONObject> filters, String page, float top, float bottom, float w) {
    float x = 22, y = top + 3;
    glass(c, x, y, w, bottom - y, 0x102c3add, LINE);
    c.round(x + 13, y + 15, 33, 31, 7, 0x294b5afe);
    c.icon(routeIcon(page), x + 22, y + 22, 16);
    c.left(filters.isEmpty() ? "Кабинет" : "Разделы", x + 55, y + 17, w - 68, 26, 18, TEXT);
    y += 57;
    int cols = filters.size() > 5 ? 2 : 1;
    float bw = (w - 24 - (cols - 1) * 5) / cols;
    for (int i = 0; i < filters.size(); i++) {
      JSONObject f = filters.get(i);
      button(c, f, text(f), x + 12 + (i % cols) * (bw + 5), y + 35 * (i / cols),
          bw, 30, f.optBoolean("on"), false, top, bottom);
    }
    y += 35 * ((filters.size() + cols - 1) / cols);
    if (page.equals("over") || page.equals("reset")) return;
    String[] links = shortcuts(page);
    if (y + 93 >= bottom) return;
    c.rect(x + 13, y + 3, w - 26, 1, LINE);
    c.left("БЫСТРЫЙ ПЕРЕХОД", x + 14, y + 10, w - 28, 19, 10, DIM);
    for (int i = 0; i < links.length; i++) {
      String link = links[i];
      button(c, ScreenCanvas.action("go", link), routeName(link),
          x + 12, y + 35 + i * 37, w - 24, 31, false, false, top, bottom);
    }
  }

  private static String[] shortcuts(String page) {
    switch (page) {
      case "market": return new String[] {"shop", "forum"};
      case "shop": return new String[] {"market", "forum"};
      case "forum": return new String[] {"market", "lab"};
      case "lab": return new String[] {"research", "factory"};
      case "factory": return new String[] {"design", "market"};
      case "company": return new String[] {"factory", "market"};
      case "design": case "design-job": return new String[] {"factory", "lab"};
      default: return new String[] {"company", "research"};
    }
  }

  private static float measure(Card c, float w) {
    float h = 55;
    for (Band b : c.bands) h += bandSize(b, w - 32);
    return h + 10;
  }

  private static int columnCount(float w, boolean actions) {
    return actions ? (w >= 470 ? 3 : w >= 245 ? 2 : 1) : (w >= 465 ? 4 : w >= 255 ? 3 : 2);
  }

  private static float bandSize(Band b, float w) {
    if (b.kind == TREND) return 126;
    if (b.kind == COPY) return Math.max(26, lines(b.copy, w, 15).size() * 20 + 8);
    int cols = columnCount(w, b.kind == ACTIONS);
    if (b.kind == DATA) return 36 * ((b.items.size() + cols - 1) / cols);
    int count = 0;
    float h = 0;
    for (JSONObject o : b.items) {
      if (!o.optString("edit").isEmpty()) {
        if (count % cols != 0) h += 46;
        h += 61;
        count = 0;
      } else if (++count % cols == 0) h += 46;
    }
    return h + (count % cols != 0 ? 46 : 0);
  }

  private static void paint(
      ScreenCanvas c, Card card, String page, float x, float y, float w, float h,
      float top, float bottom) {
    glass(c, x, y, w, h, 0x183746ef, LINE);
    c.round(x + 15, y + 15, 5, 23, 2.5f, AQUA);
    c.left(card.title, x + 29, y + 11, w - 44, 30, 20, TEXT);
    c.rect(x + 16, y + 47, w - 32, 1, 0x7195a552);
    float at = y + 55;
    for (Band b : card.bands) {
      float bh = bandSize(b, w - 32);
      if (at + bh > top && at < bottom) {
        if (b.kind == COPY) wrap(c, b.copy, x + 17, at + 3, w - 34, 15, DIM, 0);
        else if (b.kind == TREND) plot(c, b.points, x + 16, at + 2, w - 32, 112);
        else if (b.kind == DATA) metrics(c, b.items, x + 16, at, w - 32);
        else actions(c, b.items, page, x + 16, at, w - 32, top, bottom);
      }
      at += bh;
    }
  }

  private static void metrics(ScreenCanvas c, List<JSONObject> items, float x, float y, float w) {
    int cols = Math.min(items.size(), columnCount(w, false));
    float cw = (w - (cols - 1) * 6) / cols;
    for (int j = 0; j < items.size(); j++) {
      float sx = x + j % cols * (cw + 6), sy = y + j / cols * 36;
      c.round(sx, sy, cw, 30, 6, 0x0f2936ff);
      c.left(text(items.get(j)), sx + 9, sy, cw - 18, 30, 13, j == 0 ? TEXT : DIM);
    }
  }

  private static void actions(
      ScreenCanvas c, List<JSONObject> items, String page, float x, float y, float w,
      float top, float bottom) {
    int cols = columnCount(w, true);
    float cw = (w - (cols - 1) * 7) / cols;
    int slot = 0;
    for (JSONObject o : items) {
      String edit = o.optString("edit");
      if (!edit.isEmpty()) {
        if (slot != 0) { y += 46; slot = 0; }
        glass(c, x, y, w, 52, 0x113c48ff, 0x69bdbb9e);
        c.left(edit, x + 13, y + 4, w - 110, 19, 12, AQUA);
        c.left(o.optString("v").split("\\n", 2)[0], x + 13, y + 24, w - 110, 23, 15, TEXT);
        c.text("Правка", x + w - 87, y + 12, 70, 29, 13, AQUA);
        c.hitClipped(o, x, y, w, 52, top, bottom);
        y += 61;
        continue;
      }
      String a = o.optString("a");
      boolean destructive = a.equals("new") && !page.equals("over");
      boolean hot = a.equals("order") || a.equals("l-start") || a.equals("d-research") ||
          (a.equals("go") && (o.optString("v").equals("home") || o.optString("v").equals("design"))) ||
          a.equals("new");
      button(c, o, text(o), x + slot * (cw + 7), y, cw, 38,
          hot, destructive, top, bottom);
      if (++slot == cols) { y += 46; slot = 0; }
    }
  }

  private static void plot(ScreenCanvas c, JSONArray data, float x, float y, float w, float h) {
    if (data == null || data.length() == 0) return;
    c.round(x, y, w, h, 8, 0x102c39ff);
    float l = x + 14, t = y + 12, ww = w - 28, hh = h - 26;
    for (int i = 0; i < 4; i++) c.rect(l, t + i * hh / 3, ww, 1, 0x466e8155);
    double min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY;
    for (int i = 0; i < data.length(); i++) {
      double value = data.optDouble(i, 0);
      min = Math.min(min, value);
      max = Math.max(max, value);
    }
    float px = l, py = t + hh / 2;
    for (int i = 0; i < data.length(); i++) {
      float nx = l + ww * i / Math.max(1, data.length() - 1);
      float ny = max == min ? t + hh / 2 : t + hh - (float) ((data.optDouble(i, min) - min) / (max - min)) * hh;
      if (i > 0) {
        c.line(px, py, nx, ny, 6, 0x56dcca32);
        c.line(px, py, nx, ny, 2, AQUA);
      }
      px = nx;
      py = ny;
    }
    c.round(px - 3, py - 3, 7, 7, 3.5f, AQUA);
  }

  private static List<String> lines(String value, float w, float font) {
    int limit = Math.max(12, (int) (w / (font * .64f)));
    List<String> out = new ArrayList<>();
    String left = value.trim();
    while (left.length() > limit) {
      int at = left.lastIndexOf(' ', limit);
      if (at < limit / 2) at = limit;
      out.add(left.substring(0, at).trim());
      left = left.substring(at).trim();
    }
    if (!left.isEmpty()) out.add(left);
    return out;
  }

  private static void wrap(
      ScreenCanvas c, String value, float x, float y, float w, float size, int color, int max) {
    List<String> list = lines(value, w, size);
    int n = max == 0 ? list.size() : Math.min(list.size(), max);
    for (int i = 0; i < n; i++) {
      String line = list.get(i);
      if (i == n - 1 && i < list.size() - 1) line += "…";
      c.left(line, x, y + i * (size + 4), w, size + 4, size, color);
    }
  }
}
