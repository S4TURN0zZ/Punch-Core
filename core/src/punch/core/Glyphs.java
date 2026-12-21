package punch.core;

import java.util.ArrayList;
import java.util.List;

/** Original outlined interface icons, rasterized to coverage spans once at startup.
 *  No texture packs, pixel-art sprites or per-frame image decoding required. */
final class Glyphs {
    // 16-unit polylines; separate strokes use semicolons.
    private static final String[] PATHS={
        "2,3 14,3 14,11 2,11 2,3;8,11 8,14;5,14 11,14",
        "2,2 4,2 13,11 11,13 2,4 2,2;2,11 5,14;14,2 12,2 9,5;14,2 14,4 11,7;7,9 3,13",
        "10,2 12,3 11,5 9,5 8,3 10,2;7,6 9,6 11,9 14,9;9,6 7,10 4,11 2,14;7,10 10,12 9,15;7,6 4,8 2,8",
        "1,8 4,4 8,3 12,4 15,8 12,12 8,13 4,12 1,8;6,8 7,6 9,6 10,8 9,10 7,10 6,8",
        "2,13 2,10 4,10 4,13 2,13;7,13 7,7 9,7 9,13 7,13;12,13 12,3 14,3 14,13 12,13",
        "2,3 14,3 14,12 2,12 2,3;6,14 10,14;8,12 8,14",
        "8,1 14,4 14,12 8,15 2,12 2,4 8,1;2,4 8,8 14,4;8,8 8,15",
        "2,4 14,4;2,8 14,8;2,12 14,12;5,2 5,6;11,6 11,10;7,10 7,14",
        "8,1 10,4 14,3 13,7 15,9 12,11 12,14 8,13 4,14 4,11 1,9 3,7 2,3 6,4 8,1;6,8 7,6 9,6 10,8 9,10 7,10 6,8",
        "6,2 10,2 10,4 12,5 14,4 15,7 13,8 13,9 15,10 14,13 12,12 10,13 10,15 6,15 6,13 4,12 2,13 1,10 3,9 3,8 1,7 2,4 4,5 6,4 6,2;6,8 7,6 9,6 10,8 9,10 7,10 6,8",
        "6,2 10,2 10,6 6,6 6,2;1,8 5,8 5,12 1,12 1,8;6,8 10,8 10,12 6,12 6,8;11,8 15,8 15,12 11,12 11,8;3,14 13,14",
        "8,2 11,3 13,6 13,11 11,14 5,14 3,11 3,6 5,3 8,2;8,2 8,8;3,7 13,7",
        "5,2 11,2;6,2 6,6 2,13 3,14 13,14 14,13 10,6 10,2;4,10 12,10",
        "5,2 2,4 1,9 4,10 5,7 5,14 11,14 11,7 12,10 15,9 14,4 11,2 8,5 5,2",
        "2,12 2,9 4,5 8,3 12,5 14,9 14,12 2,12;8,10 11,6",
        "8,15 3,9 2,6 4,3 8,2 12,3 14,6 13,9 8,15;6,6 7,5 9,5 10,6 9,8 7,8 6,6",
        "3,5 5,2 7,5 9,2 11,5 13,2 14,11 12,13 4,13 2,11 2,2 3,5;5,8 5,11;8,8 8,11;11,8 11,11"
    };
    private static final int RES=32;
    private static final class Span {final int x,y,w,a; Span(int x,int y,int w,int a){this.x=x;this.y=y;this.w=w;this.a=a;}}
    private static final List<List<Span>> CACHE=new ArrayList<List<Span>>();
    static {
        for(String path:PATHS){
            List<double[]> segments=new ArrayList<double[]>();
            for(String sub:path.split(";")){
                String[] pts=sub.split(" ");double[] prev=null;
                for(String pt:pts){String[] vs=pt.split(",");double[] cur={Double.parseDouble(vs[0]),Double.parseDouble(vs[1])};if(prev!=null)segments.add(new double[]{prev[0],prev[1],cur[0],cur[1]});prev=cur;}
            }
            List<Span> spans=new ArrayList<Span>();
            for(int y=0;y<RES;y++){
                int start=0,last=0;
                for(int x=0;x<=RES;x++){
                    int a=0;
                    if(x<RES){
                        double px=(x+.5)/2,py=(y+.5)/2,min=100;
                        for(double[] l:segments){
                            double dx=l[2]-l[0],dy=l[3]-l[1],den=dx*dx+dy*dy;
                            double t=den==0?0:Math.max(0,Math.min(1,((px-l[0])*dx+(py-l[1])*dy)/den));
                            min=Math.min(min,Math.hypot(px-l[0]-t*dx,py-l[1]-t*dy));
                        }
                        a=(int)Math.max(0,Math.min(255,(1.0-min)*255*2));
                        a=Math.min(255,(a+16)/32*32);
                    }
                    if(a!=last){if(last>0)spans.add(new Span(start,y,x-start,last));start=x;last=a;}
                }
            }
            CACHE.add(spans);
        }
    }
    static void draw(Canvas d,int x,int y,int index,int col,float size){
        if(d instanceof UiFrame){
            java.awt.Graphics2D g=(java.awt.Graphics2D)((UiFrame)d).graphics().create();try{g.translate(x,y);g.scale(size/16f,size/16f);g.setColor(new java.awt.Color(col,true));g.setStroke(new java.awt.BasicStroke(1.55f,java.awt.BasicStroke.CAP_ROUND,java.awt.BasicStroke.JOIN_ROUND));
                for(String sub:PATHS[Math.floorMod(index,PATHS.length)].split(";")){java.awt.geom.Path2D path=new java.awt.geom.Path2D.Float();boolean first=true;for(String point:sub.split(" ")){String[] xy=point.split(",");float px=Float.parseFloat(xy[0]),py=Float.parseFloat(xy[1]);if(first){path.moveTo(px,py);first=false;}else path.lineTo(px,py);}g.draw(path);}
            }finally{g.dispose();}return;
        }
        d.pushScale(x,y,size/RES);
        for(Span s:CACHE.get(Math.floorMod(index,CACHE.size())))d.rect(s.x,s.y,s.w,1,((s.a*(col>>>24)/255)<<24)|(col&0xffffff));
        d.pop();
    }
}
