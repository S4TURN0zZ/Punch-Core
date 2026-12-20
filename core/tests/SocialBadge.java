package punch.core;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class SocialBadge {
    static void check(boolean result,String msg){if(!result)throw new AssertionError(msg);}
    static void reread()throws Exception{java.lang.reflect.Field f=Social.class.getDeclaredField("nextRead");f.setAccessible(true);f.setLong(null,0);}
    static void tick(Path p,UUID me,UUID other)throws Exception{reread();Social.tick(p,me,Arrays.asList(me,other));}
    public static void main(String[] args)throws Exception{
        Path p=Files.createTempDirectory("punch-social-test");
        UUID me=UUID.randomUUID(),other=UUID.randomUUID(),wrong=UUID.randomUUID();
        try{
            tick(p,me,other);
            check(Social.has(me),"own badge must work offline without API file");
            check(!Social.has(other),"remote badge must not be granted locally");
            Path display=p.resolve("punch-social-display.json");
            Files.write(display,("{\"uuid\":\""+Social.id(wrong)+"\",\"players\":[\""+Social.id(other)+"\"],\"expires\":"+(System.currentTimeMillis()/1000+20)+"}").getBytes(StandardCharsets.UTF_8));
            tick(p,me,other);check(Social.has(me)&&!Social.has(other),"wrong account rejected");
            Files.write(display,("{\"uuid\":\""+Social.id(me)+"\",\"players\":[\""+Social.id(other)+"\"],\"expires\":"+(System.currentTimeMillis()/1000+20)+"}").getBytes(StandardCharsets.UTF_8));
            tick(p,me,other);check(Social.has(me)&&Social.has(other),"verified match displayed");
            Files.write(p.resolve("punch-social-hide"),new byte[0]);
            tick(p,me,other);check(!Social.has(me)&&!Social.has(other),"hide all badges");
            Files.delete(p.resolve("punch-social-hide"));Files.delete(display);
            tick(p,me,other);check(Social.has(me)&&!Social.has(other),"API unavailable only clears remote badges");
            Social.tick(p,null,Collections.emptyList());check(!Social.has(me),"disconnect clears own badge");
            tick(p,wrong,other);check(Social.has(wrong)&&!Social.has(me),"new local identity");
            System.out.println("SocialBadge: 7 checks passed");
        }finally{try(java.util.stream.Stream<Path> paths=Files.walk(p)){paths.sorted(java.util.Comparator.reverseOrder()).forEach(v->{try{Files.deleteIfExists(v);}catch(Exception ignored){}});}}
    }
}
