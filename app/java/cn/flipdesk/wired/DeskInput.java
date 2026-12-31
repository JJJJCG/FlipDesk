package cn.flipdesk.wired;

import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import java.lang.reflect.Method;
import static cn.flipdesk.wired.FlipBridge.*;

/** Pointer and limited text controls bound exclusively to a live desktop lease. */
final class DeskInput {
    static final int MOVE=1,CLICK=2,RIGHT=3,SCROLL=4,DRAG=5,UP=6,KEY=7,TYPE=8,PASTE=9,CHECK=10,HIDE=11;
    final int id,w,h,stack,outW,outH,onlyUid;
    final FlipBridge b;
    final Object mgr;
    final Method setId,getId,inject,button;
    final Class<?> api;
    final KeyCharacterMap chars=KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD);
    float px,py;
    int pressed;
    long down;
    Object cursor;
    Surface brush;
    boolean cursorUnavailable;
    DeskInput(FlipBridge bridge,int id,int width,int height,int stack,int ow,int oh,int uid) throws Exception{
        b=bridge;this.id=id;w=width;h=height;this.stack=stack;outW=ow;outH=oh;onlyUid=uid;
        px=w/2f;py=h/2f;
        api=c("android.hardware.input.IInputManager");
        mgr=service(api.getName(),"input");
        setId=InputEvent.class.getMethod("setDisplayId",int.class);
        getId=InputEvent.class.getMethod("getDisplayId");
        button=MotionEvent.class.getMethod("setActionButton",int.class);
        inject=api.getMethod("injectInputEventToTarget",InputEvent.class,int.class,int.class);
    }
    private void send(InputEvent event)throws Exception {
        setId.invoke(event,id);
        if(id<2||(Integer)getId.invoke(event)!=id)throw new IllegalStateException();
        // Tests can only deliver to a window owned by the controller app itself.
        if(!(Boolean)inject.invoke(mgr,event,onlyUid>=0?1:0,onlyUid))throw new IllegalStateException("declined");
    }
    void pointer(boolean visible){
        if(cursorUnavailable || (!visible&&cursor==null))return;
        try{
            if(cursor==null){
                Object cb=c(b.sc.getName()+"$Builder").getConstructor().newInstance();
                call(cb,"setName",String.class,"Flip6Bridge-Pointer");
                call(cb,"setBufferSize",int.class,64,int.class,64);
                call(cb,"setHidden",boolean.class,true);
                cursor=call(cb,"build");
                brush=(Surface)b.surface.getConstructor(b.sc).newInstance(cursor);
                Canvas g=brush.lockCanvas(null);
                try {
                    g.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);
                    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
                    Path a=new Path();a.moveTo(3,3);a.lineTo(4,46);a.lineTo(15,35);a.lineTo(24,55);
                    a.lineTo(33,51);a.lineTo(24,31);a.lineTo(40,30);a.close();
                    p.setColor(0xff0a1622);p.setStrokeWidth(4f);p.setStrokeJoin(Paint.Join.ROUND);
                    p.setStyle(Paint.Style.STROKE);g.drawPath(a,p);p.setStyle(Paint.Style.FILL);
                    p.setColor(0xffe8fff8);g.drawPath(a,p);
                }finally{brush.unlockCanvasAndPost(g);}
            }
            Object t=b.tx.getConstructor().newInstance();
            try{
                if(visible){
                    float s=Math.max(.45f,outH/1620f);
                    call(t,"setLayerStack",b.sc,cursor,int.class,stack);
                    call(t,"setLayer",b.sc,cursor,int.class,1000010);
                    call(t,"setScale",b.sc,cursor,float.class,s,float.class,s);
                    call(t,"setPosition",b.sc,cursor,float.class,px*outW/w-3*s,float.class,py*outH/h-3*s);
                }
                call(t,visible?"show":"hide",b.sc,cursor);call(t,"apply");
            }finally{call(t,"close");}
        } catch(Throwable ex){
            b.log("POINTER_UNAVAILABLE");cursorUnavailable=true;releaseCursor();
        }
    }
    void releaseCursor(){
        if(brush!=null){brush.release();brush=null;}
        if(cursor!=null){b.release(cursor);cursor=null;}
    }
    private void motion(int action,int changed,float scroll) throws Exception {
        motion(action,changed,0,scroll);
    }
    private void motion(int action,int changed,float horizontal,float scroll) throws Exception {
        MotionEvent.PointerProperties props=new MotionEvent.PointerProperties();
        props.id=0;props.toolType=MotionEvent.TOOL_TYPE_MOUSE;
        MotionEvent.PointerCoords pos=new MotionEvent.PointerCoords();
        pos.x=px;pos.y=py;pos.pressure=pressed==0?0:1;pos.size=1;
        if(scroll!=0)pos.setAxisValue(MotionEvent.AXIS_VSCROLL,scroll);
        if(horizontal!=0)pos.setAxisValue(MotionEvent.AXIS_HSCROLL,horizontal);
        long now=SystemClock.uptimeMillis();
        MotionEvent e=MotionEvent.obtain(down==0?now:down,now,action,1,
                new MotionEvent.PointerProperties[]{props},new MotionEvent.PointerCoords[]{pos},
                0,pressed,1,1,0,0,InputDevice.SOURCE_MOUSE,0);
        try{
            if(changed!=0)button.invoke(e,changed);
            send(e);
        }finally{e.recycle();}
    }
    private void press(int which)throws Exception{
        if(pressed!=0)return;
        down=SystemClock.uptimeMillis();pressed=which;
        motion(MotionEvent.ACTION_DOWN,0,0);
        motion(MotionEvent.ACTION_BUTTON_PRESS,which,0);
    }
    private void up()throws Exception{
        if(pressed==0)return;
        int old=pressed;pressed=0;
        try{motion(MotionEvent.ACTION_BUTTON_RELEASE,old,0);}
        finally{try{motion(MotionEvent.ACTION_UP,0,0);}finally{down=0;}}
    }
    private void key(int key,int meta) throws Exception {
        long now=SystemClock.uptimeMillis();
        for(int a=0;a<2;a++)send(new KeyEvent(now,SystemClock.uptimeMillis(),a,key,0,meta,
            KeyCharacterMap.VIRTUAL_KEYBOARD,0,0,InputDevice.SOURCE_KEYBOARD));
    }
    private boolean check(float x,float y){
        if(onlyUid<0)return false;
        px=Math.max(0,Math.min(w-1,x));py=Math.max(0,Math.min(h-1,y));
        pointer(true);
        try{
            motion(MotionEvent.ACTION_HOVER_MOVE,0,0);
            press(1);px+=8;motion(MotionEvent.ACTION_MOVE,0,0);up();
            motion(MotionEvent.ACTION_SCROLL,0,1,1);
            SystemClock.sleep(130);
            for(KeyEvent e:chars.getEvents(new char[]{'7'}))send(e);
            b.log("INPUT_PROBE_SENT");
            return !cursorUnavailable;
        }catch(Throwable t){
            b.log("INPUT_PROBE_FAILED "+cause(t).getClass().getSimpleName());
            return false;
        }
    }
    int command(int op,float x,float y,int code,String text)throws Exception{
        if(!Float.isFinite(x)||!Float.isFinite(y))return 0;
        if(onlyUid>=0)return op==CHECK&&check(x,y)?1:-1;
        if(op>=MOVE&&op<=UP){
            if(op==MOVE){
                px=Math.min(w-1,Math.max(0,px+x*w));
                py=Math.min(h-1,Math.max(0,py+y*h));
            }
            if(op!=UP)pointer(true);
            switch(op){
                case MOVE: motion(pressed==0?MotionEvent.ACTION_HOVER_MOVE:MotionEvent.ACTION_MOVE,0,0);break;
                case CLICK: case RIGHT: if(pressed==0){press(op==CLICK?1:2);up();}break;
                case DRAG:press(1);break;
                case UP:up();break;
                case SCROLL:motion(MotionEvent.ACTION_SCROLL,0,Math.max(-8f,Math.min(x,8f)),Math.max(-8f,Math.min(y,8f)));break;
            }
            return cursorUnavailable?-2:1;
        }
        if(op==HIDE){up();pointer(false);return 1;}
        if(op==KEY&&(code==KeyEvent.KEYCODE_DEL||code==KeyEvent.KEYCODE_ENTER||code==KeyEvent.KEYCODE_TAB
            ||code==KeyEvent.KEYCODE_DPAD_LEFT||code==KeyEvent.KEYCODE_DPAD_RIGHT||code==KeyEvent.KEYCODE_ESCAPE)){
            key(code,0);return 1;
        }
        if(op==PASTE){
            key(KeyEvent.KEYCODE_V,KeyEvent.META_CTRL_ON|KeyEvent.META_CTRL_LEFT_ON);return 1;
        }
        if(op==TYPE&&text!=null&&text.length()<=120){
            KeyEvent[] events=chars.getEvents(text.toCharArray());
            if(events==null)return -3;
            for(KeyEvent e:events)send(e);
            return 1;
        }
        return 0;
    }
    void close(){try{up();}catch(Exception ignored){}pointer(false);releaseCursor();}
}
