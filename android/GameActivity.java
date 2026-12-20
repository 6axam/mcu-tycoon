package games.mcutycoon.studio;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputFilter;
import android.widget.EditText;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import java.io.File;

public final class GameActivity extends AndroidApplication {
  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    AndroidApplicationConfiguration cfg = new AndroidApplicationConfiguration();
    cfg.useImmersiveMode = true;
    cfg.useAccelerometer = false;
    cfg.useCompass = false;
    cfg.disableAudio = true;
    Studio game = new Studio(this);

    File old = new File(getApplicationInfo().dataDir, "app_webview");
    boolean migrate = !getSharedPreferences("studio", 0).contains("save") && old.exists();
    if (!migrate)
      game.initial = getSharedPreferences("studio", 0).getString("save", "null");
    initialize(game, cfg);
    if (migrate)
      LegacySave.read(this, data -> postRunnable(() -> game.load(data)));
  }
  void editor(Studio game, String label, String value, String action) {
    runOnUiThread(() -> {
      EditText field = new EditText(this);
      boolean code = action.equals("l-code");
      field.setSingleLine(!code);
      field.setMaxLines(code ? 9 : 1);
      field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(code ? 8192 : 32)});
      field.setText(value);
      field.setSelection(value.length());
      new AlertDialog.Builder(this)
          .setTitle(label)
          .setView(field)
          .setNegativeButton("Отмена", null)
          .setPositiveButton("Готово",
              (dialog, which) -> {
                String text = field.getText().toString();
                postRunnable(() -> game.run(action, text));
              })
          .setOnDismissListener(d -> postRunnable(() -> game.editing = false))
          .show();
    });
  }
}
