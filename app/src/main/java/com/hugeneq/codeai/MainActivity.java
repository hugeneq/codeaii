package com.hugeneq.codeai;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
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

            @JavascriptInterface
            public void post(final int id, final String url, final String key, final String body) {
                new Thread(() -> send(id, url, key, body)).start();
            }
        }, "Android");
        try (InputStream in = getAssets().open("index.html"); Scanner s = new Scanner(in, "UTF-8")) {
            web.loadDataWithBaseURL("https://codeai.local/", s.useDelimiter("\\A").next(), "text/html", "UTF-8", null);
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        setContentView(web);
    }

    private void send(int id, String url, String key, String body) {
        int code = 0;
        String text;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(600000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            if (!key.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + key);
            try (OutputStream out = c.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
            code = c.getResponseCode();
            InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
            text = "";
            if (in != null) {
                try (Scanner s = new Scanner(in, "UTF-8")) {
                    if (s.useDelimiter("\\A").hasNext()) text = s.next();
                }
            }
        } catch (Exception e) {
            code = 0;
            text = String.valueOf(e.getMessage());
        }
        final String js = "onReply(" + id + "," + code + "," + JSONObject.quote(text) + ")";
        runOnUiThread(() -> web.evaluateJavascript(js, null));
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("closePanels()", r -> { if (!"true".equals(r)) finish(); });
    }
}
