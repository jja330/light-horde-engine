"""Builds LightHordeEngine.jar. The game's own classes are too new for the compiler on this PC, so it gets empty stand-ins with the same names; they are not shipped."""
import os
import subprocess
import tempfile
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
JAVAC = os.environ.get("JAVAC", "javac")  # any JDK from 9 on
STUBS = {
    "zombie/UpdateSchedulerSimulationLevel": "package zombie; public enum UpdateSchedulerSimulationLevel { FULL; public UpdateSchedulerSimulationLevel less() { return null; } public UpdateSchedulerSimulationLevel max(UpdateSchedulerSimulationLevel o) { return null; } }",
    "zombie/MovingObjectUpdateScheduler": "package zombie; public class MovingObjectUpdateScheduler { public long getFrameCounter() { return 0; } public UpdateSchedulerSimulationLevel getUpdateSchedulerSimulationLevelForObject(zombie.iso.IsoMovingObject o, float f) { return null; } }",
    "zombie/iso/IsoMovingObject": "package zombie.iso; public class IsoMovingObject { public float DistTo(IsoMovingObject o) { return 0; } public zombie.UpdateSchedulerSimulationLevel getMinimumSimulationLevel() { return null; } public boolean isSceneCulled() { return false; } }",
    "zombie/characters/IsoGameCharacter": "package zombie.characters; public class IsoGameCharacter extends zombie.iso.IsoMovingObject { public boolean hasActiveModel() { return false; } public zombie.core.physics.BallisticsTarget getBallisticsTarget() { return null; } public zombie.iso.IsoGridSquare getCurrentSquare() { return null; } public float getX() { return 0; } public float getY() { return 0; } }",
    "zombie/core/physics/BallisticsTarget": "package zombie.core.physics; public class BallisticsTarget { }",
    "zombie/iso/IsoGridSquare": "package zombie.iso; public class IsoGridSquare { }",
    "zombie/characters/IsoZombie": "package zombie.characters; public class IsoZombie extends IsoGameCharacter { }",
    "zombie/characters/IsoPlayer": "package zombie.characters; public class IsoPlayer extends IsoGameCharacter { public static int numPlayers; public static IsoPlayer[] players; public float getZombieRelevenceScore(IsoZombie z) { return 0; } }",
    "org/lwjgl/util/vector/Vector3f": "package org.lwjgl.util.vector; public class Vector3f { public float x, y, z; public Vector3f(float a, float b, float c) { } }",
    "org/lwjgl/util/vector/Quaternion": "package org.lwjgl.util.vector; public class Quaternion { public float x, y, z, w; }",
    "zombie/core/skinnedmodel/animation/Keyframe": "package zombie.core.skinnedmodel.animation; public class Keyframe { public org.lwjgl.util.vector.Vector3f position, scale; public org.lwjgl.util.vector.Quaternion rotation; }",
    "zombie/core/skinnedmodel/animation/AnimationClip": "package zombie.core.skinnedmodel.animation; public class AnimationClip { public boolean isRagdoll; public Keyframe[] getKeyframes() { return null; } public void recalculateKeyframesByBoneIndex() { } }",
}
with tempfile.TemporaryDirectory() as td:
    td = Path(td)
    files = []
    for n, t in STUBS.items():
        f = td / "stub" / (n + ".java")
        f.parent.mkdir(parents=True, exist_ok=True)
        f.write_text(t)
        files.append(str(f))
    (td / "out").mkdir()
    files += [str(f) for f in (HERE / "src").rglob("*.java")]
    subprocess.run([JAVAC, "-encoding", "UTF-8", "-d", str(td / "out"), *files], check=True, timeout=60)
    with zipfile.ZipFile(HERE / "LightHordeEngine.jar", "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\r\nPremain-Class: lighthorde.Agent\r\n\r\n")
        for c in ("lighthorde/Main.class", "lighthorde/Fast.class", "lighthorde/Agent.class", "lighthorde/Slim.class", "lighthorde/Slim$Bits.class", "lighthorde/Host.class"):
            z.write(td / "out" / c, c)
print("built", (HERE / "LightHordeEngine.jar").stat().st_size, "bytes")
