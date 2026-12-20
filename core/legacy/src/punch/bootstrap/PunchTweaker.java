package punch.bootstrap;

import java.io.File;
import java.util.*;
import net.minecraft.launchwrapper.*;

/** Starts only inside the Minecraft JVM selected by Punch. Never launches/attaches to other processes. */
public final class PunchTweaker implements ITweaker {
    private final List<String> args=new ArrayList<String>();
    @Override public void acceptOptions(List<String> options,File gameDir,File assetsDir,String version){
        args.addAll(options);
        if(gameDir!=null&&!args.contains("--gameDir")){args.add("--gameDir");args.add(gameDir.getAbsolutePath());}
        if(assetsDir!=null&&!args.contains("--assetsDir")){args.add("--assetsDir");args.add(assetsDir.getAbsolutePath());}
        if(version!=null&&!args.contains("--version")){args.add("--version");args.add(version);}
    }
    @Override public void injectIntoClassLoader(LaunchClassLoader loader){loader.registerTransformer("punch.transform.PunchTransformer");}
    @Override public String getLaunchTarget(){return "net.minecraft.client.main.Main";}
    @Override public String[] getLaunchArguments(){
        Object prior=Launch.blackboard.get("ArgumentList");
        // OptiFine is first when installed, and has already returned the complete game arguments.
        if(prior instanceof List&&!((List<?>)prior).isEmpty())return new String[0];
        return args.toArray(new String[args.size()]);
    }
}
