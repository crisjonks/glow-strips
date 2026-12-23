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
  static int level(int q){ return q==0?0:q>-60?4:q>-70?3:q>-80?2:1; }
  static void signal(Context c,String addr,int q){ int was=prefs(c).getInt("q"+addr,0); if(level(was)==level(q)) return; prefs(c).edit().putInt("q"+addr,q).apply(); all(c); }
  // drawn as a picture because home screens ignore app fonts
  static android.graphics.Bitmap label(Context c,String text,int dp,int q){
    float d=c.getResources().getDisplayMetrics().density;
    android.text.TextPaint t=new android.text.TextPaint(1); t.setTypeface(c.getResources().getFont(id(c,"font","gsb"))); t.setTextSize(18*d); t.setColor(c.getColor(android.R.color.system_neutral1_100));
    int max=Math.max(1,(int)(dp*d)), room=Math.max(1,max-(int)(28*d));
    String s=android.text.TextUtils.ellipsize(text,t,room,android.text.TextUtils.TruncateAt.END).toString();
    android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(max,(int)(28*d),android.graphics.Bitmap.Config.ARGB_8888);
    android.graphics.Canvas cv=new android.graphics.Canvas(b); cv.drawText(s,0,20*d,t);
    // signal bars just after the name, from the last reading
    int level=q==0?0:q>-60?4:q>-70?3:q>-80?2:1; float x=t.measureText(s)+8*d;
    android.graphics.Paint bar=new android.graphics.Paint(1);
    for(int k=0;k<4;k++){ bar.setColor(c.getColor(k<level?android.R.color.system_accent1_200:android.R.color.system_neutral2_700));
      cv.drawRoundRect(x+k*5*d,(20-(k+1)*3.5f)*d,x+(k*5+3)*d,20*d,d,d,bar); }
    return b;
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
      // exact portrait size when the home screen reports it
      java.util.ArrayList<android.util.SizeF> sizes=o.getParcelableArrayList("appWidgetSizes");
      if(sizes!=null&&!sizes.isEmpty()){ android.util.SizeF best=sizes.get(0); for(android.util.SizeF z:sizes) if(z.getHeight()>best.getHeight()) best=z; wd=(int)best.getWidth(); ht=(int)best.getHeight(); }
      v.setViewVisibility(id(c,"id","icon"),wd<220?8:0);
      v.setImageViewBitmap(id(c,"id","name"),label(c,s==null?"Strip removed":s.optString("n","Strip"),wd-(wd<220?92:140),p.getInt("q"+addr,0)));
      // small widgets drop the header and put power in the first circle, so everything gets bigger
      boolean small=ht<110||wd<180;
      // pick a comfortable circle size for this area, then fit the grid to it
      float aw=wd-(small?12:32), ah=ht-(small?12:80);
      double size=small?68:Math.max(48,Math.min(64,Math.sqrt(aw*ah/10)));
      int cols=Math.max(1,Math.min(8,Math.min((int)Math.round(aw/size),(int)(aw/40))));
      int rows=Math.max(1,Math.min(5,Math.min((int)Math.round(ah/size),(int)(ah/40))));
      if(cols*rows<2){ if(wd>=ht) cols=2; else rows=2; }
      int root=id(c,"id","root"), pad=(int)((small?6:16)*c.getResources().getDisplayMetrics().density), extra=small?1:0;
      v.setViewPadding(root,pad,pad,pad,pad); v.setViewVisibility(id(c,"id","head"),small?8:0);
      v.setOnClickPendingIntent(root,tap(c,addr,"bg",0));
      JSONArray f=new JSONArray(p.getString("favs","[]"));
      // saved favourites first, then defaults for any space left
      java.util.LinkedHashSet<String> cs=new java.util.LinkedHashSet<String>();
      for(int i=0;i<f.length();i++) cs.add(f.getString(i).toLowerCase());
      for(String x:"#ff2d55 #ff9a3c #00e5ff #8b00ff #ffffff #00ff3c #0033ff #ffe000 #ff00c8 #ff0000 #00ff99 #fff1d0 #ff3b00 #aaff00 #00ffd5 #0099ff #3b00ff #d000ff #ff0080 #ff6b8a #cfe4ff #ffd29a #ff6a1a #ffb000".split(" ")) cs.add(x);
      java.util.List<String> list=new java.util.ArrayList<String>(cs);
      int n=Math.min(24+extra,cols*rows), box=id(c,"id","rows");
      v.removeAllViews(box);
      for(int i=0;i<n;i+=cols){
        RemoteViews row=new RemoteViews(c.getPackageName(),id(c,"layout","row"));
        for(int k=i;k<i+cols;k++){
          RemoteViews d=new RemoteViews(c.getPackageName(),id(c,"layout","swatch")); int view=id(c,"id","c");
          if(small&&k==0){ d.setImageViewBitmap(view,powerDot(c,on)); d.setContentDescription(view,on?"Turn off":"Turn on"); d.setOnClickPendingIntent(view,send(c,addr,on?"off":"on",0)); }
          else if(k<n&&k-extra<list.size()){ int col=Color.parseColor(list.get(k-extra)); d.setImageViewBitmap(view,swatch(col,p.getInt("sel"+addr,0)==col)); d.setOnClickPendingIntent(view,tap(c,addr,"c",col)); }
          else d.setViewVisibility(view,4);
          row.addView(id(c,"id","row"),d);
        }
        v.addView(box,row);
      }
    }catch(JSONException e){}
    AppWidgetManager.getInstance(c).updateAppWidget(w,v);
  }
  static PendingIntent tap(Context c,String addr,String cmd,int col){
    Intent i=new Intent(c,Tap.class).setData(Uri.parse("glowtap://"+addr+"/"+cmd+"/"+col)).putExtra("a",addr).putExtra("cmd",cmd).putExtra("col",col);
    return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  }
  static android.graphics.Bitmap powerDot(Context c,boolean on){
    int s=(int)(96*c.getResources().getDisplayMetrics().density);
    android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(s,s,android.graphics.Bitmap.Config.ARGB_8888);
    android.graphics.Canvas cv=new android.graphics.Canvas(b); android.graphics.Paint pt=new android.graphics.Paint(1);
    pt.setColor(c.getColor(on?android.R.color.system_accent1_200:android.R.color.system_accent2_700)); cv.drawCircle(s/2f,s/2f,s/2f,pt);
    android.graphics.drawable.Drawable d=c.getDrawable(id(c,"drawable","i_power")).mutate();
    d.setTint(c.getColor(on?android.R.color.system_accent1_800:android.R.color.system_accent2_100)); d.setBounds(s/4,s/4,s*3/4,s*3/4); d.draw(cv);
    return b;
  }
  // the chosen colour gets a white ring, with a dark gap so it shows on white too
  static android.graphics.Bitmap swatch(int col,boolean chosen){
    android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(80,80,android.graphics.Bitmap.Config.ARGB_8888);
    android.graphics.Canvas cv=new android.graphics.Canvas(b); android.graphics.Paint pt=new android.graphics.Paint(1);
    if(chosen){ pt.setColor(Color.WHITE); cv.drawCircle(40,40,40,pt); pt.setColor(0xFF111111); cv.drawCircle(40,40,34,pt); }
    pt.setColor(col); cv.drawCircle(40,40,chosen?30:40,pt); return b;
  }
  static void select(Context c,String addr,int col){ if(prefs(c).getInt("sel"+addr,0)==col) return; prefs(c).edit().putInt("sel"+addr,col).apply(); all(c); }
  static PendingIntent send(Context c,String addr,String cmd,int col){
    Intent i=new Intent(c,Send.class).setData(Uri.parse("glow://"+addr+"/"+cmd+"/"+col)).putExtra("a",addr).putExtra("cmd",cmd).putExtra("col",col);
    return PendingIntent.getForegroundService(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  }
  static void all(Context c){ for(int w:AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,Widget.class))) draw(c,w); }
  public void onUpdate(Context c,AppWidgetManager m,int[] ids){ for(int w:ids) draw(c,w); }
  public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int w,android.os.Bundle o){ draw(c,w); }
  public void onDeleted(Context c,int[] ids){ for(int w:ids) prefs(c).edit().remove("a"+w).apply(); }
}
