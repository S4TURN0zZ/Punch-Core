package punch.core;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayDeque;

/** A single antialiased menu surface, with no Minecraft bitmap font or per-glyph GL calls. */
public final class UiFrame implements Canvas {
    public static final int W=590,H=332,SCALE=2;
    public final BufferedImage image=new BufferedImage(W*SCALE,H*SCALE,BufferedImage.TYPE_INT_ARGB);
    private Graphics2D g;
    private static long revision;public static long revision(){return revision;}
    private final ArrayDeque<AffineTransform> transforms=new ArrayDeque<>();
    private static Font load(String path,int style) {
        try(InputStream in=UiFrame.class.getResourceAsStream(path)){return Font.createFont(Font.TRUETYPE_FONT,in).deriveFont(9.5f);}
        catch(Exception e){return new Font(Font.SANS_SERIF,style,10);}
    }
    static final Font FONT=load("/assets/punch/fonts/inter.ttf",Font.PLAIN), BOLD=load("/assets/punch/fonts/inter-bold.ttf",Font.BOLD);
    public void begin(){revision++;
        g=image.createGraphics();g.setComposite(AlphaComposite.Src);g.setColor(new Color(0xff14171c,true));g.fillRect(0,0,image.getWidth(),image.getHeight());g.setComposite(AlphaComposite.SrcOver);
        g.scale(SCALE,SCALE);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);g.setFont(FONT);transforms.clear();
    }
    public void end(){g.dispose();g=null;}
    public Graphics2D graphics(){return g;}
    public void rect(int x,int y,int w,int h,int a){if(w<=0||h<=0)return;g.setColor(new Color(a,true));g.fillRect(x,y,w,h);}
    public void round(int x,int y,int w,int h,int a,int radius){if(w<=0||h<=0)return;g.setColor(new Color(a,true));g.fill(new RoundRectangle2D.Float(x,y,w,h,radius,radius));}
    public void text(String t,int x,int y,int a){g.setFont(FONT);g.setColor(new Color(a,true));g.drawString(t,x,y+8);}
    public void title(String t,int x,int y,int a){g.setFont(BOLD.deriveFont(11f));g.setColor(new Color(a,true));g.drawString(t,x,y+9);g.setFont(FONT);}
    public int textWidth(String t){return (int)Math.ceil(FONT.getStringBounds(t,g.getFontRenderContext()).getWidth());}
    public void pushScale(int x,int y,float s){transforms.push(g.getTransform());g.translate(x,y);g.scale(s,s);}
    public void pop(){g.setTransform(transforms.pop());}
}
