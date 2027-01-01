package cn.flipdesk.wired;

/** Relative movement in dp. All timing is monotonic milliseconds. */
final class PadGestures {
    interface Sink {
        void motion(float dx,float dy);
        void scroll(float horizontal,float vertical);
        void signal(int op);
    }
    static final int LEFT=1,RIGHT=2,DOWN=3,UP=4;
    private static final float SLOP=3.2f;
    private final Sink sink;
    private final int doubleTimeout;
    private boolean down,drag,travelled,pair,ignore,second,held,scrolling;
    private float x0,y0,x,y,prevX,prevY,v,wx,wy,velocityX,velocityY;
    private long start,last,lastTap=-1000,lastWheel;
    private int axis;
    private boolean accelerate=true;
    void acceleration(boolean enabled){accelerate=enabled;}
    PadGestures(Sink sink,int doubleTimeout){this.sink=sink;this.doubleTimeout=doubleTimeout;}
    boolean dragging(){return held||drag;}
    boolean twoFingers(){return pair;}
    boolean isDown(){return down;}
    void begin(float px,float py,long t){
        haltGlide();
        second=!held&&t>=lastTap&&t-lastTap<=doubleTimeout&&Math.hypot(px-prevX,py-prevY)<38;
        lastTap=-1000;
        x0=x=px;y0=y=py;start=last=t;v=0;
        down=true;ignore=drag=travelled=pair=scrolling=false;
    }
    void longPress(){
        if(down&&!ignore&&!travelled&&!pair&&!held&&!drag){
            drag=true;sink.signal(DOWN);
        }
    }
    void leftButton(boolean state){
        if(held==state)return;
        haltGlide();lastTap=-1000;second=false;
        if(state){
            if(!drag)sink.signal(DOWN);
            drag=false;held=true;
        }else{
            held=false;sink.signal(UP);
        }
        if(down)travelled=true;
    }
    void move(float px,float py,long t){
        if(!down||pair||ignore)return;
        float dx=px-x,dy=py-y;
        if(!travelled&&!drag&&!held){
            if(Math.hypot(px-x0,py-y0)<SLOP)return;
            if(second){drag=true;sink.signal(DOWN);}
        }
        travelled=true;
        float speed=(float)Math.hypot(dx,dy)/Math.max(4,t-last);
        v=.60f*v+.40f*Math.min(3f,speed);
        float gain=accelerate?.44f+1.65f*Math.min(1f,v/1.3f):1f;
        if(dx!=0||dy!=0)sink.motion(dx*gain/410f,dy*gain/230.625f);
        x=px;y=py;last=t;
    }
    void fingers(int count,float cx,float cy,long t){
        if(!down||ignore)return;
        if(drag){drag=false;sink.signal(UP);}
        second=false;
        if(count!=2||held||pair){ignore=true;haltGlide();return;}
        pair=true;wx=wy=0;axis=0;
        x=cx;y=cy;last=t;
    }
    void wheel(float cx,float cy,long t){
        if(!pair||ignore||!down)return;
        float dx=cx-x,dy=cy-y;
        float dt=Math.max(6,t-last);
        x=cx;y=cy;last=t;
        wx+=dx;wy+=dy;
        if(!scrolling){
            if(Math.hypot(wx,wy)<5f)return;
            scrolling=true;
            axis=Math.abs(wx)>Math.abs(wy)*1.5f?1:Math.abs(wy)>Math.abs(wx)*1.5f?2:3;
        }
        if(axis==1)wy=0;
        if(axis==2)wx=0;
        if(Math.hypot(wx,wy)<1.6f)return;
        float horizontal=-wx/25f,vertical=wy/25f;
        sink.scroll(horizontal,vertical);
        velocityX=.5f*velocityX+.5f*horizontal*16f/dt;
        velocityY=.5f*velocityY+.5f*vertical*16f/dt;
        wx=wy=0;lastWheel=t;
    }
    void end(long t){
        if(!down)return;
        if(drag)sink.signal(UP);
        else if(!held&&!ignore){
            if(pair){
                if(!scrolling&&!travelled&&t-start<360)sink.signal(RIGHT);
                if(t-lastWheel>70)haltGlide();
            }else if(!travelled&&t-start<430){
                sink.signal(LEFT);
                if(!second){lastTap=t;prevX=x0;prevY=y0;}
            }
        }
        down=drag=pair=false;
    }
    boolean glide(){
        if(down||held)return false;
        velocityX*=.79f;velocityY*=.79f;
        if(Math.hypot(velocityX,velocityY)<.075f){haltGlide();return false;}
        sink.scroll(Math.max(-1.3f,Math.min(1.3f,velocityX)),Math.max(-1.3f,Math.min(1.3f,velocityY)));
        return true;
    }
    void haltGlide(){velocityX=velocityY=0;}
    void cancel(){
        if(drag||held)sink.signal(UP);
        lastTap=-1000;down=drag=held=pair=second=false;
        haltGlide();
    }
}
