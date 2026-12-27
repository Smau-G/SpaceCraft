package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;

/** Pintura de corpos que se veem mas nao tem ficha: rocha com crateras, faixas de gas, continentes ou fogo. */
final class GlobePaint implements Surface {
    private final Body b;
    private final double circ, quarter;
    private final Noise wide, mid, fine, warp;
    private final Craters craters;

    GlobePaint(Body b) {
        this.b = b;
        circ = b.circumference(); quarter = circ / 4;
        wide = new Noise(b.seed + 1, circ, circ / 5, 5, 0.52);
        mid = new Noise(b.seed + 2, circ, circ / 16, 4, 0.55);
        fine = new Noise(b.seed + 3, circ, circ / 60, 3, 0.55);
        warp = new Noise(b.seed + 4, circ, circ / 9, 4, 0.5);
        craters = b.kind != Body.Kind.PLANET && b.kind != Body.Kind.MOON || b.isEarth() ? null
                : new Craters(b.seed + 5, circ, quarter * 1.1, circ / 26, (c, r) -> {
            c.r = circ / 26 / 1.9 * (0.12 + 0.88 * Math.pow(r.getAsDouble(), 3));
            c.age = r.getAsDouble();
            c.depth = 1 - 0.6 * c.age; c.rim = 0.7 * c.depth;
            return r.getAsDouble() < 0.8;
        });
    }

    private int ramp(double t) {
        int[] p = b.palette;
        t = Math.max(0, Math.min(0.9999, t)) * (p.length - 1);
        int i = (int) t;
        return p.length == 1 ? p[0] : Terrain.mix(p[i], p[i + 1], t - i);
    }

    @Override public int height(double dx, double dz) { return b.baseY(); }

    @Override public int color(double dx, double dz) {
        double x = dx % circ, lat = dz / quarter;
        if (x < 0) x += circ;
        if (x >= circ) x = 0;
        switch (b.kind) {
            case STAR: {
                double g = 1 - mid.ridge(x, dz), s = wide.at(x, dz);
                return ramp(0.35 + g * 0.5 + s * 0.35);
            }
            case GAS_GIANT: {
                double w = warp.at(x, dz) * 0.035 + mid.at(x * 1, dz * 3) * 0.012;
                double y = lat + w, band = Math.sin(y * 17 + b.seed % 7) * 0.5 + Math.sin(y * 41 + 1.3) * 0.28 + Math.sin(y * 7.3) * 0.3;
                double soft = b.ringIn > 0 || b.palette.length < 4 ? 0.55 : 1;
                int c = ramp(0.55 + band * 0.42 * soft + fine.at(x, dz * 5) * 0.06);
                double sx = x - circ * 0.31, sz = lat - 0.24, d = Math.sqrt(sx * sx / (circ * circ * 0.0016) + sz * sz / 0.0075);
                return d < 1 ? Terrain.mix(b.palette[0], c, Terrain.step(0.55, 1, d)) : c;
            }
            case BLACK_HOLE: return 0;
            default:
        }
        if (b.isEarth()) {
            double h = wide.at(x, dz) + mid.at(x, dz) * 0.25;
            if (Math.abs(lat) + fine.at(x, dz) * 0.06 > 0.86) return b.palette[3];
            if (h < 0.06) return Terrain.mix(b.palette[0], b.palette[1], 0.4 + h * 1.6);
            double dry = Math.abs(Math.abs(lat) - 0.28) < 0.1 + mid.at(x + 999, dz) * 0.12 ? 0.75 : 0;
            int land = Terrain.mix(b.palette[2], 0xD8C080, dry);
            return h > 0.55 ? Terrain.mix(land, 0x8A8070, 0.6) : land;
        }
        double[] h = {0};
        craters.near(x, dz, (c, t, ax, az) -> {
            // luz de noroeste sobre a parede: metade clara, metade escura
            double side = -(ax + az * 0.7) / c.r;
            h[0] += t < 1 ? -side * t * c.depth * 0.22 - 0.05 * c.depth : side * 0.16 * c.rim * (1.9 - t);
        });
        double v = 0.5 + wide.at(x, dz) * 0.55 + mid.at(x, dz) * 0.22;
        return Terrain.scale(ramp(v), 1 + h[0] + fine.at(x, dz) * 0.10);
    }
}
