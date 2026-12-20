package punch.modern.mixin;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import punch.modern.SocialText;
/** Decorates only the display copy of ordinary player chat, never the signed packet. */
@Mixin(ChatHud.class)
public class SocialChatMixin {
    @ModifyVariable(method="method_44811(Lnet/minecraft/class_2561;Lnet/minecraft/class_7469;Lnet/minecraft/class_7591;)V",at=@At("HEAD"),argsOnly=true,ordinal=0,remap=false,require=0)
    private Text punch$chatBadge(Text text){
        if(!(text.getContent() instanceof TranslatableTextContent)||MinecraftClient.getInstance().getNetworkHandler()==null)return text;
        TranslatableTextContent tr=(TranslatableTextContent)text.getContent();
        if(!"chat.type.text".equals(tr.getKey())||tr.getArgs().length!=2)return text;
        Object sender=tr.getArgs()[0];String name=sender instanceof Text?((Text)sender).getString():String.valueOf(sender);
        for(PlayerListEntry p:MinecraftClient.getInstance().getNetworkHandler().getPlayerList())if(p.getProfile().getName().equals(name))return SocialText.badge(p.getProfile().getId(),text);
        return text;
    }
}
