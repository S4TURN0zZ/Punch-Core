package punch.core;

import com.google.gson.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.*;
import javax.imageio.ImageIO;

/** Rotating data-only model preview. Uses skin UVs, a depth-sorted mesh, and clipped geometry. */
public final class Wardrobe {
    private static final int[][] FACES={{0,1,3,2},{5,4,6,7},{4,0,2,6},{1,5,7,3},{2,3,7,6},{4,5,1,0}};
    private static final int[] SHADE={0x00000000,0x28000000,0x38000000,0x18000000,0x16ffffff,0x50000000};
    private static final class Box {double x,y,z,a,b,c;int color,u,v;boolean skin;Box(double x,double y,double z,double a,double b,double c,int color,int u,int v,boolean skin){this.x=x;this.y=y;this.z=z;this.a=a;this.b=b;this.c=c;this.color=color;this.u=u;this.v=v;this.skin=skin;}}
    private static final class Face {double[][] p;double depth;int color,side;int[] uv;Face(double[][] p,double depth,int color,int side,int[] uv){this.p=p;this.depth=depth;this.color=color;this.side=side;this.uv=uv;}}
    private static final BufferedImage DEFAULT=loadDefault();
    private static BufferedImage loadDefault(){try(java.io.InputStream in=Wardrobe.class.getResourceAsStream("/assets/punch/textures/preview-skin.png")){return ImageIO.read(in);}catch(Exception e){return null;}}
    private BufferedImage skin=DEFAULT;
    private String skinValue="";
    public void setSkin(String encoded){
        if(encoded==null)encoded="";if(encoded.equals(skinValue))return;skinValue=encoded;skin=DEFAULT;
        try{if(encoded.length()>45000||!encoded.startsWith("data:image/png;base64,"))return;BufferedImage b=ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(encoded.substring(22))));if(b!=null&&b.getWidth()==64&&(b.getHeight()==64||b.getHeight()==32))skin=b;}catch(Exception ignored){}
    }
    public static boolean supported(JsonObject model){try{return model!=null&&model.get("schema").getAsInt()==1&&model.getAsJsonArray("parts").size()<=32;}catch(Exception e){return false;}}
    public void render(Graphics2D root,int x,int y,int w,int h,double yaw,double pitch,double zoom,double shiftX,double shiftY,boolean slim,JsonArray models){
        Graphics2D g=(Graphics2D)root.create();try{
            g.clip(new RoundRectangle2D.Double(x,y,w,h,12,12));g.setPaint(new GradientPaint(x,y,new Color(35,41,52),x+w,y+h,new Color(15,19,25)));g.fillRect(x,y,w,h);
            g.setColor(new Color(255,255,255,13));for(int i=0;i<7;i++){int yy=y+h-10-i*9;g.drawLine(x+9,yy,x+w-9,yy);}g.setColor(new Color(0,0,0,75));g.fill(new Ellipse2D.Double(x+w*.17,y+h*.83,w*.66,15));
            double aw=slim?3:4;
            java.util.List<Box> boxes=new ArrayList<>();
            boxes.add(new Box(-4,24,-4,8,8,8,0xffc69b7b,0,0,true));boxes.add(new Box(-4,12,-2,8,12,4,0xffd9a92a,16,16,true));
            boxes.add(new Box(-4-aw,12,-2,aw,12,4,0xffd9a92a,40,16,true));boxes.add(new Box(4,12,-2,aw,12,4,0xffd9a92a,skin!=null&&skin.getHeight()==32?40:32,skin!=null&&skin.getHeight()==32?16:48,true));
            boxes.add(new Box(-4,0,-2,4,12,4,0xff353e55,0,16,true));boxes.add(new Box(0,0,-2,4,12,4,0xff353e55,skin!=null&&skin.getHeight()==32?0:16,skin!=null&&skin.getHeight()==32?16:48,true));
            if(models!=null)for(JsonElement el:models){if(boxes.size()>=102)break;try{JsonObject model=el.getAsJsonObject();if(!supported(model))continue;for(JsonElement part:model.getAsJsonArray("parts")){if(boxes.size()>=102)break;JsonObject p=part.getAsJsonObject();JsonArray o=p.getAsJsonArray("origin"),s=p.getAsJsonArray("size");double[] v=new double[6];for(int i=0;i<3;i++){v[i]=o.get(i).getAsDouble();v[i+3]=s.get(i).getAsDouble();if(!Double.isFinite(v[i])||Math.abs(v[i])>40||!Double.isFinite(v[i+3])||v[i+3]<.1||v[i+3]>40||Math.abs(v[i]+v[i+3])>72)throw new IllegalArgumentException();}String color=p.get("color").getAsString();if(!color.matches("#[0-9a-fA-F]{6}"))continue;boxes.add(new Box(v[0],v[1],v[2],v[3],v[4],v[5],0xff000000|Integer.parseInt(color.substring(1),16),0,0,false));}}catch(Exception ignored){}}
            double co=Math.cos(yaw),si=Math.sin(yaw),cp=Math.cos(pitch),sp=Math.sin(pitch),scale=Math.min(w/27.0,h/40.0)*zoom;
            java.util.List<Face> faces=new ArrayList<>();
            for(Box b:boxes){
                double[][] pts=new double[8][3];for(int i=0;i<8;i++){double xx=b.x+((i&1)>0?b.a:0),yy=b.y+((i&2)>0?b.b:0)-16,zz=b.z+((i&4)>0?b.c:0),u=xx*co-zz*si,v=xx*si+zz*co;pts[i]=new double[]{x+w*.5+u*scale+shiftX,y+h*.49-(yy*cp-v*sp)*scale+shiftY,yy*sp+v*cp};}
                int a=(int)b.a,bb=(int)b.b,c=(int)b.c,u=b.u,v=b.v;int[][] uv={{u+c,v+c,a,bb},{u+c+a+c,v+c,a,bb},{u,v+c,c,bb},{u+c+a,v+c,c,bb},{u+c,v,a,c},{u+c+a,v,a,c}};
                for(int i=0;i<6;i++){double[][] poly=new double[4][];double dep=0;for(int j=0;j<4;j++){poly[j]=pts[FACES[i][j]];dep+=poly[j][2];}faces.add(new Face(poly,dep/4,b.color,i,b.skin?uv[i]:null));}
            }
            Collections.sort(faces,Comparator.comparingDouble(f->-f.depth));
            for(Face f:faces){double[][] p=f.p;Path2D path=new Path2D.Double();path.moveTo(p[0][0],p[0][1]);for(int j=1;j<4;j++)path.lineTo(p[j][0],p[j][1]);path.closePath();g.setColor(new Color(f.color,true));g.fill(path);
                if(skin!=null&&f.uv!=null){int[] u=f.uv;if(u[2]>0&&u[3]>0&&u[0]>=0&&u[1]>=0&&u[0]+u[2]<=64&&u[1]+u[3]<=skin.getHeight()){Graphics2D t=(Graphics2D)g.create();try{t.clip(path);t.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);double[] tl=p[2],tr=p[3],bl=p[1]; // face-local mapping, preserved for all rotations
                    // bottom-left, bottom-right, top-right, top-left order; derive UV basis
                    tl=p[3];tr=p[2];bl=p[0];
                    AffineTransform at=new AffineTransform((tr[0]-tl[0])/u[2],(tr[1]-tl[1])/u[2],(bl[0]-tl[0])/u[3],(bl[1]-tl[1])/u[3],tl[0],tl[1]);t.drawImage(skin.getSubimage(u[0],u[1],u[2],u[3]),at,null);
                }finally{t.dispose();}}}
                g.setColor(new Color(SHADE[f.side],true));g.fill(path);
            }
        }finally{g.dispose();}
    }
}
