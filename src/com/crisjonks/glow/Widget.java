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
  static void state(Context c,String addr,boolean on){ prefs(c).edit().putBoolean("on"+addr,on).apply(); all(c); }
  // drawn as a picture because home screens ignore app fonts
  static android.graphics.Bitmap label(Context c,String text,int dp){
    float d=c.getResources().getDisplayMetrics().density;
    android.text.TextPaint t=new android.text.TextPaint(1); t.setTypeface(c.getResources().getFont(id(c,"font","gsb"))); t.setTextSize(18*d); t.setColor(c.getColor(android.R.color.system_neutral1_100));
    int max=Math.max(1,(int)(dp*d));
    String s=android.text.TextUtils.ellipsize(text,t,max,android.text.TextUtils.TruncateAt.END).toString();
    android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(max,(int)(28*d),android.graphics.Bitmap.Config.ARGB_8888);
    new android.graphics.Canvas(b).drawText(s,0,20*d,t); return b;
  }
  static void draw(Context c,int w){
    SharedPreferences p=prefs(c); String addr=p.getString("a"+w,null); if(addr==null) return;
    RemoteViews v=new RemoteViews(c.getPackageName(),id(c,"layout","widget"));
    try{
      JSONObject s=new JSONObject(p.getString("strips","{}")).optJSONObject(addr);
      int ic=id(c,"drawable","i_"+(s==null?"":s.optString("i")).replace('-','_'));
      v.setImageViewResource(id(c,"id","icon"),ic!=0?ic:id(c,"drawable","i_lightbulb"));
      boolean on=p.getBoolean("on"+addr,true); int pw=id(c,"id","power");
      v.setInt(pw,"setBackgroundResource",id(c,"drawable",on?"cp":"csc"));
      v.setInt(pw,"setColorFilter",c.getColor(on?android.R.color.system_accent1_800:android.R.color.system_accent2_100));
      v.setContentDescription(pw,on?"Turn off":"Turn on");
      v.setOnClickPendingIntent(pw,send(c,addr,on?"off":"on",0));
      android.os.Bundle o=AppWidgetManager.getInstance(c).getAppWidgetOptions(w);
      int wd=o.getInt("appWidgetMinWidth",300), ht=o.getInt("appWidgetMaxHeight",120);
      v.setViewVisibility(id(c,"id","icon"),wd<220?8:0);
      v.setImageViewBitmap(id(c,"id","name"),label(c,s==null?"Strip removed":s.optString("n","Strip"),wd-(wd<220?92:140)));
      int cols=wd>=560?12:Math.max(4,Math.min(6,(wd-32)/50)), rows=ht<100?0:Math.max(1,Math.min(3,(ht-72)/50));
      JSONArray f=new JSONArray(p.getString("favs","[]"));
      // saved favourites first, then defaults for any space left
      java.util.LinkedHashSet<String> cs=new java.util.LinkedHashSet<String>();
      for(int i=0;i<f.length();i++) cs.add(f.getString(i).toLowerCase());
      for(String x:"#ff2d55 #ff9a3c #00e5ff #8b00ff #ffffff #00ff3c #0033ff #ffe000 #ff00c8 #ff0000 #00ff99 #fff1d0".split(" ")) cs.add(x);
      java.util.List<String> list=new java.util.ArrayList<String>(cs);
      int n=Math.min(12,cols*rows), box=id(c,"id","rows");
      v.removeAllViews(box);
      for(int i=0;i<n;i+=cols){
        RemoteViews row=new RemoteViews(c.getPackageName(),id(c,"layout","row"));
        for(int k=i;k<i+cols;k++){
          RemoteViews d=new RemoteViews(c.getPackageName(),id(c,"layout","swatch")); int view=id(c,"id","c");
          if(k<n){ int col=Color.parseColor(list.get(k)); d.setInt(view,"setColorFilter",col); d.setOnClickPendingIntent(view,send(c,addr,"c",col)); }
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
