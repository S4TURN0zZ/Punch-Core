package punch.core;

import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

/** The only boundary between Punch's shared UI and a Minecraft version. */
public interface Platform {
    Path configDir();
    boolean playing();
    boolean mouseDown(int button);
    boolean keyDown(int key); // 0=W,1=A,2=S,3=D,4=jump
    int fps();
    Map<String,String> snapshot();
    Set<String> supported();
    String worldKey();
    double[] position();
    boolean dead();
    void close();
    void openPacks();
    void openOptions();
}
