package cn.flipdesk.wired;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.EditText;

/** Disposable local receiver. Only our app UID can receive its fixed test sequence. */
public final class InputProbe extends Activity {
    static class Report {
        final int id;
        volatile int seen,result;
        volatile String step="launch";
        Report(int id){this.id=id;}
    }
    static volatile Report current;
    Report record;
    final Handler ui=new Handler(Looper.getMainLooper());
    boolean began;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        record=current;
        if(record==null||record.id<2||record.id!=getDisplay().getDisplayId()){
            if(record!=null)record.step="wrongDisplay";
            finish();return;
        }
        record.step="created";
        EditText view=new EditText(this){
            @Override public boolean dispatchKeyEventPreIme(KeyEvent k){
                if(k.getKeyCode()==KeyEvent.KEYCODE_7 && k.getAction()==0){record.seen|=16;record.step="preIme";}
                return super.dispatchKeyEventPreIme(k);
            }
            @Override protected void onTextChanged(CharSequence s,int start,int before,int count){
                if(record!=null&&"7".contentEquals(s)){record.seen|=16;record.step="typed";}
            }
        };
        view.setHint("折屏桌面   ·   输入自检");view.setGravity(Gravity.CENTER);
        view.setShowSoftInputOnFocus(false);
        view.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        view.setSaveEnabled(false);
        view.setSingleLine(true);
        view.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        view.setTextColor(0xff79e6c5);view.setBackgroundColor(0xff182335);
        view.setFocusableInTouchMode(true);setContentView(view);view.requestFocus();
        ui.postDelayed(()->{if(!isFinishing()&&!isDestroyed())finishAndRemoveTask();},2800);
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(!focus||began||record==null||isFinishing())return;
        record.step="focus";
        began=true;
        ui.postDelayed(()->{
            if(isFinishing()||isDestroyed()||!hasWindowFocus()||record.id!=getDisplay().getDisplayId())return;
            View v=getWindow().getDecorView();
            int[] pos=new int[2];v.getLocationOnScreen(pos);
            int x=pos[0]+v.getWidth()/2,y=pos[1]+v.getHeight()/2;
            record.step="send";
            new Thread(()->{
                try{record.result=Link.service.control(record.id,DeskInput.CHECK,x,y,0,null);}
                catch(Throwable ignored){record.result=-1;}
            },"Local-receiver-test").start();
        },540);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN)record.seen|=1;
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE)record.seen|=2;
        if(e.getActionMasked()==MotionEvent.ACTION_UP)record.seen|=4;
        return true;
    }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_SCROLL && e.getAxisValue(MotionEvent.AXIS_HSCROLL)!=0
                && e.getAxisValue(MotionEvent.AXIS_VSCROLL)!=0)record.seen|=8;
        return true;
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(e.getKeyCode()==KeyEvent.KEYCODE_7 && e.getAction()==KeyEvent.ACTION_DOWN){record.seen|=16;record.step="key";}
        return super.dispatchKeyEvent(e);
    }
    static Report launch(Activity owner,int id){
        Report report=new Report(id);current=report;
        try{
            Intent i=new Intent(owner,InputProbe.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
            ActivityOptions options=ActivityOptions.makeBasic().setLaunchDisplayId(id);
            owner.startActivity(i,options.toBundle());
        }catch(Exception e){report.step=e.getClass().getSimpleName();}
        return report;
    }
}
