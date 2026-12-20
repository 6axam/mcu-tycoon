package games.mcutycoon.studio;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;
import java.util.Locale;

/** Procedural screen lighting and semiconductor artwork. All textures are built on first use. */
final class Theme {
  private Theme() {}

  private enum Mode { LOBBY, HOME, CREATOR, PRICE, RESEARCH, BUSINESS }
  private enum Package { DIP, QFN, BGA }

  private static final class Art {
    final Pixmap pixels;
    final Texture texture;

    Art(Pixmap pixels) {
      this.pixels = pixels;
      // Keep the small source bitmap for libGDX to reload after Android loses its GL context.
      texture = new Texture(new PixmapTextureData(pixels, pixels.getFormat(), false, false, true));
      texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    void dispose() {
      texture.dispose();
      pixels.dispose();
    }
  }

  private static final Art[] SCENES = new Art[Mode.values().length];
  private static final Art[] PACKAGES = new Art[Package.values().length];

  private static Mode mode(String key) {
    if (key == null) return Mode.BUSINESS;
    switch (key) {
      case "lobby": case "title": return Mode.LOBBY;
      case "home": return Mode.HOME;
      case "creator": case "chip": case "options": return Mode.CREATOR;
      case "price": return Mode.PRICE;
      case "research": return Mode.RESEARCH;
      default: return Mode.BUSINESS;
    }
  }

  static void bg(ScreenCanvas c, String key) {
    final Mode mode = mode(key);
    final int index = mode.ordinal();
    Art art = SCENES[index];
    if (art == null) SCENES[index] = art = paintScene(mode);
    c.batch.setColor(Color.WHITE);
    c.texture(art.texture, 0f, 0f, c.w, c.h);
  }

  private static Art paintScene(Mode mode) {
    final int width = 336, height = 189;
    Pixmap p = new Pixmap(width, height, Pixmap.Format.RGB888);
    p.setBlending(Pixmap.Blending.None);
    final float[] wave = new float[width], wave2 = new float[height];
    for (int x = 0; x < width; x++) {
      float u = x / (width - 1f);
      wave[x] = (float) Math.sin(u * 5.4f + .56f);
    }
    for (int y = 0; y < height; y++) {
      float v = y / (height - 1f);
      wave2[y] = (float) Math.sin(v * 6.2f + .71f);
    }
    for (int y = 0; y < height; y++) {
      float v = y / (height - 1f);
      for (int x = 0; x < width; x++) {
        float u = x / (width - 1f);
        int rgb = light(mode, u, v, wave[x], wave2[y]);
        // Tiny, fixed, high-frequency dither; no shimmer during navigation.
        int hash = (x * 73 ^ y * 151 ^ x * y * 19) & 7;
        p.drawPixel(x, y, shade(rgb, (hash > 5 ? 1 : hash < 2 ? -1 : 0)) << 8 | 255);
      }
    }
    return new Art(p);
  }

  private static int light(Mode mode, float u, float v, float wave, float wave2) {
    int rgb;
    float d, pull;
    switch (mode) {
      case LOBBY:
        // Dense shadows behind the left headline; colored, overlapping folds to the right.
        rgb = mix(0x10102d, 0x090719, v);
        rgb = mix(rgb, 0x3f1a76, .62f * bloom(u, v, .80f, .43f, .69f, .71f));
        d = v - (.76f - .31f * u + .115f * wave);
        pull = ramp(.09f, .88f, u);
        rgb = mix(rgb, 0x51249b, .76f * ribbon(d - .08f, .31f) * (.30f + .70f * pull));
        rgb = mix(rgb, 0x9b36d1, .77f * ribbon(d + .019f, .15f) * (.20f + .80f * pull));
        rgb = mix(rgb, 0xbb7ef6, .40f * ribbon(d + .056f, .071f) * pull);
        rgb = mix(rgb, 0x3a45b5, .53f * ribbon(v - (.93f - .37f * u + .065f * wave), .20f) * pull);
        return mix(rgb, 0x0a0919, .56f * ramp(.87f, 1.10f, v));
      case HOME:
        // Matte periwinkle with defocused softbox light, not a flat solid backplate.
        rgb = mix(0xb8c4e2, 0x8697c6, ramp(.01f, 1.05f, v));
        rgb = mix(rgb, 0xeef4ff, .74f * bloom(u, v, .23f, .19f, .92f, .83f));
        rgb = mix(rgb, 0xd4d8f5, .65f * bloom(u, v, .83f, .66f, .50f, .78f));
        rgb = mix(rgb, 0x8b91c4, .37f * bloom(u, v, .13f, .97f, .77f, .57f));
        return mix(rgb, 0xf2e9f4, .23f * bloom(u, v, .92f, .12f, .29f, .50f));
      case CREATOR:
        rgb = mix(0x173a7b, 0x080e31, ramp(.00f, .89f, v));
        rgb = mix(rgb, 0x225ac4, .61f * bloom(u, v, .72f, .24f, .75f, .77f));
        d = u - (.71f + .12f * wave2 - .12f * v);
        rgb = mix(rgb, 0x1b82dc, .56f * ribbon(d + .045f, .35f));
        rgb = mix(rgb, 0x1ad4f7, .58f * ribbon(d - .045f, .14f) * (1f - .46f * v));
        rgb = mix(rgb, 0x91eeff, .30f * ribbon(d - .076f, .048f) * (1f - .70f * v));
        return mix(rgb, 0x0a1234, .40f * ribbon(d - .206f, .18f));
      case PRICE:
        rgb = mix(0x432260, 0x090c26, ramp(.14f, .86f, v));
        d = v - (.33f - .19f * u + .13f * wave);
        rgb = mix(rgb, 0x922e99, .65f * ribbon(d + .05f, .45f));
        rgb = mix(rgb, 0xbd428e, .72f * bloom(u, v, .68f, .27f, .68f, .54f));
        rgb = mix(rgb, 0xf58677, .79f * bloom(u, v, .90f, .16f, .47f, .38f));
        rgb = mix(rgb, 0x5b42a0, .40f * ribbon(d - .38f, .24f));
        return mix(rgb, 0x090d26, .63f * ramp(.52f, .97f, v));
      case RESEARCH:
        // Wide soft bands read like an out-of-focus photo, not outline graphics.
        rgb = mix(0x081b24, 0x040b13, v);
        rgb = mix(rgb, 0x0f4149, .82f * bloom(u, v, .72f, .24f, .83f, .52f));
        d = v - (.28f + .34f * u - .13f * wave);
        rgb = mix(rgb, 0x26685f, .67f * ribbon(d + .11f, .30f));
        rgb = mix(rgb, 0x399f8f, .41f * ribbon(d + .22f, .15f) * ramp(.07f, .82f, u));
        rgb = mix(rgb, 0x07141e, .62f * ribbon(d - .032f, .19f));
        rgb = mix(rgb, 0x0b5258, .65f * ribbon(v - (.70f + .10f * wave - .20f * u), .17f));
        return mix(rgb, 0x070d18, .47f * ramp(.53f, 1.01f, v));
      default:
        rgb = mix(0x1c2d4b, 0x0b142a, ramp(0f, 1f, v));
        rgb = mix(rgb, 0x245b78, .65f * bloom(u, v, .94f, .34f, .81f, .81f));
        rgb = mix(rgb, 0x3e7f93, .41f * ribbon(u - v * .24f - .83f, .53f));
        return mix(rgb, 0x233860, .42f * bloom(u, v, .18f, .26f, .63f, .52f));
    }
  }

  private static Package pack(String value) {
    if (value == null) return Package.QFN;
    String key = value.toLowerCase(Locale.ROOT);
    if (key.contains("dip")) return Package.DIP;
    if (key.contains("bga")) return Package.BGA;
    return Package.QFN;
  }

  /** Draw a tilted chip package with a real contact pattern, rather than a phone silhouette. */
  static void chip(ScreenCanvas c, float x, float y, float w, float h,
                   String pkg, String name, int accent) {
    if (w <= 0 || h <= 0) return;
    Package design = pack(pkg);
    int index = design.ordinal();
    Art art = PACKAGES[index];
    if (art == null) PACKAGES[index] = art = paintChip(design);
    float dw = Math.min(w, h * (5f / 4f)), dh = .8f * dw;
    float left = x + (w - dw) / 2f, top = y + (h - dh) / 2f;
    c.batch.setColor(Color.WHITE);
    c.texture(art.texture, left, top, dw, dh);
    if (name != null && !name.isEmpty() && dh >= 58f) {
      float labelY = top + .845f * dh;
      c.rect(left + .46f * dw, labelY, .08f * dw, Math.max(1f, .009f * dh), accent);
      c.text(name, left + .19f * dw, labelY + .018f * dh, .62f * dw, .10f * dh,
          Math.min(22f, .082f * dh), 0xe3efffff);
    }
    c.batch.setColor(Color.WHITE);
  }

  private static Art paintChip(Package pkg) {
    final int width = 260, height = 208;
    Pixmap p = new Pixmap(width, height, Pixmap.Format.RGBA8888);
    p.setBlending(Pixmap.Blending.None);
    final boolean dip = pkg == Package.DIP, bga = pkg == Package.BGA;
    final float extentX = dip ? .565f : .497f, extentY = dip ? .267f : .443f;
    final float a = .669f, b = .279f, c = -.198f, d = .506f;
    final float det = a * d - b * c;
    final float bevelDepth = dip ? .084f : bga ? .061f : .045f;
    for (int y = 0; y < height; y++) {
      float sy = (y + .5f) / height - .452f;
      for (int x = 0; x < width; x++) {
        float sx = (x + .5f) / width - .50f;
        float u = (d * sx - b * sy) / det, v = (-c * sx + a * sy) / det;
        float floorU = u + b * bevelDepth / det, floorV = v - a * bevelDepth / det;
        float top = rounded(u, v, extentX, extentY, .037f);
        float side = rounded(floorU, floorV, extentX, extentY, .036f);
        int rgb = 0x070719;
        int alpha = (int) (162f * (1f - ramp(0f, .147f, side)));
        if (!bga && lead(pkg, floorU, floorV, extentX, extentY)) {
          rgb = metal(pkg, floorU, floorV, extentX, extentY);
          alpha = 255;
        }
        if (side <= 0f && top > 0f) {
          float contour = ramp(.0f, .105f, top);
          rgb = mix(bga ? 0x5a814c : 0x3f4e68, bga ? 0x1a402a : 0x0d1020, contour);
          if (side > -.006f) rgb = shade(rgb, 18);
          alpha = 255;
        }
        if (top <= 0f) {
          float glow = bloom(u, v, -.37f, -.35f, 1.03f, .80f);
          if (bga) {
            rgb = mix(0x164139, 0x507762, .81f * glow);
            if (top > -.022f) rgb = shade(rgb, top > -.008f ? 27 : 14);
            rgb = bgaContact(u, v, rgb);
          } else {
            rgb = mix(0x141a26, 0x62728c, .73f * glow);
            if (top > -.010f) rgb = mix(0x606f87, 0xe2e9f4, glow);
            else if (top > -.042f) rgb = shade(rgb, 17);
            if (dip) {
              float notch = (u + extentX + .018f) * (u + extentX + .018f) + v * v;
              if (notch < .0051f) rgb = mix(0x0d1323, 0x6b7e98, .59f * ramp(.002f, .0051f, notch));
              // Mold seams and central wafer-lot stamp lines, deliberately not random glyphs.
              if (Math.abs(v) < .009f && Math.abs(u) < .24f) rgb = shade(rgb, 29);
              if (Math.abs(v - .045f) < .007f && Math.abs(u) < .145f) rgb = shade(rgb, 19);
            } else {
              float square = rounded(u, v, .237f, .208f, .011f);
              if (square <= 0f) rgb = square > -.008f ? shade(rgb, 24) : shade(rgb, 8);
              if (u > -.156f && u < -.059f && Math.abs(v) < .042f) rgb = shade(rgb, 49);
              if (u > -.026f && u < .129f && Math.abs(v + .016f) < .009f) rgb = shade(rgb, 34);
              if (u > -.026f && u < .096f && Math.abs(v - .016f) < .007f) rgb = shade(rgb, 29);
            }
          }
          float markX = u + extentX - .100f, markY = v + extentY - .097f;
          if (markX * markX + markY * markY < .00118f) rgb = bga ? 0xdcb85b : 0xd6dff0;
          alpha = 255;
        }
        if (alpha != 0) {
          int grain = (x * 37 ^ y * 97 ^ x * y * 3) & 7;
          p.drawPixel(x, y, shade(rgb, (grain < 2 ? -2 : grain > 5 ? 2 : 0)) << 8 | alpha);
        }
      }
    }
    return new Art(p);
  }

  private static boolean lead(Package type, float u, float v, float x, float y) {
    float au = Math.abs(u), av = Math.abs(v);
    if (type == Package.DIP) return av > y - .018f && av < y + .204f && bank(u, x - .071f, 8, .29f);
    return (av > y - .039f && av < y + .038f && bank(u, x - .074f, 9, .29f)) ||
           (au > x - .046f && au < x + .031f && bank(v, y - .074f, 8, .28f));
  }

  private static int metal(Package type, float u, float v, float x, float y) {
    if (type == Package.QFN) return mix(0x899bba, 0xead6a3, ramp(-.44f, .39f, u + v));
    float a = Math.abs(v) - y;
    if (a < .071f) return mix(0x7e8da8, 0xf3f7ff, ramp(-.011f, .059f, a));
    if (a < .132f) return mix(0xc4cddb, 0x71809a, ramp(.071f, .132f, a));
    return mix(0x8595ad, 0xe4e8ed, ramp(.132f, .204f, a));
  }

  private static boolean bank(float k, float radius, int n, float halfPin) {
    if (k <= -radius || k >= radius) return false;
    float i = (k + radius) * n / (2f * radius);
    return Math.abs(i - (int) i - .5f) < halfPin;
  }

  private static int bgaContact(float u, float v, int ground) {
    float a = u / .101f + 4f, b = v / .101f + 3.5f;
    if (a < 0 || a >= 8 || b < 0 || b >= 7) return ground;
    int col = (int) a, row = (int) b;
    if (col >= 3 && col <= 4 && row >= 2 && row <= 4) {
      return mix(ground, 0x254e43, .57f);
    }
    float x = a - col - .5f, y = b - row - .5f;
    float r2 = x * x + y * y;
    if (r2 > .166f) return ground;
    if (r2 > .125f) return mix(ground, 0x9e7e39, .76f);
    float spot = bloom(x, y, -.12f, -.13f, .33f, .32f);
    int ball = mix(0x546478, 0xdfe7eb, .25f + .75f * spot);
    float rim = ramp(.075f, .125f, r2);
    return mix(ball, 0x4b5864, .40f * rim);
  }

  private static float rounded(float u, float v, float hx, float hy, float r) {
    float x = Math.abs(u) - hx + r, y = Math.abs(v) - hy + r;
    float px = Math.max(0f, x), py = Math.max(0f, y);
    return (float) Math.sqrt(px * px + py * py) + Math.min(0f, Math.max(x, y)) - r;
  }

  private static float ramp(float a, float b, float v) {
    float t = Math.max(0f, Math.min(1f, (v - a) / (b - a)));
    return t * t * (3f - 2f * t);
  }

  private static float ribbon(float distance, float width) {
    float f = Math.max(0f, 1f - Math.abs(distance) / width);
    return f * f * (3f - 2f * f);
  }

  private static float bloom(float u, float v, float x, float y, float rw, float rh) {
    float dx = (u - x) / rw, dy = (v - y) / rh;
    float f = Math.max(0f, 1f - dx * dx - dy * dy);
    return f * f;
  }

  private static int mix(int a, int b, float f) {
    float back = 1f - f;
    return ((int) ((a >>> 16 & 255) * back + (b >>> 16 & 255) * f + .5f)) << 16 |
           ((int) ((a >>> 8 & 255) * back + (b >>> 8 & 255) * f + .5f)) << 8 |
           (int) ((a & 255) * back + (b & 255) * f + .5f);
  }

  private static int shade(int rgb, int value) {
    return clamp((rgb >>> 16 & 255) + value) << 16 | clamp((rgb >>> 8 & 255) + value) << 8 |
           clamp((rgb & 255) + value);
  }

  private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

  static void dispose() {
    release(SCENES);
    release(PACKAGES);
  }

  private static void release(Art[] collection) {
    for (int i = 0; i < collection.length; i++) {
      if (collection[i] != null) {
        collection[i].dispose();
        collection[i] = null;
      }
    }
  }
}
