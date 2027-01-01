package cn.flipdesk.wired;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicBoolean;

/** SM-F7410 / F7410ZCU4EZL7. One session, no system setting changes or saved frames. */
public final class FlipBridge {
    static Class<?> c(String name) throws Exception { return Class.forName(name); }
    static Object call(Object o,String name,Object... parts) throws Exception {
        Class<?>[] types=new Class<?>[parts.length/2];
        Object[] args=new Object[types.length];
        for (int i=0;i<args.length;i++){ types[i]=(Class<?>)parts[i*2]; args[i]=parts[i*2+1]; }
        return o.getClass().getMethod(name,types).invoke(o,args);
    }
    static Object service(String api,String name) throws Exception {
        Object b=c("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,name);
        return c(api+"$Stub").getMethod("asInterface",c("android.os.IBinder")).invoke(null,b);
    }
    static int num(Object o,String name) throws Exception {return o.getClass().getField(name).getInt(o);}
    static String str(Object o,String name) throws Exception {return (String)o.getClass().getField(name).get(o);}
    void release(Object o){if(o!=null)try{call(o,"release");}catch(Exception e){log("RELEASE_WARNING");}}
    final Consumer<String> events;
    void log(String s){events.accept(s);}
    static long ms(){return System.nanoTime()/1000000L;}
    static Throwable cause(Throwable t){while(t.getCause()!=null)t=t.getCause();return t;}
    final Class<?> dmApi=c("android.hardware.display.IDisplayManager");
    final Class<?> sc=c("android.view.SurfaceControl"),tx=c("android.view.SurfaceControl$Transaction");
    final Class<?> surface=c("android.view.Surface"),cb=c("android.hardware.display.IVirtualDisplayCallback");
    final Class<?> config=c("android.hardware.display.VirtualDisplayConfig");
    final Class<?> queue=c("android.media.ImageReader"), listener=c("android.media.ImageReader$OnImageAvailableListener");
    final Object dm=service(dmApi.getName(),"display");
    final Object wm=service("android.view.IWindowManager","window");
    final Object pm=service("android.os.IPowerManager","power");
    final Method locked=c("android.view.IWindowManager").getMethod("isKeyguardLocked");
    final Method awake=c("android.os.IPowerManager").getMethod("isInteractive");
    final Method displayInfo=dmApi.getMethod("getDisplayInfo",int.class);
    final AtomicInteger frames=new AtomicInteger();
    final AtomicInteger wrongSize=new AtomicInteger();
    static final int DESK_FLAGS=1|2|64|1024|8192|65536|131072;
    static final String PREFIX="Flip6Bridge-";
    Object monitorQueue, monitorSurface, frameThread, layer, desktopSurface;
    Screen receiver, desktop;
    final AtomicBoolean stop;
    final HashSet<String> bound=new HashSet<>();
    Object im;
    Class<?> imApi;
    boolean done;
    private DeskInput input;
    private volatile int recipient=-1;
    private int outputId,outputStack,outputWidth,outputHeight;
    private String outputName;
    private boolean selfTest;
    synchronized int control(int id,int op,float x,float y,int key,String text,int client) throws Exception {
        if(done||stop.get()||id<2||recipient!=id||desktop==null||desktop.id!=id||!unlocked())return 0;
        if(selfTest!=(op==DeskInput.CHECK))return 0;
        Object dest=info(outputId),desk=info(id);
        if(dest==null||desk==null||num(desk,"type")!=5||!str(desk,"name").equals(PREFIX+"DESKTOP")
            || num(dest,"layerStack")!=outputStack||!Objects.equals(outputName,str(dest,"uniqueId"))
            || num(dest,"logicalWidth")!=outputWidth || num(dest,"logicalHeight")!=outputHeight
            || (!selfTest&&num(dest,"state")!=2))return 0;
        if(input==null)input=new DeskInput(this,id,num(desk,"logicalWidth"),num(desk,"logicalHeight"),
            outputStack,outputWidth,outputHeight,selfTest?client:-1);
        return input.command(op,x,y,key,text);
    }
    FlipBridge(AtomicBoolean stop,Consumer<String> events) throws Exception {
        this.stop=stop;this.events=events;
        Method get=c("android.os.SystemProperties").getMethod("get",String.class);
        if(!"F7410ZCU4EZL7".equals(get.invoke(null,"ro.build.PDA")) || !"SM-F7410".equals(get.invoke(null,"ro.product.model")))
            throw new IllegalStateException("wrong firmware");
    }
    Object info(int id) throws Exception { return displayInfo.invoke(dm,id); }
    boolean unlocked() throws Exception {
        return (Boolean)awake.invoke(pm) && !(Boolean)locked.invoke(wm);
    }
    int[] ids() throws Exception {return (int[])dmApi.getMethod("getDisplayIds",boolean.class).invoke(dm,false);}
    int wired() throws Exception {
        int candidate=-1;
        for (int id:ids()){
            Object d=info(id);
            if(d==null)continue;
            if(String.valueOf(str(d,"name")).startsWith(PREFIX)) throw new IllegalStateException("already running");
            if(id<=1 || num(d,"type")!=2 || num(d,"state")!=2)continue;
            if(candidate>=0)throw new IllegalStateException("multiple wired displays");
            candidate=id;
        }
        return candidate;
    }
    final class Screen implements InvocationHandler {
        final Object token=c("android.os.Binder").getConstructor().newInstance();
        final Object callback=Proxy.newProxyInstance(cb.getClassLoader(),new Class<?>[]{cb},this);
        int id=-1;
        Screen() throws Exception {}
        public Object invoke(Object p,Method m,Object[] a){
            switch(m.getName()){
                case "asBinder": return token;
                case "hashCode": return System.identityHashCode(p);
                case "equals": return p==a[0];
                case "toString": return "Flip6Bridge";
                default:return null;
            }
        }
        void open(String role,int w,int h,int dpi,int flags,Object output) throws Exception {
            Object b=c(config.getName()+"$Builder").getConstructor(String.class,int.class,int.class,int.class)
                     .newInstance(PREFIX+role,w,h,dpi);
            call(b,"setFlags",int.class,flags);
            call(b,"setSurface",surface,output);
            id=(Integer)dmApi.getMethod("createVirtualDisplay",config,cb,c("android.media.projection.IMediaProjection"),String.class)
                .invoke(dm,call(b,"build"),callback,null,"com.android.shell");
            if(id<2)throw new IllegalStateException("virtual display unavailable");
            log(role+"_ID="+id);
        }
        void close(){
            if(id<0)return;
            try{dmApi.getMethod("releaseVirtualDisplay",cb).invoke(dm,callback);log("RELEASED="+id);}
            catch(Exception e){log("BINDER_CLEANUP="+id);}
            id=-1;
        }
    }
    // Synthetic, own-content-only target. PRIVATE buffers have no accessible pixel planes.
    // Release buffer handles immediately so backpressure does not stall the compositor.
    int dummyMonitor(int w,int h) throws Exception {
        frameThread=c("android.os.HandlerThread").getConstructor(String.class).newInstance("FlipBridge-events");
        ((Thread)frameThread).start();
        Object handler=c("android.os.Handler").getConstructor(c("android.os.Looper")).newInstance(call(frameThread,"getLooper"));
        monitorQueue=queue.getMethod("newInstance",int.class,int.class,int.class,int.class,long.class)
            .invoke(null,w,h,34,3,256L);
        Class<?> image=c("android.media.Image");
        Method drop=image.getMethod("close"),getW=image.getMethod("getWidth"),getH=image.getMethod("getHeight");
        Object count=Proxy.newProxyInstance(listener.getClassLoader(),new Class<?>[]{listener},(p,m,a)->{
            if(m.getName().equals("onImageAvailable")){
                try {
                    Object handle=call(a[0],"acquireLatestImage");
                    if(handle!=null)try {
                        int fw=(Integer)getW.invoke(handle),fh=(Integer)getH.invoke(handle);
                        if(fw!=w||fh!=h)wrongSize.incrementAndGet();
                        else if(frames.incrementAndGet()==1)log("BUFFER="+fw+"x"+fh);
                    }finally{drop.invoke(handle);}
                }catch(Exception ignored){}
            }
            if(m.getName().equals("hashCode"))return System.identityHashCode(p);
            if(m.getName().equals("equals"))return p==a[0];
            return null;
        });
        call(monitorQueue,"setOnImageAvailableListener",listener,count,c("android.os.Handler"),handler);
        monitorSurface=call(monitorQueue,"getSurface");
        receiver=new Screen();
        receiver.open("SINK",w,h,160,8|256|65536,monitorSurface);
        Thread.sleep(600);
        return receiver.id;
    }
    void prepare(RenderSize size) throws Exception {
        int width=size.width,height=size.height;
        Object b=c(sc.getName()+"$Builder").getConstructor().newInstance();
        call(b,"setName",String.class,PREFIX+"Video");
        call(b,"setHidden",boolean.class,true);
        call(b,"setBufferSize",int.class,width,int.class,height);
        call(b,"setOpaque",boolean.class,true);
        layer=call(b,"build");
        desktopSurface=surface.getConstructor(sc).newInstance(layer);
        desktop=new Screen();
        desktop.open("DESKTOP",width,height,size.dpi,DESK_FLAGS,desktopSurface);
        Thread.sleep(1300);
        Object di=info(desktop.id);
        if(di==null || num(di,"type")!=5 || !di.getClass().getField("canHostTasks").getBoolean(di)
                || (num(di,"flags")&32768)==0)throw new IllegalStateException("not desktop capable");
        int actualW=num(di,"logicalWidth"),actualH=num(di,"logicalHeight");
        log("DESK="+actualW+"x"+actualH+" DPI="+num(di,"logicalDensityDpi")+" HOST=true SWITCH=true");
        if(actualW!=width||actualH!=height)throw new IllegalStateException("desktop size mismatch");
    }
    int safeStack(Object target,boolean test) throws Exception {
        if(target==null || num(target,"displayId")<2 || num(target,"type")!=(test?5:2)
             || (test && (receiver==null || receiver.id!=num(target,"displayId"))))throw new IllegalStateException("invalid destination");
        int stack=num(target,"layerStack");
        if(stack<2)throw new IllegalStateException("reserved stack");
        for(int id:ids()){
            Object d=info(id);
            if(d!=null && num(d,"displayId")!=num(target,"displayId") && num(d,"layerStack")==stack)
                throw new IllegalStateException("shared stack");
        }
        return stack;
    }
    void place(int stack,float sx,float sy,float offsetX,boolean show) throws Exception {
        Object t=tx.getConstructor().newInstance();
        try{
            if(show){
                call(t,"setLayerStack",sc,layer,int.class,stack);
                call(t,"setLayer",sc,layer,int.class,1000000);
                call(t,"setScale",sc,layer,float.class,sx,float.class,sy);
                call(t,"setPosition",sc,layer,float.class,offsetX,float.class,0f);
            }
            call(t,show?"show":"hide",sc,layer);
            call(t,"apply");
        }finally{call(t,"close");}
    }
    // Optional only. Never touch built-in, virtual or already assigned devices.
    void mouse() throws Exception {
        if(im==null){
            imApi=c("android.hardware.input.IInputManager");im=service(imApi.getName(),"input");
        }
        String dest=str(info(desktop.id),"uniqueId");
        if(dest==null || dest.length()==0)return;
        int[] devs=(int[])imApi.getMethod("getInputDeviceIds").invoke(im);
        for(int id:devs){
            Object d=imApi.getMethod("getInputDevice",int.class).invoke(im,id);
            if(d==null || NativeMouse.NAME.equals(call(d,"getName")) || !(Boolean)call(d,"isExternal") || (Boolean)call(d,"isVirtual")
               || ((Integer)call(d,"getSources")&0x2002)!=0x2002 || (Integer)call(d,"getAssociatedDisplayId")>=0)continue;
            String s=(String)call(d,"getDescriptor");
            if(s==null||s.isEmpty()||bound.contains(s))continue;
            imApi.getMethod("addUniqueIdAssociationByDescriptor",String.class,String.class).invoke(im,s,dest);
            bound.add(s);log("MOUSE_BOUND");
        }
    }
    synchronized void close(){
        if(done)return;done=true;
        recipient=-1;
        if(input!=null)try{input.close();}catch(Throwable ignored){}
        if(layer!=null)try{place(0,1,1,0,false);}catch(Exception ignored){}
        for(String d:bound)try{imApi.getMethod("removeUniqueIdAssociationByDescriptor",String.class).invoke(im,d);log("MOUSE_RELEASED");}
        catch(Exception e){log("MOUSE_RELEASE_FAILED");}
        if(desktop!=null)desktop.close();
        release(desktopSurface);release(layer);
        if(receiver!=null)receiver.close();
        if(monitorQueue!=null)try{call(monitorQueue,"close");}catch(Exception ignored){}
        if(frameThread!=null)try{call(frameThread,"quitSafely");}catch(Exception ignored){}
        log("DONE");
    }
    void run(String mode,int preset,int zoom) throws Exception {
        boolean test=mode.equals("probe"),withMouse=mode.equals("mouse");
        if(!test&&!withMouse&&!mode.equals("wired"))throw new IllegalArgumentException("mode");
        if(!unlocked()){log("LOCKED");return;}
        int target=wired();
        if(test){
            if(target>=0)throw new IllegalStateException("disconnect real monitor for test");
            target=dummyMonitor(RenderSize.probeWidth(preset),RenderSize.probeHeight(preset));
        }else{
            log("WAITING_FOR_CABLE");
            long until=ms()+90000;
            while(target<0 && !stop.get() && ms()<until){
                Thread.sleep(300);
                if(!unlocked()){log("LOCKED");return;}
                target=wired();
            }
            if(target<0||stop.get()){log(stop.get()?"CANCELLED":"NO_EXTERNAL");return;}
            if(stop.get())return;
            Thread.sleep(1100);
        }
        if(stop.get() || !unlocked()){log(stop.get()?"CANCELLED":"LOCKED");return;}
        Object dest=info(target);
        int stack=safeStack(dest,test);
        String original=str(dest,"uniqueId");
        int w=num(dest,"logicalWidth"),h=num(dest,"logicalHeight");
        log("TARGET="+target+" RES="+w+"x"+h+" STACK="+stack);
        if(test && (w!=RenderSize.probeWidth(preset)||h!=RenderSize.probeHeight(preset)))
            throw new IllegalStateException("receiver size mismatch");
        try {
            Object m=call(dest,"getMode");
            log("DISPLAY_MODE="+call(m,"getPhysicalWidth")+"x"+call(m,"getPhysicalHeight")+" HZ="+call(m,"getRefreshRate"));
        }catch(Exception unavailable){log("DISPLAY_MODE=unknown");}
        RenderSize size=new RenderSize(preset,w,h,zoom);
        log("REQUEST="+size.width+"x"+size.height+" DENSITY="+size.dpi);
        prepare(size);
        if(stop.get()||!unlocked()){log(stop.get()?"CANCELLED":"LOCKED");return;}
        Object verify=info(target);
        if(verify==null||!Objects.equals(str(verify,"uniqueId"),original)||safeStack(verify,test)!=stack
            ||num(verify,"logicalWidth")!=w||num(verify,"logicalHeight")!=h){log("DETACHED_OR_CHANGED");return;}
        float sx=(float)w/size.width,sy=(float)h/size.height;
        int base=frames.get();
        if(test)log("PRE="+base);
        place(stack,sx,sy,0,true);
        outputId=target;outputStack=stack;outputName=original;outputWidth=w;outputHeight=h;
        selfTest=test;recipient=desktop.id;
        log("SCALE="+sx+"x"+sy);
        log("LAYER_SUBMITTED");
        long end=test?ms()+5400:Long.MAX_VALUE,mouseCheck=0;
        int tick=0;
        boolean allowMouse=withMouse;
        while(ms()<end&&!stop.get()){
            Thread.sleep(test?180:320);
            if(!unlocked()){log("LOCKED");break;}
            Object d=info(target);
            if(d==null||!Objects.equals(str(d,"uniqueId"),original)||num(d,"layerStack")!=stack||
              num(d,"type")!=(test?5:2)||num(d,"logicalWidth")!=w||num(d,"logicalHeight")!=h||
              (!test&&num(d,"state")!=2)||info(desktop.id)==null){log("DETACHED_OR_CHANGED");break;}
            // Change only the layer on the disposable private monitor, with stationary controls.
            if(test){
                tick++;
                if(tick==6||tick==23)log("STATIONARY_OR_END="+tick+" EVENTS="+frames.get());
                // Exercise composition at full resolution. Only the private test layer moves.
                if(tick>=7&&tick<23)place(stack,sx,sy,tick%2==0?0f:1f,true);
            }
            if(allowMouse&&ms()>mouseCheck){
                try{mouse();}catch(Exception e){allowMouse=false;log("MOUSE_UNAVAILABLE");}
                mouseCheck=ms()+1300;
            }
        }
        if(stop.get())log("CANCELLED");
        else if(test){
            log("POST="+frames.get()+" NEW_FRAME_EVENTS="+(frames.get()-base)+" SIZE_ERRORS="+wrongSize.get());
            if(wrongSize.get()!=0)throw new IllegalStateException("buffer size mismatch");
        }
    }
}
