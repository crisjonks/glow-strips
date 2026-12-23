package com.crisjonks.glow;
import android.app.Activity;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.graphics.Color;
import android.media.*;
import android.os.*;
import android.webkit.*;
import java.util.*;
import org.json.JSONObject;

public class Main extends Activity {
  WebView web; BluetoothAdapter bt; Handler h = new Handler(Looper.getMainLooper());
  Map<String,Strip> strips = new HashMap<String,Strip>();
  volatile boolean listening; String micT="all"; Thread micThread;

  class Strip extends BluetoothGattCallback {
    String addr; BluetoothGatt g; BluetoothGattCharacteristic c; boolean old; long read;
    LinkedHashMap<String,byte[]> q = new LinkedHashMap<String,byte[]>();
    public void onConnectionStateChange(BluetoothGatt gatt,int status,final int s){
      if(s==BluetoothProfile.STATE_CONNECTED) gatt.discoverServices();
      else if(s==BluetoothProfile.STATE_DISCONNECTED){ gatt.close(); Widget.signal(Main.this,addr,0); h.post(new Runnable(){public void run(){ if(strips.get(addr)==Strip.this){strips.remove(addr); js("state",addr,"off");} }}); }
    }
    public void onReadRemoteRssi(BluetoothGatt gatt,int v,int status){ if(status==0){ js("rssi",addr,""+v); Widget.signal(Main.this,addr,v); } }
    public void onServicesDiscovered(BluetoothGatt gatt,int status){
      for(BluetoothGattService s:gatt.getServices()) for(BluetoothGattCharacteristic x:s.getCharacteristics()){
        String u=x.getUuid().toString().substring(4,8);
        if(u.equals("afd1")){c=x;old=false;} else if(u.equals("fff3")&&c==null){c=x;old=true;}
      }
      if(c==null){ js("state",addr,"unsupported"); gatt.disconnect(); return; }
      c.setWriteType((c.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0?1:2);
      js("state",addr,"on");
    }
  }

  // one packet per strip every 60 ms; newer values replace queued ones so sliders never lag
  Runnable pump = new Runnable(){ public void run(){
    for(Strip s:strips.values()) synchronized(s.q){
      if(s.c==null) continue;
      if(s.q.isEmpty()){ if(SystemClock.elapsedRealtime()-s.read>3000){ s.read=SystemClock.elapsedRealtime(); s.g.readRemoteRssi(); } continue; }
      Iterator<Map.Entry<String,byte[]>> it=s.q.entrySet().iterator();
      s.c.setValue(it.next().getValue());
      if(s.g.writeCharacteristic(s.c)) it.remove();
    }
    h.postDelayed(this,60);
  }};

  static byte[] b(int... v){ byte[] o=new byte[v.length]; for(int i=0;i<v.length;i++)o[i]=(byte)v[i]; return o; }
  List<Strip> targets(String t){ List<Strip> l=new ArrayList<Strip>(); for(Strip s:strips.values()) if(t.equals("all")||t.equals(s.addr)) l.add(s); return l; }
  void put(Strip s,String k,byte[] p){ synchronized(s.q){ s.q.remove(k); s.q.put(k,p); } }
  void rgb(String t,int r,int g,int bl,int br){ for(Strip s:targets(t)){
    if(s.old){ put(s,"c",b(0x7E,7,5,3,r,g,bl,0,0xEF)); put(s,"br",b(0x7E,4,1,br,255,255,255,0,0xEF)); }
    else put(s,"c",b(0x5A,0,1,r,g,bl,0,br,0,0xA5));
  }}

  void js(final String fn,final String a,final String v){ h.post(new Runnable(){public void run(){
    web.evaluateJavascript(fn+"("+JSONObject.quote(a)+","+JSONObject.quote(v)+")",null); }}); }

  boolean showAll, scanning;
  Runnable stopScan = new Runnable(){public void run(){ if(!scanning) return; scanning=false; try{bt.getBluetoothLeScanner().stopScan(scanCb);}catch(Exception e){} js("scanState","done",""); }};

  ScanCallback scanCb = new ScanCallback(){ public void onScanResult(int type,ScanResult r){
    String n=r.getScanRecord()==null?null:r.getScanRecord().getDeviceName();
    if(n!=null&&(showAll||n.startsWith("KS")||n.toLowerCase().contains("keepsmile"))) { js("found",r.getDevice().getAddress(),n); js("rssi",r.getDevice().getAddress(),""+r.getRssi()); }
  }};

  Map<String,Runnable> timers=new HashMap<String,Runnable>();
  void off(String t){ stopFor(t); for(Strip s:targets(t)) Widget.state(this,s.addr,false); for(Strip s:targets(t)){ synchronized(s.q){s.q.clear();} put(s,"p",s.old?b(0x7E,4,4,0x10,1,0,255,0,0xEF):b(0x5B,0x0F,0,0xB5)); } }
  void idle(){ if(timers.isEmpty()) stopService(new android.content.Intent(this,Keep.class)); }

  String hex(String n){ return String.format("#%06X",0xFFFFFF&getColor(getResources().getIdentifier("system_"+n,"color","android"))); }
  String mix(int a,int b,float f){ return String.format("#%02X%02X%02X",(int)(Color.red(a)*(1-f)+Color.red(b)*f),(int)(Color.green(a)*(1-f)+Color.green(b)*f),(int)(Color.blue(a)*(1-f)+Color.blue(b)*f)); }

  int navDp;
  class Bridge {
    // Material You: hand the wallpaper palette to the page
    @JavascriptInterface public String theme(){
      String[][] m={{"p","accent1_200"},{"op","accent1_800"},{"pc","accent1_700"},{"opc","accent1_100"},{"sc","accent2_700"},{"osc","accent2_100"},{"bg","neutral1_900"},{"on","neutral1_100"},{"onv","neutral2_200"},{"ol","neutral2_400"}};
      StringBuilder o=new StringBuilder("{\"nb\":\""+navDp+"px\",");
      for(String[] x:m) o.append('"').append(x[0]).append("\":\"").append(hex(x[1])).append("\",");
      int bg=Color.parseColor(hex("neutral1_900")), tint=Color.parseColor(hex("accent1_200"));
      return o.append("\"s1\":\"").append(mix(bg,tint,.06f)).append("\",\"s2\":\"").append(mix(bg,tint,.1f)).append("\",\"s3\":\"").append(mix(bg,tint,.16f)).append("\"}").toString();
    }
    @JavascriptInterface public void sync(String strips,String favs,int br){ Widget.prefs(Main.this).edit().putString("strips",strips).putString("favs",favs).putInt("br",br).apply(); Widget.all(Main.this); }
    @JavascriptInterface public String states(){ JSONObject o=new JSONObject();
      for(Map.Entry<String,?> e:Widget.prefs(Main.this).getAll().entrySet()) if(e.getKey().startsWith("on")) try{ o.put(e.getKey().substring(2),e.getValue()); }catch(Exception x){}
      return o.toString(); }
    @JavascriptInterface public void ready(){ h.post(new Runnable(){public void run(){ if(granted("BLUETOOTH_CONNECT")) js("scanState","granted",""); }});}
    @JavascriptInterface public void timer(final String t,final int min){ h.post(new Runnable(){public void run(){
      Runnable prev=timers.remove(t); if(prev!=null) h.removeCallbacks(prev);
      if(min<=0){ idle(); return; }
      if(!granted("BLUETOOTH_CONNECT")){ ask(); return; }
      if(!granted("POST_NOTIFICATIONS")) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},3);
      Runnable r=new Runnable(){public void run(){ int n=targets(t).size(); off(t);
        for(String a:Widget.prefs(Main.this).getString("strips","{}").split("\"")) if(a.matches("([0-9A-F]{2}:){5}[0-9A-F]{2}")&&(t.equals("all")||t.equals(a))&&(!strips.containsKey(a)||strips.get(a).c==null)){
          startForegroundService(new android.content.Intent(Main.this,Send.class).putExtra("a",a).putExtra("cmd","off")); n++; } timers.remove(t); js("timerDone",t,n>0?"ok":"none");
        h.postDelayed(new Runnable(){public void run(){ idle(); }},2000); }};
      timers.put(t,r); h.postDelayed(r,min*60000L); startForegroundService(new android.content.Intent(Main.this,Keep.class));
    }});}
    @JavascriptInterface public void scan(final boolean all){ h.post(new Runnable(){public void run(){
      if(!granted("BLUETOOTH_SCAN")||!granted("BLUETOOTH_CONNECT")){ js("scanState","denied",""); ask(); return; }
      if(bt==null||!bt.isEnabled()||bt.getBluetoothLeScanner()==null){ js("scanState","btoff",""); return; }
      h.removeCallbacks(stopScan); stopScan.run(); showAll=all; scanning=true; js("scanState","scanning","");
      bt.getBluetoothLeScanner().startScan(null,new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scanCb);
      h.postDelayed(stopScan,12000);
    }});}
    @JavascriptInterface public void settings(){ startActivity(new android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)); }
    @JavascriptInterface public void connect(final String a){ h.post(new Runnable(){public void run(){
      if(strips.containsKey(a)||bt==null) return; stopScan.run();
      try{ Strip s=new Strip(); s.addr=a; strips.put(a,s);
        s.g=bt.getRemoteDevice(a).connectGatt(Main.this,false,s,BluetoothDevice.TRANSPORT_LE);
      }catch(Exception e){ strips.remove(a); js("state",a,"off"); }
    }});}
    @JavascriptInterface public void disconnect(final String a){ h.post(new Runnable(){public void run(){
      Strip s=strips.remove(a); if(s!=null&&s.g!=null){s.g.disconnect(); s.g.close();} js("state",a,"off"); }});}
    @JavascriptInterface public void power(final String t,final boolean on){ h.post(new Runnable(){public void run(){
      if(!on) stopFor(t);
      for(Strip s:targets(t)) Widget.state(Main.this,s.addr,on);
      for(Strip s:targets(t)){ synchronized(s.q){s.q.clear();}
        put(s,"p",s.old?b(0x7E,4,4,on?0xF0:0x10,1,on?1:0,255,0,0xEF):b(0x5B,on?0xF0:0x0F,0,0xB5)); }
    }});}
    @JavascriptInterface public void color(final String t,final int r,final int g,final int bl,final int br){ h.post(new Runnable(){public void run(){ stopFor(t); rgb(t,r,g,bl,br); for(Strip s:targets(t)) Widget.select(Main.this,s.addr,Color.rgb(r,g,bl)); }});}
    @JavascriptInterface public void scene(final String t,final int i,final int speed,final int br){ h.post(new Runnable(){public void run(){ for(Strip s:targets(t)) Widget.select(Main.this,s.addr,0); stopFor(t);
      for(Strip s:targets(t)){
        if(s.old){ put(s,"c",b(0x7E,5,3,128+(i%6),3,255,255,0,0xEF)); put(s,"sp",b(0x7E,4,2,speed,255,255,255,0,0xEF)); }
        else put(s,"c",b(0x5C,0,128+i,speed,br,0,0xC5));
      }
    }});}
    @JavascriptInterface public void rhythm(final String t,final int type,final int speed){ h.post(new Runnable(){public void run(){ for(Strip s:targets(t)) Widget.select(Main.this,s.addr,0); stopFor(t);
      for(Strip s:targets(t)) put(s,"c",s.old?b(0x7E,10,type-1,8-speed,0xA5):b(0x5A,10,0xF0,type,speed,1,0xA5));
    }});}
    @JavascriptInterface public void mic(final String t,final int mode,final int sens){ h.post(new Runnable(){public void run(){ for(Strip s:targets(t)) Widget.select(Main.this,s.addr,0);
      stopMic(); if(mode>0) startMic(t,mode,sens); }});}
  }

  void stopFor(String t){ if(t.equals("all")||micT.equals("all")||t.equals(micT)) stopMic(); }
  void stopMic(){ listening=false; micThread=null; }
  void startMic(final String t,final int mode,final int sens){
    if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0){ requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},2); return; }
    listening=true; micT=t;
    micThread=new Thread(){ public void run(){
      int n=Math.max(AudioRecord.getMinBufferSize(44100,16,2),7056);
      AudioRecord rec=new AudioRecord(MediaRecorder.AudioSource.MIC,44100,16,2,n);
      short[] buf=new short[3528]; float hue=0,avg=0,peak=1000;
      try{ rec.startRecording();
        while(listening&&micThread==this){
          int got=rec.read(buf,0,buf.length); if(got<=0) break;
          double sum=0; for(int i=0;i<got;i++) sum+=(double)buf[i]*buf[i];
          float v=(float)Math.sqrt(sum/got);
          peak=Math.max(v,Math.max(1000,peak*0.98f));
          float level=Math.min(1,v/peak*(sens/50f));
          boolean beat=v>avg*1.35f&&v>300; avg=avg*0.9f+v*0.1f;
          if(mode==1&&beat) hue=(hue+67)%360;
          if(mode==2) hue=(hue+2+level*20)%360;
          if(mode==3) hue=240-240*level;
          final int c=Color.HSVToColor(new float[]{hue,1,1}), br=(int)(5+95*level*level);
          h.post(new Runnable(){public void run(){ if(listening) rgb(t,Color.red(c),Color.green(c),Color.blue(c),br); }});
        }
      }catch(Exception e){ js("note","Mic is unavailable.",""); }
      rec.release();
    }};
    micThread.start();
  }

  boolean granted(String p){ return checkSelfPermission("android.permission."+p)==0; }
  void ask(){ requestPermissions(new String[]{"android.permission.BLUETOOTH_SCAN","android.permission.BLUETOOTH_CONNECT"},1); }
  public void onRequestPermissionsResult(int code,String[] p,int[] r){
    if(code==1) js("scanState",granted("BLUETOOTH_SCAN")&&granted("BLUETOOTH_CONNECT")?"ready":"denied","");
    else if(code==2) js("note",granted("RECORD_AUDIO")?"Mic allowed. Tap the rhythm again.":"Phone rhythm needs the microphone permission.","");
  }
  protected void onCreate(Bundle x){ super.onCreate(x);
    bt=BluetoothAdapter.getDefaultAdapter();
    web=new WebView(this); web.getSettings().setJavaScriptEnabled(true); web.getSettings().setDomStorageEnabled(true);
    web.addJavascriptInterface(new Bridge(),"A"); web.loadUrl("file:///android_asset/ui.html"); setContentView(web);
    web.setBackgroundColor(Color.parseColor(mix(Color.parseColor(hex("neutral1_900")),Color.BLACK,.3f)));
    android.widget.FrameLayout root=(android.widget.FrameLayout)findViewById(android.R.id.content); root.setBackgroundColor(Color.parseColor(mix(Color.parseColor(hex("neutral1_900")),Color.BLACK,.3f)));
    root.setOnApplyWindowInsetsListener(new android.view.View.OnApplyWindowInsetsListener(){ public android.view.WindowInsets onApplyWindowInsets(android.view.View v,android.view.WindowInsets i){
      android.graphics.Insets s=i.getInsets(android.view.WindowInsets.Type.systemBars()), ime=i.getInsets(android.view.WindowInsets.Type.ime());
      v.setPadding(s.left,s.top,s.right,ime.bottom);
      navDp=ime.bottom>0?0:Math.round(s.bottom/getResources().getDisplayMetrics().density);
      web.evaluateJavascript("document.documentElement.style.setProperty('--nb','"+navDp+"px')",null); return i; }}); h.post(pump);
  }
  public void onBackPressed(){ web.evaluateJavascript("window.goBack&&goBack()",new ValueCallback<String>(){ public void onReceiveValue(String v){
    if("true".equals(v)) return; if(timers.isEmpty()) finish(); else moveTaskToBack(true); }}); }
  protected void onResume(){ super.onResume(); if(web!=null) web.evaluateJavascript("window.resume&&resume()",null); }
  protected void onPause(){ super.onPause(); if(listening){ stopMic(); js("note","Phone rhythm stopped because you left the app.",""); } }
  protected void onDestroy(){ super.onDestroy(); h.removeCallbacksAndMessages(null); stopMic(); timers.clear(); idle(); for(Strip s:strips.values()) if(s.g!=null) s.g.close(); }
}
