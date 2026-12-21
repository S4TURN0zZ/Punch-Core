package punch.core;
public interface Canvas {
    void rect(int x,int y,int w,int h,int argb);
    void text(String text,int x,int y,int argb);
    int textWidth(String text);
    void pushScale(int x,int y,float scale);
    default void player(int x,int y,int scale,int dx,int dy){}
    default void bitmap(java.awt.image.BufferedImage image,int x,int y,int w,int h){
        // Non-GL test/fallback canvas. Production adapters upload this surface as one texture.
        for(int yy=0;yy<h;yy++){int start=0,last=0;for(int xx=0;xx<=w;xx++){int c=xx==w?0:image.getRGB(xx*image.getWidth()/w,yy*image.getHeight()/h);if(c!=last){if((last>>>24)!=0)rect(x+start,y+yy,xx-start,1,last);start=xx;last=c;}}}
    }
    void pop();
}
