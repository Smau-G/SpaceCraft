package dev.spacecraft.creature;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Vento igual no servidor e no cliente, tirado so do relogio: serve para bichos, poeira e bandeiras. */
public final class Wind {
    private Wind() {}

    /** Direcao horizontal para onde o vento sopra; vira devagar, uns 60 graus a cada 10 minutos. */
    public static Vec3 direction(Level level) {
        double t = level.getGameTime() / 12000.0;
        double a = 0.9 * Math.sin(t * 1.3) + 0.7 * Math.sin(t * 0.57 + 2) + 0.6;
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    /** Forca da rajada, 0 a 1, que atravessa o terreno na direcao do vento. */
    public static float gust(Level level, double x, double z, float partial) {
        Vec3 d = direction(level);
        double t = (level.getGameTime() % 1_000_000 + partial) / 20.0 - (x * d.x + z * d.z) / 14.0;
        double s = Math.sin(t * 0.55) + 0.6 * Math.sin(t * 0.23 + 1.7) + 0.35 * Math.sin(t * 1.31 + 0.4);
        double g = Math.max(0, s - 0.35) / 1.6;
        return (float) Math.min(1, g * g * (3 - 2 * Math.min(1, g)));
    }
}
