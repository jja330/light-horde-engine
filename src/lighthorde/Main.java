package lighthorde;

import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.ProtectionDomain;

/**
 * The game's launcher starts this class instead of the game's own; it puts the changed classes in place and then starts the game.
 * (-javaagent would do the same, but ProjectZomboid64.exe cannot load Java's agent library and ends at once; java.exe, which runs the Host button's server, can.)
 * Whatever goes wrong here, the game starts as shipped.
 */
public final class Main {
    public static void main(String[] args) throws Throwable {
        String shipped = "zombie.gameStates.MainScreenState", game = System.getProperty("lighthorde.main", shipped);
        ClassLoader loader = Main.class.getClassLoader();
        try {
            Method define = ClassLoader.class.getDeclaredMethod("defineClass", String.class, byte[].class, int.class, int.class, ProtectionDomain.class);
            define.setAccessible(true);
            ProtectionDomain pd = Class.forName(shipped, false, loader).getProtectionDomain();     // the game's jar is signed: all its classes must come from the same signer
            Agent a = new Agent();
            for (String name : new String[] {Agent.CLIP, Agent.HOST, Agent.TARGET}) {
                try (InputStream in = loader.getResourceAsStream(name + ".class")) {
                    byte[] b = in == null ? null : a.transform(loader, name, null, pd, in.readAllBytes());
                    if (b != null) define.invoke(loader, name.replace('/', '.'), b, 0, b.length, pd);
                }
            }
        } catch (Throwable t) {
            System.out.println("[LightHorde] stays off: " + (t instanceof InvocationTargetException ? t.getCause() : t));
        }
        try {
            Class.forName(game, true, loader).getMethod("main", String[].class).invoke(null, (Object) args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }
}
