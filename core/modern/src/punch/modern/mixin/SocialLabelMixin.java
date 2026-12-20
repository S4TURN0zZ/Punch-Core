package punch.modern.mixin;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import punch.modern.SocialText;
@Mixin(EntityRenderer.class)
public class SocialLabelMixin {
    @ModifyVariable(method="method_3926(Lnet/minecraft/class_1297;Lnet/minecraft/class_2561;Lnet/minecraft/class_4587;Lnet/minecraft/class_4597;IF)V",at=@At("HEAD"),argsOnly=true,ordinal=0,remap=false)
    private Text punch$badge(Text value,Entity entity,Text original,MatrixStack matrices,VertexConsumerProvider vertices,int light,float delta){
        return entity instanceof PlayerEntity && (value.getString().contains(((PlayerEntity)entity).getGameProfile().getName())||value.getString().equals(entity.getDisplayName().getString()))?SocialText.badge(entity.getUuid(),value):value;
    }
}
