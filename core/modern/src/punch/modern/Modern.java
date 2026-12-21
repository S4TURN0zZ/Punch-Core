package punch.modern;

import java.util.*;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import punch.core.*;

public final class Modern implements ClientModInitializer,Platform {
    public static Modern INSTANCE;
    public static Core CORE;
    private Screen parent;
    boolean shift=false;
    final Set<String> ids=Collections.unmodifiableSet(new HashSet<String>(Arrays.asList("fps","keys","cps","ping","xyz","armor","effects","direction","memory","clock","session","held","biome","scoreboard","waypoint","crosshair")));
    MinecraftClient mc(){return MinecraftClient.getInstance();}
    @Override public void onInitializeClient(){INSTANCE=this;CORE=new Core(this);}
    boolean cosmeticsDown=false;
    public static void tickGame(){
        if(INSTANCE==null)return;Modern a=INSTANCE;MinecraftClient c=a.mc();
        boolean down=GLFW.glfwGetKey(c.getWindow().getHandle(),GLFW.GLFW_KEY_RIGHT_SHIFT)==GLFW.GLFW_PRESS;
        if(down&&!a.shift&&c.currentScreen==null&&c.player!=null)a.open(null);
        a.shift=down;boolean cos=GLFW.glfwGetKey(c.getWindow().getHandle(),CORE.cosmeticsKey())==GLFW.GLFW_PRESS;
        if(cos&&!a.cosmeticsDown&&c.currentScreen==null&&c.player!=null){a.open(null);CORE.openCosmetics();}a.cosmeticsDown=cos;CORE.tick();
        List<UUID> socialRoster=new ArrayList<>();if(c.getNetworkHandler()!=null)for(PlayerListEntry e:c.getNetworkHandler().getPlayerList())socialRoster.add(e.getProfile().getId());
        Social.tick(a.configDir(),c.player==null||c.world==null?null:c.player.getUuid(),socialRoster);
    }
    public void open(Screen from){parent=from;CORE.open();mc().setScreen(new PunchScreen(this));}
    @Override public Path configDir(){return mc().runDirectory.toPath().resolve("config");}
    @Override public boolean playing(){return mc().player!=null&&mc().world!=null;}
    @Override public boolean mouseDown(int i){return GLFW.glfwGetMouseButton(mc().getWindow().getHandle(),i)==GLFW.GLFW_PRESS;}
    @Override public boolean keyDown(int k){switch(k){case 0:return mc().options.forwardKey.isPressed();case 1:return mc().options.leftKey.isPressed();case 2:return mc().options.backKey.isPressed();case 3:return mc().options.rightKey.isPressed();default:return mc().options.jumpKey.isPressed();}}
    @Override public int fps(){return mc().getCurrentFps();}
    @Override public Set<String> supported(){return ids;}
    @Override public Map<String,String> snapshot(){
        Map<String,String> m=new HashMap<String,String>();MinecraftClient c=mc();if(c.player==null||c.world==null)return m;
        m.put("xyz",String.format(Locale.ROOT,"XYZ %.0f / %.0f / %.0f",c.player.getX(),c.player.getY(),c.player.getZ()));
        PlayerListEntry row=c.getNetworkHandler()==null?null:c.getNetworkHandler().getPlayerListEntry(c.player.getUuid());
        m.put("ping",c.isInSingleplayer()?"Local":row==null?"Ping —":row.getLatency()+" ms");
        StringBuilder arm=new StringBuilder("Armor ");for(ItemStack stack:c.player.getArmorItems()){if(stack.isEmpty()){arm.append("— ");continue;}int max=stack.getMaxDamage();arm.append(max>0?Math.round(100f*(max-stack.getDamage())/max):100).append("% ");}
        m.put("armor",arm.toString());
        StringBuilder effects=new StringBuilder();for(StatusEffectInstance effect:c.player.getStatusEffects()){if(effects.length()>0)effects.append(" · ");effects.append(effect.getEffectType().value().getName().getString()).append(" ").append(Math.max(0,effect.getDuration()/20)).append("s");}
        m.put("effects",effects.length()==0?"Sin efectos":effects.toString());
        m.put("direction","Rumbo "+c.player.getHorizontalFacing().asString().toUpperCase(Locale.ROOT));
        long t=(c.world.getTimeOfDay()+6000)%24000; m.put("clock",String.format(Locale.ROOT,"Mundo %02d:%02d",t/1000,(t%1000)*60/1000));
        ItemStack held=c.player.getMainHandStack();m.put("held",held.isEmpty()?"Mano vacía":held.getName().getString()+" ×"+held.getCount()+(held.isDamageable()?" · "+(held.getMaxDamage()-held.getDamage()):""));
        m.put("biome","Bioma "+c.world.getBiome(c.player.getBlockPos()).getKey().map(k->k.getValue().getPath()).orElse("—"));
        return m;
    }
    @Override public String worldKey(){MinecraftClient c=mc();if(!playing())return "";String loc=c.getCurrentServerEntry()!=null?c.getCurrentServerEntry().address:c.getServer()!=null?c.getServer().getSaveProperties().getLevelName():"local";return loc+"/"+c.world.getRegistryKey().getValue();}
    @Override public double[] position(){return playing()?new double[]{mc().player.getX(),mc().player.getY(),mc().player.getZ()}:null;}
    @Override public boolean dead(){return playing()&&mc().player.getHealth()<=0;}
    @Override public void close(){mc().setScreen(parent);}
    @Override public void openOptions(){MinecraftClient c=mc();c.setScreen(new OptionsScreen(c.currentScreen,c.options));}
    @Override public void openPacks(){MinecraftClient c=mc();Screen back=c.currentScreen;c.setScreen(new PackScreen(c.getResourcePackManager(),manager->{c.options.refreshResourcePacks(manager);c.setScreen(back);},c.getResourcePackDir(),Text.translatable("resourcePack.title")));}
    static net.minecraft.client.texture.NativeImageBackedTexture menuTexture;
    static net.minecraft.util.Identifier menuTextureId;
    static long menuVersion=-1;
    public static Canvas canvas(DrawContext d){return new Canvas(){
        public void rect(int x,int y,int w,int h,int a){d.fill(x,y,x+w,y+h,a);}
        public void text(String t,int x,int y,int a){d.drawText(MinecraftClient.getInstance().textRenderer,t,x,y,a,false);}
        public int textWidth(String t){return MinecraftClient.getInstance().textRenderer.getWidth(t);}
        public void player(int x,int y,int scale,int dx,int dy){if(MinecraftClient.getInstance().player!=null)net.minecraft.client.gui.screen.ingame.InventoryScreen.drawEntity(d,x-scale,y-2*scale-6,x+scale,y+6,scale,0.0f,x-dx,y-scale-dy,MinecraftClient.getInstance().player);}
        public void bitmap(java.awt.image.BufferedImage image,int x,int y,int w,int h){
            int iw=image.getWidth(),ih=image.getHeight();
            if(menuTexture==null||menuTexture.getImage()==null){
                menuTexture=new net.minecraft.client.texture.NativeImageBackedTexture(iw,ih,false);
                menuTextureId=MinecraftClient.getInstance().getTextureManager().registerDynamicTexture("punch_menu",menuTexture);menuVersion=-1;
            }
            if(menuVersion!=UiFrame.revision()){
                int[] pixels=((java.awt.image.DataBufferInt)image.getRaster().getDataBuffer()).getData();
                net.minecraft.client.texture.NativeImage nativeImage=menuTexture.getImage();
                for(int yy=0,i=0;yy<ih;yy++)for(int xx=0;xx<iw;xx++,i++){int c=pixels[i];nativeImage.setColor(xx,yy,(c&0xff00ff00)|((c&0xff)<<16)|((c>>>16)&0xff));}
                menuTexture.upload();menuTexture.setFilter(true,false);menuVersion=UiFrame.revision();
            }
            d.drawTexture(menuTextureId,x,y,w,h,0f,0f,iw,ih,iw,ih);
        }
        public void pushScale(int x,int y,float s){d.getMatrices().push();d.getMatrices().translate(x,y,0);d.getMatrices().scale(s,s,1);}
        public void pop(){d.getMatrices().pop();}
    };}
}
