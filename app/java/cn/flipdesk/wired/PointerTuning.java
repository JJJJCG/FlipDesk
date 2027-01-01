package cn.flipdesk.wired;

/** No hidden Android APIs here. Shared bounds for settings, the display service and JVM tests. */
final class PointerTuning {
    static final int AUTO=0, SMALL=1, NORMAL=2, LARGE=3;
    static final int[] ZOOM={85,100,115,125};
    static int mode(int value){return value>=AUTO&&value<=LARGE?value:AUTO;}
    static int size(int mode,int outputHeight){
        int base=mode==SMALL?16:mode==LARGE?26:20;
        return Math.max(12,Math.round(base*outputHeight/1080f));
    }
    static int zoom(int value){
        for(int option:ZOOM)if(option==value)return option;
        return 100;
    }
    static int density(int base,int value){return Math.round(base*zoom(value)/100f);}
    static int speed(int value){return Math.max(40,Math.min(160,value));}
    static int scrollSteps(float x,float y){
        return Math.max(1,(int)Math.ceil(Math.max(Math.abs(x),Math.abs(y))));
    }
}
