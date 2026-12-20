package punch.modern.mixin;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punch.modern.Modern;
@Mixin(MinecraftClient.class)
public abstract class TickMixin {
    @Inject(method="method_1574()V",at=@At("RETURN"),remap=false)
    private void punch$tick(CallbackInfo ci){Modern.tickGame();}
}
