package cn.flipdesk.wired;
interface IDesk {
    void destroy() = 16777114;
    boolean start(int mode, int preset, int zoom, IBinder owner) = 1;
    String status() = 2;
    void stopDesk() = 3;
    int control(int desktop, int op, float x, float y, int code, String text) = 4;
}
