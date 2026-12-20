package punch.modern.mixin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punch.modern.Modern;
@Mixin(Screen.class)
public abstract class MenuMixin {
    @Invoker(value="method_37063",remap=false)
    public abstract Element punch$add(Element button);
    @Inject(method="method_25423(Lnet/minecraft/class_310;II)V",at=@At("RETURN"),remap=false)
    private void punch$menu(MinecraftClient mc,int w,int h,CallbackInfo ci){
        Screen s=(Screen)(Object)this;
        if(Modern.INSTANCE!=null&&(s instanceof TitleScreen||s instanceof GameMenuScreen)){
            java.util.List<int[]> bounds=new java.util.ArrayList<int[]>();
            for(Element el:s.children())if(el instanceof ClickableWidget){
                ClickableWidget b=(ClickableWidget)el;
                if(b.visible)bounds.add(new int[]{b.getX(),b.getY(),b.getWidth(),b.getHeight()});
            }
            int[] placement=punch.core.MenuPlacement.find(w,h,bounds);
            if(placement==null)return;
            int bx=placement[0],by=placement[1],bw=placement[2];
            punch$add(ButtonWidget.builder(Text.literal("Punch Mods"),button->Modern.INSTANCE.open(s)).dimensions(bx,by,bw,20).build());
        }
    }
}
