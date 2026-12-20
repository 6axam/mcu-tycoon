package games.mcutycoon.studio;

import org.json.JSONArray;
import org.json.JSONObject;

/** Original, asset-free cutaway of the company's six work areas. */
final class Workshop {
  private static final int NIGHT = 0x091525ff;
  private static final int WALL = 0x1c344dff;
  private static final int WALL_ALT = 0x203954ff;
  private static final int BEAM = 0x324b61ff;
  private static final int EDGE = 0x52728dff;
  private static final int FLOOR = 0x112438ff;
  private static final int SHADOW = 0x071522ff;
  private static final int METAL = 0x50758cff;
  private static final int LIGHT = 0xf3f8ffff;
  private static final int DIM = 0xb3c8ddff;
  private static final int WOOD = 0xb47e54ff;
  private static final int[] ACCENTS = {
      0xaebaffff, 0x66e2cbff, 0xffcb76ff,
      0x93c8f9ff, 0xf6ac8bff, 0xacdbbbff
  };

  private Workshop() {}

  static void draw(Studio studio, JSONObject workshop, float top, float bottom) {
    if (workshop == null || bottom <= top) return;
    JSONArray stations = workshop.optJSONArray("stations");
    if (stations == null || stations.length() == 0) return;

    float w = studio.W, h = bottom - top;
    studio.rect(0, top, w, h, NIGHT);

    int count = Math.min(6, stations.length());
    int cols = Math.min(count, w >= 530 ? 3 : 2);
    int rows = (count + cols - 1) / cols;
    float margin = Math.min(26, w * .031f);
    float head = Math.min(42, h * .14f);
    float x = margin, y = top + head;
    float width = w - margin * 2;
    float cellW = width / cols;
    float rowH = (bottom - y - 11) / rows;
    if (cellW <= 28 || rowH <= 24) return;

    studio.rect(x, top + head * .43f, 6, 6, Studio.TEAL);
    studio.text(workshop.optString("title", "МАСТЕРСКАЯ"),
        x + 17, top, Math.min(cellW - 20, 188), head - 4, 15, LIGHT);
    studio.rect(x + Math.min(cellW, 218), top + head * .52f,
        width - Math.min(cellW, 218), 1, BEAM);

    for (int row = 0; row < rows; row++) {
      float yy = y + row * rowH;
      float labelH = Math.min(39, rowH * .35f);
      float floorY = yy + rowH - labelH - 6;
      studio.rect(x, yy, width, rowH - 3, FLOOR);
      studio.rect(x, yy, width, 3, EDGE);
      studio.rect(x, floorY, width, 3, EDGE);
      studio.rect(x, floorY + 3, width, 3, SHADOW);

      for (int col = 0; col < cols; col++) {
        int i = row * cols + col;
        if (i >= count) break;
        JSONObject station = stations.optJSONObject(i);
        if (station == null) continue;
        float xx = x + col * cellW;
        float roomH = floorY - yy - 3;
        int accent = ACCENTS[i];
        studio.rect(xx + 2, yy + 3, cellW - 4, roomH, i % 2 == 0 ? WALL : WALL_ALT);
        studio.rect(xx, yy + 3, 2, rowH - 6, BEAM);
        studio.rect(xx + 2, floorY - 4, cellW - 4, 4, SHADOW);
        for (int rail = 1; rail < 3; rail++)
          studio.rect(xx + cellW * rail / 3, yy + 5, 1, Math.max(0, roomH - 9), 0x54758c55);

        float scale = Math.min((cellW - 12) / 150, (roomH - 3) / 86);
        if (scale > 0) {
          Art a = new Art(studio, xx + (cellW - 150 * scale) / 2,
              floorY - 86 * scale, scale, accent);
          a.light();
          switch (i) {
            case 0: a.design(); break;
            case 1: a.lab(); break;
            case 2: a.factory(); break;
            case 3: a.research(); break;
            case 4: a.market(); break;
            default: a.company(); break;
          }
        }
        boolean action = !station.optString("a").isEmpty();
        if (action)
          studio.hits.add(new Studio.Hit(station, xx + 2, yy + 3, cellW - 4, rowH - 6));

        float ly = floorY + 6;
        studio.rect(xx + 5, ly + 3, 2, Math.max(0, labelH - 7), accent);
        String sub = station.optString("sub");
        float nameH = sub.isEmpty() ? labelH - 3 : labelH * .55f;
        studio.text(station.optString("t"), xx + 10, ly, cellW - 28, nameH,
            Math.min(16, nameH * .81f), LIGHT);
        if (!sub.isEmpty())
          studio.text(sub, xx + 10, ly + nameH, cellW - 28, labelH - nameH - 2,
              Math.min(10, (labelH - nameH) * .75f), DIM);
        if (action)
          studio.text("›", xx + cellW - 17, ly, 12, labelH - 3, 16, accent);
      }
      studio.rect(x + width - 2, yy + 3, 2, rowH - 6, BEAM);
    }
  }

  /** Drawing units are local to a 150×86 scene, in top-down coordinates. */
  private static final class Art {
    final Studio s;
    final float x, y, k;
    final int accent;

    Art(Studio s, float x, float y, float k, int accent) {
      this.s = s;
      this.x = x;
      this.y = y;
      this.k = k;
      this.accent = accent;
    }

    void r(float x0, float y0, float w, float h, int c) {
      s.rect(x + x0 * k, y + y0 * k, w * k, h * k, c);
    }

    void light() {
      r(67, 0, 2, 7, BEAM);
      r(83, 0, 2, 7, BEAM);
      r(50, 6, 51, 3, SHADOW);
      r(55, 9, 41, 2, LIGHT);
      r(53, 11, 45, 4, 0xffffff14);
      r(50, 15, 51, 6, 0xffffff0c);
      r(44, 21, 63, 8, 0xffffff07);
      r(14, 83, 122, 2, 0x071522a0);
    }

    void bench(int x0, int w, int y0, int top) {
      r(x0 + 4, y0 + 2, 5, 84 - y0, SHADOW);
      r(x0 + w - 9, y0 + 2, 5, 84 - y0, SHADOW);
      r(x0 + 7, y0 + 10, w - 14, 3, BEAM);
      r(x0, y0, w, 4, top);
      r(x0, y0 + 4, w, 2, SHADOW);
    }

    void display(int x0, int y0, int w, int h) {
      r(x0, y0, w, h, SHADOW);
      r(x0 + 1, y0 + 1, w - 2, 1, EDGE);
      r(x0 + 3, y0 + 4, w - 6, h - 8, 0x143546ff);
      r(x0 + w / 2 - 2, y0 + h, 4, 5, METAL);
      r(x0 + w / 2 - 7, y0 + h + 5, 14, 2, SHADOW);
    }

    void design() {
      r(17, 35, 26, 22, BEAM);
      r(20, 37, 20, 16, 0x174552ff);
      for (int i = 0; i < 3; i++) {
        r(22 + i * 6, 39, 4, 3, accent);
        r(23 + i * 6, 45, 1, 4, EDGE);
      }
      display(50, 28, 52, 29);
      r(57, 37, 14, 11, 0x326452ff);
      r(60, 39, 7, 6, SHADOW);
      for (int i = 0; i < 3; i++) r(72, 37 + i * 4, 8 + i * 4, 1, accent);
      r(113, 44, 17, 18, SHADOW);
      r(116, 47, 11, 3, EDGE);
      r(116, 55, 2, 2, accent);
      r(56, 64, 35, 3, METAL);
      for (int i = 0; i < 7; i++) r(58 + i * 4, 64, 2, 1, DIM);
      bench(19, 113, 68, WOOD);
    }

    void lab() {
      r(32, 39, 55, 28, SHADOW);
      r(35, 41, 36, 21, 0x184d49ff);
      for (int i = 1; i < 4; i++) {
        r(35 + i * 9, 41, 1, 21, 0x6aa88b55);
        r(35, 41 + i * 5, 36, 1, 0x6aa88b55);
      }
      r(37, 52, 10, 2, accent);
      r(45, 46, 2, 7, accent);
      r(46, 46, 9, 2, accent);
      r(53, 46, 2, 13, accent);
      r(54, 57, 6, 2, accent);
      r(58, 52, 2, 7, accent);
      r(59, 52, 10, 2, accent);
      for (int i = 0; i < 3; i++) r(75, 44 + 6 * i, 7, 4, METAL);
      r(97, 58, 23, 9, 0x246354ff);
      r(105, 60, 6, 5, SHADOW);
      for (int i = 0; i < 3; i++) r(100 + i * 7, 61, 2, 2, Studio.GOLD);
      r(112, 51, 2, 7, 0xf2a485ff);
      r(112, 51, 10, 2, 0xf2a485ff);
      r(120, 54, 2, 6, 0xf2a485ff);
      bench(22, 109, 68, METAL);
    }

    void factory() {
      r(22, 33, 5, 49, METAL);
      r(121, 33, 5, 49, METAL);
      r(22, 33, 104, 4, METAL);
      r(29, 38, 90, 2, SHADOW);
      r(71, 39, 17, 9, accent);
      r(77, 47, 5, 8, EDGE);
      r(74, 54, 2, 5, accent);
      r(83, 54, 2, 5, accent);
      r(31, 64, 87, 11, SHADOW);
      r(31, 64, 87, 2, METAL);
      for (int i = 0; i < 8; i++) r(34 + 11 * i, 68, 6, 4, EDGE);
      for (int i = 0; i < 3; i++) {
        int left = 39 + i * 27;
        r(left, 59, 17, 5, accent);
        r(left + 4, 59, 7, 2, SHADOW);
      }
      r(28, 75, 92, 2, METAL);
      for (int i = 0; i < 10; i++) r(29 + i * 9, 76, 4, 2, accent);
      r(59, 37, 3, 2, Studio.TEAL);
      r(101, 37, 3, 2, Studio.GOLD);
    }

    void research() {
      r(21, 30, 44, 34, SHADOW);
      r(24, 33, 38, 27, BEAM);
      for (int i = 0; i < 6; i++) {
        int h = 10 + (i * 5 % 10);
        int c = i % 3 == 0 ? accent : i % 3 == 1 ? 0xba9276ff : 0x7199abff;
        r(27 + i * 5, 58 - h, 4, h, c);
        r(27 + i * 5, 54, 4, 1, LIGHT);
      }
      r(22, 58, 42, 3, WOOD);
      r(75, 30, 46, 28, SHADOW);
      r(78, 33, 40, 22, 0xa8c9c8ff);
      r(84, 39, 12, 9, BEAM);
      r(86, 41, 8, 5, 0xa8c9c8ff);
      r(96, 43, 15, 1, BEAM);
      r(103, 43, 1, 6, BEAM);
      r(103, 49, 9, 1, BEAM);
      r(102, 63, 16, 2, LIGHT);
      r(99, 65, 21, 3, accent);
      r(78, 60, 5, 8, 0x538a9eff);
      bench(22, 108, 68, WOOD);
    }

    void carton(int xx, int yy, int w, int h) {
      r(xx, yy, w, h, 0xc49464ff);
      r(xx + w - 3, yy + 2, 3, h - 2, 0xa37148ff);
      r(xx, yy, w, 2, 0xe5bb8cff);
      r(xx + w / 2 - 1, yy, 3, 5, accent);
      r(xx + 3, yy + h - 6, Math.min(8, w - 5), 3, LIGHT);
    }

    void market() {
      r(19, 28, 47, 54, SHADOW);
      r(21, 30, 43, 50, BEAM);
      carton(25, 35, 17, 15);
      carton(44, 40, 16, 10);
      carton(25, 56, 24, 15);
      carton(50, 61, 11, 10);
      r(19, 50, 47, 3, METAL);
      r(19, 71, 47, 3, METAL);
      carton(85, 56, 37, 17);
      carton(91, 43, 24, 13);
      r(80, 73, 49, 4, accent);
      r(126, 61, 3, 13, accent);
      r(126, 61, 8, 3, accent);
      r(87, 77, 7, 7, SHADOW);
      r(116, 77, 7, 7, SHADOW);
      r(89, 79, 3, 3, EDGE);
      r(118, 79, 3, 3, EDGE);
    }

    void company() {
      r(78, 26, 47, 24, SHADOW);
      r(81, 29, 41, 18, 0x2b4c65ff);
      r(84, 41, 34, 1, EDGE);
      for (int i = 0; i < 4; i++) {
        int h = (i + 2) * 2;
        r(86 + i * 8, 41 - h, 5, h, accent);
      }
      r(20, 31, 24, 20, BEAM);
      r(22, 33, 20, 16, 0x294961ff);
      r(31, 35, 2, 12, EDGE);
      r(22, 40, 20, 1, EDGE);
      display(56, 43, 24, 15);
      r(92, 62, 22, 3, LIGHT);
      r(94, 60, 15, 2, accent);
      bench(33, 91, 65, WOOD);
      r(43, 65, 26, 14, SHADOW);
      r(45, 65, 22, 8, METAL);
      r(54, 77, 4, 6, EDGE);
      r(49, 82, 14, 2, SHADOW);
      r(125, 67, 8, 16, 0xbd8562ff);
      r(128, 53, 2, 15, 0x73a685ff);
      r(123, 55, 6, 4, accent);
      r(128, 50, 8, 4, accent);
      r(130, 58, 7, 4, 0x73a685ff);
    }
  }
}
