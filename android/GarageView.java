package games.mcutycoon.studio;

import org.json.JSONArray;
import org.json.JSONObject;

/** The playable side elevation, sales strip, and instrument bar for the home screen. */
final class GarageView {
  private static final int INK = 0x203654ff, MUTED = 0x475f7aff;
  private static final int BLUE = 0x235d92ff, AQUA = 0x287a73ff, VIOLET = 0x664ba8ff;
  private static final int DELICATE = 0x8aa5c858, GLASS = 0xf9fcffed;
  private static final int WHITE = 0xffffffff, NAV_ACTIVE = 0xe6f1fdff;
  private static final int FRAME = 0x6c819aff, FRAME_LIGHT = 0x9badc2ff;
  private static final int WALL = 0xf6eddeff, WALL_BLUE = 0xe2edf5ff, WALL_GREEN = 0xe5efe9ff;
  private static final int WOOD = 0xb87d56ff, WOOD_TOP = 0xe2b584ff;
  private static final int SLATE = 0x4b6583ff, SCREEN = 0x294661ff, SHADOW = 0x263c5330;
  private static final int MINT = 0x78d8c3ff, GOLD = 0xe5ad65ff, LAVENDER = 0xabb5ecff;
  private static final int[] DOCK = {0x9fd8e7ff, 0xabc5f9ff, 0xffd695ff, 0xc7b9f5ff, 0xaadfd0ff,
      0xaed3faff, 0xffc2b7ff, 0xe5c8f5ff, 0xbadfc6ff};
  private static final int[] CHART = {BLUE, AQUA, VIOLET};
  // Vertices of the cutaway's outer shell, back wall sections, support, and stairs.
  private static final float[] SHELL = {
      7,209, 7,108, 22,108, 22,39, 40,39, 40,22, 160,22, 160,13,
      339,13, 339,23, 459,23, 459,38, 479,38, 479,108, 503,108, 503,209};
  private static final float[] LEFT_WINDOW = {34,43, 142,43, 142,72, 34,72};
  private static final float[] LOADING_ANGLE = {217,193, 264,193, 251,203, 216,203};
  private static final float[] STAIRS = {
      318,187, 321,179, 327,179, 327,169, 337,169, 337,159,
      347,159, 347,149, 357,149, 357,139, 367,139, 367,129, 378,129, 378,187};

  private GarageView() {}

  static void draw(ScreenCanvas c, JSONObject frame) {
    c.maxScroll = 0;
    Theme.bg(c, "home");
    if (frame == null) return;
    float w = c.w, h = c.h;
    float margin = Math.min(27f, Math.max(13f, w * .022f));
    float top = 69f, dockTop = h - 70f;
    float railRight = w - margin;
    float railW = Math.min(302f, (w - 2 * margin) * .265f);
    float railX = railRight - railW;
    float sceneW = railX - margin - 18f;
    float quickY = dockTop - 49f;
    JSONObject workshop = frame.optJSONObject("workshop");
    JSONArray rows = frame.optJSONArray("rows");
    hud(c, frame.optJSONArray("hud"), margin, w - margin * 2);

    if (sceneW > 90 && quickY > top + 78) {
      c.left("ШТАБ-КВАРТИРА", margin + 5, top, sceneW - 10, 16, 11, MUTED);
      c.left(workshop == null ? "Гараж" : workshop.optString("title", "Гараж"),
          margin + 5, top + 15, sceneW - 20, 29, 23, INK);
      float sceneTop = top + 44, sceneH = quickY - sceneTop - 4;
      float k = Math.min(sceneW / 533f, sceneH / 235f);
      if (k > 0) {
        Scene scene = new Scene(c, margin + (sceneW - 510*k)/2,
            sceneTop + (sceneH - 228*k)/2, k);
        scene.draw(workshop == null ? null : workshop.optJSONArray("stations"));
      }
      quick(c, rows, margin + 3, quickY, sceneW - 6);
    }
    rail(c, frame.optJSONArray("sales"), railX, top, railW, quickY + 36 - top);
    dock(c, frame.optJSONArray("nav"), dockTop);
  }

  private static JSONObject item(JSONArray a, int i) {
    return a == null ? null : a.optJSONObject(i);
  }

  private static JSONObject cell(JSONArray rows, int row, int col) {
    return item(rows == null ? null : rows.optJSONArray(row), col);
  }

  private static void hit(ScreenCanvas c, JSONObject o, float x, float y, float w, float h) {
    if (o != null && !o.optString("a").isEmpty() && w > 0 && h > 0) c.hit(o, x, y, w, h);
  }

  private static void hud(ScreenCanvas c, JSONArray hud, float x, float width) {
    if (hud == null || width < 220) return;
    float y = 13, h = 41;
    c.round(x, y, width, h, GLASS);
    c.stroke(x, y, width, h, DELICATE);
    float right = x + width - 7;
    float step = Math.min(45f, width * .06f);
    float ctrlX = right - 5 * step;
    float mainW = (ctrlX - x - 17f) / 6.9f;
    float px = x + 8;
    float[] weights = {1.75f,1.45f,1.05f,1.05f,1.6f};
    String[] captions = {"КОМПАНИЯ","БАЛАНС","НАУКА","РЕПУТАЦИЯ","ДАТА"};
    for (int i=0; i<5; i++) {
      JSONObject o = item(hud, i);
      float mw = mainW * weights[i];
      if (o != null) {
        String icon = o.optString("icon");
        float tx = px + 5;
        if (!icon.isEmpty() && mw >= 62) {
          c.icon(icon, px + 4, y + 12, 17);
          tx += 20;
        }
        float avail = px + mw - tx - 5;
        if (avail > 0) {
          c.left(captions[i], tx, y + 4, avail, 13, 8, MUTED);
          c.left(o.optString("t"), tx, y + 16, avail, 20, 15, INK);
        }
        hit(c, o, px, y + 2, mw - 1, h - 4);
      }
      px += mw;
    }
    c.rect(ctrlX - 4, y + 10, 1, h - 20, DELICATE);
    for (int i=0; i<5; i++) {
      JSONObject o = item(hud, i+5);
      if (o == null) continue;
      float sx = ctrlX + i * step + 2;
      boolean on = o.optBoolean("on");
      if (on) c.round(sx, y + 5, step - 4, h - 10, NAV_ACTIVE);
      String icon = o.optString("icon");
      if (!icon.isEmpty())
        c.icon(icon, sx + (step - 20) / 2, y + 12, 16);
      else
        c.text(o.optString("t"), sx, y+4, step-4, h-8, 14, on ? BLUE : INK);
      hit(c, o, sx, y+2, step-4, h-4);
    }
  }

  private static void quick(ScreenCanvas c, JSONArray rows, float x, float y, float w) {
    JSONObject proceed = cell(rows, 0, 2), skip = cell(rows, 0, 1), ongoing = cell(rows, 1, 0);
    float skipW = skip == null ? 0 : Math.min(167, w * .34f);
    float progressW = ongoing == null ? 0 : Math.min(162, w * .26f);
    float mainW = w - skipW - progressW - (skipW > 0 ? 8 : 0) - (progressW > 0 ? 8 : 0);
    if (proceed != null) {
      c.round(x, y, mainW, 34, 0xf3fafff4);
      c.stroke(x, y, mainW, 34, 0x6396c981);
      c.left(proceed.optString("t"), x+11, y, mainW-23, 34, 13, INK);
      hit(c, proceed, x, y, mainW, 34);
    }
    x += mainW+8;
    if (ongoing != null) {
      c.round(x, y, progressW, 34, 0xece7fcff);
      c.text(ongoing.optString("t"), x+4, y, progressW-8, 34, 11, VIOLET);
      hit(c, ongoing, x, y, progressW, 34);
      x += progressW+8;
    }
    if (skip != null) {
      c.round(x, y, skipW, 34, 0xdcebfaff);
      c.text(skip.optString("t"), x+5, y, skipW-10, 34, 12, BLUE);
      hit(c, skip, x, y, skipW, 34);
    }
  }

  private static void rail(ScreenCanvas c, JSONArray sales, float x, float y, float w, float h) {
    if (w < 50 || h < 145) return;
    c.left("ПРОДАЖИ", x+5, y, w-10, 24, 17, INK);
    c.left("Последние модели", x+5, y+24, w-10, 17, 11, MUTED);
    float blockY = y+46;
    float gap = 7, bh = (h-46-2*gap)/3f;
    for (int i=0; i<3; i++) {
      float yy = blockY+i*(bh+gap);
      JSONObject o = item(sales, i);
      c.round(x, yy, w, bh, o == null ? 0xf2f8ff9e : GLASS);
      c.stroke(x, yy, w, bh, DELICATE);
      int color = CHART[i];
      if (o == null) {
        c.left(i == 0 ? "Пока нет выпущенных чипов" : "Нет модели",
            x+10, yy+5, w-20, 21, 12, MUTED);
        c.left(i == 0 ? "После выпуска здесь будут продажи" : "—",
            x+10, yy+25, w-20, 19, 10, MUTED);
        continue;
      }
      c.left(o.optString("name", "MCU"), x+10, yy+4, w*.61f-8, 20, 14, INK);
      String price = o.optString("price");
      if (o.opt("price") instanceof Number) price = "$"+price;
      c.text(price, x+w*.63f, yy+4, w*.37f-7, 20, 13, color);
      if (bh > 69) c.left(o.optString("series"), x+10, yy+23, w-20, 13, 9, MUTED);
      float py = yy + (bh > 69 ? 41 : 26);
      chart(c, o.optJSONArray("points"), x+10, py, w-20, yy+bh-20-py, color);
      c.left("Склад: "+o.optString("stock"), x+10, yy+bh-18, w*.48f-7, 14, 10, MUTED);
      c.left("Продано: "+o.optString("units"), x+w*.50f, yy+bh-18, w*.50f-9, 14, 10, MUTED);
      hit(c, o, x, yy, w, bh);
    }
  }

  private static void chart(ScreenCanvas c, JSONArray data, float x, float y, float w, float h, int color) {
    if (h < 4 || w < 4) return;
    c.rect(x, y+h-1, w, 1, DELICATE);
    if (data == null || data.length() == 0) {
      c.left("Нет истории", x, y, w, h, 10, MUTED);
      return;
    }
    int len = data.length();
    int first = Math.max(0, len-42);
    double hi = 0;
    for (int i = first; i < len; i++) hi = Math.max(hi, data.optDouble(i, 0));
    float px = x, py = y+h-2;
    for (int i = first; i < len; i++) {
      float xx = len - first == 1 ? x+w*.5f : x+(w-3)*(i-first)/(len-first-1);
      float yy = y+h-2-(h-3)*(float)(Math.max(0,data.optDouble(i,0))/Math.max(hi,1));
      if (i > first) c.line(px, py, xx, yy, 1.65f, color);
      px = xx;
      py = yy;
    }
    c.round(px-2, py-2, 4, 4, color);
  }

  private static void dock(ScreenCanvas c, JSONArray nav, float y) {
    if (nav == null || nav.length() == 0) return;
    int n = nav.length();
    float w = Math.min(c.w-28, 772), x = (c.w-w)/2, h=59;
    c.round(x-2, y+3, w+4, h+2, 0x7896c336);
    c.round(x, y, w, h, GLASS);
    c.stroke(x, y, w, h, DELICATE);
    float slot = (w-12)/n;
    for (int i=0; i<n; i++) {
      JSONObject o = item(nav, i);
      if (o == null) continue;
      float sx = x+6+i*slot, cx = sx+slot/2;
      float tile = Math.min(33f, slot-5);
      if (tile < 8) continue;
      boolean on = o.optBoolean("on");
      if (on) c.round(sx+2, y+3, slot-4, h-6, NAV_ACTIVE);
      c.round(cx-tile/2, y+5, tile, tile, DOCK[i%DOCK.length]);
      String icon = o.optString("icon");
      if (!icon.isEmpty()) c.icon(icon, cx-tile*.34f, y+5+tile*.16f, tile*.68f);
      c.text(o.optString("t"), sx+2, y+6+tile, slot-4, 17, 11, on?BLUE:INK);
      hit(c, o, sx, y, slot, h);
    }
  }

  private static final class Scene {
    final ScreenCanvas c;
    final float x, y, k;

    Scene(ScreenCanvas c, float x, float y, float k) {
      this.c = c; this.x = x; this.y = y; this.k = k;
    }

    void r(float a,float b,float w,float h,int col) { c.rect(x+a*k,y+b*k,w*k,h*k,col); }
    void soft(float a,float b,float w,float h,int col) { c.round(x+a*k,y+b*k,w*k,h*k,col); }
    void l(float a,float b,float d,float e,float weight,int col) {
      c.line(x+a*k,y+b*k,x+d*k,y+e*k,weight*k,col);
    }
    void p(float[] xy, int col) {
      float[] points = new float[xy.length];
      for (int i=0;i<xy.length;i+=2) { points[i]=x+xy[i]*k; points[i+1]=y+xy[i+1]*k; }
      c.poly(points,col);
    }

    void draw(JSONArray bays) {
      soft(-7,201,524,24,0x91acd86b);
      soft(1,205,512,16,0x647d9f52);
      soft(12,209,486,6,0x47658742);
      p(SHELL, FRAME);
      r(27,40,446,66,WALL_BLUE);
      r(45,27,410,13,WALL_BLUE);
      r(166,18,167,15,WALL_BLUE);
      r(13,113,484,91,WALL);
      r(176,40,146,66,0xedf2e6ff);
      r(381,40,92,66,0xeae5f7ff);
      r(190,113,186,91,0xf1eadbff);
      r(377,113,120,91,WALL_GREEN);
      r(13,185,484,14,0xcac7bdff);
      r(13,199,484,5,0xf9efddff);
      r(13,203,484,2,0x8296b0ff);
      p(LOADING_ANGLE,0xf1d18eff);
      window(); lamp(78,32,39); lamp(223,32,52); lamp(379,31,44);
      lamp(63,121,50); lamp(246,121,39); lamp(423,120,47);
      r(26,104,448,3,0xc1c8d3ff);
      r(21,108,459,5,FRAME);
      r(18,110,473,2,FRAME_LIGHT);
      r(163,86,4,20,FRAME_LIGHT);
      r(333,89,4,17,FRAME_LIGHT);
      p(STAIRS,0x98afc3ff);
      for (int i=0;i<6;i++) {
        r(322+i*10,178-i*10,16,3,0xdce9eeff);
        r(325+i*10,181-i*10,2,6,SLATE);
      }
      l(322,169,374,118,2,SLATE);
      for(int i=0;i<5;i++) l(326+i*10,165-i*10,326+i*10,179-i*10,1,SLATE);
      r(399,142,82,42,0xc8dfdbff);
      r(439,143,2,41,0x93babdff);
      r(399,160,82,2,0x93babdff);
      design(); lab(); science(); machines(); loading(); office();
      badge(item(bays,0),41,84,123,56,29,111,79);
      badge(item(bays,1),183,84,142,168,25,166,83);
      badge(item(bays,3),344,84,122,337,29,134,79);
      badge(item(bays,2),24,185,162,15,114,179,90);
      badge(item(bays,4),199,185,137,195,114,178,90);
      badge(item(bays,5),380,185,107,375,114,121,90);
    }

    void window() {
      p(LEFT_WINDOW,0xa7cce4ff);
      r(37,46,102,23,0xc5e0f1ff);
      r(38,62,20,7,0x9dbcd7ff); r(59,57,17,12,0xadc8daff);
      r(77,60,25,9,0xc3c8ddff); r(106,54,25,15,0xb2c8deff);
      r(68,46,2,23,0xecf6fcff); r(104,46,2,23,0xecf6fcff);
      r(37,57,102,2,0xecf6fcff);
    }

    void lamp(float a, float b, float w) {
      r(a+3,b-4,2,7,SLATE); r(a+w-5,b-4,2,7,SLATE);
      r(a,b,w,3,FRAME_LIGHT); r(a+2,b+3,w-4,2,WHITE);
      r(a-5,b+5,w+10,5,0xfffbda5c);
    }

    void badge(JSONObject o, float bx,float by,float bw,float hx,float hy,float hw,float hh) {
      if (o==null) return;
      r(bx,by+1,14,1,BLUE);
      c.left(o.optString("t"),x+bx*k,y+(by+2)*k,bw*k,11*k,10*k,INK);
      c.left(o.optString("sub"),x+bx*k,y+(by+12)*k,bw*k,10*k,7.6f*k,MUTED);
      hit(c,o,x+hx*k,y+hy*k,hw*k,hh*k);
    }

    void table(float a, float b, float w) {
      r(a+4,b+2,3,12,SLATE); r(a+w-7,b+2,3,12,SLATE);
      r(a,b,w,3,WOOD_TOP); r(a,b+3,w,2,WOOD);
    }

    void monitor(float a,float b,float w,float h,int light) {
      r(a,b,w,h,SCREEN);
      r(a+2,b+2,w-4,h-5,SLATE);
      r(a+w*.48f,b+h,3,4,SCREEN);
      r(a+w*.35f,b+h+4,w*.28f,1,FRAME);
      r(a+4,b+5,w*.47f,1.5f,light);
      r(a+4,b+8,w*.31f,1,light);
    }

    void person(float a, float b, int shirt, int hair) {
      soft(a+3,b,8,8,0xd4a57bff); r(a+3,b,8,2,hair); r(a+2,b+2,2,4,hair);
      soft(a,b+7,11,11,shirt);
      l(a+8,b+10,a+15,b+13,2.5f,shirt); r(a+13,b+12,3,2,0xe3b583ff);
      r(a+2,b+17,4,6,SLATE); r(a+7,b+17,3,6,SLATE);
    }

    void design() {
      monitor(50,52,30,16,MINT); monitor(88,50,33,18,0xbfc7ffff);
      r(125,63,9,11,SCREEN); r(128,65,4,1,MINT);
      r(52,75,82,2,SHADOW); table(43,74,100);
      person(101,60,0x4d89a2ff,0x53454aff);
      soft(107,75,12,7,FRAME); r(111,81,2,3,SLATE);
    }

    void lab() {
      table(180,74,141); r(213,51,50,22,SCREEN); r(216,54,32,14,0x326b6dff);
      l(217,63,223,63,1,MINT); l(223,63,227,59,1,MINT); l(227,59,233,65,1,MINT);
      l(233,65,238,57,1,MINT); l(238,57,245,61,1,MINT);
      r(253,55,5,3,FRAME_LIGHT); r(253,62,5,3,FRAME_LIGHT);
      r(277,68,21,5,0x598878ff); r(282,69,6,3,SCREEN);
      l(291,70,306,57,1.5f,0xb46966ff); r(303,56,9,2,SCREEN);
      r(192,54,4,16,METAL()); r(186,69,16,3,SLATE);
      r(192,54,10,3,FRAME); r(199,56,5,5,GOLD);
    }

    int METAL() { return 0x6d879dff; }

    void science() {
      r(346,49,29,26,SLATE); r(348,51,25,21,0xf3e7d5ff);
      r(345,61,30,2,FRAME);
      for (int i=0;i<4;i++) {
        r(351+4*i,54,3,6,i%2==0?LAVENDER:GOLD);
        r(350+5*i,64,4,7-i%2,MINT);
      }
      r(396,49,55,22,FRAME_LIGHT);
      r(399,51,49,18,WHITE);
      r(405,56,10,7,0xa6c8e5ff); r(429,55,10,8,LAVENDER);
      l(415,59,429,59,1,BLUE); r(405,65,33,1,FRAME);
      table(380,74,76); r(391,70,23,4,GOLD); r(418,71,14,3,LAVENDER);
    }

    void machines() {
      r(22,132,8,47,FRAME); r(146,132,8,47,FRAME); r(22,132,132,6,SLATE);
      r(41,139,97,3,FRAME_LIGHT); r(81,142,18,8,GOLD); r(89,149,3,11,SLATE);
      r(86,158,2,4,GOLD); r(93,158,2,4,GOLD);
      r(36,168,113,9,SCREEN); r(36,168,113,2,FRAME_LIGHT);
      for (int i=0;i<8;i++) r(40+i*13,171,9,3,FRAME);
      for (int i=0;i<3;i++) {
        r(49+32*i,163,20,5,GOLD); r(53+32*i,163,9,2,SLATE);
      }
      r(36,177,112,2,FRAME);
      r(162,149,17,24,FRAME); r(165,152,11,6,SCREEN); r(168,154,5,2,MINT);
    }

    void carton(float a,float b,float w,float h) {
      r(a,b,w,h,0xc59261ff); r(a,b,w,2,WOOD_TOP); r(a+w-3,b+2,3,h-2,WOOD);
      r(a+w*.44f,b,3,4,0xe8d2a0ff); r(a+2,b+h-5,6,2,WHITE);
    }

    void loading() {
      r(203,133,63,41,SLATE); r(206,136,57,36,0xe9d6c4ff);
      carton(209,142,19,11); carton(230,139,14,14); carton(246,145,14,8);
      carton(208,157,34,14); carton(244,159,13,12);
      r(203,153,64,3,FRAME); r(203,172,64,3,FRAME);
      carton(273,160,32,13); carton(279,149,20,11);
      r(269,173,44,3,GOLD); r(310,164,3,11,GOLD);
      soft(272,176,5,6,SLATE); soft(301,176,5,6,SLATE);
    }

    void office() {
      table(391,171,86); monitor(402,151,31,15,0xc5eee6ff);
      r(446,165,22,5,0xf0c37aff); r(449,163,16,2,WHITE);
      person(433,155,0x8b80bfff,0x443859ff);
      r(479,170,10,13,WOOD); r(482,154,2,16,0x598d7dff);
      r(475,156,8,4,0x74ae8eff); r(484,151,8,5,0x82bb99ff);
    }
  }
}
