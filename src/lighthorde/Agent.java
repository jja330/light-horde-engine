package lighthorde;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.nio.charset.StandardCharsets;
import java.security.ProtectionDomain;

/**
 * Changes a few instructions while the game loads its classes; no game file is touched:
 * the update scheduler asks Fast how often a zombie runs, and a freshly loaded animation goes through Slim, which stores equal values once,
 * and the Host button starts its server through Host, which gives it a leaner memory setup.
 * If a class does not look exactly as expected (the game was updated), it is left as shipped.
 */
public final class Agent implements ClassFileTransformer {
    static final String TARGET = "zombie/MovingObjectUpdateScheduler", CALLED = "getUpdateSchedulerSimulationLevelForObject";
    static final String DESC = "(Lzombie/iso/IsoMovingObject;F)Lzombie/UpdateSchedulerSimulationLevel;";
    static final String CLIP = "zombie/core/skinnedmodel/animation/AnimationClip", HOST = "zombie/network/CoopMaster";

    public static void premain(String args, Instrumentation inst) {
        inst.addTransformer(new Agent());
    }

    @Override
    public byte[] transform(ClassLoader loader, String name, Class<?> old, ProtectionDomain pd, byte[] b) {
        boolean clip = CLIP.equals(name), host = HOST.equals(name);
        if (!clip && !host && !(TARGET.equals(name) && Boolean.getBoolean("lighthorde.fast"))) return null;   // zombies in sight run as the game made them, unless asked
        try {
            byte[] r = clip ? patchClip(b) : host ? patchHost(b) : patch(b);
            String part = clip ? "memory part" : host ? "server part" : "engine part";
            System.out.println(r == null ? "[LightHorde] the game has changed, " + part + " stays off" : "[LightHorde] " + part + " active");
            return r;
        } catch (Throwable t) {
            System.out.println("[LightHorde] engine part stays off: " + t);
            return null;
        }
    }

    static int u2(byte[] b, int p) { return (b[p] & 255) << 8 | b[p + 1] & 255; }

    static int u4(byte[] b, int p) { return u2(b, p) << 16 | u2(b, p + 2); }

    static byte[] patch(byte[] b) throws Exception {
        return patch(b, TARGET, CALLED, DESC, "startFrame", "lighthorde/Fast", "level", "(L" + TARGET + ";" + DESC.substring(1));
    }

    static byte[] patchClip(byte[] b) throws Exception {
        return patch(b, CLIP, "recalculateKeyframesByBoneIndex", "()V", "<init>", "lighthorde/Slim", "clip", "(L" + CLIP + ";)V");
    }

    static byte[] patchHost(byte[] b) throws Exception {
        return patch(b, "java/lang/ProcessBuilder", "start", "()Ljava/lang/Process;", null, "lighthorde/Host", "start", "(Ljava/lang/ProcessBuilder;)Ljava/lang/Process;");
    }

    /** in method "in" (null: in whichever, but only one) the one call of target.called becomes a call of the static method with.name, which gets the same values from the stack */
    static byte[] patch(byte[] b, String target, String called, String desc, String in, String with, String as, String asDesc) throws Exception {
        int n = u2(b, 8), p = 10;
        int[] at = new int[n];
        for (int i = 1; i < n; i++) {
            at[i] = p;
            switch (b[p]) {
                case 1: p += 3 + u2(b, p + 1); break;
                case 3: case 4: case 9: case 10: case 11: case 12: case 17: case 18: p += 5; break;
                case 5: case 6: p += 9; i++; break;
                case 7: case 8: case 16: case 19: case 20: p += 3; break;
                case 15: p += 4; break;
                default: return null;
            }
        }
        int poolEnd = p, ref = 0;
        for (int i = 1; i < n; i++) {
            if (at[i] == 0 || b[at[i]] != 10) continue;
            int nt = at[u2(b, at[i] + 3)];
            if (utf(b, at[u2(b, at[u2(b, at[i] + 1)] + 1)]).equals(target) && utf(b, at[u2(b, nt + 1)]).equals(called) && utf(b, at[u2(b, nt + 3)]).equals(desc)) ref = i;
        }
        if (ref == 0) return null;
        p = poolEnd + 6;
        p += 2 + 2 * u2(b, p);
        for (int k = 0; k < 2; k++) {                                       // fields, then methods
            int count = u2(b, p);
            p += 2;
            for (int m = 0; m < count; m++) {
                String name = utf(b, at[u2(b, p + 2)]);
                int flags = p, attrs = u2(b, p + 6);
                p += 8;
                for (int a = 0; a < attrs; a++) {
                    int len = u4(b, p + 2);
                    if (k == 1 && (in == null || name.equals(in)) && utf(b, at[u2(b, p)]).equals("Code")) {
                        int code = p + 14, end = code + u4(b, p + 10), hit = 0, hits = 0;
                        for (int q = code; q + 2 < end; q++)
                            if (((b[q] & 255) == 182 || (b[q] & 255) == 183) && u2(b, q + 1) == ref) { hit = q; hits++; }
                        if (hits == 0 && (in == null || in.equals("<init>"))) { p += 6 + len; continue; }      // another constructor
                        if (hits != 1 || ref == -1) return null;
                        b = b.clone();
                        b[hit] = (byte) 184;                                // invokestatic takes the same three values off the stack
                        b[hit + 1] = (byte) (n + 5 >> 8);
                        b[hit + 2] = (byte) (n + 5);
                        ref = -1;
                    }
                    p += 6 + len;
                }
                if (k == 1 && name.equals(called) && !target.startsWith("java/")) {                        // our class calls it from outside
                    if (b == null) return null;
                    b = b.clone();
                    b[flags + 1] = (byte) (b[flags + 1] & ~6 | 1);
                }
            }
        }
        if (ref != -1) return null;
        ByteArrayOutputStream pool = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(pool);
        d.write(b, 0, 8);
        d.writeShort(n + 6);
        d.write(b, 10, poolEnd - 10);
        d.writeByte(1); d.writeUTF(with);                // n
        d.writeByte(7); d.writeShort(n);                                    // n+1
        d.writeByte(1); d.writeUTF(as);                                // n+2
        d.writeByte(1); d.writeUTF(asDesc); // n+3
        d.writeByte(12); d.writeShort(n + 2); d.writeShort(n + 3);          // n+4
        d.writeByte(10); d.writeShort(n + 1); d.writeShort(n + 4);          // n+5
        d.write(b, poolEnd, b.length - poolEnd);
        return pool.toByteArray();
    }

    static String utf(byte[] b, int p) { return new String(b, p + 3, u2(b, p + 1), StandardCharsets.UTF_8); }
}
