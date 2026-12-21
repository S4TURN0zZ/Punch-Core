package punch.core;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class Core {
    public static final String VERSION="0.1";
    static final int BG=0xff14171c, SURFACE=0xff22262e, ACTIVE=0xff323945, LINE=0xff303744, RED=0xffff4558, WHITE=0xfff7f8fa, MUTED=0xffacb4c0;
    static final String[] IDS={"fps","keys","cps","ping","xyz","armor","effects","direction","memory","clock","session","held","biome","scoreboard","waypoint","crosshair"};
    static final String[] NAMES={"FPS","Keystrokes","CPS","Ping","Coordenadas","Armadura","Pociones","Brújula","Memoria","Hora del mundo","Sesión","Objeto en mano","Bioma","Scoreboard","Waypoint","Mira"};
    static final String[] DESC={"Fotogramas por segundo","Movimiento y salto","Clics por segundo","Latencia del servidor","Posición XYZ","Durabilidad de armadura","Efectos activos","Dirección de la cámara","Memoria Java","Tiempo de Minecraft","Duración de la sesión","Cantidad y durabilidad","Bioma actual","Posición del marcador","Distancia al punto guardado","Mira personalizable"};
    static final String[] MODS={"performance","shaders","hud","zoom","cosmetics","fps_extra","emotes","menu","entity_culling","dynamic_fps"};
    static final String[] MOD_NAMES={"Sodium + Lithium","Iris","BetterF3","Zoomify","Skin 3D","FerriteCore","Emotecraft","Mod Menu","Entity Culling","Dynamic FPS"};
    static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    final Platform platform;
    final Properties props=new Properties();
    final LinkedHashSet<String> selected=new LinkedHashSet<String>(),available=new LinkedHashSet<String>();
    final ArrayList<Hit> hits=new ArrayList<Hit>();
    final ArrayDeque<Long> leftClicks=new ArrayDeque<Long>(),rightClicks=new ArrayDeque<Long>();
    Map<String,String> snapshot=Collections.emptyMap();
    MouseState mouse=new MouseState();
    long session=System.currentTimeMillis(),lastSample,lastBenchmark;
    int fpsMin=Integer.MAX_VALUE, fpsMax, fpsCount;long fpsSum;
    boolean isDead,editing,background=true;
    int tab,page,drag=-1,dragDX,dragDY,selectedWidget=0,theme=0,style=0;
    int[] x=new int[IDS.length],y=new int[IDS.length],sizes=new int[IDS.length];
    boolean[] on=new boolean[IDS.length];
    String notice="",preset="fps";
    long noticeUntil;
    static final class MouseState{boolean left,right;}
    static final class Hit {
        final int x,y,w,h;final Runnable action;
        Hit(int x,int y,int w,int h,Runnable a){this.x=x;this.y=y;this.w=w;this.h=h;action=a;}
        boolean hit(int mx,int my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    }
    public Core(Platform p){platform=p;resetPositions();for(int i=0;i<IDS.length;i++){on[i]=Arrays.asList("fps","keys","cps","ping","scoreboard").contains(IDS[i]);sizes[i]=100;}load();}
    Path file(String n){return platform.configDir().resolve(n);}
    int integer(String n,int d,int min,int max){try{return Math.max(min,Math.min(max,Integer.parseInt(props.getProperty(n,""+d))));}catch(Exception e){return d;}}
    boolean bool(String n,boolean d){return Boolean.parseBoolean(props.getProperty(n,""+d));}
    void load(){
        try(InputStream in=Files.newInputStream(file("punch-core.properties"))){props.load(in);}catch(IOException ignored){}
        for(int i=0;i<IDS.length;i++){on[i]=bool("on."+IDS[i],on[i]);x[i]=integer("x."+IDS[i],x[i],-4096,4096);y[i]=integer("y."+IDS[i],y[i],-4096,4096);sizes[i]=integer("scale."+IDS[i],100,75,150);}
        language=props.getProperty("language","en").equals("es")?"es":"en";cosmeticsKey=integer("cosmeticsKey",67,67,79);if(cosmeticsKey!=67&&cosmeticsKey!=75&&cosmeticsKey!=79)cosmeticsKey=67;theme=integer("theme",0,0,2);style=integer("crosshair",0,0,2);background=bool("background",true);preset=props.getProperty("preset","fps");
        refreshAddons();
    }
    void write(String name,String data){
        try{Files.createDirectories(platform.configDir());Path p=file(name),tmp=p.resolveSibling(name+".tmp");Files.write(tmp,data.getBytes(StandardCharsets.UTF_8));try{Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}}
        catch(IOException e){note("No se guardó: "+name);}
    }
    void save(){
        for(int i=0;i<IDS.length;i++){props.setProperty("on."+IDS[i],""+on[i]);props.setProperty("x."+IDS[i],""+x[i]);props.setProperty("y."+IDS[i],""+y[i]);props.setProperty("scale."+IDS[i],""+sizes[i]);}
        props.setProperty("language",language);props.setProperty("cosmeticsKey",""+cosmeticsKey);props.setProperty("theme",""+theme);props.setProperty("crosshair",""+style);props.setProperty("background",""+background);props.setProperty("preset",preset);
        try{StringWriter s=new StringWriter();props.store(s,"Punch Core v0.1");write("punch-core.properties",s.toString());}catch(IOException ignored){}
    }
    public void refreshAddons(){
        try{JsonObject o=new JsonParser().parse(new String(Files.readAllBytes(file("punch-modules.json")),StandardCharsets.UTF_8)).getAsJsonObject();
            selected.clear();available.clear();for(JsonElement e:o.getAsJsonArray("modules"))selected.add(e.getAsString());
            if(o.has("available"))for(JsonElement e:o.getAsJsonArray("available"))available.add(e.getAsString());
            Path pending=file("punch-module-request.json");if(Files.isRegularFile(pending)){JsonObject q=new JsonParser().parse(new String(Files.readAllBytes(pending),StandardCharsets.UTF_8)).getAsJsonObject();selected.clear();for(JsonElement e:q.getAsJsonArray("modules"))selected.add(e.getAsString());}
        }catch(Exception ignored){}
    }
    void addonRequest(){Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("modules",selected);write("punch-module-request.json",GSON.toJson(m));note("Guardado para el próximo inicio");}
    void presetRequest(String p){preset=p;Map<String,Object> m=new HashMap<String,Object>();m.put("preset",p);write("punch-companion-request.json",GSON.toJson(m));save();note("Preset guardado para el próximo inicio");}
    int accent(){return theme==1?0xffffcb53:theme==2?0xff70c8e8:RED;}
    void note(String s){notice=s;noticeUntil=System.currentTimeMillis()+4000;}
    int index(String id){for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return i;return -1;}
    public boolean enabled(String id){int i=index(id);return i>=0&&on[i]&&platform.supported().contains(id);}
    public int scoreX(){return x[index("scoreboard")];}
    public int scoreY(){return y[index("scoreboard")];}
    void resetPositions(){int[] X={8,8,8,8,8,8,8,8,8,8,8,8,8,0,8,0};int[] Y={8,30,83,105,8,127,149,30,171,52,193,74,96,0,118,0};System.arraycopy(X,0,x,0,x.length);System.arraycopy(Y,0,y,0,y.length);}
    void profile(String which){for(int i=0;i<on.length;i++)on[i]=false;String[] ids=which.equals("PvP")?new String[]{"fps","keys","cps","ping","armor","effects","scoreboard"}:which.equals("Survival")?new String[]{"xyz","direction","held","biome","clock","armor","effects","waypoint","scoreboard"}:new String[]{"fps","ping","scoreboard"};resetPositions();int row=8;for(String s:ids){int i=index(s);on[i]=true;if(!s.equals("scoreboard")){x[i]=8;y[i]=row;row+=baseH(i)+4;}}save();note("Perfil "+which+" aplicado");}
    public void tick(){
        if(!platform.playing())return;
        refreshAccount();
        long now=System.currentTimeMillis();
        if(now-lastSample>=300){lastSample=now;try{snapshot=platform.snapshot();}catch(RuntimeException ignored){}}
        if(now-lastBenchmark>=1000){lastBenchmark=now;int fps=platform.fps();if(fps>0){fpsMin=Math.min(fpsMin,fps);fpsMax=Math.max(fpsMax,fps);fpsSum+=fps;fpsCount++;}}
        boolean dead=platform.dead();if(dead&&!isDead){saveWaypoint(true);}isDead=dead;
    }
    void sampleClicks(){
        long now=System.currentTimeMillis();boolean l=platform.mouseDown(0),r=platform.mouseDown(1);
        if(l&&!mouse.left)leftClicks.addLast(now);if(r&&!mouse.right)rightClicks.addLast(now);
        mouse.left=l;mouse.right=r;
        while(!leftClicks.isEmpty()&&now-leftClicks.peekFirst()>1000)leftClicks.removeFirst();
        while(!rightClicks.isEmpty()&&now-rightClicks.peekFirst()>1000)rightClicks.removeFirst();
    }
    void saveWaypoint(boolean death){
        double[] p=platform.position();String world=platform.worldKey();if(p==null||world==null||world.isEmpty())return;
        String pre=death?"death.":"waypoint.";props.setProperty(pre+"world",world);for(int i=0;i<3;i++)props.setProperty(pre+i,Double.toString(p[i]));
        save();if(!death){on[index("waypoint")]=true;save();note("Waypoint guardado");}
    }
    String waypoint(String pre){
        double[] p=platform.position();if(p==null||!Objects.equals(props.getProperty(pre+"world"),platform.worldKey()))return "Sin punto en este mundo";
        try{double a=Double.parseDouble(props.getProperty(pre+"0")),b=Double.parseDouble(props.getProperty(pre+"1")),c=Double.parseDouble(props.getProperty(pre+"2"));double d=Math.sqrt((a-p[0])*(a-p[0])+(b-p[1])*(b-p[1])+(c-p[2])*(c-p[2]));return String.format(Locale.ROOT,"%.0fm · %.0f %.0f %.0f",d,a,b,c);}catch(Exception e){return "Sin punto";}
    }
    String value(String id){
        if(id.equals("fps"))return platform.fps()+" FPS";
        if(id.equals("cps"))return leftClicks.size()+" L  /  "+rightClicks.size()+" R CPS";
        if(id.equals("memory")){Runtime r=Runtime.getRuntime();return "RAM "+((r.totalMemory()-r.freeMemory())/1048576)+" / "+(r.maxMemory()/1048576)+" MB";}
        if(id.equals("session"))return "Sesión "+((System.currentTimeMillis()-session)/60000)+" min";
        if(id.equals("waypoint"))return "WP "+waypoint("waypoint.");
        return snapshot.containsKey(id)?snapshot.get(id):NAMES[index(id)];
    }
    int baseW(int i){String id=IDS[i];return id.equals("keys")?78:id.equals("scoreboard")?112:id.equals("crosshair")?24:Arrays.asList("xyz","armor","effects","held","biome","waypoint","memory").contains(id)?160:105;}
    int baseH(int i){return IDS[i].equals("keys")?48:IDS[i].equals("scoreboard")?60:18;}
    int sizeW(int i){return Math.max(1,baseW(i)*sizes[i]/100);}
    int sizeH(int i){return Math.max(1,baseH(i)*sizes[i]/100);}
    int px(int i,int w){return clamp(IDS[i].equals("scoreboard")?w-sizeW(i)-8+x[i]:x[i],0,Math.max(0,w-sizeW(i)));}
    int py(int i,int h){return clamp(IDS[i].equals("scoreboard")?h/2-30+y[i]:y[i],0,Math.max(0,h-sizeH(i)));}
    static int clamp(int n,int a,int b){return Math.max(a,Math.min(n,b));}
    String trim(Canvas d,String str,int width){if(str==null)return "";if(d.textWidth(str)<=width)return str;while(str.length()>0&&d.textWidth(str+"…")>width)str=str.substring(0,str.length()-1);return str+"…";}
    void text(Canvas d,String str,int x,int y,int color,int width){d.text(trim(d,str,width),x,y,color);}
    void keys(Canvas d){int a=0;key(d,"W",27,0,0);key(d,"A",1,17,1);key(d,"S",27,17,2);key(d,"D",53,17,3);d.rect(1,34,76,12,platform.keyDown(4)?accent():0xdd202228);d.text("SPACE",23,36,platform.keyDown(4)?BG:WHITE);}
    void key(Canvas d,String s,int x,int y,int k){d.rect(x,y,24,16,platform.keyDown(k)?accent():0xdd202228);d.text(s,x+8,y+4,platform.keyDown(k)?BG:WHITE);}
    public void drawCrosshair(Canvas d,int w,int h){int a=w/2,b=h/2,c=accent();if(style==1){d.rect(a-1,b-1,3,3,c);return;}int len=style==2?8:5;d.rect(a-len-2,b,len,1,c);d.rect(a+3,b,len,1,c);d.rect(a,b-len-2,1,len,c);d.rect(a,b+3,1,len,c);}
    public void hud(Canvas d,int w,int h,boolean edit){
        if(!edit)sampleClicks();
        for(int i=0;i<IDS.length;i++){
            String id=IDS[i];if(!platform.supported().contains(id)||id.equals("crosshair")||(!on[i]||(!edit&&id.equals("scoreboard"))))continue;
            int a=px(i,w),b=py(i,h),ww=sizeW(i),hh=sizeH(i);
            if(edit){d.rect(a,b,ww,hh,on[i]?0x552d333e:0x44333333);d.rect(a,b,ww,1,accent());d.rect(a,b+hh-1,ww,1,accent());}
            d.pushScale(a,b,sizes[i]/100f);
            if(id.equals("keys"))keys(d);
            else if(id.equals("scoreboard"))d.text("Scoreboard",4,4,accent());
            else {if(background)d.rect(0,0,baseW(i),baseH(i),0xb012141a);text(d,value(id),4,5,WHITE,baseW(i)-8);}
            d.pop();
        }
    }
    public void open(){frameTime=0;previewProduct="";lastAccountRead=0;refreshAccount();category=0;cosmeticsMenu=false;tab=0;page=0;editing=false;drag=-1;refreshAddons();}
    public void close(){save();platform.close();}
    private void button(Canvas d,String label,int a,int b,int w,int h,boolean active,Runnable action){
        if(w<=0||h<=0)return;panel(d,a,b,w,h,active?0xff67232a:over(a,b,w,h)?ACTIVE:SURFACE);text(d,label,a+6,b+(h-8)/2,active?WHITE:MUTED,w-12);hits.add(new Hit(a,b,w,h,action));}
    private void heading(Canvas d,String text,int x,int y){d.text(text,x,y,WHITE);}
    private void stat(Canvas d,String key,String value,int a,int b,int w){d.rect(a,b,w,31,SURFACE);text(d,key,a+6,b+4,MUTED,w-12);text(d,value,a+6,b+16,WHITE,w-12);}
    boolean cosmeticsMenu=false;
    int previewYaw=25,previewPitch=-8,previewScale=100,previewX,previewY,panX,panY;boolean previewDrag,previewPan;
    final UiFrame frame=new UiFrame();final Wardrobe wardrobe=new Wardrobe();long frameTime;String previewProduct="";
    String language="en";
    int cosmeticsKey=67;
    public int cosmeticsKey(){return cosmeticsKey;}
    String tr(String en,String es){return language.equals("es")?es:en;}
    String label(int i){return tr(new String[]{"FPS","Keystrokes","CPS","Ping","Coordinates","Armor Status","Potion Effects","Direction","Memory","World Time","Session","Held Item","Biome","Scoreboard","Waypoint","Crosshair"}[i],NAMES[i]);}
    String description(int i){return tr(new String[]{"Frames per second","Movement and jump","Clicks per second","Server latency","XYZ position","Armor durability","Active effects","Camera direction","Java memory","Minecraft time","Session length","Item and durability","Current biome","Scoreboard position","Distance to saved point","Custom crosshair"}[i],DESC[i]);}
    void arrows(Canvas d,int c,int y,int cw,int pages){
        int nav=c+cw-56;button(d,"‹",nav,y,18,16,false,()->page=Math.max(0,page-1));
        button(d,"›",nav+38,y,18,16,false,()->page=Math.min(pages-1,page+1));
        text(d,(page+1)+"/"+pages,nav+20,y+5,MUTED,18);
    }
    final Map<String,Float> switchMotion=new HashMap<>();
    void switcher(Canvas d,int x,int y,boolean active,Runnable r){
        String key=tab+":"+page+":"+x+":"+y;float target=active?1f:0f,at=switchMotion.containsKey(key)?switchMotion.get(key):target;at+=(target-at)*.28f;if(Math.abs(target-at)<.015f)at=target;if(switchMotion.size()>300)switchMotion.clear();switchMotion.put(key,at);
        int red=(int)(68+(40-68)*at),green=(int)(70+(198-70)*at),blue=(int)(75+(91-75)*at);
        panel(d,x,y,26,12,0xff000000|red<<16|green<<8|blue);panel(d,x+2+Math.round(at*13),y+1,10,10,0xfff5f5f6);hits.add(new Hit(x,y,26,12,r));
    }
    JsonObject display(String name){try{Path f=file(name);if(Files.size(f)>1048576)return new JsonObject();return new JsonParser().parse(new String(Files.readAllBytes(f),StandardCharsets.UTF_8)).getAsJsonObject();}catch(Exception e){return new JsonObject();}}
    String js(JsonObject o,String k){try{return o.get(k).getAsString();}catch(Exception e){return "";}}
    public void openCosmetics(){open();cosmeticsMenu=true;}
    float zoom=1;int left,up,mouseX,mouseY,category;
    JsonObject account=new JsonObject();
    long lastAccountRead=0;private java.util.List<WorldModels.Cube> localModels=Collections.emptyList();
    public java.util.List<WorldModels.Cube> localModels(){return localModels;}
    void refreshAccount(){
        long now=System.currentTimeMillis();
        if(now-lastAccountRead<2000)return;
        lastAccountRead=now;
        JsonObject latest=display("punch-account-display.json");
        try{
            long age=now/1000-latest.get("verified_at").getAsLong();
            account=(age>=0 && age<=60)?latest:new JsonObject();
        }catch(Exception e){account=new JsonObject();}
        JsonArray parts=new JsonArray();
        try{JsonObject eq=account.getAsJsonObject("inventory").getAsJsonObject("equipped"),models=account.getAsJsonObject("models");for(Map.Entry<String,JsonElement> v:eq.entrySet()){JsonObject m=models.getAsJsonObject(v.getValue().getAsString());if(m!=null)for(JsonElement el:m.getAsJsonArray("parts"))if(parts.size()<64)parts.add(el);}}catch(Exception ignored){}
        localModels=WorldModels.parse(parts);
    }
    String[] slots={"All","Wings","Headbands","Capes","Fist Effects","Emotes","Animations","Auras","Trails","Particles","Other"};
    void panel(Canvas d,int x,int y,int w,int h,int color){
        if(d instanceof UiFrame){((UiFrame)d).round(x,y,w,h,color,8);return;}
        if(w<6||h<6){if(w>0&&h>0)d.rect(x,y,w,h,color);return;}
        d.rect(x+3,y,w-6,h,color);d.rect(x+1,y+1,2,h-2,color);d.rect(x+w-3,y+1,2,h-2,color);d.rect(x,y+3,1,h-6,color);d.rect(x+w-1,y+3,1,h-6,color);
    }
    boolean over(int x,int y,int w,int h){return mouseX>=x&&mouseX<x+w&&mouseY>=y&&mouseY<y+h;}
    void glyph(Canvas d,int x,int y,int n,int col){Glyphs.draw(d,x,y,n,col,13);}
    void largeGlyph(Canvas d,int x,int y,int n,int col){Glyphs.draw(d,x,y,n,col,18);}
    void cosmeticPage(Canvas d,int c,int top,int cw,int bottom){
        refreshAccount();
        for(int j=0;j<slots.length;j++){final int k=j;
            int yy=top+j*19;panel(d,c,yy,99,17,category==j?0xff822b32:over(c,yy,99,17)?ACTIVE:0xff151518);
            glyph(d,c+4,yy+2,new int[]{8,1,16,13,14,2,7,8,4,3,6}[j],category==j?WHITE:MUTED);
            text(d,j==0?tr("My Cosmetics","Mis objetos"):slots[j],c+21,yy+5,category==j?WHITE:MUTED,76);
            hits.add(new Hit(c,yy,99,17,()->{category=k;page=0;}));}
        int r=c+cw-145,m=(c+103+r)/2;
        String name=js(account,"username");
        text(d,name.isEmpty()?tr("Wardrobe","Vestidor"):name,c+108,top+1,WHITE,r-c-114);
        if(d instanceof UiFrame){
            JsonArray rendered=new JsonArray();JsonObject inv=account.has("inventory")&&account.get("inventory").isJsonObject()?account.getAsJsonObject("inventory"):new JsonObject();
            JsonObject equipped=inv.has("equipped")&&inv.get("equipped").isJsonObject()?inv.getAsJsonObject("equipped"):new JsonObject();
            JsonObject models=account.has("models")&&account.get("models").isJsonObject()?account.getAsJsonObject("models"):new JsonObject();
            for(Map.Entry<String,JsonElement> entry:equipped.entrySet())if(entry.getValue().isJsonPrimitive()&&models.has(entry.getValue().getAsString()))rendered.add(models.get(entry.getValue().getAsString()));
            if(!previewProduct.isEmpty()&&models.has(previewProduct)&&!equipped.toString().contains(previewProduct))rendered.add(models.get(previewProduct));
            JsonObject skin=account.has("skin")&&account.get("skin").isJsonObject()?account.getAsJsonObject("skin"):display("punch-preview-skin.json");
            wardrobe.setSkin(js(skin,"texture"));
            wardrobe.render(((UiFrame)d).graphics(),c+104,top+12,r-c-110,155,Math.toRadians(previewYaw),Math.toRadians(previewPitch),previewScale/100.0,panX,panY,"true".equals(js(skin,"slim")),rendered);
        }
        button(d,"‹",m-72,top+172,22,18,false,()->previewYaw-=45);
        button(d,"›",m-47,top+172,22,18,false,()->previewYaw+=45);
        button(d,"−",m-11,top+172,22,18,false,()->scroll(-1));
        button(d,"+",m+14,top+172,22,18,false,()->scroll(1));
        button(d,"Reset",m+37,top+172,44,18,false,()->{previewYaw=25;previewPitch=-8;previewScale=100;panX=panY=0;});
        text(d,tr("Drag · right drag · wheel","Girar · mover · rueda"),c+104,top+196,MUTED,r-c-108);
        text(d,category==0?tr("Equipped","Equipado"):slots[category],r,top+1,WHITE,148);
        JsonObject inv=account.has("inventory")&&account.get("inventory").isJsonObject()?account.getAsJsonObject("inventory"):null;
        if(name.isEmpty()||inv==null||!inv.has("items")||!inv.has("equipped")){text(d,tr("Link Punch in launcher","Vincula Punch al iniciar"),r,top+23,MUTED,150);return;}
        JsonObject eq=inv.getAsJsonObject("equipped");List<JsonObject> list=new ArrayList<JsonObject>();
        for(JsonElement el:inv.getAsJsonArray("items")){
            JsonObject item=el.getAsJsonObject();String slot=js(item,"category");
            if(category==0?js(eq,slot).equals(js(item,"id")):slot.equals(slots[category])||(category==10&&!Arrays.asList(slots).contains(slot)))list.add(item);}
        int pages=Math.max(1,(list.size()+4)/5);page=clamp(page,0,pages-1);
        if(list.isEmpty())text(d,tr("No items here","Sin artículos"),r,top+26,MUTED,150);
        for(int n=0;n<5&&page*5+n<list.size();n++){
            JsonObject item=list.get(page*5+n);String slot=js(item,"category"),id=js(item,"id");boolean used=id.equals(js(eq,slot));int yy=top+17+n*33;
            panel(d,r,yy,145,30,id.equals(previewProduct)?ACTIVE:SURFACE);glyph(d,r+7,yy+9,8,0xffffbf38);
            hits.add(new Hit(r,yy,115,30,()->{previewProduct=id;Map<String,String> q=new HashMap<>();q.put("product",id);write("punch-model-preview-request.json",GSON.toJson(q));note(tr("Loading model preview","Cargando modelo"));}));
            text(d,slot,r+23,yy+5,WHITE,97);text(d,js(item,"name"),r+23,yy+16,MUTED,97);
            button(d,used?"x":"+",r+123,yy+5,21,20,used,()->{
                Map<String,String> q=new HashMap<String,String>();q.put("product",used?"":id);q.put("slot",slot);
                write("punch-cosmetic-request.json",GSON.toJson(q));note(tr("Syncing cosmetic selection","Sincronizando cosmético"));});}
        arrows(d,r,top+192,150,pages);
    }
    public void menu(Canvas d,int w,int h,int mx,int my){
        if(editing)hits.clear();d.rect(0,0,w,h,editing?0x44000000:0x99000000);
        if(editing){hud(d,w,h,true);button(d,tr("Back","Volver"),6,h-22,48,16,true,()->{editing=false;save();});button(d,"Reset",57,h-22,45,16,false,()->{resetPositions();save();});button(d,"- size",105,h-22,54,16,false,()->{if(!IDS[selectedWidget].equals("scoreboard"))sizes[selectedWidget]=Math.max(75,sizes[selectedWidget]-25);save();});button(d,"+ size",162,h-22,54,16,false,()->{if(!IDS[selectedWidget].equals("scoreboard"))sizes[selectedWidget]=Math.min(150,sizes[selectedWidget]+25);save();});text(d,label(selectedWidget),6,h-34,WHITE,w-12);return;}
        int pw=UiFrame.W,ph=UiFrame.H;
        zoom=Math.max(.1f,Math.min((w-8f)/pw,(h-8f)/ph));left=(int)((w-pw*zoom)/2);up=(int)((h-ph*zoom)/2);
        mouseX=(int)((mx-left)/zoom);mouseY=(int)((my-up)/zoom);
        long now=System.currentTimeMillis();
        if(now-frameTime>=33||frameTime==0){
            hits.clear();frame.begin();try{menuContent(frame);}finally{frame.end();}
            frameTime=now;
        }
        d.bitmap(frame.image,left,up,Math.max(1,Math.round(pw*zoom)),Math.max(1,Math.round(ph*zoom)));
    }
    private void menuContent(Canvas d){
        int pw=590,ph=332,a=0,b=0,side=119,c=132,cw=445;
        panel(d,0,0,pw,ph,0xff14171c);panel(d,6,40,111,257,0xff1b2028);panel(d,123,40,cosmeticsMenu?457:tab<4?254:457,257,0xff1b2028);d.rect(123,300,457,1,LINE);
        panel(d,15,9,28,28,0xff252b35);if(d instanceof UiFrame)Brand.draw(((UiFrame)d).graphics(),17,11,24);else largeGlyph(d,19,14,16,0xffffce43);
        if(d instanceof UiFrame)((UiFrame)d).title("PUNCH CLIENT",49,17,WHITE);else text(d,"PUNCH CLIENT",49,18,WHITE,85);
        button(d,tr("English","Español"),451,11,76,20,false,()->{language=language.equals("en")?"es":"en";save();});
        button(d,"X",554,11,21,20,false,()->close());
        String[] tabs={ "HUD","PvP",tr("Movement","Movimiento"),tr("Visual","Visual"),tr("Performance","Rendimiento"),tr("Display","Pantalla"),"Add-ons","Mode Configs",tr("Cosmetics","Cosméticos"),tr("Settings","Ajustes"),"Social"};
        int current=cosmeticsMenu?8:tab;
        for(int j=0;j<tabs.length;j++){final int t=j;int y=46+j*22;
            if(current==j||over(14,y,99,21)){panel(d,14,y,99,21,current==j?0xff38323d:SURFACE);}
            glyph(d,21,y+5,j,current==j?WHITE:MUTED);text(d,tabs[j],39,y+6,current==j?WHITE:0xffccccd0,73);
            hits.add(new Hit(14,y,99,21,()->{tab=t;page=0;cosmeticsMenu=t==8;}));}
        largeGlyph(d,c,47,current,WHITE);text(d,tab==9&&!cosmeticsMenu?tr("Configuration Manager","Configuración"):tabs[current],c+24,51,WHITE,235);
        text(d,cosmeticsMenu?tr("Customize your character","Personaliza tu personaje"):current<4?tr("Choose what appears on screen","Elige qué mostrar en pantalla"):tab==9?tr("Save and manage your configuration","Guarda y gestiona tu configuración"):"Punch Client  "+VERSION,c+24,64,MUTED,280);
        int top=82,bottom=291;
        if(cosmeticsMenu){cosmeticPage(d,c,top,cw,bottom);}
        else if(tab<=3){
            ArrayList<Integer> items=new ArrayList<Integer>();
            for(int i=0;i<IDS.length;i++){String id=IDS[i];if(!platform.supported().contains(id))continue;
                if(tab==0||tab==1&&Arrays.asList("fps","keys","cps","ping","armor","effects","crosshair").contains(id)||tab==2&&Arrays.asList("keys","direction","xyz","waypoint","session").contains(id)||tab==3&&Arrays.asList("armor","effects","crosshair","held","scoreboard","biome","clock").contains(id))items.add(i);}
            int preview=193,list=cw-preview-(preview>0?8:0),rh=26,per=Math.max(1,(bottom-top-25)/rh),pages=Math.max(1,(items.size()+per-1)/per);page=clamp(page,0,pages-1);
            for(int row=0;row<per&&page*per+row<items.size();row++){
                final int i=items.get(page*per+row);int y=top+row*rh;panel(d,c,y,list,rh-2,selectedWidget==i||over(c,y,list,24)?ACTIVE:SURFACE);glyph(d,c+8,y+7,new int[]{14,10,11,4,15,13,12,2,5,3,3,1,3,0,15,6}[i],i==0?0xffffbb33:i==4?RED:WHITE);text(d,label(i),c+27,y+3,WHITE,list-91);text(d,description(i),c+27,y+14,MUTED,list-91);
                hits.add(new Hit(c,y,list-66,rh-3,()->selectedWidget=i));glyph(d,c+list-17,y+7,9,MUTED);hits.add(new Hit(c+list-23,y,23,24,()->{selectedWidget=i;editing=true;}));
                switcher(d,c+list-58,y+6,on[i],()->{selectedWidget=i;on[i]=!on[i];save();});
            }
            if(preview>0){int v=c+list+8,i=selectedWidget;panel(d,v,40,preview,257,0xff141417);top=45;text(d,tr("PREVIEW","VISTA PREVIA"),v+6,top+7,MUTED,preview-12);text(d,label(i),v+6,top+20,WHITE,preview-12);
                int yy=top+36;panel(d,v+6,yy,preview-12,94,0xff202d36);
                // Neutral HUD preview, not a simulated frame-rate or game screenshot.
                for(int row=0;row<6;row++)d.rect(v+9,yy+52+row*6,preview-18,6,0xff1c282d+row*0x010101);
                if(!IDS[i].equals("keys")&&!IDS[i].equals("crosshair")){panel(d,v+10,yy+8,preview-20,19,0xff14171a);d.rect(v+10,yy+10,2,15,0xff28c65b);}
                if(IDS[i].equals("keys")){d.pushScale(v+11,yy+22,1.1f);keys(d);d.pop();}
                else if(IDS[i].equals("crosshair")){d.pushScale(v+6,yy,1f);drawCrosshair(d,preview-12,94);d.pop();}
                else text(d,value(IDS[i]),v+15,yy+14,WHITE,preview-30);
                if(yy+65<bottom-23){text(d,"Size "+sizes[i]+"%",v+6,yy+104,MUTED,preview-12);button(d,"−",v+6,yy+116,24,16,false,()->{if(!IDS[i].equals("scoreboard"))sizes[i]=Math.max(75,sizes[i]-25);save();});button(d,"+",v+34,yy+116,24,16,false,()->{if(!IDS[i].equals("scoreboard"))sizes[i]=Math.min(150,sizes[i]+25);save();});}
            }
            int by=bottom-18;button(d,tr("Edit HUD in-game","Editar HUD"),c+list+16,245,177,25,false,()->editing=true);
            if(tab==2&&list>=190)button(d,tr("Waypoint","Marcar"),c+103,by,51,16,false,()->saveWaypoint(false));arrows(d,c,by,list,pages);
        }else if(tab==4){
            int bw=(cw-8)/3;button(d,"FPS",c,top,bw,18,preset.equals("fps"),()->presetRequest("fps"));button(d,"Balanced",c+bw+4,top,bw,18,preset.equals("balanced"),()->presetRequest("balanced"));button(d,"Quality",c+2*(bw+4),top,bw,18,preset.equals("quality"),()->presetRequest("quality"));
            stat(d,tr("Average / min / max FPS","FPS medio / mín / máx"),fpsCount==0?tr("No samples","Sin datos"):(fpsSum/fpsCount)+" / "+fpsMin+" / "+fpsMax,c,top+24,cw);
            button(d,tr("Reset benchmark","Reiniciar medición"),c,top+59,cw,17,false,()->{fpsMin=Integer.MAX_VALUE;fpsMax=fpsCount=0;fpsSum=0;});
            if(top+95<bottom)button(d,tr("Compatible performance add-ons","Complementos compatibles"),c,top+80,cw,17,false,()->{tab=6;page=0;});
            text(d,tr("Presets take effect on the next launch.","Los perfiles se aplican al reiniciar."),c,bottom-12,MUTED,cw);
        }else if(tab==5){
            button(d,tr("Minecraft options: display & controls","Opciones de pantalla y controles"),c,top,cw,20,false,()->platform.openOptions());button(d,tr("Resource packs","Paquetes de recursos"),c,top+25,cw,20,false,()->platform.openPacks());
            text(d,tr("Resolution, VSync and graphics: use native options.","Resolución, VSync y gráficos: opciones nativas."),c,top+53,MUTED,cw);
        }else if(tab==6){
            int rh=23,per=Math.max(1,(bottom-top-24)/rh),pages=(MODS.length+per-1)/per;page=clamp(page,0,pages-1);
            for(int row=0;row<per&&page*per+row<MODS.length;row++){int i=page*per+row;final String k=MODS[i];int y=top+row*rh;boolean can=available.contains(k)||selected.contains(k);d.rect(c,y,cw,rh-3,SURFACE);text(d,MOD_NAMES[i],c+6,y+6,can?WHITE:MUTED,cw-60);if(can)switcher(d,c+cw-32,y+4,selected.contains(k),()->{if(!selected.remove(k))selected.add(k);addonRequest();});else text(d,tr("N/A","N/D"),c+cw-28,y+6,MUTED,24);}
            text(d,tr("Next launch","Próximo inicio"),c,bottom-13,MUTED,cw-60);arrows(d,c,bottom-18,cw,pages);
        }else if(tab==7){
            JsonObject profile=display("punch-mode-display.json");String n=js(profile,"name");text(d,n.isEmpty()?tr("No active saved configuration","Sin configuración activa"):n,c,top,WHITE,cw);
            text(d,tr("Quick HUD presets","Perfiles HUD rápidos"),c,top+18,MUTED,cw);int bw=(cw-8)/3;button(d,"PvP",c,top+31,bw,19,false,()->profile("PvP"));button(d,"Survival",c+bw+4,top+31,bw,19,false,()->profile("Survival"));button(d,"Minimal",c+2*(bw+4),top+31,bw,19,false,()->profile("Minimal"));
            text(d,tr("Saved version profiles: manage in the launcher.","Config. por versión: administrar en launcher."),c,top+60,MUTED,cw);
        }else if(tab==10){
            JsonObject social=display("punch-social-friends.json");boolean valid=false;
            try{long expires=social.get("expires").getAsLong();valid=expires>System.currentTimeMillis()/1000&&expires<=System.currentTimeMillis()/1000+45;}catch(Exception ignored){}
            boolean hidden=Files.exists(file("punch-social-hide"));
            panel(d,c,top,cw,29,SURFACE);text(d,tr("Punch badges on names & TAB","Insignias en nombres y TAB"),c+8,top+9,WHITE,cw-55);
            switcher(d,c+cw-34,top+7,!hidden,()->{try{if(Files.exists(file("punch-social-hide")))Files.delete(file("punch-social-hide"));else Files.write(file("punch-social-hide"),new byte[0]);}catch(IOException e){note("Unable to save");}});
            text(d,!valid?tr("Own badge local • connect for friends","Tu insignia es local · conecta para amigos"):!"true".equals(js(social,"enabled"))?tr("Own badge local • sharing disabled","Tu insignia es local · presencia privada"):!"true".equals(js(social,"minecraft_linked"))?tr("Own badge local • link for remote badges","Tu insignia es local · vincula para otros"):tr("Verified presence enabled","Presencia verificada activa"),c,top+36,MUTED,cw);
            if(valid&&social.has("friends")&&social.get("friends").isJsonArray()){
                JsonArray friends=social.getAsJsonArray("friends");int per=5,pages=Math.max(1,(friends.size()+per-1)/per);page=clamp(page,0,pages-1);
                for(int i=0;i<per&&page*per+i<friends.size();i++){if(!friends.get(page*per+i).isJsonObject())continue;JsonObject f=friends.get(page*per+i).getAsJsonObject();int yy=top+51+i*23;panel(d,c,yy,cw,21,SURFACE);text(d,js(f,"username"),c+7,yy+6,WHITE,cw-119);String status=js(f,"status");boolean online=f.has("online")&&f.get("online").getAsBoolean();text(d,status.equals("friend")?(online?tr("In game","Jugando"):tr("Offline","Desconectado")):status.equals("incoming")?tr("Incoming request","Solicitud recibida"):tr("Request sent","Enviada"),c+cw-112,yy+6,online?0xff52dd79:MUTED,105);}
                if(friends.size()==0)text(d,tr("No friends yet","No hay amigos aún"),c,top+58,MUTED,cw);
                arrows(d,c,bottom-20,cw,pages);
            }
            text(d,tr("Manage friends and privacy in Punch Account.","Gestiona amigos y privacidad en Punch Account."),c,bottom-1,MUTED,cw);
        }else{
            int leftWidth=237,right=c+leftWidth+12,rightWidth=cw-leftWidth-12;
            text(d,tr("Preferences","Preferencias"),c,top,WHITE,leftWidth);
            int yy=top+15,spacing=30;
            button(d,tr("Language: English","Idioma: Español"),c,yy,leftWidth,26,false,()->{language=language.equals("en")?"es":"en";save();});yy+=spacing;
            button(d,tr("Cosmetics key: ","Tecla cosméticos: ")+(char)cosmeticsKey,c,yy,leftWidth,26,false,()->{cosmeticsKey=cosmeticsKey==67?75:cosmeticsKey==75?79:67;save();});yy+=spacing;
            panel(d,c,yy,leftWidth,26,SURFACE);text(d,tr("Widget backgrounds","Fondo de widgets"),c+7,yy+9,WHITE,leftWidth-42);switcher(d,c+leftWidth-33,yy+7,background,()->{background=!background;save();});yy+=spacing;
            button(d,tr("Accent: ","Color: ")+new String[]{"Red","Gold","Blue"}[theme],c,yy,leftWidth,26,false,()->{theme=(theme+1)%3;save();});yy+=spacing;
            button(d,tr("Crosshair: ","Mira: ")+new String[]{"Cross","Dot","Long"}[style],c,yy,leftWidth,26,false,()->{style=(style+1)%3;save();});
            text(d,tr("Profiles and presets","Perfiles y ajustes"),right,top,WHITE,rightWidth);
            String[] names={tr("Competitive","Competitivo"),tr("Performance","Rendimiento"),tr("Balanced","Equilibrado"),tr("Quality","Calidad"),tr("Minimal HUD","HUD mínimo")};
            String[] hints={tr("PvP HUD profile","Perfil HUD PvP"),tr("Maximum FPS","Máximo FPS"),tr("Balanced graphics","Gráficos equilibrados"),tr("Preferred visuals","Prioriza gráficos"),tr("Less on screen","Menos elementos")};
            String[] codes={"pvp","fps","balanced","quality","minimal"};
            for(int i=0;i<names.length;i++){
                final String code=codes[i];int y=top+15+i*34;boolean active=preset.equals(code);
                panel(d,right,y,rightWidth,30,active?0xff3a3020:over(right,y,rightWidth,30)?ACTIVE:SURFACE);
                glyph(d,right+6,y+8,i==0?1:14,active?0xffffcb53:MUTED);
                text(d,names[i],right+24,y+5,active?0xffffcb53:WHITE,rightWidth-44);
                text(d,hints[i],right+24,y+17,MUTED,rightWidth-44);
                hits.add(new Hit(right,y,rightWidth,30,()->{if(code.equals("pvp"))profile("PvP");else if(code.equals("minimal"))profile("Minimal");else presetRequest(code);}));
            }

        }
        if(tab<4&&!cosmeticsMenu){int k=345;for(String mode:new String[]{"PvP","Survival","Minimal"}){button(d,mode,k,303,73,19,false,()->profile(mode));k+=79;}}
        text(d,System.currentTimeMillis()<noticeUntil?notice:"Right Shift / ESC",c,b+ph-11,System.currentTimeMillis()<noticeUntil?accent():MUTED,209);

    }
    public boolean click(int mx,int my,int button,int w,int h){frameTime=0;if(button!=0&&button!=1)return false;if(!editing){mx=(int)((mx-left)/zoom);my=(int)((my-up)/zoom);}if(button==0)for(int i=hits.size()-1;i>=0;i--){Hit box=hits.get(i);if(box.hit(mx,my)){box.action.run();return true;}}
        if(cosmeticsMenu&&!editing&&mx>=236&&mx<=426&&my>=94&&my<=249){previewDrag=true;previewPan=button==1;previewX=mx;previewY=my;return true;}if(button!=0)return false;
        if(editing)for(int i=IDS.length-1;i>=0;i--)if(on[i]&&platform.supported().contains(IDS[i])&&!IDS[i].equals("crosshair")){int a=px(i,w),b=py(i,h);if(mx>=a&&mx<a+sizeW(i)&&my>=b&&my<b+sizeH(i)){selectedWidget=drag=i;dragDX=mx-a;dragDY=my-b;return true;}}return true;}
    public boolean drag(int mx,int my,int w,int h){if(previewDrag){int a=(int)((mx-left)/zoom),b=(int)((my-up)/zoom);if(previewPan){panX=clamp(panX+a-previewX,-75,75);panY=clamp(panY+b-previewY,-70,70);}else{previewYaw=Math.floorMod(previewYaw+(a-previewX)*3,360);previewPitch=clamp(previewPitch+(b-previewY)*2,-85,85);}frameTime=0;previewX=a;previewY=b;return true;}if(drag<0)return false;int i=drag,a=clamp(mx-dragDX,0,Math.max(0,w-sizeW(i))),b=clamp(my-dragDY,0,Math.max(0,h-sizeH(i)));x[i]=IDS[i].equals("scoreboard")?a-(w-sizeW(i)-8):a;y[i]=IDS[i].equals("scoreboard")?b-(h/2-30):b;return true;}
    public boolean scroll(double amount){if(!cosmeticsMenu||editing||amount==0)return false;previewScale=clamp(previewScale+(amount>0?10:-10),50,210);frameTime=0;return true;}
    public void release(){previewDrag=false;if(drag>=0){drag=-1;save();}}
}
