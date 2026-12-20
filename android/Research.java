package games.mcutycoon.studio;

import org.json.JSONArray;
import org.json.JSONObject;

/** Full-screen research tree: branch tabs, real technology cards, and pinned resources. */
final class Research {
  private static final int WHITE = 0xf2f8ffff, MINT = 0xadffecff, MOON = 0xb2cddcff;
  private Research() {}

  private static void tap(Studio s, JSONObject data, float x, float y, float w, float h) {
    if (data != null && !data.optString("a").isEmpty()) s.hits.add(new Studio.Hit(data, x, y, w, h));
  }
  private static JSONObject action(String a, String v) {
    JSONObject o = new JSONObject();
    try { o.put("a", a); o.put("v", v); } catch (org.json.JSONException ignored) {}
    return o;
  }

  static void draw(Studio s, JSONObject view) {
    Look.backdrop(s, "research");
    s.scroll = s.maxScroll = 0;
    float w = s.W, h = s.H, margin = 44, gap = 13;
    s.text("ИССЛЕДОВАНИЯ", margin, 12, 224, 32, 25, WHITE);
    s.text(view.optString("active"), margin + 235, 12, w - 345, 32, 16, MINT);
    s.box(w - margin - 42, 15, 42, 36, 0x749cac38);
    s.text("×", w - margin - 42, 15, 42, 36, 29, WHITE);
    tap(s, action("go", "home"), w - margin - 42, 15, 42, 36);

    JSONArray branches = view.optJSONArray("branches");
    if (branches == null) branches = new JSONArray();
    float tabW = (w - 2 * margin - 4 * gap) / 5;
    for (int i = 0; i < Math.min(10, branches.length()); i++) {
      JSONObject branch = branches.optJSONObject(i);
      if (branch == null) continue;
      float x = margin + (i % 5) * (tabW + gap), y = 58 + 42 * (i / 5);
      boolean selected = branch.optBoolean("on");
      Look.glass(s, x, y, tabW, 36, selected ? 0x64f6e5db : 0xa9cadc3a);
      s.text(branch.optString("t"), x + 6, y, tabW - 12, 36, 16,
          selected ? 0x103444ff : WHITE);
      tap(s, branch, x, y, tabW, 36);
    }
    s.text(view.optString("description"), margin + 22, 141, w - 2 * margin - 44, 31, 16, MOON);

    JSONArray cards = view.optJSONArray("cards");
    if (cards == null) cards = new JSONArray();
    float cardW = (w - 2 * margin - 2 * gap) / 3;
    float cardH = Math.min(152, (h - 270) / 2);
    for (int i = 0; i < Math.min(6, cards.length()); i++) {
      JSONObject card = cards.optJSONObject(i);
      if (card == null) continue;
      float x = margin + (i % 3) * (cardW + gap), y = 180 + (i / 3) * (cardH + gap);
      JSONObject choice = card.optJSONObject("action");
      Look.glass(s, x, y, cardW, cardH, choice != null ? 0x6caebc5c : 0x89b8cc36);
      s.text(card.optString("title"), x + 10, y + 8, cardW - 20, 27, 20, WHITE);
      s.text(card.optString("meta"), x + 10, y + 35, cardW - 20, 25, 14, MOON);
      float buttonY = y + cardH - 46;
      if (choice != null) {
        s.box(x + 12, buttonY, cardW - 24, 34, 0x80eddaad);
        s.text(choice.optString("t"), x + 20, buttonY, cardW - 40, 34, 17, 0x103444ff);
        tap(s, choice, x + 12, buttonY, cardW - 24, 34);
      } else {
        s.text(card.optString("status"), x + 12, buttonY, cardW - 24, 34, 16, MINT);
      }
    }
    float y = h - 57, pill = Math.min(240, (w - 2 * margin - 20) / 3);
    Look.glass(s, w / 2 - pill - 8, y, pill, 36, 0xa7cfdc45);
    Look.glass(s, w / 2 + 8, y, pill, 36, 0xa7cfdc45);
    s.text("ОИ  " + view.optInt("rp"), w / 2 - pill - 4, y, pill - 8, 36, 19, MINT);
    s.text(view.optString("cash"), w / 2 + 12, y, pill - 8, 36, 19, WHITE);
  }
}
