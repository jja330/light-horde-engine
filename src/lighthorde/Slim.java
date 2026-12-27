package lighthorde;

import java.util.HashMap;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.Keyframe;

/**
 * An animation holds a position, a turn and a scale per bone and frame, three million frames with many mods, and most of them repeat:
 * the scale is nearly always 1, 1, 1 and a bone seldom changes its place on the parent bone. Equal values inside one animation are kept once.
 * The game only reads them afterwards (a loaded clip is never edited); the one clip it does write to, the ragdoll's, is left alone.
 */
public final class Slim {
    static final boolean ON = !"off".equals(System.getProperty("lighthorde.memory"));
    private static final Vector3f ONE = new Vector3f(1f, 1f, 1f);
    static long frames, shared;

    public static void clip(AnimationClip c) {
        try {
            if (ON && !c.isRagdoll) share(c.getKeyframes());
        } catch (RuntimeException e) {
            System.out.println("[LightHorde] " + e);                       // half shared is as good as before
        }
        c.recalculateKeyframesByBoneIndex();
    }

    static void share(Keyframe[] all) {
        HashMap<Bits, Object> known = new HashMap<>();
        Bits probe = new Bits();
        int n = 0;
        for (Keyframe k : all) {
            if (k == null) continue;
            Vector3f p = k.position, s = k.scale;
            Quaternion r = k.rotation;
            if (s != null && s != ONE && same(s.x, 1f) && same(s.y, 1f) && same(s.z, 1f)) { k.scale = ONE; n++; }
            else if (s != null && s != ONE) { Vector3f q = (Vector3f) one(known, probe.set(3, s.x, s.y, s.z, 0), s); if (q != s) { k.scale = q; n++; } }
            if (p != null) { Vector3f q = (Vector3f) one(known, probe.set(3, p.x, p.y, p.z, 0), p); if (q != p) { k.position = q; n++; } }
            if (r != null) { Quaternion q = (Quaternion) one(known, probe.set(4, r.x, r.y, r.z, r.w), r); if (q != r) { k.rotation = q; n++; } }
        }
        synchronized (Slim.class) { frames += all.length; shared += n; }
    }

    private static boolean same(float a, float b) { return Float.floatToRawIntBits(a) == Float.floatToRawIntBits(b); }

    private static Object one(HashMap<Bits, Object> known, Bits b, Object v) {
        Object o = known.get(b);
        if (o != null) return o;
        known.put(b.copy(), v);
        return v;
    }

    /** exact bits, so that nothing is rounded and -0 stays -0 */
    static final class Bits {
        int kind, a, b, c, d;
        Bits set(int kind, float a, float b, float c, float d) {
            this.kind = kind; this.a = Float.floatToRawIntBits(a); this.b = Float.floatToRawIntBits(b); this.c = Float.floatToRawIntBits(c); this.d = Float.floatToRawIntBits(d);
            return this;
        }
        Bits copy() { Bits q = new Bits(); q.kind = kind; q.a = a; q.b = b; q.c = c; q.d = d; return q; }
        @Override public int hashCode() { int h = ((((kind * 31 + a) * 31 + b) * 31 + c) * 31 + d) * 0x9E3779B9; return h ^ h >>> 15; }
        @Override public boolean equals(Object o) { Bits q = (Bits) o; return q.kind == kind && q.a == a && q.b == b && q.c == c && q.d == d; }
    }
}
