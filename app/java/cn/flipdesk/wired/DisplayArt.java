package cn.flipdesk.wired;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Vector artwork entirely local to the app. */
final class DisplayArt extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int state;
    DisplayArt(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    void setStage(int value){if(value!=state){state=value;invalidate();}}
    private void box(Canvas c,float x,float y,float w,float h,float r,int color){
        p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);
        c.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    private void path(Canvas c,int col,float width,Path route) {
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(col);p.setStrokeWidth(width);c.drawPath(route,p);p.setStyle(Paint.Style.FILL);
    }
    private void wallpaper(Canvas c,float x,float y,float w,float h,float r){
        c.save();
        Path mask=new Path(); mask.addRoundRect(new RectF(x,y,x+w,y+h),r,r,Path.Direction.CW);c.clipPath(mask);
        c.translate(x,y); c.scale(w/146,h/82);
        p.setColor(Color.WHITE);
        p.setShader(new LinearGradient(4,80,134,-4,0xff396de0,0xff243672,Shader.TileMode.CLAMP));
        c.drawRect(0,0,146,82,p);
        Path q=new Path(); q.moveTo(0,78);q.cubicTo(63,73,74,-14,162,-12);q.lineTo(162,94);q.lineTo(0,94);q.close();
        p.setShader(new LinearGradient(60,0,86,82,0xff83ffdc,0xff31aacb,Shader.TileMode.CLAMP));c.drawPath(q,p);
        q.reset();q.moveTo(0,69);q.cubicTo(46,31,98,81,155,17);q.lineTo(155,86);q.lineTo(0,86);q.close();
        p.setShader(new LinearGradient(82,25,94,90,0xff5592ed,0xff243a87,Shader.TileMode.CLAMP));
        c.drawPath(q,p);p.setShader(null);c.restore();
    }
    @Override protected void onDraw(Canvas c){
        float s=Math.min(getWidth()/300f,getHeight()/135f);
        c.translate((getWidth()-s*300)/2,(getHeight()-s*135)/2);c.scale(s,s);
        int mint=state==0?0xff7f96b5:0xff74efca;
        p.setShader(new RadialGradient(171,62,125,0x443b84d1,0x003b84d1,Shader.TileMode.CLAMP));
        c.drawRect(0,0,300,135,p);
        box(c,90,116,175,4,2,0x40030811);
        box(c,172,99,18,15,3,0xff849bb5);
        box(c,151,111,60,5,2.5f,0xffbfd1e6);
        box(c,103,11,156,94,9,0xffb9cde4);
        box(c,104.6f,12.6f,152.8f,90.8f,7.6f,0xff0b1429);
        wallpaper(c,108,16,146,82,5);
        box(c,108,89,146,9,2,0x99213058);
        int[] colors={0xfffafafa,0xff79dfb3,0xff5ca5ff,0xffffb77b,0xff9884f1};
        for(int i=0;i<5;i++)box(c,161+i*9,91,5.4f,5.4f,2,colors[i]);
        box(c,114,92,4,3,1,0xffd2dfed);
        box(c,238,92,10,2.5f,1,0xaadeeaf3);
        Path wire=new Path();wire.moveTo(54,105);wire.lineTo(54,110);wire.cubicTo(54,128,87,126,87,107);
        wire.lineTo(87,90);wire.quadTo(87,82,95,82);wire.lineTo(103,82);
        path(c,mint,2.7f,wire);
        box(c,97,79,6,6,1,mint);box(c,51,104,6,6,1,mint);
        box(c,33,23,42,83,8,0xffc8d7eb);box(c,34.5f,24.5f,39,80,7,0xff0a1422);
        wallpaper(c,37,27,34,75,5);
        box(c,37,63,34,1,0,0x60091326);box(c,52.4f,29,3.2f,3.2f,2,0xff152136);
        box(c,47,98,14,1.6f,1,0xffeff6f9);
        if(state>0) {p.setColor(0x366df7c3);c.drawCircle(87,99,7,p);p.setColor(mint);c.drawCircle(87,99,3.5f,p);}
    }
}
