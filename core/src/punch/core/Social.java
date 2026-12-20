package punch.core;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.google.gson.*;
/** Local, short-lived display bridge. The game never receives account tokens. */
public final class Social {
    private static Set<String> badges=Collections.emptySet();
    private static long expires,nextRead,nextWrite;
    private static boolean hidden;
    private static String last="";
    public static String id(UUID id){return id==null?"":id.toString().replace("-","");}
    /** Own badge is a local brand marker, not proof of Minecraft ownership or paid membership. */
    public static boolean has(UUID uid){
        if(uid==null||hidden||last.isEmpty())return false;
        String value=id(uid);
        return value.equals(last)||(System.currentTimeMillis()<expires&&badges.contains(value));
    }
    public static void tick(Path dir,UUID self,Collection<UUID> roster){
        long now=System.currentTimeMillis();String current=id(self);
        if(!current.equals(last)){badges=Collections.emptySet();expires=0;nextRead=0;nextWrite=0;last=current;}
        if(now>=nextWrite){
            nextWrite=now+4000;
            try{
                Files.createDirectories(dir);
                JsonObject out=new JsonObject();out.addProperty("uuid",current);out.addProperty("active",self!=null);out.addProperty("time",now/1000);
                JsonArray players=new JsonArray();int count=0;
                for(UUID u:roster){if(u!=null&&count++<250)players.add(new JsonPrimitive(id(u)));}out.add("players",players);
                Path dest=dir.resolve("punch-social-request.json"),tmp=dir.resolve("punch-social-request.tmp");
                Files.write(tmp,out.toString().getBytes(StandardCharsets.UTF_8));
                Files.move(tmp,dest,StandardCopyOption.REPLACE_EXISTING);
            }catch(Exception ignored){}
        }
        if(self==null){badges=Collections.emptySet();return;}
        if(now<nextRead)return;nextRead=now+1000;
        hidden=Files.exists(dir.resolve("punch-social-hide"));
        try{
            Path file=dir.resolve("punch-social-display.json");
            if(Files.size(file)>32768)throw new IllegalArgumentException();
            JsonObject data=new JsonParser().parse(new String(Files.readAllBytes(file),StandardCharsets.UTF_8)).getAsJsonObject();
            long deadline=data.get("expires").getAsLong()*1000L;
            if(deadline<=now||deadline>now+45000||!current.equals(data.get("uuid").getAsString()))throw new IllegalArgumentException();
            Set<String> result=new HashSet<>();
            for(JsonElement x:data.getAsJsonArray("players")){String value=x.getAsString();if(value.matches("[0-9a-f]{32}")&&result.size()<251)result.add(value);}
            if(Files.exists(dir.resolve("punch-social-hide")))result.clear();
            badges=result;expires=deadline;
        }catch(Exception ignored){badges=Collections.emptySet();expires=0;}
    }
}
