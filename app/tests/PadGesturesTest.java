package cn.flipdesk.wired;

public final class PadGesturesTest implements PadGestures.Sink {
    private final PadGestures pad=new PadGestures(this,300);
    String actions="";
    float x,y,sx,sy;
    int tests;
    @Override public void motion(float dx,float dy){x+=dx;y+=dy;actions+="m";}
    @Override public void scroll(float dx,float dy){sx+=dx;sy+=dy;actions+="s";}
    @Override public void signal(int op){actions+="_LRDU".charAt(op);}
    void require(boolean ok){if(!ok)throw new AssertionError("case "+(tests+1)+" got "+actions);tests++;}
    void done(String expected){require(actions.equals(expected));pad.cancel();actions="";x=y=sx=sy=0;}
    void run(){
        pad.begin(40,60,1);pad.move(41,60,12);pad.end(40);done("L");
        pad.begin(40,60,1);pad.end(40);pad.begin(42,60,122);pad.end(156);done("LL");
        pad.begin(40,60,1);pad.end(40);pad.begin(42,60,120);pad.move(55,60,140);pad.end(200);done("LDmU");
        pad.begin(40,60,1);pad.longPress();pad.move(70,50,500);pad.end(530);done("DmU");
        pad.begin(40,60,1);pad.longPress();pad.cancel();pad.end(530);done("DU");
        pad.leftButton(true);pad.begin(40,60,3);pad.move(52,63,14);pad.end(35);
        pad.begin(30,40,45);pad.move(29,51,54);pad.end(92);pad.leftButton(false);done("DmmU");
        pad.leftButton(true);pad.cancel();pad.leftButton(false);done("DU");
        pad.begin(40,60,0);pad.fingers(2,53,60,48);pad.wheel(54,59,71);pad.end(129);done("R");
        pad.begin(40,60,0);pad.fingers(2,53,60,48);pad.wheel(54,40,65);pad.end(75);
        require(sx==0&&sy<0);int ticks=0;while(pad.glide())if(++ticks>30)throw new AssertionError();
        require(ticks>0&&!actions.contains("R"));pad.cancel();actions="";sx=sy=0;
        pad.begin(40,60,0);pad.fingers(2,53,60,48);pad.wheel(90,61,67);pad.end(71);
        require(sx<0&&sy==0);pad.begin(40,40,80);require(!pad.glide());pad.cancel();done("s");
        pad.begin(40,60,0);pad.fingers(2,53,60,28);pad.fingers(3,53,70,39);pad.end(100);done("");
        pad.begin(0,0,0);pad.move(14,0,100);pad.end(110);float slow=x;done("m");
        pad.begin(0,0,0);pad.move(14,0,6);pad.end(8);require(x>slow*1.8f);done("m");
        pad.begin(50,60,0);pad.end(40);pad.begin(100,60,90);pad.move(120,60,101);pad.end(160);done("Lm");
        System.out.println(tests+" gesture checks passed");
    }
    public static void main(String[] args){new PadGesturesTest().run();}
}
