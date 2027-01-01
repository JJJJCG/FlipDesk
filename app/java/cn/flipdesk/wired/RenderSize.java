package cn.flipdesk.wired;

/** Pixel budget for the desktop, distinct from the external display's current mode. */
final class RenderSize {
    static final int AUTO=0, FHD=1, QHD=2, UHD=3;
    static final String[] NAMES={"自动","1080p","2K","4K"};
    private static final int[] WIDTHS={3840,1920,2560,3840};
    final int width,height,dpi;
    static boolean valid(int id){return id>=AUTO && id<=UHD;}
    static int probeWidth(int id){return id==AUTO?1920:WIDTHS[id];}
    static int probeHeight(int id){return probeWidth(id)*9/16;}

    RenderSize(int id,int w,int h){
        this(id,w,h,100);
    }
    RenderSize(int id,int w,int h,int zoom){
        if(!valid(id) || w<800 || h<480 || w<h || w>8192 || h>4320)
            throw new IllegalArgumentException("unsupported monitor geometry");
        // Keep the external aspect ratio. Fixed modes also allow supersampling.
        int maxWidth=WIDTHS[id], maxHeight=maxWidth*9/16;
        double factor=Math.min((double)maxWidth/w,(double)maxHeight/h);
        if(id==AUTO)factor=Math.min(factor,1.0);
        width=(int)Math.round(w*factor);
        height=(int)Math.round(h*factor);
        // Maintain approximately the same physical UI size as the FHD desktop.
        dpi=PointerTuning.density(Math.max(160,Math.round(160f*height/1080f)),zoom);
    }
}
