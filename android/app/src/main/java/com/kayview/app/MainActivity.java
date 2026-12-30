package com.kayview.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            registerPlugin(BubblePlugin.class);
        } catch (Exception e) {
            // App must still open even if Bubble plugin fails
            android.util.Log.e("KAYVIEW", "Bubble plugin failed: " + e.getMessage());
        }
    }
}
