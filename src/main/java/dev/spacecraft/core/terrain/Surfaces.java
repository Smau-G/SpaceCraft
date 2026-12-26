package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;

/** Provisorio: chao plano. */
public final class Surfaces {
    public static Surface get(Body b) {
        return new Surface() {
            @Override public int height(double dx, double dz) { return b.baseY(); }
            @Override public int color(double dx, double dz) { return b.palette[b.palette.length / 2]; }
        };
    }
}
