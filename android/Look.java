package games.mcutycoon.studio;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;

/** Procedural artwork and common glass treatment; called from the active SpriteBatch. */
final class Look {
  private Look() {}

  private enum Skin {
    HOME(0xa2b2e7, 0x647cbe, 0xe3efff, 0xa29eee, .72f, .18f, .76f, .12f),
    TITLE(0x21144f, 0x080b2b, 0xb749ed, 0x603dd8, .75f, .27f, .56f, .46f),
    CREATOR(0x1c3477, 0x070f32, 0x138aec, 0x4059ee, .82f, .38f, .48f, .19f),
    OPTIONS(0x172c70, 0x080f32, 0x1a9fec, 0x425de5, .47f, .25f, .43f, .17f),
    PRICE(0x302051, 0x111032, 0xd646a2, 0x6960e6, .79f, .39f, .56f, .22f),
    RESEARCH(0x122632, 0x050d16, 0x2ab9ab, 0x176764, .67f, .20f, .37f, .09f),
    NORMAL(0x203a64, 0x0a132e, 0x487bca, 0x443f88, .60f, .22f, .38f, .11f);

    final int top, bottom, glow, sweep;
    final float cx, cy, aura, beam;

    Skin(int top, int bottom, int glow, int sweep, float cx, float cy, float aura, float beam) {
      this.top = top;
      this.bottom = bottom;
      this.glow = glow;
      this.sweep = sweep;
      this.cx = cx;
      this.cy = cy;
      this.aura = aura;
      this.beam = beam;
    }
  }

  // Retain these tiny Pixmaps so libGDX can re-upload managed textures after context loss.
  private static final class Art {
    final Pixmap pixels;
    final Texture texture;

    Art(Pixmap pixels) {
      this.pixels = pixels;
      texture = new Texture(new PixmapTextureData(pixels, pixels.getFormat(), false, false, true));
      texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    void dispose() {
      texture.dispose();
      pixels.dispose();
    }
  }

  private static final Art[] BACKDROPS = new Art[Skin.values().length];
  private static Art packageArt;

  private static Skin skin(String mode) {
    if (mode == null) return Skin.NORMAL;
    switch (mode) {
      case "home": return Skin.HOME;
      case "title": return Skin.TITLE;
      case "creator": return Skin.CREATOR;
      case "options": return Skin.OPTIONS;
      case "price": return Skin.PRICE;
      case "research": return Skin.RESEARCH;
      default: return Skin.NORMAL;
    }
  }

  static void backdrop(Studio s, String mode) {
    Skin skin = skin(mode);
    int index = skin.ordinal();
    Art art = BACKDROPS[index];
    if (art == null) BACKDROPS[index] = art = makeBackdrop(skin);
    s.batch.setColor(Color.WHITE);
    s.batch.draw(art.texture, 0, 0, s.W, s.H);
  }

  private static Art makeBackdrop(Skin skin) {
    final int width = 256, height = 144;
    Pixmap p = new Pixmap(width, height, Pixmap.Format.RGB888);
    p.setBlending(Pixmap.Blending.None);
    for (int y = 0; y < height; y++) {
      float v = y / (height - 1f);
      float fade = Math.min(1f, v * 1.16f);
      fade = fade * fade * (3f - 2f * fade);
      int base = mix(skin.top, skin.bottom, fade);
      float vertical = (v - skin.cy) * 1.12f;
      for (int x = 0; x < width; x++) {
        float u = x / (width - 1f);
        float horizontal = (u - skin.cx) * 1.46f;
        float glow = Math.max(0f, 1f - horizontal * horizontal - vertical * vertical);
        float sweep = Math.max(0f, 1f - Math.abs(u + .58f * v - .86f) * 2.7f);
        int color = mix(base, skin.glow, skin.aura * glow * glow * glow);
        color = mix(color, skin.sweep, skin.beam * sweep * sweep * (1f - .35f * v));
        // Subtle deterministic dither reduces bands on low-bit-depth displays.
        int grain = ((x * 73 ^ y * 151 ^ (x * y * 19)) & 3) - 1;
        p.drawPixel(x, y, shade(color, grain) << 8 | 0xff);
      }
    }
    return new Art(p);
  }

  /** Tint uses Studio's packed RGBA8888, including the original alpha. */
  static void glass(Studio s, float x, float y, float w, float h, int tint) {
    if (w <= 0 || h <= 0) return;
    if (w < 18 || h < 18) {
      shape(s, x, y, w, h, tint, false);
    } else {
      shape(s, x, y + 3, w, h, 0x06091d48, true);
      // Preserve the face translucency; highlight only the straight top edge.
      shape(s, x, y, w, h, tint, true);
      int rim = mix(tint >>> 8, 0xe4edff, .48f) << 8 | 0x64;
      shape(s, x + 9, y + 1, w - 18, 1, rim, false);
    }
    s.batch.setColor(Color.WHITE);
  }

  private static void shape(Studio s, float x, float y, float w, float h, int c, boolean rounded) {
    if (w <= 0f || h <= 0f) return;
    s.batch.setColor((c >>> 24) / 255f, ((c >>> 16) & 255) / 255f,
        ((c >>> 8) & 255) / 255f, (c & 255) / 255f);
    if (rounded) s.panel.draw(s.batch, x, s.H - y - h, w, h);
    else s.batch.draw(s.solid, x, s.H - y - h, w, h);
  }

  /** Flat front of a QFP-style chip; contact banks and exposed die are original art. */
  static void chip(Studio s, float x, float y, float w, float h, String name, int accent) {
    if (w <= 0f || h <= 0f) return;
    if (packageArt == null) packageArt = makePackage();
    float dw = Math.min(w, h * (4f / 3f)), dh = dw * .75f;
    float l = x + (w - dw) / 2f, t = y + (h - dh) / 2f;
    s.batch.setColor(Color.WHITE);
    s.batch.draw(packageArt.texture, l, s.H - t - dh, dw, dh);
    shape(s, l + .378f * dw, t + .562f * dh, .244f * dw, Math.max(1f, .012f * dh),
        accent, false);
    if (name != null && !name.isEmpty() && dh >= 55f) {
      s.batch.setColor(Color.WHITE);
      s.text(name, l + .24f * dw, t + .675f * dh, .52f * dw, .09f * dh,
          Math.min(21f, .085f * dh), 0xe9f3ffff);
    }
    s.batch.setColor(Color.WHITE);
  }

  private static Art makePackage() {
    final int w = 224, h = 168;
    Pixmap p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
    p.setBlending(Pixmap.Blending.None);
    for (int y = 0; y < h; y++) {
      float v = (y + .5f) / h;
      for (int x = 0; x < w; x++) {
        float u = (x + .5f) / w;
        float side = Math.abs(u - .5f), end = Math.abs(v - .5f);
        float body = distance(u, v, .5f, .501f, .325f, .365f, .037f);
        int rgb, alpha;
        if ((side >= .28f && side < .466f && pins(v)) ||
            (end >= .32f && end < .452f && pins(u))) {
          float projection = side >= .28f ? (side - .28f) / .186f : (end - .32f) / .132f;
          rgb = projection > .79f ? 0xc69466 : projection > .49f ? 0xd1e1f3 : 0x7489ad;
          alpha = 255;
        } else {
          rgb = 0x05091b;
          alpha = (int) (Math.max(0f, 1f - Math.max(0f, body) / .065f) * 106f);
        }
        if (body <= 0f) {
          int finish = mix(0x3a4e71, 0x0c142a, .38f * u + .62f * v);
          rgb = body > -.009f ? mix(0xb6d4f4, 0x3a507c, v) :
              body > -.023f ? shade(finish, 17) : finish;
          alpha = 255;
          // Small pin-one mark and etched corner alignment traces.
          float dx = u - .248f, dy = v - .224f;
          if (dx * dx + dy * dy < .00016f) rgb = 0xc3dcf8;
          if ((u > .26f && u < .34f || u > .66f && u < .74f) &&
              Math.abs(v - .655f) < .004f) rgb = 0x7592bb;
          float die = distance(u, v, .5f, .469f, .163f, .137f, .014f);
          if (die <= 0) {
            rgb = die > -.007f ? 0xb5c6ea : die > -.018f ? 0x4d6495 :
                mix(0x396d9c, 0x1a2a56, .44f * u + .56f * v);
            if (die < -.027f && ((x + y) % 13 == 0 || x % 23 == 0)) rgb = shade(rgb, 12);
          }
        }
        p.drawPixel(x, y, rgb << 8 | alpha);
      }
    }
    return new Art(p);
  }

  private static boolean pins(float c) {
    if (c < .225f || c >= .775f) return false;
    float i = (c - .225f) * (7f / .55f);
    return Math.abs(i - (int) i - .5f) < .245f;
  }

  private static float distance(float x, float y, float cx, float cy,
                                float halfWidth, float halfHeight, float radius) {
    float a = Math.abs(x - cx) - halfWidth + radius;
    float b = Math.abs(y - cy) - halfHeight + radius;
    float u = Math.max(a, 0f), v = Math.max(b, 0f);
    return (float) Math.sqrt(u * u + v * v) + Math.min(Math.max(a, b), 0f) - radius;
  }

  private static int mix(int a, int b, float f) {
    float inv = 1f - f;
    int r = (int) ((a >> 16 & 255) * inv + (b >> 16 & 255) * f + .5f);
    int g = (int) ((a >> 8 & 255) * inv + (b >> 8 & 255) * f + .5f);
    int bl = (int) ((a & 255) * inv + (b & 255) * f + .5f);
    return r << 16 | g << 8 | bl;
  }

  private static int shade(int rgb, int d) {
    return clamp((rgb >> 16 & 255) + d) << 16 | clamp((rgb >> 8 & 255) + d) << 8 |
        clamp((rgb & 255) + d);
  }

  private static int clamp(int v) { return Math.min(255, Math.max(0, v)); }

  static void dispose() {
    for (int i = 0; i < BACKDROPS.length; i++) {
      if (BACKDROPS[i] != null) {
        BACKDROPS[i].dispose();
        BACKDROPS[i] = null;
      }
    }
    if (packageArt != null) {
      packageArt.dispose();
      packageArt = null;
    }
  }
}
