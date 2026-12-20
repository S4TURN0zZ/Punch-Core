package punch.core;
import java.util.List;
public final class MenuPlacement {
    private MenuPlacement(){}
    /** Return available location below centered native controls. Side position only
     *  on unusually short screens, and never overlap existing buttons. */
    public static int[] find(int w,int h,List<int[]> rects){
        int bw=Math.min(200,w-12),x=(w-bw)/2,by=0;
        if(bw<80||h<40)return null;
        for(int[] r:rects)if(r[0]<x+bw&&r[0]+r[2]>x)by=Math.max(by,r[1]+r[3]+4);
        if(by>=8&&by+20<=h-12&&free(x,by,bw,20,rects))return new int[]{x,by,bw};
        // Native UI may consume most of a low-resolution screen. Do not cover it.
        for(int yy=h-32;yy>=8;yy-=4)if(free(x,yy,bw,20,rects))return new int[]{x,yy,bw};
        int narrow=Math.min(110,(w-bw)/2-12);
        if(narrow>=80)for(int yy=h-32;yy>=8;yy-=4){
            if(free(w-narrow-6,yy,narrow,20,rects))return new int[]{w-narrow-6,yy,narrow};
            if(free(6,yy,narrow,20,rects))return new int[]{6,yy,narrow};
        }
        return null;
    }
    static boolean free(int x,int y,int w,int h,List<int[]> rects){
        for(int[] r:rects)if(x<r[0]+r[2]+2&&x+w>r[0]-2&&y<r[1]+r[3]+2&&y+h>r[1]-2)return false;
        return true;
    }
}
