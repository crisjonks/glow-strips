package com.crisjonks.glow;
import android.app.*;
import android.content.Intent;
import android.os.*;
// keeps the process and CPU awake so sleep timers fire with the screen off
public class Keep extends Service {
  PowerManager.WakeLock w;
  public IBinder onBind(Intent i){ return null; }
  public int onStartCommand(Intent i,int f,int id){
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("t","Sleep timer",NotificationManager.IMPORTANCE_LOW));
    startForeground(1,new Notification.Builder(this,"t").setSmallIcon(getResources().getIdentifier("note","drawable",getPackageName())).setContentTitle("Sleep timer running").setContentText("Tap to open Glow Strips")
      .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)).build(),16);
    if(w==null){ w=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"glow:timer"); w.acquire(13*3600000L); }
    return START_NOT_STICKY;
  }
  public void onDestroy(){ if(w!=null&&w.isHeld()) w.release(); }
}
