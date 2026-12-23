package com.crisjonks.glow;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.widget.RemoteViews;
import org.json.*;

public class Widget extends AppWidgetProvider {
  static SharedPreferences prefs(Context c){ return c.getSharedPreferences("w",0); }
  static int id(Context c,String type,String n){ return c.getResources().getIdentifier(n,type,c.getPackageName()); }
  static void draw(Context c,int w){
    SharedPreferences p=prefs(c); String addr=p.getString("a"+w,null); if(addr==null) return;
    RemoteViews v=new RemoteViews(c.getPackageName(),id(c,"layout","widget"));
    try{
      JSONObject s=new JSONObject(p.getString("strips","{}")).optJSONObject(addr);
      v.setTextViewText(id(c,"id","name"),s==null?"Strip removed":s.optString("n","Strip"));
      v.setOnClickPendingIntent(id(c,"id","on"),send(c,addr,"on",0));
      v.setOnClickPendingIntent(id(c,"id","off"),send(c,addr,"off",0));
      JSONArray f=new JSONArray(p.getString("favs","[]"));
      if(f.length()==0) f=new JSONArray("['#ff2d55','#ff9a3c','#00e5ff','#8b00ff','#ffffff']");
      for(int i=0;i<5;i++){ int view=id(c,"id","c"+i);
        v.setViewVisibility(view,i<f.length()?0:4); if(i>=f.length()) continue;
        // newest favourites first
        int col=Color.parseColor(f.getString(f.length()-1-i));
        v.setInt(view,"setColorFilter",col); v.setOnClickPendingIntent(view,send(c,addr,"c",col));
      }
    }catch(JSONException e){}
    AppWidgetManager.getInstance(c).updateAppWidget(w,v);
  }
  static PendingIntent send(Context c,String addr,String cmd,int col){
    Intent i=new Intent(c,Send.class).setData(Uri.parse("glow://"+addr+"/"+cmd+"/"+col)).putExtra("a",addr).putExtra("cmd",cmd).putExtra("col",col);
    return PendingIntent.getForegroundService(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  }
  static void all(Context c){ for(int w:AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,Widget.class))) draw(c,w); }
  public void onUpdate(Context c,AppWidgetManager m,int[] ids){ for(int w:ids) draw(c,w); }
  public void onDeleted(Context c,int[] ids){ for(int w:ids) prefs(c).edit().remove("a"+w).apply(); }
}
