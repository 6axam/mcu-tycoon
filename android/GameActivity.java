package games.mcutycoon.studio;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import java.io.IOException;

public final class GameActivity extends Activity {
    private WebView game;
    private static final String BASE = "https://appassets.androidplatform.net/";

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        game = new WebView(this);
        game.setBackgroundColor(0xff10213a);
        WebSettings settings = game.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        game.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return true;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String url = r.getUrl().toString();
                if (!url.startsWith(BASE)) return null;
                String file = url.substring(BASE.length());
                if (!file.matches("[a-zA-Z0-9_-]+[.](html|js|png|css|ttf|svg|txt)")) return null;
                String type = file.endsWith(".html") ? "text/html" :
                    file.endsWith(".js") ? "application/javascript" :
                    file.endsWith(".css") ? "text/css" :
                    file.endsWith(".png") ? "image/png" :
                    file.endsWith(".svg") ? "image/svg+xml" :
                    file.endsWith(".ttf") ? "font/ttf" : "text/plain";
                try {
                    return new WebResourceResponse(type, type.startsWith("image") || type.startsWith("font")
                        ? null : "UTF-8", getAssets().open(file));
                } catch (IOException e) { return null; }
            }
        });
        setContentView(game);
        immersive();
        game.loadUrl(BASE + "index.html");
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) immersive();
    }
    @Override public void onPause() {
        game.evaluateJavascript("if(typeof save==='function' && s){setSpeed(0);save()}",null);
        game.onPause();
        super.onPause();
    }
    @Override public void onResume() {
        super.onResume();
        game.onResume();
    }
    @Override public void onBackPressed() {
        game.evaluateJavascript("(function(){if(typeof save!=='function'||!s||s.over)return true;" +
            "if(page==='menu')return true;go(page==='home'?'menu':'home');save();return false;})()",
            new ValueCallback<String>() { public void onReceiveValue(String result) { if ("true".equals(result)) moveTaskToBack(true); } });
    }
    @Override public void onDestroy() {
        game.destroy();
        super.onDestroy();
    }
}
