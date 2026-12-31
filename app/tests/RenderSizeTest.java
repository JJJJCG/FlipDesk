package cn.flipdesk.wired;

public final class RenderSizeTest {
    private static int tests;
    private static void check(int preset,int w,int h,int rw,int rh,int density) {
        RenderSize s=new RenderSize(preset,w,h);
        if(s.width!=rw||s.height!=rh||s.dpi!=density)
            throw new AssertionError(preset+" @ "+w+"x"+h+" produced "+s.width+"x"+s.height+" at "+s.dpi);
        tests++;
    }
    public static void main(String[] args) {
        check(0,1280,720,1280,720,160);
        check(0,1920,1080,1920,1080,160);
        check(0,2560,1440,2560,1440,213);
        check(0,3440,1440,3440,1440,213);
        check(0,3840,2160,3840,2160,320);
        check(0,7680,4320,3840,2160,320);
        check(1,3840,2160,1920,1080,160);
        check(2,3840,2160,2560,1440,213);
        check(2,1920,1080,2560,1440,213);
        check(3,1920,1080,3840,2160,320);
        check(3,2560,1440,3840,2160,320);
        check(3,1920,1200,3456,2160,320);
        check(3,5120,1440,3840,1080,160);
        for(int i=0;i<=3;i++) {
            int w=RenderSize.probeWidth(i),h=RenderSize.probeHeight(i);
            check(i,w,h,w,h,i==3?320:i==2?213:160);
        }
        System.out.println(tests+" render tests passed");
    }
}
