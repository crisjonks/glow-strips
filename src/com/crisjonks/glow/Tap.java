package com.crisjonks.glow;
import android.app.Activity;
import android.content.Intent;
import android.os.*;
// invisible: runs a widget tap, and a third quick tap opens the app
public class Tap extends Activity {
  protected void onCreate(Bundle b){ super.onCreate(b);
    Intent i=getIntent(); String key=i.getStringExtra("a"); long now=SystemClock.elapsedRealtime();
    // three taps, each within 600 ms of the one before
    long last=Widget.prefs(this).getLong("tap"+key,0); int count=Widget.prefs(this).getInt("taps"+key,0);
    count=(now>last&&now-last<600)?count+1:1;
    Widget.prefs(this).edit().putLong("tap"+key,now).putInt("taps"+key,count>=3?0:count).apply();
    if("c".equals(i.getStringExtra("cmd"))){ Widget.select(this,key,i.getIntExtra("col",0)); startForegroundService(new Intent(this,Send.class).putExtras(i)); }
    if(count>=3) startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    finish();
  }
}
