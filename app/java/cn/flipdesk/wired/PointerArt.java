package cn.flipdesk.wired;

import android.content.res.Resources;
import android.graphics.*;
import android.view.PointerIcon;

/** Load the installed framework's pointer at runtime. No Samsung resources are distributed. */
final class PointerArt {
    static final int BUFFER=96;
    float hotX,hotY;
    int contentHeight;

    String draw(Canvas canvas){
        canvas.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);
        Resources r=Resources.getSystem();
        for(String name:new String[]{"pointer_arrow_icon_knox_desktop","pointer_arrow_icon","pointer_arrow_vector_icon"}){
            try{
                int res=r.getIdentifier(name,"drawable","android");
                if(res==0)continue;
                PointerIcon icon=PointerIcon.load(r,res);
                Bitmap bitmap=(Bitmap)FlipBridge.call(icon,"getBitmap");
                if(bitmap==null||bitmap.getHeight()<2||bitmap.getWidth()<2)continue;
                float x=(Float)FlipBridge.call(icon,"getHotSpotX");
                float y=(Float)FlipBridge.call(icon,"getHotSpotY");
                float f=Math.min((BUFFER-2f)/bitmap.getWidth(),(BUFFER-2f)/bitmap.getHeight());
                float width=bitmap.getWidth()*f,height=bitmap.getHeight()*f;
                canvas.drawBitmap(bitmap,null,new RectF(1,1,1+width,1+height),new Paint(Paint.FILTER_BITMAP_FLAG));
                hotX=1+x*f;hotY=1+y*f;contentHeight=Math.round(height);
                return name;
            }catch(Exception ignored){}
        }
        // A high-contrast arrow remains usable even if firmware removes the themed resources.
        Path a=new Path();a.moveTo(8,5);a.lineTo(8,78);a.lineTo(28,59);
        a.lineTo(43,91);a.lineTo(57,84);a.lineTo(42,54);a.lineTo(69,54);a.close();
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(7f);p.setStyle(Paint.Style.STROKE);
        p.setColor(Color.WHITE);canvas.drawPath(a,p);
        p.setStyle(Paint.Style.FILL);p.setColor(0xff17191e);canvas.drawPath(a,p);
        hotX=8;hotY=5;contentHeight=92;return "outline";
    }
}
