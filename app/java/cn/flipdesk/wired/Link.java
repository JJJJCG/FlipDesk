package cn.flipdesk.wired;

import android.content.*;
import android.os.*;
import android.content.pm.PackageManager;
import rikka.shizuku.Shizuku;

final class Link {
    private Link(){}
    static volatile IDesk service;
    static volatile long pending;
    static volatile String error="";
    static final IBinder owner=new Binder();
    static final int REQUEST=94;
    static final ServiceConnection remote=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName n,IBinder b){
            service=IDesk.Stub.asInterface(b);
            pending=0;
            error=service==null?"连接失败，请重试。":"";
        }
        @Override public void onServiceDisconnected(ComponentName n){disconnected();}
    };
    static boolean online(){
        try{return Shizuku.pingBinder();}catch(Throwable e){return false;}
    }
    static boolean permitted(){
        try{return online()&&Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED;}
        catch(Throwable e){return false;}
    }
    static void disconnected(){service=null;pending=0;}
    static void bind(Context c){
        if(pending!=0||service!=null||!permitted())return;
        try{
            pending=SystemClock.elapsedRealtime();
            Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(
                new ComponentName(c.getApplicationContext(),DeskService.class))
                .daemon(false).processNameSuffix("display").debuggable(false).version(4);
            Shizuku.bindUserService(args,remote);
        }catch(Throwable e){pending=0;error=e.getClass().getSimpleName();}
    }
    static void request(){Shizuku.requestPermission(REQUEST);}
    static String info(){
        try{
            IDesk desk=service;
            if(desk!=null)return desk.status();
        }catch(Throwable e){disconnected();}
        return "";
    }
}
