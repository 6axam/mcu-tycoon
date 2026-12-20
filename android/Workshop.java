package games.mcutycoon.studio;

import org.json.JSONArray;
import org.json.JSONObject;

/** Original, asset-free cutaway of the company's six work areas. */
final class Workshop {
  private static final int WALL_CREAM = 0xfbf2deff;
  private static final int WALL_BLUE = 0xe8effdff;
  private static final int WALL_PEACH = 0xf6e6d7ff;
  private static final int BEAM = 0x7489a5ff;
  private static final int EDGE = 0xa3b2caff;
  private static final int FLOOR = 0xe4d4bdff;
  private static final int SHADOW = 0x394f6bff;
  private static final int METAL = 0x597b99ff;
  private static final int LIGHT = 0xfffbf2ff;
  private static final int INK = 0x243956ff;
  private static final int DIM = 0x3f5873ff;
  private static final int WOOD = 0xad7556ff;
  private static final int[] ACCENTS = {
      0x939ae6ff, 0x6bc7b7ff, 0xf2b76aff,
      0x7aa9deff, 0xedab88ff, 0x89bca3ff
  };

  private Workshop() {}

  static void draw(Studio studio, JSONObject workshop, float top, float bottom) {
    if (workshop == null || bottom <= top) return;
    JSONArray stations = workshop.optJSONArray("stations");
    if (stations == null || stations.length() == 0) return;

    // Studio owns the full right quarter. Keep even the shadow steps left of its border.
    float railX = studio.W * .75f, h = bottom - top;
    float x = Math.min(29, Math.max(12, railX * .038f));
    float gap = Math.min(22, Math.max(9, railX * .035f));
    float width = railX - x - gap;
    int count = Math.min(6, stations.length());
    int cols = Math.min(count, width >= 420 ? 3 : 2);
    int rows = (count + cols - 1) / cols;
    float head = Math.min(38, h * .14f);
    float y = top + head, end = bottom - 20;
    float cellW = (width - 12) / cols;
    float rowH = (end - y - 12) / rows;
    if (cellW <= 42 || rowH <= 42) return;

    studio.box(x, top + (head - 23) / 2, Math.min(width, 164), 23, 0xffffffac);
    studio.rect(x + 8, top + (head - 6) / 2, 6, 6, 0x7789d9ff);
    studio.text(workshop.optString("title", "МАСТЕРСКАЯ"), x + 19, top,
        Math.min(width, 164) - 26, head, 12, INK);
    if (width > 205) studio.rect(x + 175, top + head / 2, width - 175, 1, 0x8496c275);

    // Broad periwinkle ground and cascading translucent contact shadows, no rail overlap.
    studio.box(x - 6, end - 5, width + 12, 22, 0xa9b7e288);
    studio.box(x - 3, end - 6, width + 10, 15, 0x7e8cb584);
    studio.box(x + 2, y + 7, width + 4, end - y + 1, 0x61719f42);

    studio.rect(x, y, width, end - y, 0x8094b2ff);
    studio.rect(x + 2, y + 2, width - 4, end - y - 4, 0xb3c0d7ff);
    studio.rect(x + 2, y + 2, width - 4, 2, 0xf2f6ffff);
    studio.rect(x + 2, end - 7, width - 4, 5, 0x7187a6ff);

    for (int row = 0; row < rows; row++) {
      float yy = y + 6 + row * rowH;
      float labelH = Math.min(30, rowH * .31f);
      float floorY = yy + rowH - labelH - 4;
      studio.rect(x + 6, yy, width - 12, rowH, 0xf4f2f5ff);
      studio.rect(x + 6, floorY, width - 12, 3, FLOOR);

      for (int col = 0; col < cols; col++) {
        int i = row * cols + col;
        float xx = x + 6 + col * cellW;
        float roomH = floorY - yy - 2;
        int wall = (row + col) % 3 == 2 ? WALL_PEACH
            : (row + col) % 3 == 1 ? WALL_BLUE : WALL_CREAM;
        studio.rect(xx, yy + 2, cellW, roomH, wall);
        studio.rect(xx, yy + 2, cellW, 4, 0x8698bf31);
        studio.rect(xx + 1, floorY - 8, cellW - 2, 8, 0x9c8b7630);

        if (col > 0) {
          studio.rect(xx - 2, yy + 1, 4, rowH - 3, EDGE);
          studio.rect(xx - 2, yy + 1, 1, rowH - 3, 0xe4eaf6ff);
        }
        if (i >= count) continue;
        JSONObject station = stations.optJSONObject(i);
        if (station == null) continue;
        int accent = ACCENTS[i];

        float scale = Math.min((cellW - 11) / 140f, (roomH - 2) / 86f);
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
          studio.hits.add(new Studio.Hit(station, xx + 2, yy + 2, cellW - 4, rowH - 4));

        float plaqueY = floorY + 4;
        studio.box(xx + 12, plaqueY, cellW - 24, labelH - 2, 0xffffffe5);
        studio.rect(xx + 17, plaqueY + 5, 3, labelH - 12, accent);
        String sub = station.optString("sub");
        float nameH = sub.isEmpty() ? labelH - 2 : labelH * .51f;
        studio.text(station.optString("t"), xx + 23, plaqueY + 1, cellW - 46, nameH,
            Math.min(14, nameH * .87f), INK);
        if (!sub.isEmpty())
          studio.text(sub, xx + 23, plaqueY + nameH, cellW - 46, labelH - nameH - 2,
              Math.min(11, (labelH - nameH) * .82f), DIM);
        if (action)
          studio.text("›", xx + cellW - 25, plaqueY, 10, labelH - 2, 14, INK);
      }
      studio.rect(x + 6, yy, width - 12, 2, EDGE);
      studio.rect(x + 6, yy + rowH - 3, width - 12, 3, EDGE);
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
      r(47, 6, 57, 3, 0x9faec8ff);
      r(52, 9, 47, 2, LIGHT);
      r(50, 11, 51, 5, 0xfffff75a);
      r(45, 16, 61, 7, 0xfffff745);
      r(37, 23, 77, 9, 0xfffff72b);
      r(10, 81, 130, 4, 0x4c5f7130);
      r(20, 83, 110, 2, 0x4c5f7130);
    }

    void bench(int x0, int w, int y0, int top) {
      r(x0 + 4, y0 + 2, 5, 84 - y0, SHADOW);
      r(x0 + w - 9, y0 + 2, 5, 84 - y0, SHADOW);
      r(x0 + 7, y0 + 10, w - 14, 3, BEAM);
      r(x0 + w - 26, y0 + 6, 19, 11, METAL);
      r(x0 + w - 21, y0 + 9, 9, 1, LIGHT);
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
      r(12, 32, 38, 27, 0xb8aa9841);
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
      r(122, 55, 2, 2, LIGHT);
      r(5, 50, 14, 2, BEAM);
      r(6, 43, 3, 7, METAL);
      r(11, 46, 3, 4, WOOD);
      r(56, 64, 35, 3, METAL);
      for (int i = 0; i < 7; i++) r(58 + i * 4, 64, 2, 1, DIM);
      bench(19, 113, 68, WOOD);
    }

    void lab() {
      r(23, 30, 104, 3, 0x99afcaff);
      r(23, 33, 3, 6, 0xb7c6deff);
      r(124, 33, 3, 6, 0xb7c6deff);
      for (int i = 0; i < 4; i++) {
        r(34 + i * 11, 25, 8, 5, i % 2 == 0 ? accent : METAL);
        r(35 + i * 11, 25, 6, 1, LIGHT);
      }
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
      r(8, 56, 12, 23, BEAM);
      r(10, 58, 7, 5, 0xd8e2edff);
      r(11, 60, 2, 2, accent);
      r(131, 64, 9, 15, 0xab7859ff);
      r(131, 64, 9, 2, 0xddaf7fff);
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
      r(125, 35, 13, 15, LIGHT);
      r(127, 39, 9, 2, accent);
      r(127, 44, 5, 1, EDGE);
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
      r(72, 29, 62, 4, BEAM);
      r(76, 33, 5, 4, EDGE);
      r(125, 33, 5, 4, EDGE);
      for (int i = 0; i < 3; i++) r(85 + i * 10, 24, 8, 5, 0xe4bd99ff);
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
      r(21, 50, 22, 2, LIGHT);
      r(21, 52, 22, 3, EDGE);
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
