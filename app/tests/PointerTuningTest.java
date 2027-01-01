package cn.flipdesk.wired;

public final class PointerTuningTest {
    private static int checks;
    private static void test(boolean v){
        checks++;
        if(!v)throw new AssertionError("pointer check "+checks);
    }
    public static void main(String[] args){
        test(PointerTuning.mode(-1)==0);
        test(PointerTuning.mode(4)==0);
        test(PointerTuning.mode(2)==2);
        test(PointerTuning.size(1,1080)==16);
        test(PointerTuning.size(2,1080)==20);
        test(PointerTuning.size(3,1080)==26);
        test(PointerTuning.size(1,2160)==32);
        test(PointerTuning.size(2,1440)==27);
        test(PointerTuning.size(1,720)==12);
        test(PointerTuning.speed(-1)==40 && PointerTuning.speed(200)==160 && PointerTuning.speed(85)==85);
        test(PointerTuning.scrollSteps(.15f,-.9f)==1);
        test(PointerTuning.scrollSteps(-1.05f,2.15f)==3);
        test(PointerTuning.scrollSteps(-8,3)==8);
        test(PointerTuning.zoom(900)==100);
        int[] expected={272,320,368,400};
        for(int i=0;i<4;i++){
            RenderSize r=new RenderSize(RenderSize.UHD,3840,2160,PointerTuning.ZOOM[i]);
            test(r.dpi==expected[i] && r.width==3840 && r.height==2160);
        }
        float[] movement={0};
        PadGestures pad=new PadGestures(new PadGestures.Sink(){
            public void motion(float x,float y){movement[0]+=x;}
            public void scroll(float x,float y){}
            public void signal(int op){}
        },300);
        pad.acceleration(false);
        pad.begin(0,0,0);pad.move(41,0,500);pad.end(510);
        float slow=movement[0];movement[0]=0;
        pad.begin(0,0,800);pad.move(41,0,808);pad.end(810);
        test(Math.abs(movement[0]-slow)<0.0001f && Math.abs(slow-.1f)<.0001f);
        System.out.println(checks+" pointer and scaling checks passed");
    }
}
