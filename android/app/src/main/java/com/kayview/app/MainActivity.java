package com.kayview.charger;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    public static boolean isBallOn = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // This lets your HTML START button talk to Android
        // window.Android.startBall() and window.Android.stopBall()
        bridge.getWebView().addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void startBall() {
                runOnUiThread(() -> {
                    if (!Settings.canDrawOverlays(MainActivity.this)) {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                        return;
                    }
                    startService(new Intent(MainActivity.this, FloatingService.class));
                    isBallOn = true;
                });
            }

            @JavascriptInterface
            public void stopBall() {
                runOnUiThread(() -> {
                    stopService(new Intent(MainActivity.this, FloatingService.class));
                    isBallOn = false;
                });
            }

            @JavascriptInterface
            public boolean isBallOn() {
                return isBallOn;
            }
        }, "Android");
    }
}
