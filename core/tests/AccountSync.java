package punch.core;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
public class AccountSync {
    static void require(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("punch-account-test");
        Path file=dir.resolve("punch-account-display.json");
        try {
            Platform p=(Platform)Proxy.newProxyInstance(Platform.class.getClassLoader(),new Class[]{Platform.class},(o,m,a)->{
                if(m.getName().equals("configDir"))return dir;
                throw new UnsupportedOperationException();
            });
            Core core=new Core(p);
            long now=System.currentTimeMillis()/1000;
            Files.write(file,("{\"username\":\"Player\",\"verified_at\":"+now+"}").getBytes(StandardCharsets.UTF_8));
            core.open();require(core.js(core.account,"username").equals("Player"));
            Files.write(file,("{\"username\":\"Player\",\"verified_at\":"+(now-90)+"}").getBytes(StandardCharsets.UTF_8));
            core.lastAccountRead=0;core.refreshAccount();require(core.js(core.account,"username").isEmpty());
            Files.write(file,"{}".getBytes(StandardCharsets.UTF_8));
            core.lastAccountRead=0;core.refreshAccount();require(core.js(core.account,"username").isEmpty());
            System.out.println("AccountSync OK");
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir);}
    }
}
