package punch.modern;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class PunchScreen extends Screen {
    final Modern adapter;
    public PunchScreen(Modern a){super(Text.literal("Punch Mods"));adapter=a;}
    @Override public boolean shouldPause(){return false;}
    @Override public void render(DrawContext d,int mx,int my,float delta){Modern.CORE.menu(Modern.canvas(d),width,height,mx,my);}
    @Override public boolean mouseClicked(double x,double y,int button){return Modern.CORE.click((int)x,(int)y,button,width,height);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){return Modern.CORE.drag((int)x,(int)y,width,height);}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){return Modern.CORE.scroll(vertical);}
    @Override public boolean mouseReleased(double x,double y,int button){Modern.CORE.release();return true;}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_RIGHT_SHIFT||key==GLFW.GLFW_KEY_ESCAPE){close();return true;}return super.keyPressed(key,scan,mods);}
    @Override public void close(){Modern.CORE.close();}
}
