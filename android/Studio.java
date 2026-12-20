package games.mcutycoon.studio;

import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import app.cash.quickjs.QuickJs;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.GL20;
import org.json.JSONObject;

/** Native application shell: routes UI data, persists the simulation, and dispatches input. */
final class Studio extends ApplicationAdapter {
  private final GameActivity activity;
  private final Handler pump = new Handler(Looper.getMainLooper());
  private final Runnable redraw = () -> { if (Gdx.graphics != null) Gdx.graphics.requestRendering(); };
  private ScreenCanvas c;
  private QuickJs vm;
  private JSONObject frame;
  private ToneGenerator sound;
  private String toast = "";
  private float lifetime, clock;
  String initial;
  boolean editing;

  Studio(GameActivity owner) { activity = owner; }

  @Override public void create() {
    Gdx.graphics.setContinuousRendering(false);
    c = new ScreenCanvas();
    try { sound = new ToneGenerator(AudioManager.STREAM_MUSIC, 20); }
    catch (RuntimeException ignored) {}
    vm = QuickJs.create();
    try {
      vm.evaluate(Gdx.files.internal("tycoon.js").readString("UTF-8"), "tycoon.js");
      load(initial == null ? "null" : initial);
    } catch (RuntimeException failure) { fail("Загрузка игры", failure); }
    Gdx.input.setCatchKey(Input.Keys.BACK, true);
    Gdx.input.setInputProcessor(new Touch());
  }

  void load(String state) {
    if (vm == null) initial = state;
    else run("launch", state == null ? "null" : state);
  }

  void run(String action, String value) {
    if (vm == null || action == null || action.isEmpty()) return;
    try {
      String command = "run(" + JSONObject.quote(action) + "," + JSONObject.quote(value) + ")";
      frame = new JSONObject((String)vm.evaluate(command));
      if (frame.optBoolean("reset")) c.scroll = c.maxScroll = 0;
      if (!frame.optString("message").isEmpty()) {
        toast = frame.optString("message"); lifetime = 3f;
      } else if (frame.optBoolean("reset")) lifetime = 0;
      // Opening the title must not overwrite a pending legacy migration or a saved game.
      if (!action.equals("launch") && !action.equals("load")) {
        String saved = (String)vm.evaluate("JSON.stringify(s)");
        if (saved != null && (!saved.equals("null") || action.equals("new")))
          activity.getSharedPreferences("studio", 0).edit().putString("save", saved).apply();
      }
    } catch (Exception failure) { fail("Ошибка действия", failure); }
    Gdx.graphics.requestRendering();
  }

  private void fail(String message, Exception failure) {
    Gdx.app.error("MCU", message, failure);
    toast = message; lifetime = 5f;
    Gdx.graphics.requestRendering();
  }

  @Override public void resize(int width, int height) {
    if (c != null) c.resize(width, height);
  }

  @Override public void render() {
    Gdx.gl.glClearColor(.025f,.035f,.1f,1);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    if (c == null || c.w <= 0 || c.h <= 0) return;
    float elapsed = Math.min(.2f, Gdx.graphics.getDeltaTime());
    int speed = frame == null ? 0 : frame.optInt("speed");
    if (!editing && !Gdx.input.isTouched() && speed > 0) {
      clock += elapsed * speed;
      if (clock >= 1) { clock -= 1; run("tick", ""); }
    }
    c.begin();
    try {
      if (frame == null) {
        Theme.bg(c, "lobby");
        c.text("MCU TYCOON", 0, c.h * .30f, c.w, 92, 60, 0xffffffff);
        c.text("Загрузка игры", 0, c.h * .50f, c.w, 58, 24, 0xb6a7f5ff);
      } else {
        String page = frame.optString("page");
        JSONObject creator = frame.optJSONObject("creator");
        if (page.equals("front") || page.equals("title")) LobbyView.draw(c, frame);
        else if (page.equals("home")) GarageView.draw(c, frame);
        else if (page.equals("design") && creator != null) ChipDesigner.draw(c, creator);
        else ControlDeck.draw(c, frame);
      }
      if (lifetime > 0) {
        lifetime -= elapsed;
        float width = Math.min(c.w - 110, 620), x = (c.w - width) / 2;
        c.round(x, 99, width, 34, 11, 0x071236f2);
        c.stroke(x, 99, width, 34, 11, 1, 0xffffff88);
        c.text(toast, x + 14, 99, width - 28, 34, 16, 0xffefc4ff);
      }
    } catch (RuntimeException problem) {
      Gdx.app.error("MCU", "Screen draw failed", problem);
      toast = "Не удалось отобразить экран"; lifetime = 3f;
    } finally { c.end(); }
    pump.removeCallbacks(redraw);
    if (frame != null && frame.optInt("speed") > 0 || lifetime > 0)
      pump.postDelayed(redraw, 75);
  }

  private final class Touch extends InputAdapter {
    float x0, y0, oldScroll;
    boolean moved;
    ScreenCanvas.Target target;
    @Override public boolean touchDown(int x, int y, int pointer, int button) {
      if (pointer != 0 || c == null || c.scale <= 0) return false;
      x0 = x / c.scale; y0 = y / c.scale; oldScroll = c.scroll;
      target = null; moved = false;
      for (int i = c.targets.size() - 1; i >= 0; --i) {
        ScreenCanvas.Target item = c.targets.get(i);
        if (item.contains(x0,y0)) { target = item; break; }
      }
      return true;
    }
    @Override public boolean touchDragged(int x,int y,int pointer) {
      if (pointer != 0 || c == null || c.scale <= 0) return false;
      float dx = x/c.scale-x0, dy = y/c.scale-y0;
      if (Math.abs(dx) > 9 || Math.abs(dy) > 9) moved = true;
      JSONObject maker = frame == null ? null : frame.optJSONObject("creator");
      boolean pane = maker != null ? x0 >= c.w * .30f && y0 >= 69 && y0 < c.h - 66
          : y0 >= 56 && y0 < c.h - 42;
      if (moved && pane && c.maxScroll > 0) {
        c.scroll = Math.max(0,Math.min(c.maxScroll, oldScroll-dy));
        Gdx.graphics.requestRendering();
      }
      return true;
    }
    @Override public boolean touchUp(int x,int y,int pointer,int button) {
      if (pointer != 0 || target == null || moved || !target.contains(x/c.scale,y/c.scale)) return false;
      JSONObject pressed = target.item;
      target = null;
      if (sound != null && frame != null && !frame.optBoolean("muted"))
        sound.startTone(ToneGenerator.TONE_PROP_BEEP, 27);
      if (pressed.has("edit")) {
        editing = true;
        activity.editor(Studio.this, pressed.optString("edit"), pressed.optString("v"), pressed.optString("a"));
      } else run(pressed.optString("a"),pressed.optString("v"));
      return true;
    }
    @Override public boolean keyDown(int key) {
      if (key != Input.Keys.BACK || frame == null) return false;
      String page = frame.optString("page");
      if (page.equals("front")) {
        JSONObject front = frame.optJSONObject("front");
        if (front != null && front.optString("kind").equals("main"))
          activity.runOnUiThread(() -> activity.moveTaskToBack(true));
        else run("front","");
      } else if (page.equals("home") || page.equals("title") || page.equals("over")) run("front","");
      else if (page.equals("reset")) run("go","menu");
      else run("go","home");
      return true;
    }
  }

  @Override public void pause() {
    if (frame != null && frame.optInt("speed") > 0) run("time","0");
  }
  @Override public void dispose() {
    pump.removeCallbacks(redraw);
    if (sound != null) sound.release();
    if (vm != null) vm.close();
    Theme.dispose();
    if (c != null) c.dispose();
  }
}
