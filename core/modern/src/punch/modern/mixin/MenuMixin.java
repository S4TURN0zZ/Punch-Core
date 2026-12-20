package punch.modern.mixin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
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
            int bw=200,bx=w/2-100,by=Math.min(h-23,s instanceof TitleScreen?h/4+144:h/4+152);
            punch$add(ButtonWidget.builder(Text.literal("Punch Mods"),button->Modern.INSTANCE.open(s)).dimensions(bx,by,bw,20).build());
        }
    }
}
