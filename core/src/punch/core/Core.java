package punch.core;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class Core {
    public static final String VERSION="0.1";
    static final int BG=0xff0b0c10, SURFACE=0xff17191f, ACTIVE=0xff252832, LINE=0xff373b46, RED=0xffe83e52, WHITE=0xfff5f5f7, MUTED=0xffaeb2bd;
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
            if(edit){d.rect(a,b,ww,hh,on[i]?0x88343b48:0x66404048);d.rect(a,b,ww,1,accent());d.rect(a,b+hh-1,ww,1,accent());}
            d.pushScale(a,b,sizes[i]/100f);
            if(id.equals("keys"))keys(d);
            else if(id.equals("scoreboard"))d.text("Scoreboard",4,4,accent());
            else {if(background)d.rect(0,0,baseW(i),baseH(i),0xb012141a);text(d,value(id),4,5,WHITE,baseW(i)-8);}
            d.pop();
        }
    }
    public void open(){account=display("punch-account-display.json");category=0;cosmeticsMenu=false;tab=0;page=0;editing=false;drag=-1;refreshAddons();}
    public void close(){save();platform.close();}
    private void button(Canvas d,String label,int a,int b,int w,int h,boolean active,Runnable action){
        if(w<=0||h<=0)return;panel(d,a,b,w,h,active?0xff67232a:over(a,b,w,h)?ACTIVE:SURFACE);text(d,label,a+6,b+(h-8)/2,active?WHITE:MUTED,w-12);hits.add(new Hit(a,b,w,h,action));}
    private void heading(Canvas d,String text,int x,int y){d.text(text,x,y,WHITE);}
    private void stat(Canvas d,String key,String value,int a,int b,int w){d.rect(a,b,w,31,SURFACE);text(d,key,a+6,b+4,MUTED,w-12);text(d,value,a+6,b+16,WHITE,w-12);}
    boolean cosmeticsMenu=false;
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
    void switcher(Canvas d,int x,int y,boolean active,Runnable r){
        panel(d,x,y,28,13,active?0xff24bd58:0xff41444d);panel(d,x+(active?16:2),y+2,9,9,0xfff5f5f7);hits.add(new Hit(x,y,28,13,r));
    }
    JsonObject display(String name){try{Path f=file(name);if(Files.size(f)>262144)return new JsonObject();return new JsonParser().parse(new String(Files.readAllBytes(f),StandardCharsets.UTF_8)).getAsJsonObject();}catch(Exception e){return new JsonObject();}}
    String js(JsonObject o,String k){try{return o.get(k).getAsString();}catch(Exception e){return "";}}
    public void openCosmetics(){open();cosmeticsMenu=true;}
    float zoom=1;int left,up,mouseX,mouseY,category;
    JsonObject account=new JsonObject();
    String[] slots={"All","Wings","Headbands","Capes","Fist Effects","Emotes","Animations","Auras","Trails","Particles","Other"};
    void panel(Canvas d,int x,int y,int w,int h,int color){
        d.rect(x+2,y,w-4,h,color);d.rect(x,y+2,2,h-4,color);d.rect(x+w-2,y+2,2,h-4,color);
    }
    boolean over(int x,int y,int w,int h){return mouseX>=x&&mouseX<x+w&&mouseY>=y&&mouseY<y+h;}
    // Modern launcher-style category pictograms. HUD widget glyphs remain bitmap;
    // navigation icons use thin, clean silhouettes like the desktop launcher.
    void categoryIcon(Canvas d,int x,int y,int n,int col){
        switch(n){
            case 0: // monitor
            case 5:
                d.rect(x+2,y+2,14,10,col);d.rect(x+4,y+4,10,6,BG);d.rect(x+8,y+12,2,2,col);d.rect(x+5,y+14,8,2,col);break;
            case 1: // crossed swords
                d.rect(x+3,y+2,2,12,col);d.rect(x+5,y+5,2,2,col);d.rect(x+7,y+7,2,2,col);d.rect(x+9,y+9,2,2,col);d.rect(x+11,y+11,2,4,col);
                d.rect(x+13,y+2,2,12,col);d.rect(x+11,y+5,2,2,col);d.rect(x+9,y+7,2,2,col);d.rect(x+7,y+9,2,2,col);d.rect(x+5,y+11,2,4,col);break;
            case 2: // movement
                d.rect(x+8,y+1,4,4,col);d.rect(x+7,y+6,5,4,col);d.rect(x+4,y+8,4,2,col);d.rect(x+11,y+8,4,2,col);d.rect(x+5,y+11,2,5,col);d.rect(x+12,y+11,2,5,col);break;
            case 3: // eye
                d.rect(x+2,y+7,3,2,col);d.rect(x+5,y+4,2,2,col);d.rect(x+7,y+3,4,2,col);d.rect(x+11,y+4,2,2,col);d.rect(x+13,y+7,3,2,col);d.rect(x+5,y+10,2,2,col);d.rect(x+7,y+11,4,2,col);d.rect(x+11,y+10,2,2,col);d.rect(x+8,y+6,4,4,col);d.rect(x+9,y+7,2,2,BG);break;
            case 4: // performance chart
                d.rect(x+2,y+12,3,4,col);d.rect(x+6,y+9,3,7,col);d.rect(x+10,y+5,3,11,col);d.rect(x+14,y+1,2,15,col);break;
            case 6: // add
                d.rect(x+8,y+2,3,13,col);d.rect(x+3,y+7,13,3,col);break;
            case 7: // sliders
                d.rect(x+2,y+3,14,2,col);d.rect(x+2,y+8,14,2,col);d.rect(x+2,y+13,14,2,col);d.rect(x+5,y+1,3,6,col);d.rect(x+11,y+6,3,6,col);d.rect(x+6,y+11,3,6,col);break;
            case 8: // cosmetics sparkle
                d.rect(x+8,y+1,2,5,col);d.rect(x+6,y+6,6,2,col);d.rect(x+8,y+8,2,7,col);d.rect(x+2,y+4,2,2,col);d.rect(x+14,y+11,2,2,col);break;
            default: // settings gear
                d.rect(x+7,y+1,4,4,col);d.rect(x+7,y+12,4,4,col);d.rect(x+1,y+7,4,4,col);d.rect(x+13,y+7,4,4,col);d.rect(x+5,y+5,8,8,col);d.rect(x+7,y+7,4,4,BG);break;
        }
    }
    void glyph(Canvas d,int x,int y,int n,int col){
        String[] rows=ICONS[n%ICONS.length].split("/");
        for(int j=0;j<rows.length;j++)for(int k=0;k<rows[j].length();k++)if(rows[j].charAt(k)=='1')d.rect(x+k*2,y+j*2,2,2,col);
    }
    static final String[] ICONS={"11111/10001/11111/00100/01110","10001/01010/00100/11011/10001","00100/01110/00100/01010/10001","01110/10001/10101/10001/01110","00001/00011/00111/01111/11111","11111/10001/10001/11111/00100","00100/00100/11111/00100/00100","01010/11111/01010/11111/01010","10101/11111/01110/01110/00000","00100/01110/11011/01110/00100","00100/00100/00000/11011/11011","01110/10101/10111/10001/01110","01110/10101/10001/10001/01110","11011/11111/01110/01010/01110"};
    void cosmeticPage(Canvas d,int c,int top,int cw,int bottom){
        for(int j=0;j<slots.length;j++){final int k=j;
            button(d,j==0?tr("My Cosmetics","Mis objetos"):slots[j],c,top+j*19,91,17,category==j,()->{category=k;page=0;});}
        int r=c+cw-150,m=(c+91+r)/2;
        String name=js(account,"username");
        text(d,name.isEmpty()?tr("Guest","Invitado"):name,m-42,top+3,WHITE,88);
        panel(d,m-54,top+166,108,10,0xff25242b);
        if(!platform.playing())text(d,tr("Join a world to preview","Entra a un mundo"),m-65,top+84,MUTED,132);
        text(d,category==0?tr("Equipped","Equipado"):slots[category],r,top+1,WHITE,148);
        JsonObject inv=account.getAsJsonObject("inventory");
        if(name.isEmpty()||inv==null||!inv.has("items")||!inv.has("equipped")){text(d,tr("Link Punch in launcher","Vincula Punch al iniciar"),r,top+23,MUTED,150);return;}
        JsonObject eq=inv.getAsJsonObject("equipped");List<JsonObject> list=new ArrayList<JsonObject>();
        for(JsonElement el:inv.getAsJsonArray("items")){
            JsonObject item=el.getAsJsonObject();String slot=js(item,"category");
            if(category==0?js(eq,slot).equals(js(item,"id")):slot.equals(slots[category])||(category==10&&!Arrays.asList(slots).contains(slot)))list.add(item);}
        int pages=Math.max(1,(list.size()+4)/5);page=clamp(page,0,pages-1);
        if(list.isEmpty())text(d,tr("No items here","Sin artículos"),r,top+26,MUTED,150);
        for(int n=0;n<5&&page*5+n<list.size();n++){
            JsonObject item=list.get(page*5+n);String slot=js(item,"category"),id=js(item,"id");boolean used=id.equals(js(eq,slot));int yy=top+17+n*33;
            panel(d,r,yy,150,30,SURFACE);glyph(d,r+7,yy+9,8,0xffffbf38);
            text(d,slot,r+23,yy+5,WHITE,97);text(d,js(item,"name"),r+23,yy+16,MUTED,97);
            button(d,used?"x":"+",r+123,yy+5,21,20,used,()->{
                Map<String,String> q=new HashMap<String,String>();q.put("product",used?"":id);q.put("slot",slot);
                write("punch-cosmetic-request.json",GSON.toJson(q));note(tr("Last change applies after exit","Último cambio al salir del juego"));});}
        arrows(d,r,top+192,150,pages);
    }
    public void menu(Canvas d,int w,int h,int mx,int my){
        hits.clear();d.rect(0,0,w,h,0xff090a0e);
        if(editing){hud(d,w,h,true);button(d,tr("Back","Volver"),6,h-22,48,16,true,()->{editing=false;save();});button(d,"Reset",57,h-22,45,16,false,()->{resetPositions();save();});button(d,"- size",105,h-22,54,16,false,()->{if(!IDS[selectedWidget].equals("scoreboard"))sizes[selectedWidget]=Math.max(75,sizes[selectedWidget]-25);save();});button(d,"+ size",162,h-22,54,16,false,()->{if(!IDS[selectedWidget].equals("scoreboard"))sizes[selectedWidget]=Math.min(150,sizes[selectedWidget]+25);save();});text(d,label(selectedWidget),6,h-34,WHITE,w-12);return;}
        int pw=590,ph=332,a=0,b=0,side=119,c=132,cw=445;
        zoom=Math.min((w-8f)/pw,(h-8f)/ph);left=(int)((w-pw*zoom)/2);up=(int)((h-ph*zoom)/2);
        mouseX=(int)((mx-left)/zoom);mouseY=(int)((my-up)/zoom);
        d.pushScale(left,up,zoom);
        panel(d,0,0,pw,ph,0xff111319);d.rect(1,1,pw-2,1,LINE);d.rect(1,ph-2,pw-2,1,LINE);d.rect(1,1,1,ph-2,LINE);d.rect(pw-2,1,1,ph-2,LINE);panel(d,123,40,cosmeticsMenu?457:tab<4?254:457,257,0xff15171d);
        panel(d,15,10,26,26,0xffd92d42);glyph(d,23,18,8,0xffffce43);d.rect(48,38,64,1,LINE);
        text(d,"PUNCH",48,13,WHITE,64);text(d,"CLIENT",48,24,MUTED,64);
        button(d,tr("English","Español"),451,11,76,20,false,()->{language=language.equals("en")?"es":"en";save();});
        button(d,"X",554,11,21,20,false,()->close());
        String[] tabs={ "HUD","PvP",tr("Movement","Movimiento"),tr("Visual","Visual"),tr("Performance","Rendimiento"),tr("Display","Pantalla"),"Add-ons","Mode Configs",tr("Cosmetics","Cosméticos"),tr("Settings","Ajustes")};
        int current=cosmeticsMenu?8:tab;
        for(int j=0;j<tabs.length;j++){final int t=j;int y=50+j*26;
            if(current==j||over(14,y,99,23)){panel(d,14,y,99,23,current==j?0xff51212a:ACTIVE);if(current==j){d.rect(14,y+3,3,17,RED);d.rect(18,y+3,1,17,0xff8f2a38);}}
            categoryIcon(d,19,y+3,j,current==j?WHITE:0xffb8bdc8);text(d,tabs[j],42,y+8,current==j?WHITE:0xffccccd0,70);
            hits.add(new Hit(14,y,99,23,()->{tab=t;page=0;cosmeticsMenu=t==8;}));}
        categoryIcon(d,c,51,current,accent());text(d,tabs[current],c+23,51,WHITE,200);
        String[] subtitles={tr("Customize your on-screen widgets","Personaliza los elementos en pantalla"),tr("Combat indicators and PvP tools","Indicadores de combate y herramientas PvP"),tr("Movement indicators and tracking","Indicadores y seguimiento de movimiento"),tr("Visual overlays and appearance","Elementos visuales y apariencia"),tr("Performance presets and live stats","Perfiles de rendimiento y estadísticas"),tr("Display and resource-pack options","Pantalla y paquetes de recursos"),tr("Compatible modules and add-ons","Módulos y complementos compatibles"),tr("Save and switch game profiles","Guardar y cambiar perfiles de juego"),tr("Equip and preview owned cosmetics","Equipa y previsualiza cosméticos"),tr("Customize your Punch experience","Personaliza tu experiencia Punch")};
        text(d,cosmeticsMenu?tr("Customize your character","Personaliza tu personaje"):subtitles[current],c+23,64,MUTED,225);
        int top=82,bottom=291;
        if(cosmeticsMenu){cosmeticPage(d,c,top,cw,bottom);}
        else if(tab<=3){
            ArrayList<Integer> items=new ArrayList<Integer>();
            for(int i=0;i<IDS.length;i++){String id=IDS[i];if(!platform.supported().contains(id))continue;
                if(tab==0||tab==1&&Arrays.asList("fps","keys","cps","ping","armor","effects","crosshair").contains(id)||tab==2&&Arrays.asList("keys","direction","xyz","waypoint","session").contains(id)||tab==3&&Arrays.asList("armor","effects","crosshair","held","scoreboard","biome","clock").contains(id))items.add(i);}
            int preview=193,list=cw-preview-(preview>0?8:0),rh=26,per=Math.max(1,(bottom-top-25)/rh),pages=Math.max(1,(items.size()+per-1)/per);page=clamp(page,0,pages-1);
            for(int row=0;row<per&&page*per+row<items.size();row++){
                final int i=items.get(page*per+row);int y=top+row*rh;panel(d,c,y,list,rh-2,selectedWidget==i||over(c,y,list,24)?0xff292d37:SURFACE);glyph(d,c+8,y+7,new int[]{4,10,11,4,9,13,12,2,5,3,3,1,3,0,9,6}[i],i==0?0xffffbb33:i==4?RED:WHITE);text(d,label(i),c+27,y+3,WHITE,list-91);text(d,description(i),c+27,y+14,MUTED,list-91);
                hits.add(new Hit(c,y,list-66,rh-3,()->selectedWidget=i));glyph(d,c+list-17,y+7,9,MUTED);hits.add(new Hit(c+list-23,y,23,24,()->{selectedWidget=i;editing=true;}));
                switcher(d,c+list-58,y+6,on[i],()->{selectedWidget=i;on[i]=!on[i];save();});
            }
            if(preview>0){int v=c+list+8,i=selectedWidget;panel(d,v,40,preview,257,0xff171920);d.rect(v+1,41,preview-2,1,LINE);top=45;text(d,tr("PREVIEW","VISTA PREVIA"),v+6,top+7,MUTED,preview-12);text(d,label(i),v+6,top+20,WHITE,preview-12);
                int yy=top+36;d.rect(v+6,yy,preview-12,94,0xff202d3a);d.rect(v+6,yy,preview-12,1,0xff465363);
                if(IDS[i].equals("keys")){d.pushScale(v+11,yy+22,1.1f);keys(d);d.pop();}
                else if(IDS[i].equals("crosshair")){d.pushScale(v+6,yy,1f);drawCrosshair(d,preview-12,94);d.pop();}
                else text(d,value(IDS[i]),v+10,yy+12,WHITE,preview-20);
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
        }else{
            // Settings has two focused pages with working controls and instant persistence.
            int yy=top;
            if(page==0){
                text(d,tr("GENERAL","GENERAL"),c,yy,MUTED,cw);yy+=15;
                stat(d,tr("Language","Idioma"),language.equals("en")?"English":"Español",c,yy,cw);yy+=36;
                button(d,tr("Change language","Cambiar idioma"),c,yy,cw,19,false,()->{language=language.equals("en")?"es":"en";save();});yy+=25;
                stat(d,tr("Interface accent","Color de interfaz"),new String[]{"Punch Red","Gold","Ice Blue"}[theme],c,yy,cw);yy+=36;
                button(d,tr("Cycle accent color","Cambiar color de acento"),c,yy,cw,19,false,()->{theme=(theme+1)%3;save();});yy+=25;
                stat(d,tr("HUD widget backgrounds","Fondos de widgets"),background?tr("Enabled","Activados"):tr("Disabled","Desactivados"),c,yy,cw);yy+=36;
                button(d,tr("Toggle widget backgrounds","Alternar fondos"),c,yy,cw,19,background,()->{background=!background;save();});
                text(d,tr("Changes are saved automatically.","Los cambios se guardan automáticamente."),c,bottom-31,MUTED,cw);
            }else{
                text(d,tr("HUD & CONTROLS","HUD Y CONTROLES"),c,yy,MUTED,cw);yy+=15;
                stat(d,tr("Cosmetics menu key","Tecla del menú de cosméticos"),"C / K / O",c,yy,cw);yy+=36;
                button(d,tr("Change cosmetics key","Cambiar tecla"),c,yy,cw,19,false,()->{cosmeticsKey=cosmeticsKey==67?75:cosmeticsKey==75?79:67;save();});yy+=25;
                stat(d,tr("Crosshair style","Estilo de mira"),new String[]{"Cross","Dot","Long"}[style],c,yy,cw);yy+=36;
                button(d,tr("Change crosshair style","Cambiar estilo de mira"),c,yy,cw,19,false,()->{style=(style+1)%3;save();});yy+=25;
                button(d,tr("Reset HUD positions","Restablecer posiciones HUD"),c,yy,cw,19,false,()->{resetPositions();save();note(tr("HUD positions reset","Posiciones HUD restablecidas"));});yy+=25;
                button(d,tr("Reset HUD sizes","Restablecer tamaños HUD"),c,yy,cw,19,false,()->{Arrays.fill(sizes,100);save();note(tr("HUD sizes reset","Tamaños HUD restablecidos"));});
            }
            button(d,tr("General","General"),c,bottom-19,64,16,page==0,()->page=0);
            button(d,tr("HUD & Controls","HUD y controles"),c+70,bottom-19,105,16,page==1,()->page=1);
        }
        if(tab<4&&!cosmeticsMenu){int k=345;for(String mode:new String[]{"PvP","Survival","Minimal"}){button(d,mode,k,303,73,19,false,()->profile(mode));k+=79;}}
        text(d,System.currentTimeMillis()<noticeUntil?notice:"Right Shift / ESC",c,b+ph-11,System.currentTimeMillis()<noticeUntil?accent():MUTED,209);
        d.pop();
        if(cosmeticsMenu&&platform.playing())d.player(left+(int)(325*zoom),up+(int)(249*zoom),Math.max(1,(int)(71*zoom)),(325-mouseX)/3,(160-mouseY)/3);
    }
    public boolean click(int mx,int my,int button,int w,int h){if(button!=0)return false;if(!editing){mx=(int)((mx-left)/zoom);my=(int)((my-up)/zoom);}for(int i=hits.size()-1;i>=0;i--){Hit box=hits.get(i);if(box.hit(mx,my)){box.action.run();return true;}}
        if(editing)for(int i=IDS.length-1;i>=0;i--)if(on[i]&&platform.supported().contains(IDS[i])&&!IDS[i].equals("crosshair")){int a=px(i,w),b=py(i,h);if(mx>=a&&mx<a+sizeW(i)&&my>=b&&my<b+sizeH(i)){selectedWidget=drag=i;dragDX=mx-a;dragDY=my-b;return true;}}return true;}
    public boolean drag(int mx,int my,int w,int h){if(drag<0)return false;int i=drag,a=clamp(mx-dragDX,0,Math.max(0,w-sizeW(i))),b=clamp(my-dragDY,0,Math.max(0,h-sizeH(i)));x[i]=IDS[i].equals("scoreboard")?a-(w-sizeW(i)-8):a;y[i]=IDS[i].equals("scoreboard")?b-(h/2-30):b;return true;}
    public void release(){if(drag>=0){drag=-1;save();}}
}
