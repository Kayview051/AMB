package com.kayview.app;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.*;
import android.widget.TextView;

public class BubbleService extends Service {
  private WindowManager wm;
  private View bubble;
  private WindowManager.LayoutParams params;

  @Override public IBinder onBind(Intent i){ return null; }

  @Override public int onStartCommand(Intent intent, int flags, int id){
    String chId = "kayview_bubble";
    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
      NotificationChannel ch = new NotificationChannel(chId, "KAYVIEW Bubble", NotificationManager.IMPORTANCE_LOW);
      ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    }
    Notification n = new Notification.Builder(this, chId)
      .setContentTitle("KAYVIEW CHARGER running")
      .setContentText("Tap bubble to open app")
      .setSmallIcon(android.R.drawable.star_big_on)
      .build();
    startForeground(1, n);
    if(bubble != null) return START_STICKY;
    wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    TextView tv = new TextView(this);
    tv.setText("KV");
    tv.setTextColor(Color.WHITE);
    tv.setTextSize(19);
    tv.setTypeface(Typeface.DEFAULT_BOLD);
    tv.setGravity(Gravity.CENTER);
    GradientDrawable bg = new GradientDrawable();
    bg.setShape(GradientDrawable.OVAL);
    bg.setColors(new int[]{0xFFF87171, 0xFFDC2626, 0xFF7F1D1D});
    bg.setStroke(4, 0x59FFFFFF);
    tv.setBackground(bg);
    bubble = tv;
    int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
      ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;
    params = new WindowManager.LayoutParams(
      150, 150, type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
      PixelFormat.TRANSLUCENT);
    params.gravity = Gravity.TOP | Gravity.START;
    params.x = 900; params.y = 300;
    wm.addView(bubble, params);
    bubble.setOnTouchListener(new View.OnTouchListener(){
      float downX, downY, startX, startY;
      long downTime;
      public boolean onTouch(View v, MotionEvent e){
        if(e.getAction()==MotionEvent.ACTION_DOWN){
          downX=e.getRawX(); downY=e.getRawY();
          startX=params.x; startY=params.y;
          downTime=System.currentTimeMillis();
          return true;
        }
        if(e.getAction()==MotionEvent.ACTION_MOVE){
          params.x=(int)(startX + e.getRawX() - downX);
          params.y=(int)(startY + e.getRawY() - downY);
          wm.updateViewLayout(bubble, params);
          return true;
        }
        if(e.getAction()==MotionEvent.ACTION_UP){
          if(System.currentTimeMillis()-downTime < 250){
            Intent i = new Intent(BubbleService.this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
          }
          return true;
        }
        return false;
      }
    });
    return START_STICKY;
  }

  @Override public void onDestroy(){
    if(bubble!=null && wm!=null) wm.removeView(bubble);
    bubble=null;
    super.onDestroy();
  }
}