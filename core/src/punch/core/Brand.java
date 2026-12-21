package punch.core;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.InputStream;
final class Brand {
    static final BufferedImage ICON=load();
    static BufferedImage load(){try(InputStream i=Brand.class.getResourceAsStream("/assets/punch/textures/font/badge.png")){return ImageIO.read(i);}catch(Exception e){return null;}}
    static void draw(Graphics2D g,int x,int y,int s){if(ICON!=null){g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(ICON,x,y,s,s,null);}}
}
