package cn.flipdesk.wired;

import android.app.*;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.concurrent.*;
import static cn.flipdesk.wired.DeskInput.*;
import static cn.flipdesk.wired.MainActivity.*;

public final class RemoteActivity extends Activity {
    final Handler ui=new Handler(Looper.getMainLooper());
    final ExecutorService queue=Executors.newSingleThreadExecutor();
    int id,manual=-1;
    float motionGain=1,scrollGain=1;
    boolean typing,preview,busy,visible;
    volatile int epoch;
    long warned;
    LinearLayout page,padPane,keyPane,shortcuts,body,tools,clicks;
    TextView left,right;
    TextView padTab,keyTab,rotate,auto,back,notice,send,legend;
    EditText editor;
    TouchArea touch;
    final Runnable watch=new Runnable(){
        public void run(){
            if(!visible||preview)return;
            String s=Link.info();
            if(!s.startsWith("1 ")||!s.contains("DESKTOP_ID="+id+"\n")||s.contains("START mode=3 ")||s.contains("STOP_REQUESTED")){
                finish();return;
            }
            ui.postDelayed(this,800);
        }
    };
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int r){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;
    }
    TextView text(String label,int size,int fg){
        TextView t=new TextView(this);t.setText(label);t.setGravity(Gravity.CENTER);
        t.setTextSize(size);t.setIncludeFontPadding(false);t.setTextColor(fg);return t;
    }
    void style(TextView t,boolean selected){
        t.setSelected(selected);t.setTextColor(selected?INK:WHITE);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x336b94b2),shape(selected?MINT:0xff223044,14),null));
    }
    TextView key(String label,View.OnClickListener action){
        TextView t=text(label,14,WHITE);style(t,false);t.setPadding(dp(3),0,dp(3),0);
        t.setMinHeight(dp(43));t.setOnClickListener(action);t.setFocusable(true);return t;
    }
    LinearLayout group(int orientation){
        LinearLayout g=new LinearLayout(this);g.setOrientation(orientation);g.setGravity(Gravity.CENTER);
        return g;
    }
    void stretch(LinearLayout group,View v,float weight){
        boolean row=group.getOrientation()==0;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(row?0:-1,row?-2:0,weight);
        lp.setMargins(dp(3),dp(3),dp(3),dp(3));group.addView(v,lp);
    }
    void add(LinearLayout g,View v){g.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        id=getIntent().getIntExtra("display",-1);preview=id<2;
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if(!preview)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        page=group(1);page.setBackgroundColor(INK);
        page.setMotionEventSplittingEnabled(true);
        page.setOnApplyWindowInsetsListener((v,i)->{
            int types=WindowInsets.Type.displayCutout();
            if(!wide||typing)types|=WindowInsets.Type.systemBars()|WindowInsets.Type.ime();
            Insets e=i.getInsets(types);
            int height=getWindowManager().getCurrentWindowMetrics().getBounds().height()-e.top-e.bottom;
            boolean tight=typing&&height<dp(220);
            notice.setVisibility(wide||tight?View.GONE:View.VISIBLE);
            shortcuts.setVisibility(tight?View.GONE:View.VISIBLE);
            legend.setVisibility(typing&&height<dp(wide?92:146)?View.GONE:View.VISIBLE);
            int px=dp(wide?4:9),py=dp(wide?2:4);
            v.setPadding(e.left+px,e.top+py,e.right+px,e.bottom+py);
            return i;
        });
        tools=group(0);body=group(1);
        page.addView(tools);page.addView(body);
        back=key("返回",v->finish());
        padTab=key("触控板",v->switchPage(false));keyTab=key("键盘",v->switchPage(true));
        rotate=key("转向",v->turn());auto=key("自动",v->{manual=-1;setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);style(auto,true);});
        rotate.setContentDescription("手机顺时针切换九十度");auto.setContentDescription("跟随手机方向");
        style(auto,true);
        notice=text(preview?"预览模式  ·  不向外屏发送输入":"手机控制  ·  仅操作当前桌面",12,preview?AMBER:MUTED);
        notice.setPadding(0,dp(3),0,dp(5));add(body,notice);
        padPane=group(1);keyPane=group(1);
        touch=new TouchArea();stretch(padPane,touch,1);
        clicks=group(0);add(padPane,clicks);
        left=key("左键",v->touch.tap(false));
        right=key("右键",v->touch.tap(true));
        left.setContentDescription("左键。可按住并用另一只手滑动触控板拖拽");
        left.setOnTouchListener((v,e)->{
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                boolean held=action==MotionEvent.ACTION_DOWN;
                v.setPressed(held);
                touch.button(held);
            }
            return true;
        });
        stretch(body,padPane,1);stretch(body,keyPane,1);
        buildEditor();setContentView(page);switchPage(false);
    }
    boolean wide;
    void updateLayout(){
        wide=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        page.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        tools.removeAllViews();clicks.removeAllViews();
        for(TextView v:new TextView[]{back,padTab,keyTab,rotate,auto,left,right}){
            if(v.getParent() instanceof ViewGroup)((ViewGroup)v.getParent()).removeView(v);
            v.setSingleLine(true);v.setTextSize(wide?13:14);
            v.setMinHeight(dp(wide?38:43));
        }
        tools.setOrientation(wide?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        tools.setLayoutParams(wide?new LinearLayout.LayoutParams(dp(typing?138:76),-1):
            new LinearLayout.LayoutParams(-1,-2));
        body.setLayoutParams(wide?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        clicks.setVisibility(wide?View.GONE:View.VISIBLE);
        if(wide&&!typing){
            stretch(tools,back,1f);stretch(tools,keyTab,1f);stretch(tools,rotate,1f);stretch(tools,auto,1f);
            stretch(tools,left,1.18f);stretch(tools,right,1.18f);
        }else if(wide){
            LinearLayout a=group(0),b=group(0);
            stretch(a,back,1);stretch(a,padTab,1);
            stretch(b,rotate,1);stretch(b,auto,1);
            add(tools,a);add(tools,b);
        }else{
            stretch(tools,back,.85f);stretch(tools,padTab,1.28f);stretch(tools,keyTab,1f);stretch(tools,rotate,1f);stretch(tools,auto,1f);
            left.setMinHeight(dp(53));right.setMinHeight(dp(53));
            stretch(clicks,left,1);stretch(clicks,right,1);
        }
        notice.setVisibility(wide?View.GONE:View.VISIBLE);
        page.requestApplyInsets();
        page.post(this::bars);
    }
    void bars(){
        if(isFinishing()||isDestroyed())return;
        WindowInsetsController ic=getWindow().getInsetsController();
        if(ic==null)return;
        if(wide&&!typing){
            ic.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            ic.hide(WindowInsets.Type.systemBars());
        }else ic.show(WindowInsets.Type.systemBars());
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(touch==null)return;
        if(focus)bars();else touch.abort();
    }
    void turn(){
        int next=(getDisplay().getRotation()+1)%4;
        manual=next;
        int[] directions={ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
            ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT,ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE};
        style(auto,false);setRequestedOrientation(directions[next]);
    }
    void switchPage(boolean input){
        typing=input;style(padTab,!input);style(keyTab,input);
        touch.abort();
        padPane.setVisibility(input?View.GONE:View.VISIBLE);keyPane.setVisibility(input?View.VISIBLE:View.GONE);
        updateLayout();
        if(input){command(UP,0,0,0,null);showIme();}
        else {
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(editor.getWindowToken(),0);
            editor.clearFocus();
        }
    }
    void showIme(){
        editor.requestFocus();
        editor.postDelayed(()->{if(typing&&visible) getSystemService(InputMethodManager.class).showSoftInput(editor,InputMethodManager.SHOW_IMPLICIT);},150);
    }
    @Override public void onConfigurationChanged(Configuration c){
        super.onConfigurationChanged(c);
        touch.abort();updateLayout();
        if(typing)showIme();
    }
    @Override protected void onResume(){
        super.onResume();visible=true;ui.removeCallbacks(watch);watch.run();
        SharedPreferences prefs=DeskPreferences.prefs(this);
        motionGain=PointerTuning.speed(prefs.getInt("speed",85))/100f;
        scrollGain=prefs.getBoolean("natural",true)?1f:-1f;
        touch.gestures.acceleration(prefs.getBoolean("accelerate",false));
        if(!preview&&!isFinishing())command(OPEN,0,0,PointerTuning.mode(prefs.getInt("pointer",0)),null);
    }
    @Override protected void onPause(){
        visible=false;ui.removeCallbacks(watch);epoch++;busy=false;send.setEnabled(true);touch.abort();
        command(HIDE,0,0,0,null);super.onPause();
    }
    @Override protected void onDestroy(){
        queue.shutdown();editor.setText("");super.onDestroy();
    }
    void command(int op,float x,float y,int code,String value){
        if(preview||queue.isShutdown()||(!visible&&op!=HIDE&&op!=UP))return;
        final int version=epoch;
        queue.execute(()->{
            if(version!=epoch&&op!=HIDE&&op!=UP)return;
            int res;
            try{res=Link.service.control(id,op,x,y,code,op==PASTE?null:value);}catch(Throwable e){res=-1;}
            final int outcome=res;
            if(res<1||op==TYPE||op==PASTE||op==OPEN||res==FALLBACK)ui.post(()->{
                if(isDestroyed())return;
                if(op==TYPE||op==PASTE){
                    busy=false;send.setEnabled(true);
                    if(outcome==1&&value!=null&&value.contentEquals(editor.getText()))editor.setText("");
                }
                if(!visible||version!=epoch)return;
                if(outcome==FALLBACK||op==OPEN){
                    boolean nativeReady=outcome==NATIVE_OK;
                    notice.setText(nativeReady?"系统原生鼠标":"兼容指针");
                    if(outcome==FALLBACK)toast("原生鼠标不可用，已切换到兼容指针");
                    if(op==OPEN&&outcome<0)toast("系统鼠标启动失败，将使用兼容指针");
                }
                if(outcome==0){finish();return;}
                if(outcome<0&&SystemClock.uptimeMillis()-warned>2400){
                    warned=SystemClock.uptimeMillis();
                    toast(outcome==-2?"外屏光标不可用":outcome==-3?"此文字请使用复制粘贴":"未能向桌面发送输入");
                }
            });
        });
    }
    void buildEditor(){
        legend=text("先用触控板点选外屏输入框",12,MUTED);
        legend.setPadding(dp(2),dp(2),dp(2),dp(5));add(keyPane,legend);
        LinearLayout editRow=group(0);
        editor=new EditText(this);editor.setTextSize(17);editor.setTextColor(WHITE);
        editor.setBackground(shape(CARD,13));editor.setPadding(dp(12),dp(5),dp(10),dp(5));editor.setMinHeight(dp(48));
        editor.setHint("用手机输入法输入");editor.setHintTextColor(MUTED);editor.setSingleLine(true);
        editor.setInputType(InputType.TYPE_CLASS_TEXT);
        editor.setImeOptions(EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_EXTRACT_UI |
                EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        editor.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        editor.setSaveEnabled(false);editor.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1024)});
        editor.setOnEditorActionListener((v,act,e)->{
            if(act!=EditorInfo.IME_ACTION_SEND)return false;
            if(usesPaste(editor.getText().toString()))toast("请点「复制粘贴」确认写入剪贴板");else submit();
            return true;
        });
        send=key("发送",v->submit());style(send,true);
        editor.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int i,int n,int a){}
            public void onTextChanged(CharSequence s,int i,int b,int n){}
            public void afterTextChanged(Editable s){
                boolean paste=usesPaste(s.toString());
                send.setText(paste?"复制粘贴":"发送");
                legend.setText(preview?"预览模式不会发送或复制文字":paste?"会覆盖手机剪贴板并粘贴到外屏，请勿输入密码":"先点选外屏输入框，选词后点发送");
            }
        });
        stretch(editRow,editor,3);stretch(editRow,send,1.1f);add(keyPane,editRow);
        shortcuts=group(0);
        int[] codes={KeyEvent.KEYCODE_TAB,KeyEvent.KEYCODE_DPAD_LEFT,KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_DEL,KeyEvent.KEYCODE_ENTER};
        String[] labels={"Tab","←","→","退格","回车"};
        for(int i=0;i<codes.length;i++){
            final int code=codes[i];stretch(shortcuts,key(labels[i],v->command(KEY,0,0,code,null)),1);
        }
        add(keyPane,shortcuts);
    }
    boolean usesPaste(String s){
        if(s.length()>120)return true;
        for(int i=0;i<s.length();i++)if(s.charAt(i)<32||s.charAt(i)>126)return true;
        return false;
    }
    void submit(){
        if(preview){toast("预览模式不会发送或复制文字");return;}
        String s=editor.getText().toString();if(s.isEmpty()||busy)return;
        String state=Link.info();
        if(!state.startsWith("1 ")||state.contains("STOP_REQUESTED")||!state.contains("DESKTOP_ID="+id+"\n")){finish();return;}
        boolean paste=usesPaste(s);
        if(paste){
            ClipData clip=ClipData.newPlainText("折屏桌面",s);
            PersistableBundle extras=new PersistableBundle();
            extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true);
            clip.getDescription().setExtras(extras);
            getSystemService(android.content.ClipboardManager.class).setPrimaryClip(clip);
        }
        busy=true;send.setEnabled(false);
        command(paste?PASTE:TYPE,0,0,0,s);
    }

    final class TouchArea extends View implements PadGestures.Sink {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final PadGestures gestures=new PadGestures(this,ViewConfiguration.getDoubleTapTimeout());
        final float density=getResources().getDisplayMetrics().density;
        int clicksDone,dragStarts,releases,scrolls,moves;
        String tip="";
        long until;
        boolean used;
        final Runnable hold=()->{
            gestures.longPress();invalidate();
        };
        final Runnable glide=new Runnable(){
            public void run(){
                if(visible&&!typing&&gestures.glide())postDelayed(this,16);
            }
        };
        TouchArea(){
            super(RemoteActivity.this);
            setClickable(true);
            setContentDescription("触控板。轻点选择，连点两次打开，第二下按住滑动拖拽。双指滑动滚动，双指轻点右键。");
            GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff1a283b,0xff152233,0xff131e2e});
            bg.setCornerRadius(dp(19));bg.setStroke(dp(1),0xff30425b);setBackground(bg);
        }
        void abort(){
            removeCallbacks(hold);removeCallbacks(glide);
            gestures.cancel();setPressed(false);
            if(left!=null)left.setPressed(false);
            invalidate();
        }
        void button(boolean pressed){
            removeCallbacks(hold);removeCallbacks(glide);
            gestures.leftButton(pressed);invalidate();
        }
        void caption(String s){
            tip=s;until=SystemClock.uptimeMillis()+700;
            postInvalidateDelayed(730);
        }
        void tap(boolean rightButton){
            if(gestures.dragging())return;
            gestures.haltGlide();
            signal(rightButton?PadGestures.RIGHT:PadGestures.LEFT);
        }
        @Override public boolean performClick(){super.performClick();tap(false);return true;}
        @Override public void signal(int action){
            switch(action){
                case PadGestures.LEFT:
                    clicksDone++;command(CLICK,0,0,0,null);caption("左键");break;
                case PadGestures.RIGHT:
                    clicksDone++;command(RIGHT,0,0,0,null);caption("右键");break;
                case PadGestures.DOWN:
                    dragStarts++;command(DRAG,0,0,0,null);break;
                case PadGestures.UP:
                    releases++;command(UP,0,0,0,null);caption("已松开");break;
            }
            if(action!=PadGestures.UP)performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            invalidate();
        }
        @Override public void motion(float dx,float dy){
            moves++;
            command(MOVE,dx*motionGain,dy*motionGain,0,null);
        }
        @Override public void scroll(float horizontal,float vertical){
            scrolls++;command(SCROLL,horizontal*scrollGain,vertical*scrollGain,0,null);
            if(!tip.equals("滚动")||until<SystemClock.uptimeMillis()+300)caption("滚动");
            invalidate();
        }
        @Override protected void onDraw(Canvas c){
            int w=getWidth(),h=getHeight();
            p.setStyle(Paint.Style.FILL);p.setColor(0x303f7097);
            for(int x=dp(16);x<w-dp(8);x+=dp(20))for(int y=dp(16);y<h-dp(8);y+=dp(20))c.drawCircle(x,y,dp(1),p);
            if(preview&&wide){
                p.setTextAlign(Paint.Align.LEFT);p.setTextSize(dp(12));p.setColor(AMBER);
                c.drawText("预览模式",dp(16),dp(25),p);
            }
            p.setTextAlign(Paint.Align.CENTER);
            if(!used&&!gestures.dragging()){
                p.setTextSize(dp(15));p.setColor(WHITE);
                c.drawText("单指移动   ·   轻点选择   ·   双击打开",w/2f,h/2f-dp(12),p);
                p.setTextSize(dp(12));p.setColor(MUTED);
                c.drawText("双击按住拖拽   ·   双指滑动滚动   ·   双指轻点右键",w/2f,h/2f+dp(13),p);
            }
            if(gestures.dragging()||SystemClock.uptimeMillis()<until){
                p.setTextSize(dp(13));p.setColor(MINT);
                c.drawText(gestures.dragging()?"按住拖动":tip,w/2f,h-dp(19),p);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            float x=e.getX()/density,y=e.getY()/density;
            long t=e.getEventTime();
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    used=true;removeCallbacks(glide);removeCallbacks(hold);
                    gestures.begin(x,y,t);setPressed(true);postDelayed(hold,430);break;
                case MotionEvent.ACTION_POINTER_DOWN:
                    removeCallbacks(hold);
                    gestures.fingers(e.getPointerCount(),(x+e.getX(1)/density)*.5f,(y+e.getY(1)/density)*.5f,t);break;
                case MotionEvent.ACTION_MOVE:
                    if(gestures.twoFingers()){
                        if(e.getPointerCount()==2)gestures.wheel((x+e.getX(1)/density)*.5f,(y+e.getY(1)/density)*.5f,t);
                    }else gestures.move(x,y,t);
                    break;
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_UP:
                    removeCallbacks(hold);
                    if(gestures.isDown()){
                        boolean wheel=gestures.twoFingers();
                        gestures.end(t);setPressed(false);
                        if(wheel)postDelayed(glide,16);
                    }
                    break;
                case MotionEvent.ACTION_CANCEL:abort();break;
            }
            invalidate();return true;
        }
    }
    @Override public void dump(String prefix,FileDescriptor fd,PrintWriter out,String[] args){
        super.dump(prefix,fd,out,args);
        WindowInsets wi=page.getRootWindowInsets();
        out.println("FoldRemote preview="+preview+" keyboard="+typing+" rotation="+getDisplay().getRotation()+
            " imu="+(manual<0)+" ime="+(wi!=null&&wi.isVisible(WindowInsets.Type.ime()))+" page="+page.getWidth()+"x"+page.getHeight()+
            " usableEnd="+(page.getHeight()-page.getPaddingBottom())+" buttonHeight="+send.getHeight());
        if(touch.isShown()){
            int[] origin=new int[2];touch.getLocationOnScreen(origin);
            out.println("FoldRemote pad="+touch.getWidth()+"x"+touch.getHeight()+" origin="+origin[0]+","+origin[1]+
                " clicks="+touch.clicksDone+" drags="+touch.dragStarts+" releases="+touch.releases+" moves="+touch.moves+" scrolls="+touch.scrolls);
        }
        for(TextView v:new TextView[]{back,padTab,keyTab,rotate,auto,left,right,send}){
            if(!v.isShown())continue;
            int[] pos=new int[2];v.getLocationOnScreen(pos);
            out.println("FoldRemote "+v.getText()+" center="+(pos[0]+v.getWidth()/2)+","+(pos[1]+v.getHeight()/2));
        }
    }
}
