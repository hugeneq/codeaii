package com.hugeneq.codeai;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.InputStream;
import java.util.Scanner;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(0xFF000000);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, android.webkit.WebResourceRequest r) {
                return true; // чат не уходит на чужие страницы
            }
        });
        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void copy(String text) {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                        .setPrimaryClip(ClipData.newPlainText("code", text));
            }
        }, "Android");
        try (InputStream in = getAssets().open("index.html"); Scanner s = new Scanner(in, "UTF-8")) {
            web.loadDataWithBaseURL("https://codeai.local/", s.useDelimiter("\\A").next(), "text/html", "UTF-8", null);
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        setContentView(web);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("closePanels()", r -> { if (!"true".equals(r)) finish(); });
    }
}
