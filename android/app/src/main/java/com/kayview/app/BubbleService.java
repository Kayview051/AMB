package com.kayview.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.app.NotificationCompat;

public class BubbleService extends Service {
  private WindowManager wm;
  private LinearLayout root;
  private TextView ball;
  private LinearLayout panel;
  private WindowManager.LayoutParams params;
  private boolean isMinimized = true;

  @Override
  public void onCreate(){
    super.onCreate();

    // BACKGROUND: Foreground service so Android doesn't kill it
    String chId = "kayview_bubble";
    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
      NotificationChannel ch = new NotificationChannel(chId, "KAYVIEW Bubble", NotificationManager.IMPORTANCE_LOW);
      ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    }
    Notification notif = new NotificationCompat.Builder(this, chId)
      .setContentTitle("KAYVIEW CHARGER")
      .setContentText("Floating ball running in background")
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setOngoing(true)
      .build();
    startForeground(1, notif);

    wm = (WindowManager) getSystemService(WINDOW_SERVICE);

    // ROOT layout that holds ball + panel
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);

    // BALL - minimized state
    ball = new TextView(this);
    ball.setText("KV");
    ball.setTextColor(Color.WHITE);
    ball.setTextSize(18);
    ball.setGravity(Gravity.CENTER);
    GradientDrawable bg = new GradientDrawable();
    bg.setShape(GradientDrawable.OVAL);
    bg.setColor(Color.RED);
    bg.setStroke(4, Color.WHITE);
    ball.setBackground(bg);
    ball.setLayoutParams(new LinearLayout.LayoutParams(160,160));

    // PANEL - expanded state, hidden at first
    panel = new LinearLayout(this);
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setPadding(30,30,30,30);
    GradientDrawable panelBg = new GradientDrawable();
    panelBg.setColor(0xFF210A3D);
    panelBg.setCornerRadius(40);
    panelBg.setStroke(3, 0xFFB13CFF);
    panel.setBackground(panelBg);
    panel.setVisibility(View.GONE);

    TextView title = new TextView(this);
    title.setText("KAYVIEW CHARGER");
    title.setTextColor(Color.WHITE);
    title.setTextSize(16);
    panel.addView(title);

    Button openBtn = new Button(this);
    openBtn.setText("OPEN APP");
    openBtn.setOnClickListener(v -> {
      Intent i = new Intent(this, MainActivity.class);
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
      startActivity(i);
      minimize();
    });
    panel.addView(openBtn);

    Button minBtn = new Button(this);
    minBtn.setText("— MINIMIZE");
    minBtn.setOnClickListener(v -> minimize());
    panel.addView(minBtn);

    Button stopBtn = new Button(this);
    stopBtn.setText("✕ STOP BALL");
    stopBtn.setOnClickListener(v -> stopSelf());
    panel.addView(stopBtn);

    root.addView(ball);
    root.addView(panel);

    int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
      ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;

    params = new WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
      PixelFormat.TRANSLUCENT);
    params.gravity = Gravity.TOP | Gravity.LEFT;
    params.x = 0;
    params.y = 500;

    wm.addView(root, params);

    // DRAG ball + TAP to expand
    ball.setOnTouchListener(new View.OnTouchListener(){
      float dX, dY; long downTime; float startX, startY;
      public boolean onTouch(View v, MotionEvent e){
        switch(e.getAction()){
          case MotionEvent.ACTION_DOWN:
            dX = params.x - e.getRawX(); dY = params.y - e.getRawY();
            startX = e.getRawX(); startY = e.getRawY();
            downTime = System.currentTimeMillis();
            return true;
          case MotionEvent.ACTION_MOVE:
            params.x = (int)(e.getRawX() + dX);
            params.y = (int)(e.getRawY() + dY);
            wm.updateViewLayout(root, params);
            return true;
          case MotionEvent.ACTION_UP:
            float dx = Math.abs(e.getRawX() - startX);
            float dy = Math.abs(e.getRawY() - startY);
            if(dx < 20 && dy < 20 && System.currentTimeMillis() - downTime < 300){
              // Tap, not drag = expand
              expand();
            } else {
              // Dragged = snap to nearest edge = minimized dock
              snapToEdge();
            }
            return true;
        }
        return false;
      }
    });
  }

  private void expand(){
    isMinimized = false;
    ball.setVisibility(View.GONE);
    panel.setVisibility(View.VISIBLE);
    wm.updateViewLayout(root, params);
  }

  private void minimize(){
    isMinimized = true;
    panel.setVisibility(View.GONE);
    ball.setVisibility(View.VISIBLE);
    snapToEdge();
    wm.updateViewLayout(root, params);
  }

  private void snapToEdge(){
    int screenW = getResources().getDisplayMetrics().widthPixels;
    // If ball is on left half, dock left. Right half, dock right.
    params.x = (params.x < screenW/2) ? 0 : screenW - 160;
    wm.updateViewLayout(root, params);
  }

  @Override public int onStartCommand(Intent i, int f, int id){ return START_STICKY; }
  @Override public void onDestroy(){ super.onDestroy(); if(root!=null) wm.removeView(root); }
  @Override public IBinder onBind(Intent i){ return null; }
}
