package punch.core;
import java.nio.file.*;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import com.google.gson.*;
public final class StudioRender {
 static final class P implements Platform {
  final Path p;P(Path p){this.p=p;}public Path configDir(){return p;}public boolean playing(){return true;}public boolean mouseDown(int n){return false;}public boolean keyDown(int n){return false;}public int fps(){return 144;}public Set<String> supported(){return new HashSet<>(Arrays.asList(Core.IDS));}public Map<String,String> snapshot(){return Collections.emptyMap();}public String worldKey(){return "demo";}public double[] position(){return new double[]{0,64,0};}public boolean dead(){return false;}public void close(){}public void openPacks(){}public void openOptions(){}
 }
 static class Capture implements Canvas{
  BufferedImage image;public void rect(int x,int y,int w,int h,int c){}public void text(String s,int x,int y,int c){}public int textWidth(String s){return s.length()*6;}public void pushScale(int x,int y,float s){}public void pop(){}public void bitmap(BufferedImage b,int x,int y,int w,int h){image=b;}
 }
 static void req(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  Path dir=Files.createTempDirectory("studio-test");Core core=new Core(new P(dir));Capture capture=new Capture();
  String json="{\"username\":\"PunchPlayer\",\"verified_at\":"+(System.currentTimeMillis()/1000)+",\"inventory\":{\"items\":[{\"id\":\"crown\",\"category\":\"Headbands\",\"name\":\"Golden crown\"}],\"equipped\":{\"Headbands\":\"crown\"}},\"models\":{\"crown\":{\"schema\":1,\"parts\":[{\"origin\":[-5,32,-5],\"size\":[10,2,10],\"color\":\"#ffcc44\"}]}}}";
  Files.write(dir.resolve("punch-account-display.json"),json.getBytes("UTF-8"));
  core.open();core.menu(capture,1180,664,0,0);req(capture.image!=null);ImageIO.write(capture.image,"PNG",new java.io.File(args[0]+"/hud.png"));
  core.openCosmetics();core.menu(capture,1180,664,0,0);ImageIO.write(capture.image,"PNG",new java.io.File(args[0]+"/wardrobe.png"));int before=core.previewYaw;
  int x=core.left+(int)(320*core.zoom),y=core.up+(int)(155*core.zoom);req(core.click(x,y,0,1180,664));req(core.drag(x+40,y+10,1180,664));core.release();req(core.previewYaw!=before);req(core.scroll(1));req(core.previewScale==110);
  req(core.click(x,y,1,1180,664));req(core.drag(x+15,y+10,1180,664));core.release();req(core.panX!=0);core.menu(capture,1180,664,0,0);ImageIO.write(capture.image,"PNG",new java.io.File(args[0]+"/rotated.png"));
  Files.deleteIfExists(dir.resolve("punch-account-display.json"));Files.deleteIfExists(dir);System.out.println("Model studio + GUI render + drag, pan, zoom OK");
 }
}
