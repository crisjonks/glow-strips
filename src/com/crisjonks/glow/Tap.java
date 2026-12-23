package com.crisjonks.glow;
import android.app.Activity;
import android.content.Intent;
import android.os.*;
// invisible: runs a widget tap, and a second tap in quick succession opens the app
public class Tap extends Activity {
  protected void onCreate(Bundle b){ super.onCreate(b);
    Intent i=getIntent(); String key=i.getStringExtra("a"); long now=SystemClock.elapsedRealtime();
    long last=Widget.prefs(this).getLong("tap"+key,0); boolean twice=now>last&&now-last<700;
    Widget.prefs(this).edit().putLong("tap"+key,twice?0:now).apply();
    if("c".equals(i.getStringExtra("cmd"))) startForegroundService(new Intent(this,Send.class).putExtras(i));
    if(twice) startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    finish();
  }
}
