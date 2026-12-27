package lighthorde;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * The Host button starts a second Java program. The game tells it to take its whole memory limit at once (-Xms = -Xmx);
 * here it starts small and grows as needed up to the same limit, and it gets this add-on too, for the shared animation values.
 * If the server cannot be started this way, it is started exactly as the game wanted.
 */
public final class Host {
    /** more options for the server, set by the installer: -Dlighthorde.server="..." ; "off" = the game's own command */
    static final String MORE = System.getProperty("lighthorde.server", "");

    public static Process start(ProcessBuilder p) throws IOException {
        List<String> old = new ArrayList<>(p.command());
        if (!MORE.equals("off")) {
            try {
                List<String> c = lean(old, jar(), MORE);
                System.out.println("[LightHorde] server starts with a lean memory setup");
                return p.command(c).start();
            } catch (IOException | RuntimeException e) {
                System.out.println("[LightHorde] server starts as shipped: " + e);
                p.command(old);
            }
        }
        return p.start();
    }

    static List<String> lean(List<String> old, String jar, String more) {
        List<String> c = new ArrayList<>(old), add = new ArrayList<>();
        boolean gc = more.contains("-XX:+Use") && more.contains("GC");
        boolean had = false;
        for (int i = 1; i < c.size(); i++) had |= c.get(i).startsWith("-Xmx");
        if (!had) return c;                                                  // not the command we know
        c.removeIf(a -> a.startsWith("-Xms") || gc && a.matches("-XX:\\+Use\\w*GC"));
        if (jar != null) add.add("-javaagent:" + jar);
        for (String a : more.split(" ")) if (!a.isEmpty()) add.add(a);
        c.addAll(1, add);
        return c;
    }

    /** the add-on's own file; java wants a path it can read, so only plain letters are passed on */
    static String jar() {
        try {
            String f = new File(Host.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath();
            return f.chars().allMatch(ch -> ch < 128) ? f : null;
        } catch (Exception e) { return null; }
    }
}
