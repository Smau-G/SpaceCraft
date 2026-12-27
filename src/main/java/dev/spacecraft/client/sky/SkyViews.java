package dev.spacecraft.client.sky;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.StarSystem;
import dev.spacecraft.core.Universe;
import dev.spacecraft.world.ModWorld;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Descobre de onde o ceu esta sendo visto. */
public final class SkyViews {
    /** Bloco do Overworld que fica na longitude e latitude 0 da Terra. */
    public static double anchorX, anchorZ;
    /** true: o voo manda na ancora. false: ela acompanha o jogador e congela acima de 100 blocos de altura. */
    public static boolean anchorLocked;
    /** Quando nao e null, vale no lugar da camera real (cenas e filmagens). */
    public static SkyView override;

    /** Entre estas alturas o ceu do vanilla vira o nosso. */
    static final double BLEND_LOW = 150, BLEND_HIGH = 500;

    private SkyViews() {}

    /** null em dimensoes que nao sao nossas (Nether, End, outros mods). */
    public static SkyView current(Camera camera, float partial) {
        if (override != null) return override;
        var flight = dev.spacecraft.client.flight.FlightClient.get();
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !camera.isInitialized()) return null;
        // pilotando, quem manda e a nave, para a imagem nao mudar na travessia
        if (flight != null) return flight.skyView();
        Vec3 c = camera.getPosition();
        SkyView aboard = dev.spacecraft.habitat.client.HabitatClient.sky(c);
        if (aboard != null) return aboard;
        double time = level.getDayTime() + (level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT) ? partial : 0), seconds = Util.getMillis() / 1000.0;
        if (level.dimension() == Level.OVERWORLD) {
            Body earth = Universe.SOL.body("earth");
            double alt = c.y - earth.baseY();
            if (!anchorLocked && alt <= 100) { anchorX = c.x; anchorZ = c.z; }
            return onGround(earth, c.x - anchorX, c.y, c.z - anchorZ, time, seconds, true);
        }
        if (level.dimension() != ModWorld.COSMOS) return null;
        Body b = Universe.isSpace(c.z) ? null : Universe.surfaceAt(c.x, c.z);
        if (b == null) return inSpace(new Vector3d(c.x, c.y, c.z), Universe.systemAt(c.x, c.z), time, seconds);
        return onGround(b, c.x - b.originX(), c.y, c.z - b.originZ(), time, seconds, false);
    }

    public static SkyView onGround(Body b, double dx, double y, double dz, double time, double seconds, boolean overworld) {
        Frames.Placed p = Frames.toSpace(b, dx, y, dz, time);
        return new SkyView(p.pos(), p.rot().conjugate(new Quaterniond()), b.system, b, y - b.baseY(), time, seconds, overworld);
    }

    public static SkyView inSpace(Vector3d cam, StarSystem system, double time, double seconds) {
        return new SkyView(cam, new Quaterniond(), system, null, Double.POSITIVE_INFINITY, time, seconds, false);
    }

    /** Seno da altura do Sol no lugar da camera; 1 no espaco, que esta sempre ao sol. */
    public static double sunHeight(SkyView v) {
        if (v.ground() == null) return 1;
        return new Vector3d(v.cam()).sub(v.ground().pos).normalize().dot(AirLook.sunFrom(v.ground()));
    }

    /** 0 = so vanilla, 1 = so o nosso ceu. */
    static double strength(SkyView v) {
        return v.overworld() ? Noise3.step(BLEND_LOW, BLEND_HIGH, v.altitude()) : 1;
    }
}
