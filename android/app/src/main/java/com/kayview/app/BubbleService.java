package com.kayview.charger;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class BubbleService extends Service {

    public static final String ACTION_UPDATE =
            "com.kayview.charger.UPDATE_SIGNAL";

    private static final String CHANNEL_ID = "kayview_overlay";
    private static final int NOTIFICATION_ID = 4301;

    private WindowManager windowManager;

    private TextView ball;
    private LinearLayout panel;
    private TextView panelSignal;
    private TextView panelDetails;

    private String signal = "WAIT";
    private String pair = "—";
    private int confidence = 0;
    private String status = "IDLE";

    @Override
    public void onCreate() {
        super.onCreate();

        createNotificationChannel();

        startForeground(
                NOTIFICATION_ID,
                makeNotification()
        );

        windowManager =
                (WindowManager) getSystemService(WINDOW_SERVICE);

        showBall();
    }

    @Override
    public int onStartCommand(
            Intent intent,
            int flags,
            int startId
    ) {
        if (intent != null && ACTION_UPDATE.equals(intent.getAction())) {

            signal = safeText(
                    intent.getStringExtra("signal"),
                    "WAIT",
                    20
            );

            pair = safeText(
                    intent.getStringExtra("pair"),
                    "—",
                    30
            );

            confidence = Math.max(
                    0,
                    Math.min(
                            100,
                            intent.getIntExtra("confidence", 0)
                    )
            );

            status = safeText(
                    intent.getStringExtra("status"),
                    "IDLE",
                    30
            );

            refreshViews();
        }

        return START_STICKY;
    }

    private String safeText(
            String value,
            String fallback,
            int maxLength
    ) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }

        value = value.replace("\n", " ").replace("\r", " ");

        if (value.length() > maxLength) {
            value = value.substring(0, maxLength);
        }

        return value;
    }

    private WindowManager.LayoutParams makeWindowParams(
            int width,
            int height
    ) {
        return new WindowManager.LayoutParams(
                width,
                height,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
    }

    private void showBall() {
        if (ball != null || windowManager == null) {
            return;
        }

        ball = new TextView(this);
        ball.setText("KV");
        ball.setTextSize(16f);
        ball.setTextColor(Color.WHITE);
        ball.setGravity(Gravity.CENTER);
        ball.setBackgroundColor(Color.rgb(105, 45, 190));
        ball.setElevation(12f);

        WindowManager.LayoutParams params =
                makeWindowParams(58, 58);

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 20;
        params.y = 220;

        final float[] down = new float[2];
        final int[] start = new int[2];
        final boolean[] dragged = new boolean[1];

        ball.setOnTouchListener((view, event) -> {
            switch (event.getAction()) {

                case MotionEvent.ACTION_DOWN:
                    down[0] = event.getRawX();
                    down[1] = event.getRawY();

                    start[0] = params.x;
                    start[1] = params.y;

                    dragged[0] = false;
                    return true;

                case MotionEvent.ACTION_MOVE:
                    int dx = (int) (event.getRawX() - down[0]);
                    int dy = (int) (event.getRawY() - down[1]);

                    if (Math.abs(dx) > 5 || Math.abs(dy) > 5) {
                        dragged[0] = true;
                    }

                    params.x = start[0] + dx;
                    params.y = start[1] + dy;

                    try {
                        windowManager.updateViewLayout(ball, params);
                    } catch (Exception ignored) {
                    }

                    return true;

                case MotionEvent.ACTION_UP:
                    if (!dragged[0]) {
                        togglePanel();
                    } else {
                        int screenWidth =
                                getResources().getDisplayMetrics().widthPixels;

                        params.x = params.x + 29 < screenWidth / 2
                                ? 0
                                : screenWidth - 58;

                        try {
                            windowManager.updateViewLayout(ball, params);
                        } catch (Exception ignored) {
                        }
                    }

                    return true;
            }

            return false;
        });

        try {
            windowManager.addView(ball, params);
        } catch (Exception e) {
            ball = null;
        }
    }

    private void togglePanel() {
        if (panel != null) {
            removePanel();
            return;
        }

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(18, 14, 18, 14);
        panel.setBackgroundColor(Color.rgb(25, 18, 42));
        panel.setElevation(16f);

        TextView heading = makeLabel(
                "KAYVIEW  ·  SIGNAL",
                15f,
                Color.WHITE
        );

        panelSignal = makeLabel(
                signal,
                22f,
                Color.rgb(190, 140, 255)
        );

        panelDetails = makeLabel(
                "",
                14f,
                Color.LTGRAY
        );

        TextView close = makeLabel(
                "CLOSE",
                12f,
                Color.WHITE
        );

        close.setPadding(0, 12, 0, 0);
        close.setOnClickListener(v -> removePanel());

        panel.addView(heading);
        panel.addView(panelSignal);
        panel.addView(panelDetails);
        panel.addView(close);

        WindowManager.LayoutParams params =
                makeWindowParams(
                        245,
                        WindowManager.LayoutParams.WRAP_CONTENT
                );

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 85;
        params.y = 230;

        try {
            windowManager.addView(panel, params);
            refreshViews();
        } catch (Exception e) {
            panel = null;
            panelSignal = null;
            panelDetails = null;
        }
    }

    private TextView makeLabel(
            String value,
            float size,
            int color
    ) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private void refreshViews() {
        if (ball != null) {
            if ("BUY".equalsIgnoreCase(signal)
                    || "LONG".equalsIgnoreCase(signal)) {
                ball.setText("KV +");
            } else if ("SELL".equalsIgnoreCase(signal)
                    || "SHORT".equalsIgnoreCase(signal)) {
                ball.setText("KV −");
            } else {
                ball.setText("KV");
            }
        }

        if (panelSignal != null) {
            panelSignal.setText(signal.toUpperCase());
        }

        if (panelDetails != null) {
            panelDetails.setText(
                    pair
                            + "   ·   CONF "
                            + confidence
                            + "%\n"
                            + status
            );
        }
    }

    private void removePanel() {
        if (panel != null) {
            try {
                windowManager.removeView(panel);
            } catch (Exception ignored) {
            }
        }

        panel = null;
        panelSignal = null;
        panelDetails = null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "KAYVIEW floating scanner",
                    NotificationManager.IMPORTANCE_LOW
            );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification makeNotification() {
        Intent launchIntent =
                getPackageManager().getLaunchIntentForPackage(getPackageName());

        PendingIntent pendingIntent = null;

        if (launchIntent != null) {
            int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pendingFlags |= PendingIntent.FLAG_IMMUTABLE;
            }

            pendingIntent = PendingIntent.getActivity(
                    this,
                    0,
                    launchIntent,
                    pendingFlags
            );
        }

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        builder.setContentTitle("KAYVIEW overlay active")
                .setContentText("Floating scanner display is running")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setOngoing(true);

        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent);
        }

        return builder.build();
    }

    @Override
    public void onDestroy() {
        removePanel();

        if (ball != null && windowManager != null) {
            try {
                windowManager.removeView(ball);
            } catch (Exception ignored) {
            }
        }

        ball = null;

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
