package cn.flipdesk.wired;

import android.os.IBinder;
import android.os.RemoteException;
import android.os.SystemClock;
import java.util.concurrent.atomic.AtomicBoolean;

/** Shizuku creates this object in its own user service. Only fixed display operations. */
public final class DeskService extends IDesk.Stub {
    private final StringBuilder history = new StringBuilder();
    private AtomicBoolean cancel = new AtomicBoolean();
    private volatile Thread worker;
    private volatile FlipBridge current;
    private volatile int client=-1;
    private int kind;
    private long started;
    private boolean exiting;

    public DeskService() {}

    private synchronized void event(String line) {
        if (history.length() < 3800) history.append(line.replace('\n',' ')).append('\n');
    }

    @Override public synchronized String status() {
        return (worker == null ? "0" : "1")+" "+kind+" "+started+"\n"+history.toString();
    }

    @Override public synchronized boolean start(int mode, int preset, int zoom, IBinder owner) throws RemoteException {
        if (owner == null || worker != null || exiting || mode < 1 || mode > 3 || !RenderSize.valid(preset)) return false;
        AtomicBoolean token = new AtomicBoolean();
        IBinder.DeathRecipient onDeath = () -> token.set(true);
        owner.linkToDeath(onDeath, 0);
        client=android.os.Binder.getCallingUid();
        cancel=token;
        kind=mode;
        started=SystemClock.elapsedRealtime();
        history.setLength(0);
        event("START mode="+mode+" uid="+android.os.Process.myUid()+" PRESET="+preset);
        worker = new Thread(() -> {
            FlipBridge bridge=null;
            try {
                bridge=new FlipBridge(token,this::event);
                current=bridge;
                if (!token.get()) bridge.run(mode==3?"probe":mode==2?"mouse":"wired",preset,zoom);
            } catch (Throwable t) {
                Throwable err=FlipBridge.cause(t);
                String msg=String.valueOf(err.getMessage());
                if (msg.length()>140) msg=msg.substring(0,140);
                event("ERROR "+err.getClass().getSimpleName()+" "+msg);
            } finally {
                current=null;
                try { if(bridge!=null)bridge.close(); }
                catch(Throwable e){event("RELEASE_WARNING");}
                try { owner.unlinkToDeath(onDeath,0); } catch(Throwable ignored){}
                synchronized(DeskService.this) { worker=null; }
            }
        },"Fold-display");
        worker.start();
        return true;
    }

    @Override public int control(int desktop,int op,float x,float y,int code,String text){
        int caller=android.os.Binder.getCallingUid();
        FlipBridge session=current;
        if(caller!=client || session==null || cancel.get())return 0;
        long identity=android.os.Binder.clearCallingIdentity();
        try{return session.control(desktop,op,x,y,code,text,caller);}
        catch(Throwable ignored){return -1;}
        finally{android.os.Binder.restoreCallingIdentity(identity);}
    }

    @Override public synchronized void stopDesk() {
        if(worker!=null) { cancel.set(true); event("STOP_REQUESTED"); }
    }

    @Override public void destroy() {
        Thread t;
        synchronized(this) { exiting=true; cancel.set(true); t=worker; }
        new Thread(() -> {
            if (t != null) try { t.join(4000); } catch(InterruptedException ignored){}
            System.exit(0);
        },"Fold-release").start();
    }
}
