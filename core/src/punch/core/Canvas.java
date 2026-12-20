package punch.core;
public interface Canvas {
    void rect(int x,int y,int w,int h,int argb);
    void text(String text,int x,int y,int argb);
    int textWidth(String text);
    void pushScale(int x,int y,float scale);
    default void player(int x,int y,int scale,int dx,int dy){}
    void pop();
}
