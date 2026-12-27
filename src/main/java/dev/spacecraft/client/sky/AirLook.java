package dev.spacecraft.client.sky;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import java.util.IdentityHashMap;
import java.util.Map;
import org.joml.Vector3d;
import org.joml.Vector3f;

/** Como o ar de um corpo aparece. scale = raio do corpo em alturas de escala; density 0 = sem ar. */
record AirLook(float scale, float density, float haze, Vector3f top, Vector3f horizon, Vector3f near, Vector3f far) {
    private static final Map<Body, AirLook> CACHE = new IdentityHashMap<>();
    /** O ar so conta como ceu para mundos com pelo menos esta pressao. */
    static final double THIN = 0.0008;

    static AirLook of(Body b) { return CACHE.computeIfAbsent(b, AirLook::make); }

    private static AirLook make(Body b) {
        if (b.earthLike()) return new AirLook(26, 1.1F, 0.085F, rgb(0x78A7FF), rgb(0xC0D8FF), rgb(0xFFC45C), rgb(0xF0693F));
        if (b.kind == Body.Kind.GAS_GIANT) {
            int light = b.palette[b.palette.length - 1], mid = b.palette[b.palette.length / 2];
            return new AirLook(55, 0.5F, 0.05F, rgb(mid), rgb(light), rgb(light), rgb(mid));
        }
        if (b.def == null || b.def.pressure < THIN) return new AirLook(26, 0, 0, rgb(0), rgb(0), rgb(0xFFFFFF), rgb(0xFFFFFF));
        double p = b.def.pressure;
        float d = (float) (1.1 * Math.max(0.65, Math.min(1.5, Math.pow(p, 0.08))));
        return new AirLook((float) Math.max(16, Math.min(40, b.surfaceRadius() / 92)), d, (float) (0.085 * Math.max(0.6, Math.min(6, Math.pow(p, 0.38)))),
                rgb(b.def.skyTop), rgb(b.def.skyHorizon), rgb(b.def.sunsetNear), rgb(b.def.sunsetFar));
    }

    boolean exists() { return density > 0; }

    /** Visto de dentro o ar vale mais: o ceu do chao fica cheio e, subindo, abre ate o preto. */
    static float gain(double altitudeBlocks) {
        return (float) Noise3.lerp(Noise3.step(0, 900, altitudeBlocks), 3.4, 0.62);
    }

    /** Cor da nevoa na direcao em que se olha; mesma conta de airColor em ar.glsl, no horizonte. */
    Vector3f fog(double sunHeight, double towardSun) {
        double day = Noise3.step(-0.16, 0.26, sunHeight), tw = Math.exp(-Math.pow((sunHeight - 0.02) / 0.15, 2)), g = Math.max(0, towardSun);
        Vector3f c = new Vector3f(horizon).mul((float) day);
        c.lerp(new Vector3f(far).mul((float) (0.45 + 0.55 * day)), (float) (tw * 0.75 * (0.25 + 0.75 * g)));
        return c.lerp(near, (float) (tw * 0.95 * Math.pow(g, 5)));
    }

    static Vector3f rgb(int c) { return new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F); }

    static Vector3d sunFrom(Body b) {
        Vector3d s = new Vector3d(b.system.star().pos).sub(b.pos);
        return s.lengthSquared() < 1e-9 ? new Vector3d(0, 1, 0) : s.normalize();
    }

    static double altitudeBlocks(Body b, double dist) { return (dist - b.radius) * Frames.SCALE; }
}
