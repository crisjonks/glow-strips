package com.crisjonks.glow;
import android.app.*;
import android.bluetooth.*;
import android.content.Intent;
import android.os.*;
import android.widget.Toast;
import java.util.*;

// widget taps: connect, write, disconnect
public class Send extends Service {
  Handler h=new Handler(Looper.getMainLooper()); int busy;
  public IBinder onBind(Intent i){ return null; }
  public int onStartCommand(Intent i,int flags,int startId){
    try{
      getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("w","Widget",NotificationManager.IMPORTANCE_LOW));
      startForeground(2,new Notification.Builder(this,"w").setSmallIcon(Widget.id(this,"drawable","note")).setContentTitle("Sending to your strip").build(),16);
      busy++; new Job(i.getStringExtra("a"),i.getStringExtra("cmd"),i.getIntExtra("col",0));
    }catch(Exception e){ Toast.makeText(this,"Open Glow Strips and allow Nearby devices.",1).show(); stopSelf(); }
    return START_NOT_STICKY;
  }
  class Job extends BluetoothGattCallback implements Runnable {
    String addr,cmd; int col; boolean again=true; BluetoothGatt g; BluetoothGattCharacteristic c; boolean old,done,ok; LinkedList<byte[]> q=new LinkedList<byte[]>();
    Job(String a,String cmd,int col){ addr=a; this.cmd=cmd; this.col=col;
      g=BluetoothAdapter.getDefaultAdapter().getRemoteDevice(a).connectGatt(Send.this,false,this,BluetoothDevice.TRANSPORT_LE);
      h.postDelayed(this,10000);
    }
    public void run(){ if(done) return; done=true; h.removeCallbacks(this); g.disconnect(); g.close();
      if(ok) Widget.state(Send.this,g.getDevice().getAddress(),!cmd.equals("off"));
      if(!ok&&again){ final Job old_=this; h.postDelayed(new Runnable(){public void run(){ new Job(old_.addr,old_.cmd,old_.col).again=false; }},600); return; }
      if(!ok) Toast.makeText(Send.this,"Couldn’t reach the strip.",0).show();
      if(--busy==0) stopSelf(); }
    void finish(){ h.postDelayed(this,300); }
    public void onConnectionStateChange(BluetoothGatt gatt,int status,int s){
      if(s==BluetoothProfile.STATE_CONNECTED){ gatt.readRemoteRssi(); h.postDelayed(new Runnable(){public void run(){ if(!done) g.discoverServices(); }},250); } else if(s==BluetoothProfile.STATE_DISCONNECTED) h.post(this);
    }
    public void onReadRemoteRssi(BluetoothGatt gatt,int v,int status){ if(status==0) Widget.signal(Send.this,gatt.getDevice().getAddress(),v); }
    public void onServicesDiscovered(BluetoothGatt gatt,int status){
      for(BluetoothGattService s:gatt.getServices()) for(BluetoothGattCharacteristic x:s.getCharacteristics()){
        String u=x.getUuid().toString().substring(4,8);
        if(u.equals("afd1")){c=x;old=false;} else if(u.equals("fff3")&&c==null){c=x;old=true;}
      }
      if(c==null){ h.post(this); return; }
      c.setWriteType((c.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0?1:2);
      boolean on=!cmd.equals("off");
      q.add(old?Main.b(0x7E,4,4,on?0xF0:0x10,1,on?1:0,255,0,0xEF):Main.b(0x5B,on?0xF0:0x0F,0,0xB5));
      if(cmd.equals("c")){ int r=(col>>16)&255,gr=(col>>8)&255,bl=col&255, br=Widget.prefs(Send.this).getInt("br",80);
        if(old){ q.add(Main.b(0x7E,7,5,3,r,gr,bl,0,0xEF)); q.add(Main.b(0x7E,4,1,br,255,255,255,0,0xEF)); }
        else q.add(Main.b(0x5A,0,1,r,gr,bl,0,br,0,0xA5));
      }
      next();
    }
    void next(){ h.postDelayed(new Runnable(){public void run(){ if(done) return;
      if(q.isEmpty()){ ok=true; finish(); return; }
      c.setValue(q.peek()); if(g.writeCharacteristic(c)) q.poll(); else next(); }},80); }
    public void onCharacteristicWrite(BluetoothGatt gatt,BluetoothGattCharacteristic x,int status){ next(); }
  }
}
