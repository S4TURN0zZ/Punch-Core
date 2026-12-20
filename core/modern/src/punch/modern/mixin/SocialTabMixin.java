package punch.modern.mixin;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import punch.modern.SocialText;
@Mixin(PlayerListHud.class)
public class SocialTabMixin {
    @Inject(method="method_1918(Lnet/minecraft/class_640;)Lnet/minecraft/class_2561;",at=@At("RETURN"),cancellable=true,remap=false)
    private void punch$badge(PlayerListEntry entry,CallbackInfoReturnable<Text> ci){
        ci.setReturnValue(SocialText.badge(entry.getProfile().getId(),ci.getReturnValue()));
    }
}
