package punch.modern;
import java.util.UUID;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.util.Identifier;
import punch.core.Social;
public final class SocialText {
    public static Text badge(UUID id,Text original){
        if(original==null||!Social.has(id))return original;
        return Text.literal("").append(Text.literal("\uE001").setStyle(Style.EMPTY.withFont(Identifier.of("punch","social")))).append(Text.literal(" ")).append(original.copy());
    }
}
