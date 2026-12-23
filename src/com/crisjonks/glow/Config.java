package com.crisjonks.glow;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import java.util.*;
import org.json.JSONObject;

public class Config extends Activity {
  protected void onCreate(Bundle b){ super.onCreate(b);
    final int w=getIntent().getIntExtra("appWidgetId",0);
    final Intent result=new Intent().putExtra("appWidgetId",w);
    setResult(RESULT_CANCELED,result);
    final List<String> addrs=new ArrayList<String>(), names=new ArrayList<String>();
    try{ JSONObject d=new JSONObject(Widget.prefs(this).getString("strips","{}"));
      for(Iterator<String> it=d.keys();it.hasNext();){ String a=it.next(); addrs.add(a); names.add(d.getJSONObject(a).optString("n","Strip")); }
    }catch(Exception e){}
    AlertDialog.Builder q=new AlertDialog.Builder(this,android.R.style.Theme_DeviceDefault_Dialog_Alert)
      .setOnDismissListener(new DialogInterface.OnDismissListener(){ public void onDismiss(DialogInterface d){ finish(); }});
    if(addrs.isEmpty()) q.setTitle("No strips yet").setMessage("Open Glow Strips, add a strip, then add the widget again.").setPositiveButton("OK",null);
    else q.setTitle("Strip for this widget").setItems(names.toArray(new String[0]),new DialogInterface.OnClickListener(){ public void onClick(DialogInterface d,int i){
      Widget.prefs(Config.this).edit().putString("a"+w,addrs.get(i)).commit(); Widget.draw(Config.this,w); setResult(RESULT_OK,result); }});
    q.show();
  }
}
