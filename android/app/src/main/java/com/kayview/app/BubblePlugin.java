package com.kayview.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name="Bubble")
public class BubblePlugin extends Plugin {
  @PluginMethod
  public void start(PluginCall call){
    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(getContext())){
      Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getContext().getPackageName()));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      getContext().startActivity(i);
      call.resolve();
      return;
    }
    Intent s = new Intent(getContext(), BubbleService.class);
    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
      getContext().startForegroundService(s);
    } else {
      getContext().startService(s);
    }
    call.resolve();
  }

  @PluginMethod
  public void stop(PluginCall call){
    getContext().stopService(new Intent(getContext(), BubbleService.class));
    call.resolve();
  }
}
