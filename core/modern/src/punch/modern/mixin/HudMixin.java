package punch.modern.mixin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punch.modern.*;
@Mixin(InGameHud.class)
public abstract class HudMixin {
    @Inject(method="method_1753(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V",at=@At("RETURN"),remap=false)
    private void punch$hud(DrawContext d,RenderTickCounter tick,CallbackInfo ci){
        MinecraftClient c=MinecraftClient.getInstance();
        if(Modern.CORE!=null&&c.player!=null&&!c.options.hudHidden&&!(c.currentScreen instanceof PunchScreen))
            Modern.CORE.hud(Modern.canvas(d),c.getWindow().getScaledWidth(),c.getWindow().getScaledHeight(),false);
    }
    @Inject(method="method_1736(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V",at=@At("HEAD"),cancellable=true,remap=false)
    private void punch$crosshair(DrawContext d,RenderTickCounter tick,CallbackInfo ci){
        MinecraftClient c=MinecraftClient.getInstance();
        if(Modern.CORE!=null&&Modern.CORE.enabled("crosshair")&&c.player!=null&&!c.player.isSpectator()&&c.options.getPerspective().isFirstPerson()){Modern.CORE.drawCrosshair(Modern.canvas(d),c.getWindow().getScaledWidth(),c.getWindow().getScaledHeight());ci.cancel();}
    }
    @Inject(method="method_1757(Lnet/minecraft/class_332;Lnet/minecraft/class_266;)V",at=@At("HEAD"),cancellable=true,remap=false)
    private void punch$scoreBefore(DrawContext d,ScoreboardObjective objective,CallbackInfo ci){
        if(Modern.CORE==null)return;if(!Modern.CORE.enabled("scoreboard")){ci.cancel();return;}
        d.getMatrices().push();d.getMatrices().translate(Modern.CORE.scoreX(),Modern.CORE.scoreY(),0);
    }
    @Inject(method="method_1757(Lnet/minecraft/class_332;Lnet/minecraft/class_266;)V",at=@At("RETURN"),remap=false)
    private void punch$scoreAfter(DrawContext d,ScoreboardObjective objective,CallbackInfo ci){if(Modern.CORE!=null&&Modern.CORE.enabled("scoreboard"))d.getMatrices().pop();}
}
