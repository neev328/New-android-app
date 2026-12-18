package com.neev.creatifyai;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.content.*;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView webView;
    private static final int PICK_MEDIA = 1002;

    public class NativeMediaPicker {
        @JavascriptInterface public void openMedia() {
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*","video/*"});
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    startActivityForResult(intent, PICK_MEDIA);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Could not open media picker", Toast.LENGTH_LONG).show();
                }
            });
        }
        @JavascriptInterface public void openAudio() {
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("audio/*");
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    startActivityForResult(intent, PICK_MEDIA);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Could not open audio picker", Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        webView.addJavascriptInterface(new NativeMediaPicker(), "NativeMediaPicker");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    private String getName(Uri uri) {
        String name = "media";
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) name = c.getString(i);
            }
        } catch (Exception ignored) {}
        return name == null ? "media" : name;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_MEDIA && resultCode == RESULT_OK && data != null) {
            ClipData clip = data.getClipData();
            if (clip != null) {
                for (int i=0; i<clip.getItemCount(); i++) sendUriToPage(clip.getItemAt(i).getUri());
            } else if (data.getData() != null) sendUriToPage(data.getData());
        }
    }

    private void sendUriToPage(Uri uri) {
        try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
        catch (Exception ignored) {}
        String uriString = JSONObjectQuote(uri.toString());
        String name = JSONObjectQuote(getName(uri));
        String mime = getContentResolver().getType(uri);
        String type = (mime != null && mime.startsWith("video/")) ? "video" : (mime != null && mime.startsWith("audio/")) ? "audio" : "image";
        String js = "window.onNativeMediaSelected && window.onNativeMediaSelected(" + uriString + "," + name + "," + JSONObjectQuote(type) + ")";
        runOnUiThread(() -> webView.evaluateJavascript(js, null));
    }

    private String JSONObjectQuote(String s) {
        if (s == null) s = "";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}