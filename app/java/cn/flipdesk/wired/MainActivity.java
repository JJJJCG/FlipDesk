package cn.flipdesk.wired;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import rikka.shizuku.Shizuku;

public final class MainActivity extends Activity {
    static final int INK=0xff10141d, CARD=0xff1b2230, WHITE=0xffeff4ff, MUTED=0xffacbdd3,
        MINT=0xff79e6c5, BLUE=0xff9abbff, AMBER=0xffffca87;
    final Handler main=new Handler(Looper.getMainLooper());
    TextView badge,title,detail,primary,probe,record,mouseNote,help,resolutionNote,probeNote;
    final TextView[] choices=new TextView[RenderSize.NAMES.length];
    TextView control;
    InputProbe.Report inputProbe;
    int triedId=-1;
    int preset;
    DisplayArt art;
    Switch mouse;
    boolean active,visible,probeMode,permissionRejected;
    String last="",raw="";
    final Runnable tick=new Runnable(){public void run(){
        if(visible){ refresh(); main.postDelayed(this,active?500:1000); }
    }};
    final Shizuku.OnRequestPermissionResultListener permission=(code,result)->{
        if(code==Link.REQUEST) main.post(()->{
            permissionRejected=result!=0;
            Link.error="";
            if(visible)refresh();
        });
    };
    int dp(float d){return Math.round(d*getResources().getDisplayMetrics().density);}
    GradientDrawable rounded(int color,float r){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;
    }
    LinearLayout group(boolean horizontal){
        LinearLayout v=new LinearLayout(this);v.setOrientation(horizontal?0:1);
        v.setGravity(horizontal?Gravity.CENTER_VERTICAL:Gravity.CENTER_HORIZONTAL);return v;
    }
    TextView label(String s,int size,int color,boolean medium){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.create(medium?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        t.setLineSpacing(dp(2),1f);return t;
    }
    void add(LinearLayout parent,View v,int width,int height,int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width>0?dp(width):width,height>0?dp(height):height);
        lp.topMargin=dp(top);parent.addView(v,lp);
    }
    void flex(LinearLayout parent,View v){parent.addView(v,new LinearLayout.LayoutParams(0,-2,1f));}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    void buttonBg(TextView t,int color){
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x338aa5c7),rounded(color,18),null));
    }
    TextView button(String name,int bg,int fg,View.OnClickListener l){
        TextView t=label(name,16,fg,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(52));
        pad(t,12,12);buttonBg(t,bg);t.setOnClickListener(l);t.setFocusable(true);
        t.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo a){
                super.onInitializeAccessibilityNodeInfo(v,a);a.setClassName("android.widget.Button");
            }
        });return t;
    }
    void choose(int value,boolean save){
        if(active)return;
        preset=RenderSize.valid(value)?value:RenderSize.AUTO;
        if(save)getPreferences(MODE_PRIVATE).edit().putInt("preset",preset).apply();
        for(int i=0;i<choices.length;i++){
            TextView t=choices[i];
            t.setSelected(i==preset);
            t.setTextColor(i==preset?INK:MUTED);
            buttonBg(t,i==preset?MINT:0x00000000);
        }
        String pixels=RenderSize.probeWidth(preset)+"×"+RenderSize.probeHeight(preset);
        resolutionNote.setText(preset==0?"跟随外屏，最高 4K":pixels+"  ·  16:9");
        probeNote.setText("测试 "+pixels+" 的画面传递");
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().setDecorFitsSystemWindows(false);
        ScrollView root=new ScrollView(this);root.setFillViewport(true);root.setBackgroundColor(INK);
        root.setOnApplyWindowInsetsListener((v,i)->{
            Insets e=i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(e.left,e.top,e.right,e.bottom);return i;
        });
        LinearLayout page=group(false);
        int width=Math.min(getResources().getDisplayMetrics().widthPixels,dp(530));
        root.addView(page,new FrameLayout.LayoutParams(width,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        page.setPadding(dp(19),dp(18),dp(19),dp(24));
        LinearLayout header=group(true);
        flex(header,label("折屏桌面",25,WHITE,true));
        badge=label("正在检查",12,MINT,true);pad(badge,11,7);badge.setBackground(rounded(0xff203438,15));
        add(header,badge,-2,-2,0);
        TextView prefs=button("设置",0xff23354b,BLUE,v->startActivity(new Intent(this,DeskPreferences.class)));
        prefs.setMinHeight(dp(44));pad(prefs,12,8);prefs.setTextSize(14);prefs.setContentDescription("桌面设置和 Samsung DeX 设置");
        add(header,new View(this),8,1,0);add(header,prefs,-2,-2,0);add(page,header,-1,-2,0);
        LinearLayout panel=group(false);pad(panel,16,16);
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff202e45,0xff192434,0xff192332});
        g.setCornerRadius(dp(26));panel.setBackground(g);add(page,panel,-1,-2,19);
        art=new DisplayArt(this);add(panel,art,-1,112,0);
        title=label("准备中",21,WHITE,true);title.setGravity(Gravity.CENTER);
        title.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);add(panel,title,-1,-2,10);
        detail=label("",14,MUTED,false);detail.setGravity(Gravity.CENTER);detail.setMinLines(2);
        add(panel,detail,-1,-2,7);
        primary=button("连接桌面",MINT,INK,v->action());add(panel,primary,-1,-2,16);
        control=button("触控板与键盘",0xff293c59,BLUE,v->openControl());
        control.setMinHeight(dp(44));pad(control,6,8);add(panel,control,-1,-2,8);
        LinearLayout controls=group(false);controls.setBackground(rounded(CARD,22));pad(controls,16,8);
        add(page,controls,-1,-2,14);
        LinearLayout resTitle=group(true);
        flex(resTitle,label("渲染分辨率",16,WHITE,true));
        resolutionNote=label("",12,MUTED,false);add(resTitle,resolutionNote,-2,-2,0);
        add(controls,resTitle,-1,-2,9);
        LinearLayout presets=group(true);presets.setBackground(rounded(0xff111a29,20));pad(presets,3,3);
        for(int i=0;i<choices.length;i++){
            final int index=i;
            TextView t=button(RenderSize.NAMES[i],INK,MUTED,v->choose(index,true));
            t.setMinHeight(dp(43));t.setTextSize(14);pad(t,1,6);
            choices[i]=t;flex(presets,t);
        }
        add(controls,presets,-1,-2,11);
        LinearLayout row=group(true);row.setMinimumHeight(dp(68));
        LinearLayout texts=group(false);
        add(texts,label("外接鼠标",16,WHITE,true),-1,-2,0);
        mouseNote=label("实验功能，首次建议关闭",12,MUTED,false);add(texts,mouseNote,-1,-2,4);
        flex(row,texts);
        mouse=new Switch(this);mouse.setContentDescription("临时关联外接鼠标");mouse.setSaveEnabled(false);
        mouse.setMinHeight(dp(48));add(row,mouse,-2,-2,0);
        row.setOnClickListener(v->{if(mouse.isEnabled())mouse.toggle();});
        add(controls,row,-1,-2,0);
        View divider=new View(this);divider.setBackgroundColor(0xff303949);add(controls,divider,-1,1,0);
        LinearLayout row2=group(true); row2.setMinimumHeight(dp(68));
        LinearLayout testText=group(false);
        add(testText,label("无屏自检",16,WHITE,true),-1,-2,0);
        probeNote=label("",12,MUTED,false);add(testText,probeNote,-1,-2,4);flex(row2,testText);
        choose(getPreferences(MODE_PRIVATE).getInt("preset",RenderSize.AUTO),false);
        probe=button("自检",0xff293c59,BLUE,v->start(3));probe.setMinHeight(dp(44));pad(probe,14,8);
        add(row2,probe,-2,-2,0);add(controls,row2,-1,-2,0);
        LinearLayout links=group(true);
        record=button("本次记录",INK,BLUE,v->showRecord());flex(links,record);
        help=button("使用帮助",INK,BLUE,v->showHelp());flex(links,help);add(page,links,-1,-2,8);
        TextView foot=label("Z Flip6    ·    One UI 9    ·    0.5.0 测试版",12,0xff899cb5,false);
        foot.setGravity(Gravity.CENTER);add(page,foot,-1,-2,6);
        setContentView(root);
        Shizuku.addRequestPermissionResultListener(permission);
    }
    @Override protected void onResume(){super.onResume();visible=true;main.removeCallbacks(tick);tick.run();}
    @Override protected void onPause(){visible=false;main.removeCallbacks(tick);super.onPause();}
    @Override protected void onDestroy(){
        Shizuku.removeRequestPermissionResultListener(permission);super.onDestroy();
    }
    int desktopId(){
        try{return Integer.parseInt(field("DESKTOP_ID="));}catch(Exception e){return -1;}
    }
    boolean live(){return active&&!probeMode&&raw.contains("LAYER_SUBMITTED")&&!raw.contains("STOP_REQUESTED");}
    void openControl(){
        refresh();
        if(active&&!live())return;
        startActivity(new Intent(this,RemoteActivity.class).putExtra("display",live()?desktopId():-1));
    }
    void modal(String headline,String body){
        new AlertDialog.Builder(this).setTitle(headline).setMessage(body).setPositiveButton("知道了",null).show();
    }
    void showHelp(){
        modal("连接有线桌面","1. 先启动 Shizuku 并允许本应用使用。手机重启后需要恢复 Shizuku。\n\n2. 自动模式跟随系统报告的外屏尺寸，最高 3840×2160。2K 为 2560×1440，4K 为 3840×2160。其他比例按外屏比例适配。高分辨率会增加功耗和发热，卡顿时请降低一档。改变渲染尺寸不会切换 HDMI 信号模式。\n\n3. 接入 USB-C 显示器或 HDMI 转接器，再点「连接桌面」。也可以先点连接，90 秒内接线。可能看到手机镜像，请用私人显示器。\n\n4. 保持手机展开、解锁。若出现主屏选择框，可选 One UI 主屏，仅此一次。拔线、锁屏、息屏或点停止即可退出。换分辨率需要先停止。外接鼠标功能仍在试验中。\n\n仅适配 SM-F7410 / F7410ZCU4EZL7。实体输出仍需验证。\n\n开源组件   Shizuku API 13.1.5\nMIT License © 2021 RikkaW");
    }
    void showRecord(){
        String s=raw.contains("START ")?raw.substring(raw.indexOf("START ")):last;
        if(s.contains("NATIVE_PROBE=bound"))s="原生鼠标绑定成功，指针显示仍需外屏确认。\n\n"+s;
        else if(s.contains("NATIVE_PROBE=unavailable"))s="原生鼠标绑定未通过。建议在设置里选择兼容小号。\n\n"+s;
        else if(s.contains("POINTER="))s=("native".equals(field("POINTER="))?"当前记录使用系统原生鼠标。":"当前记录使用兼容指针。")+"\n\n"+s;
        if(probeMode&&inputProbe!=null&&inputProbe.id==desktopId())
            s+="\n输入测试    "+(inputProbe.seen==31 && inputProbe.result==1?"测试窗口收到按下、移动、抬起、滚动和按键":"未完整确认")+"\n";
        modal("本次记录",s.isEmpty()?"还没有测试记录。\n记录仅保存在运行内存中，不包含屏幕图像。":s+"\nLAYER_SUBMITTED 代表已提交图层。实体显示器是否显示桌面，以实际画面为准。");
    }
    void openManager(){
        try{
            Intent i=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if(i==null)throw new IllegalStateException();
            startActivity(i);
        }catch(Exception ex){modal("需要 Shizuku","请先安装并运行 Shizuku，然后返回本应用。");}
    }
    void action(){
        try{
            if(active && Link.service!=null){Link.service.stopDesk();refresh();return;}
            if(!Link.online()){openManager();return;}
            if(!Link.permitted()){
                if(permissionRejected || Shizuku.shouldShowRequestPermissionRationale())openManager();
                else Link.request();
                return;
            }
            if(Link.service==null){Link.error="";Link.pending=0;Link.bind(this);refresh();return;}
            start(mouse.isChecked()?2:1);
        }catch(Throwable e){modal("无法连接",e.getClass().getSimpleName()+"\n请检查 Shizuku 服务和授权。");}
    }
    void start(int mode){
        try {
            if(!active && Link.service!=null && !Link.service.start(mode,preset,DeskPreferences.zoom(this),Link.owner))
                Toast.makeText(this,"上一次操作仍在运行",Toast.LENGTH_SHORT).show();
        }catch(Throwable e){ Link.disconnected();Link.error=e.getClass().getSimpleName(); }
        refresh();
    }
    private String field(String key){
        int i=raw.lastIndexOf(key);if(i<0)return "";
        return raw.substring(i+key.length()).split("[ \\n]",2)[0];
    }
    private void show(String label,String body,String action,boolean available){
        title.setText(label);detail.setText(body);primary.setText(action);primary.setEnabled(available);
        primary.setAlpha(available?1f:0.65f);
        String color=active?"stop":"start";
        if(!color.equals(primary.getTag())){buttonBg(primary,active?0xffffcfaa:MINT);primary.setTag(color);}
        art.setStage(active?2:Link.service!=null?1:0);
    }
    void refresh(){
        boolean online=Link.online(),granted=online&&Link.permitted();
        if(!granted)Link.disconnected();
        if(granted&&Link.service==null&&Link.error.isEmpty())Link.bind(this);
        long now=SystemClock.elapsedRealtime();
        if(Link.pending!=0&&now-Link.pending>12000){Link.pending=0;Link.error="绑定超时";}
        raw=granted?Link.info():"";
        if(raw.contains("START "))last=raw.substring(raw.indexOf("START "));
        boolean ready=granted&&Link.service!=null&&!raw.isEmpty();
        active=ready&&raw.startsWith("1 ");probeMode=raw.contains("START mode=3 ");
        if(active&&probeMode&&raw.contains("LAYER_SUBMITTED")&&desktopId()>1&&desktopId()!=triedId){
            triedId=desktopId();inputProbe=InputProbe.launch(this,triedId);
        }
        control.setText(live()?"打开触控板与键盘":"预览触控板与键盘");
        control.setEnabled(!active||live());control.setAlpha(control.isEnabled()?1f:0.45f);
        getWindow().getDecorView().setKeepScreenOn(active);
        badge.setText(!online?"Shizuku 未启动":!granted?"等待授权":ready?"Shizuku 已连接":"服务连接中");
        badge.setTextColor(ready?MINT:AMBER);
        probe.setEnabled(ready&&!active);probe.setAlpha(probe.isEnabled()?1f:0.48f);
        mouse.setEnabled(ready&&!active);
        for(TextView v:choices){v.setEnabled(!active);v.setAlpha(active&&!v.isSelected()?0.5f:1f);}
        mouseNote.setText(raw.contains("MOUSE_RELEASE_FAILED")?"解除失败，请断开鼠标":active&&raw.contains("MOUSE_UNAVAILABLE")?"本次无法关联鼠标":active&&raw.contains("MOUSE_BOUND")?"已临时关联外接鼠标":"实验功能，首次建议关闭");
        if(!online){show("启动 Shizuku","需要 Shizuku 提供显示权限。\n启动服务后回到这里即可。","打开 Shizuku",true);return;}
        if(!granted){
            boolean manage=permissionRejected;
            try { manage|=Shizuku.shouldShowRequestPermissionRationale(); }catch(Throwable ignored){}
            show("允许使用 Shizuku",manage?"请在 Shizuku 的已授权应用中\n允许「折屏桌面」。":"用于创建副屏和转送桌面画面。\n应用不联网，也不保存屏幕图像。",manage?"打开 Shizuku":"请求授权",true);return;
        }
        if(!ready){
            boolean failed=!Link.error.isEmpty();
            show(failed?"服务启动失败":"正在准备桌面",failed?Link.error+"\n请检查 Shizuku 后重试。":"正在连接手机的显示服务。",failed?"重试":"连接中",failed);return;
        }
        String connect="连接桌面";
        if(active){
            long since=0;
            try{since=(now-Long.parseLong(raw.split("\\n",2)[0].split(" ")[2]))/1000;}catch(Exception ignored){}
            if(raw.contains("STOP_REQUESTED"))show("正在停止","正在释放虚拟桌面和显示图层。","请稍候",false);
            else if(probeMode)show("正在自检","正在验证 "+RenderSize.probeWidth(preset)+"×"+RenderSize.probeHeight(preset)+" 的画面传递。\n大约需要 8 秒，请保持解锁。","停止自检",true);
            else if(raw.contains("LAYER_SUBMITTED"))show("已提交桌面画面","渲染 "+field("DESK=")+"  ·  外屏 "+field("RES=")+"\n"+(field("DESK=").equals(field("RES="))?"图层 1:1 显示":"已缩放到外屏尺寸")+"，请核对实际画面。","停止桌面",true);
            else if(raw.contains("TARGET="))show("正在创建桌面","已识别有线显示器 "+field("RES=")+"。","停止连接",true);
            else show("等待有线显示器","请在 "+Math.max(0,90-since)+" 秒内接入 USB-C 或 HDMI。\n镜像可能先出现，请用私人显示器。","取消等待",true);
        }else if(raw.contains("ERROR ")){
            String message=raw.contains("wrong firmware")?"本版本仅支持 SM-F7410\nF7410ZCU4EZL7":raw.contains("disconnect real")?"先拔下显示器，再运行无屏自检。":raw.contains("multiple wired")?"请只连接一台有线显示器。":"详情见「本次记录」。\n请检查系统版本、授权和外屏状态。";
            show(probeMode?"自检未完成":"连接失败",message,connect,true);
        }else if(raw.contains("MOUSE_RELEASE_FAILED")||raw.contains("RELEASE_WARNING")||raw.contains("BINDER_CLEANUP")){
            show("清理时出现异常","请拔下显示器与外接鼠标，\n在「本次记录」查看详情。",connect,true);
        }else if(raw.contains("CANCELLED")||raw.contains("STOP_REQUESTED"))show("已停止","需要时可重新连接有线桌面。",connect,true);
        else if(raw.contains("LOCKED"))show("桌面已停止","检测到息屏或锁屏。\n请解锁并保持亮屏后再试。",connect,true);
        else if(raw.contains("DETACHED_OR_CHANGED"))show("显示连接已变化","请检查接线及显示器分辨率，\n需要时重新连接。",connect,true);
        else if(raw.contains("NO_EXTERNAL"))show("没有检测到显示器","请检查视频线、转接器和输入源。\n接好后再试一次。",connect,true);
        else if(probeMode){
            String n=field("NEW_FRAME_EVENTS=");int count=0;
            try{count=Integer.parseInt(n);}catch(Exception ignored){}
            boolean ok=count>1 && !field("BUFFER=").isEmpty() && field("DESK=").equals(field("BUFFER=")) && "0".equals(field("SIZE_ERRORS="));
            show(ok?"虚拟屏自检通过":"自检结果不确定","上次渲染 "+field("DESK=")+"  ·  "+count+" 次新帧通知\n实际输出仍需接显示器确认。",connect,true);
        } else show("连接有线显示器","通过 USB-C 或 HDMI 输出三星桌面。\n请在私人显示器上测试，保持手机解锁。",connect,true);
    }
    @Override public void dump(String prefix,FileDescriptor fd,PrintWriter out,String[] args){
        super.dump(prefix,fd,out,args);
        out.println("FlipDesk "+badge.getText()+" / "+title.getText());
        out.println("FlipDesk selected="+RenderSize.NAMES[preset]);
        if(inputProbe!=null)out.println("FlipDesk input="+inputProbe.seen+" result="+inputProbe.result+" step="+inputProbe.step);
        for(TextView v:new TextView[]{primary,control,probe,choices[0],choices[1],choices[2],choices[3]}){
            int[] pos=new int[2];v.getLocationOnScreen(pos);
            out.println("FlipDesk "+v.getText()+" enabled="+v.isEnabled()+" center="+(pos[0]+v.getWidth()/2)+","+(pos[1]+v.getHeight()/2));
        }
        out.println("FlipDesk "+raw.replace('\n','|'));
    }
}
