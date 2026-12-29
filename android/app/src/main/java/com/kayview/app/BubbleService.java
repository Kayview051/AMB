package com.kayview.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import androidx.core.app.NotificationCompat;

public class BubbleService extends Service {
  private WindowManager wm;
  private View floatView;
  private WindowManager.LayoutParams params;

  @Override
  public void onCreate(){
    super.onCreate();

    // 1. Foreground notification - REQUIRED or Android kills service in 5 sec
    String chId = "kayview_bubble";
    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
      NotificationChannel ch = new NotificationChannel(chId, "KAYVIEW Bubble", NotificationManager.IMPORTANCE_LOW);
      ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    }
    Notification notif = new NotificationCompat.Builder(this, chId)
      .setContentTitle("KAYVIEW CHARGER")
      .setContentText("Bubble is active")
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .build();
    startForeground(1, notif);

    // 2. Create floating KV ball
    wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    TextView ball = new TextView(this);
    ball.setText("KV");
    ball.setTextColor(0xFFFFFFFF);
    ball.setTextSize(18);
    ball.setGravity(Gravity.CENTER);
    ball.setBackgroundResource(android.R.drawable.btn_default);
    ball.getBackground().setTint(0xFFFF0000);
    floatView = ball;

    int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
      ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;

    params = new WindowManager.LayoutParams(
      160, 160, type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
      PixelFormat.TRANSLUCENT);
    params.gravity = Gravity.TOP | Gravity.LEFT;
    params.x = 0;
    params.y = 500;

    wm.addView(floatView, params);

    // 3. Drag + Tap
    ball.setOnTouchListener(new View.OnTouchListener(){
      float dX, dY;
      long downTime;
      public boolean onTouch(View v, MotionEvent e){
        switch(e.getAction()){
          case MotionEvent.ACTION_DOWN:
            dX = params.x - e.getRawX();
            dY = params.y - e.getRawY();
            downTime = System.currentTimeMillis();
            return true;
          case MotionEvent.ACTION_MOVE:
            params.x = (int)(e.getRawX() + dX);
            params.y = (int)(e.getRawY() + dY);
            wm.updateViewLayout(floatView, params);
            return true;
          case MotionEvent.ACTION_UP:
            if(System.currentTimeMillis() - downTime < 200){
              Intent i = new Intent(BubbleService.this, MainActivity.class);
              i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
              startActivity(i);
            }
            return true;
        }
        return false;
      }
    });
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId){
    return START_STICKY;
  }

  @Override
  public void onDestroy(){
    super.onDestroy();
    if(floatView != null) wm.removeView(floatView);
  }

  @Override public IBinder onBind(Intent i){ return null; }
}
