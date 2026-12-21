package punch.legacy;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
public final class PunchScreen extends GuiScreen {
    @Override public void func_146274_d() {super.func_146274_d();int wheel=org.lwjgl.input.Mouse.getEventDWheel();if(wheel!=0)Legacy.core.scroll(wheel);}
    @Override public boolean func_73868_f(){return false;}
    @Override public void func_73863_a(int x,int y,float tick){Legacy.core.menu(Legacy.canvas(),field_146294_l,field_146295_m,x,y);}
    @Override protected void func_73864_a(int x,int y,int b){Legacy.core.click(x,y,b,field_146294_l,field_146295_m);}
    @Override protected void func_146273_a(int x,int y,int b,long delta){Legacy.core.drag(x,y,field_146294_l,field_146295_m);}
    @Override protected void func_146286_b(int x,int y,int b){Legacy.core.release();}
    @Override protected void func_73869_a(char c,int k){if(k==Keyboard.KEY_ESCAPE||k==Keyboard.KEY_RSHIFT){Legacy.core.close();}}
}
