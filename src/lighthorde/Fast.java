package lighthorde;

import zombie.MovingObjectUpdateScheduler;
import zombie.UpdateSchedulerSimulationLevel;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.iso.IsoMovingObject;

/**
 * Decides how often a zombie is simulated. The engine's own levels are used (every frame, every 2nd, 4th ... frame, with the time step scaled),
 * and an attack, a lunge, a fall or a hit reaction still asks for every frame itself. What changes: only the nearest zombies are always
 * at full rate; the rest of a crowd on screen runs every 2nd frame, and unseen ones are not sped up again just because the frame rate is good.
 */
public final class Fast {
    static final int FULL = Integer.getInteger("lighthorde.full", 60);     // so many of the nearest zombies stay at full rate
    static final int AB = Integer.getInteger("lighthorde.ab", 0);          // test only: switch on and off every so many seconds and print frame times
    static final float CALM = 24.9f;                                       // a frame rate at which the engine neither raises nor lowers the level
    private static long frame = -1;
    private static final int BINS = 512;
    private static final float PER_TILE = 8f;                               // the bins are an eighth of a tile wide
    private static final int[] hist = new int[BINS];
    private static float radius = 1000f;
    static boolean on = true;
    private static long last, since;
    private static int frames, full, all;
    private static final float[] ms = new float[4096];
    private static int seen;

    public static UpdateSchedulerSimulationLevel level(MovingObjectUpdateScheduler s, IsoMovingObject o, float fps) {
        if (!(o instanceof IsoZombie)) return s.getUpdateSchedulerSimulationLevelForObject(o, fps);
        long f = s.getFrameCounter();
        if (f != frame) { frame = f; newFrame(); }
        float d = 1000f;
        for (int i = 0; i < IsoPlayer.numPlayers; i++) {
            IsoPlayer p = IsoPlayer.players[i];
            if (p != null) d = Math.min(d, o.DistTo(p));
        }
        hist[Math.max(0, Math.min(BINS - 1, (int) (d * PER_TILE)))]++;
        UpdateSchedulerSimulationLevel l = on ? choose(s, o, fps, d) : s.getUpdateSchedulerSimulationLevelForObject(o, fps);
        all++;
        if (l == UpdateSchedulerSimulationLevel.FULL) full++;
        return l;
    }

    private static UpdateSchedulerSimulationLevel choose(MovingObjectUpdateScheduler s, IsoMovingObject o, float fps, float d) {
        UpdateSchedulerSimulationLevel l = s.getUpdateSchedulerSimulationLevelForObject(o, Math.min(fps, CALM));
        UpdateSchedulerSimulationLevel min = o.getMinimumSimulationLevel();
        if (min == UpdateSchedulerSimulationLevel.FULL || d <= radius) return l;              // dying and falling ones ask for every frame
        if (l == UpdateSchedulerSimulationLevel.FULL) l = l.less();
        return l.max(min);                                                 // never less than the game itself asks for: attacks, lunges and hits keep their timing
    }

    /** the distance within which the FULL nearest zombies stand. By number, not by distance: a horde that has reached the player stands within a few tiles */
    private static void newFrame() {
        int n = 0, i = 0;
        for (; i < BINS; i++) { n += hist[i]; if (n > FULL) break; }
        radius = i >= BINS - 1 ? 1000f : i / PER_TILE;
        seen = 0;
        for (i = 0; i < BINS; i++) { seen += hist[i]; hist[i] = 0; }
        if (AB > 0) measure();
    }

    private static float q(double f) {
        java.util.Arrays.sort(ms, 0, frames);
        return frames == 0 ? 0 : Math.round(ms[(int) (f * (frames - 1))] * 10) / 10f;
    }

    private static void measure() {
        long t = System.nanoTime();
        if (since == 0) since = t;
        double age = (t - since) / 1e9;
        if (age > 2.5) { if (frames < ms.length) ms[frames++] = (t - last) / 1e6f; }              // the first moments after a switch do not count
        last = t;
        if (age > AB) {
            System.out.println("[DIR] LHFAST " + (on ? "on " : "off") + " zombies=" + seen + " median=" + q(.5) + "ms p90=" + q(.9) + "ms full-rate=" + 100 * full / Math.max(1, all) + "%");
            on = !on;
            since = t; frames = full = all = 0;
        }
    }
}
