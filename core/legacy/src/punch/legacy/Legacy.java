package punch.legacy;

import java.util.*;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import punch.core.*;

/** Native Minecraft adapter; runs on the client thread through version-pinned LaunchWrapper hooks. */
public final class Legacy implements Platform {
    static Legacy adapter;
    static Core core;
    static boolean shift,scorePushed;
    static final int BUTTON=0x504e43;
    static final Properties HOOKS=new Properties();
    static {try(InputStream in=Legacy.class.getResourceAsStream("/punch-hooks.properties")){if(in!=null)HOOKS.load(in);}catch(Exception ignored){}}
    GuiScreen parent;
    final Set<String> ids=Collections.unmodifiableSet(new HashSet<String>(Arrays.asList("fps","keys","cps","ping","xyz","armor","effects","direction","memory","clock","session","held","biome","scoreboard","waypoint","crosshair")));
    static Minecraft mc(){return Minecraft.func_71410_x();}
    static void ensure(){if(core==null&&mc()!=null&&mc().field_71466_p!=null){adapter=new Legacy();core=new Core(adapter);}}
    static boolean cosmeticsDown=false;
    public static void tick(){
        ensure();if(core==null||!Keyboard.isCreated())return;
        boolean down=Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        if(down&&!shift&&mc().field_71462_r==null&&adapter.playing())adapter.open(null);
        shift=down;int key=core.cosmeticsKey()==67?Keyboard.KEY_C:core.cosmeticsKey()==75?Keyboard.KEY_K:Keyboard.KEY_O;boolean cos=Keyboard.isKeyDown(key);if(cos&&!cosmeticsDown&&mc().field_71462_r==null&&adapter.playing()){adapter.open(null);core.openCosmetics();}cosmeticsDown=cos;core.tick();
        List<UUID> roster=new ArrayList<>();if(mc().func_147114_u()!=null)for(NetworkPlayerInfo e:mc().func_147114_u().func_175106_d())roster.add(e.func_178845_a().getId());
        Social.tick(adapter.configDir(),adapter.playing()?mc().field_71439_g.func_110124_au():null,roster);
    }
    static boolean badgeFor(UUID id){ensure();if(adapter!=null&&adapter.playing()&&id.equals(mc().field_71439_g.func_110124_au()))return !java.nio.file.Files.exists(adapter.configDir().resolve("punch-social-hide"));return Social.has(id);}
    public static Object socialChat(Object entry){
        if(!(entry instanceof net.minecraft.util.ChatComponentTranslation)||mc().func_147114_u()==null)return entry;
        net.minecraft.util.ChatComponentTranslation tr=(net.minecraft.util.ChatComponentTranslation)entry;
        if(!"chat.type.text".equals(tr.func_150268_i()))return entry;
        Object[] args=tr.func_150271_j();if(args.length!=2)return entry;
        String name=args[0] instanceof net.minecraft.util.IChatComponent?((net.minecraft.util.IChatComponent)args[0]).func_150260_c():String.valueOf(args[0]);
        for(NetworkPlayerInfo player:mc().func_147114_u().func_175106_d())if(player.func_178845_a().getName().equals(name)&&badgeFor(player.func_178845_a().getId()))return new net.minecraft.util.ChatComponentText("\uE001 ").func_150257_a(tr.func_150259_f());
        return entry;
    }
    public static void cosmeticModel(Object entity){
        if(core==null||!(entity instanceof net.minecraft.entity.player.EntityPlayer))return;
        net.minecraft.entity.player.EntityPlayer p=(net.minecraft.entity.player.EntityPlayer)entity;
        if(p.func_82150_aj()||p.func_175149_v()||!(p==mc().field_71439_g||badgeFor(p.func_110124_au())))return;
        java.util.List<WorldModels.Cube> cubes=p==mc().field_71439_g?core.localModels():Social.models(p.func_110124_au());if(cubes.isEmpty())return;
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT|GL11.GL_ENABLE_BIT|GL11.GL_TEXTURE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_LIGHTING_BIT);
        try{
            GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_CULL_FACE);GL11.glBegin(GL11.GL_QUADS);
            WorldModels.draw(cubes,(x,y,z,c,nx,ny,nz)->{GL11.glColor4f(((c>>16)&255)/255f,((c>>8)&255)/255f,(c&255)/255f,1);GL11.glNormal3f(nx,ny,nz);GL11.glVertex3f(x,y,z);});
            GL11.glEnd();
        }finally{GL11.glPopAttrib();}
    }
    public static String socialTab(String text,Object entry){return entry instanceof NetworkPlayerInfo&&badgeFor(((NetworkPlayerInfo)entry).func_178845_a().getId())?"\uE001 "+text:text;}
    public static String socialLabel(Object entity,String text){
        if(!(entity instanceof net.minecraft.entity.player.EntityPlayer)||text==null||text.indexOf('\uE001')>=0)return text;
        net.minecraft.entity.player.EntityPlayer player=(net.minecraft.entity.player.EntityPlayer)entity;
        String plain=text.replaceAll("§.",""),display=player.func_145748_c_().func_150254_d().replaceAll("§.","");
        return (plain.equals(display)||plain.contains(player.func_70005_c_()))&&badgeFor(player.func_110124_au())?"\uE001 "+text:text;
    }
    public static String socialLivingLabel(String text,Object entity){return socialLabel(entity,text);}
    static net.minecraft.util.ResourceLocation badge;
    static boolean glyphLogged,glyphFailed;
    public static float socialGlyph(float x,float y){
        try{
            int oldTexture=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            java.nio.FloatBuffer rgba=org.lwjgl.BufferUtils.createFloatBuffer(4);
            GL11.glGetFloat(GL11.GL_CURRENT_COLOR,rgba);
            float alpha=rgba.get(3);
            GL11.glPushAttrib(GL11.GL_CURRENT_BIT|GL11.GL_ENABLE_BIT|GL11.GL_TEXTURE_BIT|GL11.GL_COLOR_BUFFER_BIT);
            try{
                if(badge==null)try(InputStream in=Legacy.class.getResourceAsStream("/assets/punch/textures/font/badge.png")){
                    badge=mc().func_110434_K().func_110578_a("punch_badge",new net.minecraft.client.renderer.texture.DynamicTexture(javax.imageio.ImageIO.read(in)));
                }
                GL11.glEnable(GL11.GL_TEXTURE_2D);GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glColor4f(1,1,1,alpha);mc().func_110434_K().func_110577_a(badge);
                GL11.glBegin(GL11.GL_QUADS);GL11.glTexCoord2f(0,0);GL11.glVertex2f(x,y);GL11.glTexCoord2f(0,1);GL11.glVertex2f(x,y+8);GL11.glTexCoord2f(1,1);GL11.glVertex2f(x+8,y+8);GL11.glTexCoord2f(1,0);GL11.glVertex2f(x+8,y);GL11.glEnd();
            }finally{net.minecraft.client.renderer.GlStateManager.func_179144_i(oldTexture);GL11.glPopAttrib();}
            if(!glyphLogged){glyphLogged=true;System.out.println("[Punch Social] Badge texture rendered");}
        }catch(Exception ex){if(!glyphFailed){glyphFailed=true;System.err.println("[Punch Social] Badge texture error: "+ex.getClass().getSimpleName());}}
        return 9f;
    }
    public static void hud(){ensure();if(core==null||!adapter.playing()||mc().field_71474_y.field_74319_N||mc().field_71462_r instanceof PunchScreen)return;
        ScaledResolution r=new ScaledResolution(mc());
        core.hud(canvas(),r.func_78326_a(),r.func_78328_b(),false);
        if(customCrosshair())core.drawCrosshair(canvas(),r.func_78326_a(),r.func_78328_b());
    }
    public static boolean customCrosshair(){return core!=null&&core.enabled("crosshair")&&adapter.playing()&&!mc().field_71439_g.func_175149_v()&&mc().field_71474_y.field_74320_O==0;}
    public static boolean beforeScore(){ensure();if(core==null)return false;if(!core.enabled("scoreboard"))return true;GL11.glPushMatrix();GL11.glTranslatef(core.scoreX(),core.scoreY(),0);scorePushed=true;return false;}
    public static void afterScore(){if(scorePushed){GL11.glPopMatrix();scorePushed=false;}}
    @SuppressWarnings("unchecked") public static void menu(GuiScreen screen){
        ensure();if(core==null||!(screen instanceof GuiMainMenu||screen instanceof GuiIngameMenu))return;
        try{
            Field f=GuiScreen.class.getDeclaredField(HOOKS.getProperty("buttonlist"));f.setAccessible(true);
            List<GuiButton> list=(List<GuiButton>)f.get(screen);
            for(GuiButton b:list)if(b.field_146127_k==BUTTON)return;
            java.util.List<int[]> bounds=new java.util.ArrayList<int[]>();
            for(GuiButton b:list)if(b.field_146125_m)bounds.add(new int[]{b.field_146128_h,b.field_146129_i,b.func_146117_b(),20});
            int[] placement=punch.core.MenuPlacement.find(screen.field_146294_l,screen.field_146295_m,bounds);
            if(placement!=null)list.add(new GuiButton(BUTTON,placement[0],placement[1],placement[2],20,"Punch Mods"));
        }catch(Exception ex){System.err.println("[Punch Core] Could not add menu button: "+ex.getClass().getSimpleName());}
    }
    public static boolean action(GuiScreen screen,GuiButton b){if(b.field_146127_k!=BUTTON)return false;ensure();if(adapter!=null)adapter.open(screen);return true;}
    void open(GuiScreen from){parent=from;core.open();mc().func_147108_a(new PunchScreen());}
    @Override public Path configDir(){return mc().field_71412_D.toPath().resolve("config");}
    @Override public boolean playing(){return mc().field_71439_g!=null&&mc().field_71441_e!=null;}
    @Override public boolean mouseDown(int button){return Mouse.isCreated()&&Mouse.isButtonDown(button);}
    @Override public boolean keyDown(int key){GameSettings o=mc().field_71474_y;switch(key){case 0:return o.field_74351_w.func_151470_d();case 1:return o.field_74370_x.func_151470_d();case 2:return o.field_74368_y.func_151470_d();case 3:return o.field_74366_z.func_151470_d();default:return o.field_74314_A.func_151470_d();}}
    @Override public int fps(){return Minecraft.func_175610_ah();}
    @Override public Set<String> supported(){return ids;}
    @Override public Map<String,String> snapshot(){
        Map<String,String> m=new HashMap<String,String>();if(!playing())return m;Minecraft c=mc();
        m.put("xyz",String.format(Locale.ROOT,"XYZ %.0f / %.0f / %.0f",c.field_71439_g.field_70165_t,c.field_71439_g.field_70163_u,c.field_71439_g.field_70161_v));
        NetworkPlayerInfo entry=c.func_147114_u()==null?null:c.func_147114_u().func_175102_a(c.field_71439_g.func_110124_au());
        m.put("ping",c.func_71356_B()?"Local":entry==null?"Ping —":entry.func_178853_c()+" ms");
        StringBuilder arm=new StringBuilder("Armor ");for(ItemStack stack:c.field_71439_g.field_71071_by.field_70460_b){if(stack==null){arm.append("— ");continue;}int max=stack.func_77958_k();arm.append(max>0?Math.round(100f*(max-stack.func_77952_i())/max):100).append("% ");}
        m.put("armor",arm.toString());
        StringBuilder effects=new StringBuilder();for(PotionEffect effect:c.field_71439_g.func_70651_bq()){if(effects.length()>0)effects.append(" · ");effects.append(effect.func_76453_d()).append(" ").append(Math.max(0,effect.func_76459_b()/20)).append("s");}
        m.put("effects",effects.length()==0?"Sin efectos":effects.toString());
        int yaw=(int)((c.field_71439_g.field_70177_z%360+360)%360);m.put("direction","Rumbo "+new String[]{"S","O","N","E"}[((yaw+45)/90)%4]);
        long t=(c.field_71441_e.func_72820_D()+6000)%24000;m.put("clock",String.format(Locale.ROOT,"Mundo %02d:%02d",t/1000,(t%1000)*60/1000));
        ItemStack stack=c.field_71439_g.func_70694_bm();m.put("held",stack==null?"Mano vacía":stack.func_82833_r()+" ×"+stack.field_77994_a+(stack.func_77958_k()>0?" · "+(stack.func_77958_k()-stack.func_77952_i()):""));
        m.put("biome","Bioma "+c.field_71441_e.func_180494_b(new BlockPos(c.field_71439_g)).field_76791_y);
        return m;
    }
    @Override public String worldKey(){if(!playing())return "";ServerData s=mc().func_147104_D();return (s!=null?s.field_78845_b:mc().field_71441_e.func_72912_H().func_76065_j())+"/"+mc().field_71439_g.field_71093_bK;}
    @Override public double[] position(){return playing()?new double[]{mc().field_71439_g.field_70165_t,mc().field_71439_g.field_70163_u,mc().field_71439_g.field_70161_v}:null;}
    @Override public boolean dead(){return playing()&&mc().field_71439_g.func_110143_aJ()<=0;}
    @Override public void close(){mc().func_147108_a(parent);}
    @Override public void openPacks(){mc().func_147108_a(new GuiScreenResourcePacks(mc().field_71462_r));}
    @Override public void openOptions(){mc().func_147108_a(new GuiOptions(mc().field_71462_r,mc().field_71474_y));}
    static net.minecraft.client.renderer.texture.DynamicTexture menuTexture;
    static net.minecraft.util.ResourceLocation menuTextureId;static long menuVersion=-1;
    static Canvas canvas(){return new Canvas(){
        public void rect(int x,int y,int w,int h,int a){Gui.func_73734_a(x,y,x+w,y+h,a);}
        public void text(String t,int x,int y,int a){mc().field_71466_p.func_78276_b(t,x,y,a);}
        public int textWidth(String t){return mc().field_71466_p.func_78256_a(t);}
        public void player(int x,int y,int scale,int dx,int dy){if(mc().field_71439_g!=null)net.minecraft.client.gui.inventory.GuiInventory.func_147046_a(x,y,scale,dx,dy,mc().field_71439_g);}
        public void bitmap(java.awt.image.BufferedImage image,int x,int y,int w,int h){
            if(menuTexture==null){menuTexture=new net.minecraft.client.renderer.texture.DynamicTexture(image.getWidth(),image.getHeight());menuTextureId=mc().func_110434_K().func_110578_a("punch_menu",menuTexture);}
            if(menuVersion!=UiFrame.revision()){image.getRGB(0,0,image.getWidth(),image.getHeight(),menuTexture.func_110565_c(),0,image.getWidth());menuTexture.func_110564_a();menuVersion=UiFrame.revision();}
            int previous=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);GL11.glPushAttrib(GL11.GL_CURRENT_BIT|GL11.GL_ENABLE_BIT|GL11.GL_TEXTURE_BIT|GL11.GL_COLOR_BUFFER_BIT);
            try{GL11.glEnable(GL11.GL_TEXTURE_2D);GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);GL11.glColor4f(1,1,1,1);mc().func_110434_K().func_110577_a(menuTextureId);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
                GL11.glBegin(GL11.GL_QUADS);GL11.glTexCoord2f(0,0);GL11.glVertex2f(x,y);GL11.glTexCoord2f(0,1);GL11.glVertex2f(x,y+h);GL11.glTexCoord2f(1,1);GL11.glVertex2f(x+w,y+h);GL11.glTexCoord2f(1,0);GL11.glVertex2f(x+w,y);GL11.glEnd();
            }finally{net.minecraft.client.renderer.GlStateManager.func_179144_i(previous);GL11.glPopAttrib();}
        }
        public void pushScale(int x,int y,float s){GL11.glPushMatrix();GL11.glTranslatef(x,y,0);GL11.glScalef(s,s,1);}
        public void pop(){GL11.glPopMatrix();}
    };}
}
