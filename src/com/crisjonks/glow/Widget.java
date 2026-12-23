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
      int ic=id(c,"drawable","i_"+(s==null?"":s.optString("i")).replace('-','_'));
      v.setImageViewResource(id(c,"id","icon"),ic!=0?ic:id(c,"drawable","i_lightbulb"));
      v.setOnClickPendingIntent(id(c,"id","on"),send(c,addr,"on",0));
      v.setOnClickPendingIntent(id(c,"id","off"),send(c,addr,"off",0));
      android.os.Bundle o=AppWidgetManager.getInstance(c).getAppWidgetOptions(w);
      int wd=o.getInt("appWidgetMinWidth",300), ht=o.getInt("appWidgetMaxHeight",120);
      v.setViewVisibility(id(c,"id","icon"),wd<220?8:0);
      int cols=wd>=560?12:Math.max(4,Math.min(6,(wd-20)/50)), rows=ht<100?0:Math.max(1,Math.min(3,(ht-60)/50));
      JSONArray f=new JSONArray(p.getString("favs","[]"));
      if(f.length()==0) f=new JSONArray("['#ff2d55','#ff9a3c','#00e5ff','#8b00ff','#ffffff']");
      int n=Math.min(Math.min(12,f.length()),cols*rows), box=id(c,"id","rows");
      v.removeAllViews(box);
      for(int i=0;i<n;i+=cols){
        RemoteViews row=new RemoteViews(c.getPackageName(),id(c,"layout","row"));
        for(int k=i;k<i+cols;k++){
          RemoteViews d=new RemoteViews(c.getPackageName(),id(c,"layout","swatch")); int view=id(c,"id","c");
          if(k<n){ int col=Color.parseColor(f.getString(k)); d.setInt(view,"setColorFilter",col); d.setOnClickPendingIntent(view,send(c,addr,"c",col)); }
          else d.setViewVisibility(view,4);
          row.addView(id(c,"id","row"),d);
        }
        v.addView(box,row);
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
  public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int w,android.os.Bundle o){ draw(c,w); }
  public void onDeleted(Context c,int[] ids){ for(int w:ids) prefs(c).edit().remove("a"+w).apply(); }
}
