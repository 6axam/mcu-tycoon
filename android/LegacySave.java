package games.mcutycoon.studio;
import android.content.Context;
import android.webkit.*;
import java.util.function.Consumer;
import org.json.*;

// One-time import only on upgrades from 1.0. No game assets or UI are loaded.
final class LegacySave {
  static void read(Context context, Consumer<String> ready) {
    try {
      WebView reader = new WebView(context);
      reader.getSettings().setJavaScriptEnabled(true);
      reader.getSettings().setDomStorageEnabled(true);
      reader.getSettings().setBlockNetworkLoads(true);
      reader.getSettings().setAllowFileAccess(false);
      reader.setWebViewClient(new WebViewClient() {
        @Override
        public void onPageFinished(WebView view, String url) {
          view.evaluateJavascript("localStorage.getItem('omarchy-game:mcu-tycoon:state')", raw -> {
            String state = "null";
            try {
              Object data = new JSONTokener(raw).nextValue();
              if (data instanceof String && new JSONObject((String) data).has("products"))
                state = (String) data;
            } catch (Exception e) {
              android.util.Log.w("Migration", "Cannot read old save", e);
            }
            view.destroy();
            ready.accept(state);
          });
        }
      });
      reader.loadDataWithBaseURL(
          "https://appassets.androidplatform.net/", "", "text/plain", "UTF-8", null);
    } catch (RuntimeException e) {
      android.util.Log.w("Migration", "Storage unavailable", e);
      ready.accept("null");
    }
  }
}
