package punch.modern.mixin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punch.modern.Modern;
import punch.core.*;
@Mixin(LivingEntityRenderer.class)
public abstract class CosmeticModelMixin {
    // Before vanilla pops the body matrix: the mesh uses the same translation, scale and orientation.
    @Inject(method="method_4054(Lnet/minecraft/class_1309;FFLnet/minecraft/class_4587;Lnet/minecraft/class_4597;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/class_4587;method_22909()V",shift=At.Shift.BEFORE),remap=false,require=0)
    private void punch$cosmetic(LivingEntity entity,float yaw,float tick,MatrixStack matrices,VertexConsumerProvider vertices,int light,CallbackInfo ci){
        if(Modern.CORE==null||!(entity instanceof PlayerEntity)||entity.isInvisible()||entity.isSpectator())return;
        boolean own=entity==MinecraftClient.getInstance().player;
        java.util.List<WorldModels.Cube> cubes=own?Modern.CORE.localModels():Social.models(entity.getUuid());
        if(cubes.isEmpty())return;
        VertexConsumer b=vertices.getBuffer(RenderLayer.getEntitySolid(Identifier.of("punch","textures/solid.png")));
        WorldModels.draw(cubes,(x,y,z,c,nx,ny,nz)->b.vertex(matrices.peek().getPositionMatrix(),x,y,z).color((c>>16)&255,(c>>8)&255,c&255,255).texture(.5f,.5f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(matrices.peek(),nx,ny,nz));
    }
}
