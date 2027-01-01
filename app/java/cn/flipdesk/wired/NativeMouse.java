package cn.flipdesk.wired;

import android.os.Binder;
import android.os.IBinder;
import android.os.SystemClock;
import android.view.MotionEvent;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** One Android virtual mouse, associated at creation with our own virtual display only. */
final class NativeMouse implements AutoCloseable {
    static final String NAME="FlipDesk Trackpad";
    private static final String NS="android.hardware.input.";
    private final Binder lifetime=new Binder();
    private final Class<?> type=Class.forName(NS+"IVirtualMouse");
    private final Method close=type.getMethod("close");
    private final Event relative=new Event("Relative","setRelativeX","setRelativeY",float.class);
    private final Event wheel=new Event("Scroll","setXAxisMovement","setYAxisMovement",float.class);
    private final Event keys=new Event("Button","setAction","setButtonCode",int.class);
    private Object device;
    private int pressed;
    private float rx,ry;

    private final class Event {
        final Constructor<?> ctor;
        final Method x,y,time,build,send;
        Event(String name,String a,String b,Class<?> value) throws Exception {
            String event=NS+"VirtualMouse"+name+"Event";
            Class<?> builder=Class.forName(event+"$Builder");
            ctor=builder.getConstructor();
            x=builder.getMethod(a,value);
            y=builder.getMethod(b,value);
            time=builder.getMethod("setEventTimeNanos",long.class);
            build=builder.getMethod("build");
            send=type.getMethod("sendMouse"+name+"Event",Class.forName(event));
        }
        void write(Object a,Object b) throws Exception {
            Object builder=ctor.newInstance();
            x.invoke(builder,a);y.invoke(builder,b);
            time.invoke(builder,System.nanoTime());
            if(!Boolean.TRUE.equals(send.invoke(device,build.invoke(builder))))
                throw new IllegalStateException("mouse unavailable");
        }
    }

    NativeMouse(Object mgr,int display) throws Exception {
        if(display<2)throw new IllegalArgumentException("reserved display");
        Class<?> api=Class.forName(NS+"IInputManager");
        Class<?> config=Class.forName(NS+"VirtualMouseConfig");
        Object builder=Class.forName(config.getName()+"$Builder").getConstructor().newInstance();
        FlipBridge.call(builder,"setInputDeviceName",String.class,NAME);
        FlipBridge.call(builder,"setAssociatedDisplayId",int.class,display);
        Object cfg=FlipBridge.call(builder,"build");
        boolean attached=false;
        try{
            device=api.getMethod("createVirtualMouse",IBinder.class,config).invoke(mgr,lifetime,cfg);
            if(device==null)throw new IllegalStateException("missing mouse");
            int inputId=(Integer)type.getMethod("getInputDeviceId").invoke(device);
            Method lookup=api.getMethod("getInputDevice",int.class);
            for(int attempt=0;attempt<6;attempt++){
                Object input=lookup.invoke(mgr,inputId);
                if(input!=null && (Integer)FlipBridge.call(input,"getAssociatedDisplayId")==display){
                    attached=true;return;
                }
                SystemClock.sleep(35);
            }
            throw new IllegalStateException("display association not confirmed");
        }finally{if(!attached)close();}
    }
    void move(float x,float y) throws Exception {
        // Preserve fractional movement even when the kernel rounds relative events.
        rx+=x;ry+=y;
        int dx=Math.round(rx),dy=Math.round(ry);
        if(dx==0&&dy==0)return;
        rx-=dx;ry-=dy;
        relative.write((float)dx,(float)dy);
    }
    void scroll(float x,float y) throws Exception {
        int steps=PointerTuning.scrollSteps(x,y);
        for(int i=0;i<steps;i++)wheel.write(x/steps,y/steps);
    }
    void down(int key) throws Exception {
        if(pressed!=0)return;
        keys.write(MotionEvent.ACTION_BUTTON_PRESS,key);
        pressed=key;
    }
    void up() throws Exception {
        if(pressed==0)return;
        keys.write(MotionEvent.ACTION_BUTTON_RELEASE,pressed);
        pressed=0;
    }
    void click(int key) throws Exception {
        if(pressed!=0)return;
        down(key);up();
    }
    @Override public void close(){
        if(device==null)return;
        try{up();}catch(Exception ignored){}
        try{close.invoke(device);}catch(Exception ignored){}
        device=null;
    }
}
