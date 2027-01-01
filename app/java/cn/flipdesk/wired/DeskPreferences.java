package cn.flipdesk.wired;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import static cn.flipdesk.wired.MainActivity.*;

/** Local settings are isolated from Samsung's exported Settings activities. */
public final class DeskPreferences extends Activity {
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("desktop",Context.MODE_PRIVATE);}
    static int zoom(Context c){return PointerTuning.zoom(prefs(c).getInt("zoom",100));}
    private SharedPreferences preferences;
    private LinearLayout page;
    private TextView pointerSummary,zoomSummary,speedValue;
    private final TextView[] pointerOptions=new TextView[4],zoomOptions=new TextView[4];
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout group(boolean row){
        LinearLayout g=new LinearLayout(this);
        g.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        g.setGravity(row?Gravity.CENTER_VERTICAL:Gravity.START);
        return g;
    }
    private GradientDrawable bg(int color,int radius){
        GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));return b;
    }
    private void tap(View v,int color,int radius){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x405690ac),bg(color,radius),null));
        v.setFocusable(true);
    }
    private TextView label(String text,int size,int color){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);
        t.setIncludeFontPadding(false);t.setLineSpacing(dp(2),1f);
        if(size>=16)t.setTypeface(Typeface.create("sans-serif-medium",0));
        return t;
    }
    private void add(LinearLayout group,View view,int spacing){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(spacing);group.addView(view,p);
    }
    private void flex(LinearLayout row,View child){row.addView(child,new LinearLayout.LayoutParams(0,-2,1f));}
    private TextView button(String text,int color,View.OnClickListener onClick){
        TextView v=label(text,14,color);v.setGravity(Gravity.CENTER);v.setMinHeight(dp(45));
        v.setPadding(dp(9),dp(6),dp(9),dp(6));tap(v,0xff223149,14);v.setOnClickListener(onClick);return v;
    }
    private LinearLayout section(String title){
        TextView t=label(title,14,MINT);t.setPadding(dp(3),0,0,0);add(page,t,21);
        LinearLayout card=group(false);card.setBackground(bg(CARD,21));card.setPadding(dp(14),dp(9),dp(14),dp(9));add(page,card,9);
        return card;
    }
    private void line(LinearLayout g){
        View v=new View(this);v.setBackgroundColor(0xff303949);g.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));
    }
    private void open(String activity){
        try{
            Intent intent=new Intent().setClassName("com.android.settings","com.android.settings.Settings$"+activity);
            if(activity.equals("MouseAndTrackpadSettingsActivity"))intent.setAction("com.samsung.settings.MOUSE_AND_TRACKPAD");
            startActivity(intent);
        }catch(ActivityNotFoundException | SecurityException e){
            if(!activity.equals("DexModeActivity")){
                Toast.makeText(this,"子页面不可用，尝试打开 DeX 主页",Toast.LENGTH_SHORT).show();
                open("DexModeActivity");
            }else Toast.makeText(this,"系统未开放此入口，请使用下方应用内选项",Toast.LENGTH_LONG).show();
        }
    }
    private void samsung(LinearLayout card,String title,String activity){
        LinearLayout row=group(true);row.setMinimumHeight(dp(49));
        flex(row,label(title,15,WHITE));row.addView(label("›",22,BLUE));tap(row,0,10);
        row.setOnClickListener(v->open(activity));add(card,row,0);
    }
    private void groupButtons(LinearLayout card,TextView[] items,String[] titles,boolean pointer){
        LinearLayout row=group(true);row.setPadding(dp(3),dp(3),dp(3),dp(3));row.setBackground(bg(INK,16));
        for(int i=0;i<items.length;i++){
            final int n=i;
            TextView b=button(titles[i],WHITE,v->{
                if(pointer)preferences.edit().putInt("pointer",n).apply();
                else preferences.edit().putInt("zoom",PointerTuning.ZOOM[n]).apply();
                drawSelection();
            });
            b.setPadding(dp(1),dp(4),dp(1),dp(4));b.setTextSize(14);
            items[i]=b;flex(row,b);
        }
        add(card,row,11);
    }
    private void selected(TextView v,boolean yes){
        v.setSelected(yes);tap(v,yes?MINT:0,13);v.setTextColor(yes?INK:MUTED);
    }
    private void drawSelection(){
        int style=PointerTuning.mode(preferences.getInt("pointer",0)),z=zoom(this);
        for(int i=0;i<pointerOptions.length;i++){
            selected(pointerOptions[i],style==i);selected(zoomOptions[i],z==PointerTuning.ZOOM[i]);
        }
        pointerSummary.setText(style==0?
            "优先使用系统鼠标，大小由系统决定。没有光标或出现双光标时，请试「小号」。":
            "兼容模式优先加载三星箭头。在 1080p 外屏上目标高度约 "+PointerTuning.size(style,1080)+" 像素，随外屏高度调整。");
        zoomSummary.setText("当前 "+z+"%。调整桌面文字和图标大小，渲染分辨率保持不变。下次连接生效。");
    }
    private void toggle(LinearLayout card,String key,String title,String sub,boolean initial){
        LinearLayout row=group(true);row.setPadding(0,dp(11),0,dp(11));
        LinearLayout copy=group(false);add(copy,label(title,15,WHITE),0);add(copy,label(sub,12,MUTED),4);flex(row,copy);
        Switch t=new Switch(this);t.setContentDescription(title);t.setChecked(preferences.getBoolean(key,initial));
        t.setOnCheckedChangeListener((v,s)->preferences.edit().putBoolean(key,s).apply());
        row.addView(t);row.setOnClickListener(v->t.toggle());add(card,row,0);
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        preferences=prefs(this);
        getWindow().setDecorFitsSystemWindows(false);
        ScrollView root=new ScrollView(this);root.setBackgroundColor(INK);
        root.setOnApplyWindowInsetsListener((v,i)->{
            Insets e=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(e.left,e.top,e.right,e.bottom);return i;
        });
        page=group(false);page.setPadding(dp(18),dp(14),dp(18),dp(30));
        root.addView(page,new FrameLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels,dp(550)),-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        LinearLayout header=group(true);
        header.addView(button("返回",BLUE,v->finish()));
        TextView heading=label("桌面设置",20,WHITE);heading.setGravity(Gravity.CENTER);flex(header,heading);
        header.addView(button("重置",MUTED,v->new AlertDialog.Builder(this)
                .setTitle("重置本页应用选项？").setMessage("仅恢复指针、滑动和桌面缩放的默认值。三星系统设置不变。")
                .setNegativeButton("取消",null).setPositiveButton("重置",(d,w)->{preferences.edit().clear().apply();recreate();}).show()));
        add(page,header,0);

        LinearLayout card=section("手机触控板  ·  外屏指针");
        add(card,label("指针模式",16,WHITE),6);
        groupButtons(card,pointerOptions,new String[]{"原生","小号","标准","大号"},true);
        pointerSummary=label("",13,MUTED);add(card,pointerSummary,9);
        LinearLayout speed=group(true);
        flex(speed,label("移动速度",15,WHITE));
        speedValue=label("",14,BLUE);speed.addView(speedValue);add(card,speed,16);
        SeekBar bar=new SeekBar(this);bar.setMax(24);bar.setMinimumHeight(dp(43));
        int value=PointerTuning.speed(preferences.getInt("speed",85));
        bar.setProgress((value-40)/5);speedValue.setText(value+"%");
        bar.setContentDescription("移动速度");
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar v,int p,boolean user){
                int amount=40+p*5;speedValue.setText(amount+"%");
                if(user)preferences.edit().putInt("speed",amount).apply();
            }
            public void onStartTrackingTouch(SeekBar v){}
            public void onStopTrackingTouch(SeekBar v){}
        });
        add(card,bar,0);line(card);
        toggle(card,"accelerate","额外加速","快滑时加速。系统原生鼠标也可能自带加速。",false);
        line(card);toggle(card,"natural","自然滚动","打开后，内容跟随双指滑动方向。",true);
        add(card,label("重新进入触控板后生效，不影响外接实体鼠标。",12,MUTED),2);

        LinearLayout system=section("三星系统设置");
        samsung(system,"Samsung DeX","DexModeActivity");line(system);
        samsung(system,"DeX 鼠标和触控板","DexModeMouseSettingsActivity");line(system);
        samsung(system,"DeX 屏幕键盘","DexModeKeyboardSettingsActivity");line(system);
        samsung(system,"DeX 触控手势","DexModeTouchGestureSettingsActivity");line(system);
        samsung(system,"系统鼠标和触控板","MouseAndTrackpadSettingsActivity");
        add(system,label("以上入口打开三星原有页面。建议接好显示器后查看，系统可能停用部分选项。系统手势设置不会更改本应用的手势。",12,MUTED),6);

        LinearLayout desktop=section("折屏桌面  ·  界面缩放");
        groupButtons(desktop,zoomOptions,new String[]{"85%","100%","115%","125%"},false);
        zoomSummary=label("",13,MUTED);add(desktop,zoomSummary,10);
        drawSelection();setContentView(root);
    }
}
