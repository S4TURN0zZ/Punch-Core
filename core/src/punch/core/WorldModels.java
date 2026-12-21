package punch.core;
import java.util.*;
import com.google.gson.*;

/** Bounded, static colored cosmetic geometry. Values originate in the validated display bridge. */
public final class WorldModels {
 public static final class Cube {
  public final float[] p;public final int color;
  Cube(float[] p,int color){this.p=p;this.color=color;}
 }
 public interface Sink {void vertex(float x,float y,float z,int color,float nx,float ny,float nz);}
 public static List<Cube> parse(JsonArray parts){
  List<Cube> out=new ArrayList<>();if(parts==null)return out;
  for(JsonElement e:parts){if(out.size()>=64)break;try{
   JsonObject b=e.getAsJsonObject();JsonArray o=b.getAsJsonArray("origin"),s=b.getAsJsonArray("size");if(o.size()!=3||s.size()!=3)continue;
   float[] p=new float[6];boolean ok=true;for(int i=0;i<3;i++){float a=o.get(i).getAsFloat(),v=s.get(i).getAsFloat();if(!Float.isFinite(a)||!Float.isFinite(v)||Math.abs(a)>40||v<.1f||v>40||Math.abs(a+v)>72){ok=false;break;}p[i]=a;p[i+3]=a+v;}String c=b.get("color").getAsString();if(ok&&c.matches("#[0-9a-fA-F]{6}"))out.add(new Cube(p,0xff000000|Integer.parseInt(c.substring(1),16)));
  }catch(Exception ignored){}}
  return Collections.unmodifiableList(out);
 }
 static final int[][] FACES={{0,2,3,1},{4,5,7,6},{0,4,6,2},{1,3,7,5},{2,6,7,3},{0,1,5,4}};
 static final float[][] NORMALS={{0,0,-1},{0,0,1},{-1,0,0},{1,0,0},{0,-1,0},{0,1,0}};
 public static void draw(List<Cube> cubes,Sink sink){
  for(Cube c:cubes){float[] p=c.p;for(int face=0;face<6;face++){float[] n=NORMALS[face];for(int j=3;j>=0;j--){int i=FACES[face][j];
   float x=p[(i&1)==0?0:3]/16f,y=(24-p[(i&2)==0?1:4])/16f,z=p[(i&4)==0?2:5]/16f;
   sink.vertex(x,y,z,c.color,n[0],n[1],n[2]);
  }}}
 }
}
