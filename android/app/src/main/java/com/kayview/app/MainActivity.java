package com.kayview.charger;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.ViewGroup;
import android.graphics.Color;

public class MainActivity extends Activity {

    private WebView webView;
    private boolean startOverlayAfterPermission = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(13, 10, 24));

        TextView title = new TextView(this);
        title.setText("KAYVIEW CHARGER  ·  ANDROID OVERLAY");
        title.setTextSize(18f);
        title.setTextColor(Color.WHITE);
        title.setPadding(18, 18, 18, 12);
        root.addView(title);

        Button overlayButton = new Button(this);
        overlayButton.setText("ENABLE FLOATING KV BALL");
        overlayButton.setOnClickListener(v -> requestOverlayAndStart());
        root.addView(overlayButton);

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());

        webView.addJavascriptInterface(
                new KVJavascriptBridge(this),
                "KVAndroid"
        );

        webView.loadUrl("file:///android_asset/index.html");

        root.addView(
                webView,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1f
                )
        );

        setContentView(root);
    }

    private void requestOverlayAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && !Settings.canDrawOverlays(this)) {

            startOverlayAfterPermission = true;

            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );

            startActivityForResult(intent, 4301);
            return;
        }

        startOverlayService();
    }

    private void startOverlayService() {
        Intent intent = new Intent(this, BubbleService.class);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 4301 && startOverlayAfterPermission) {
            startOverlayAfterPermission = false;

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                    || Settings.canDrawOverlays(this)) {
                startOverlayService();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (webView != null) {
            webView.evaluateJavascript(
                    "window.KVOverlay && window.KVOverlay.setReady(true);",
                    null
            );
        }
    }

    public static class KVJavascriptBridge {

        private final Activity activity;

        public KVJavascriptBridge(Activity activity) {
            this.activity = activity;
        }

        @JavascriptInterface
        public void updateSignal(
                String signal,
                String pair,
                int confidence,
                String status
        ) {
            int safeConfidence = Math.max(0, Math.min(100, confidence));

            Intent intent = new Intent(activity, BubbleService.class);
            intent.setAction(BubbleService.ACTION_UPDATE);

            intent.putExtra("signal", safeText(signal, 20));
            intent.putExtra("pair", safeText(pair, 30));
            intent.putExtra("confidence", safeConfidence);
            intent.putExtra("status", safeText(status, 30));

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activity.startForegroundService(intent);
            } else {
                activity.startService(intent);
            }
        }

        private static String safeText(String value, int maxLength) {
            if (value == null) {
                return "";
            }

            value = value.replace("\n", " ").replace("\r", " ");

            return value.length() > maxLength
                    ? value.substring(0, maxLength)
                    : value;
        }
    }
}
