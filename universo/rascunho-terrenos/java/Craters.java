package dev.spacecraft.core.terrain;

import java.util.ArrayList;
import java.util.List;

/** Uma camada de crateras: no maximo uma por celula, achada olhando as nove celulas em volta. */
final class Craters {
    static final class Crater {
        double x, z, r, depth, rim, ground;
        /** 0 = nova e nitida, 1 = antiga e gasta. */
        double age;
        boolean complex, flooded, shadow;
    }

    interface Maker { boolean make(Crater c, java.util.function.DoubleSupplier rnd); }

    static final double REACH = 1.9;
    final List<Crater> all = new ArrayList<>();
    private final Crater[] grid;
    private final int nx, nz;
    private final double sx, circ;

    /** O raio nunca pode passar de cell / REACH. */
    Craters(long seed, double circ, double halfZ, double cell, Maker maker) {
        this.circ = circ;
        nx = (int) Math.max(3, Math.floor(circ / cell));
        sx = circ / nx;
        nz = 2 * (int) Math.ceil(halfZ / sx) + 2;
        grid = new Crater[nx * nz];
        for (int j = 0; j < nz; j++) for (int i = 0; i < nx; i++) {
            int[] k = {0};
            int fi = i, fj = j, s = (int) (seed ^ seed >>> 32);
            java.util.function.DoubleSupplier rnd = () -> Noise.rand(fi, fj, s + 101 * ++k[0]);
            Crater c = new Crater();
            c.x = (i + rnd.getAsDouble()) * sx;
            c.z = (j - nz / 2 + rnd.getAsDouble()) * sx;
            if (!maker.make(c, rnd)) continue;
            c.r = Math.min(c.r, sx / REACH);
            grid[j * nx + i] = c;
            all.add(c);
        }
    }

    double dx(double x, Crater c) {
        double d = x - c.x;
        d %= circ;
        return d > circ / 2 ? d - circ : d < -circ / 2 ? d + circ : d;
    }

    interface Visit { void crater(Crater c, double t, double dx, double dz); }

    /** x ja dentro de [0, circ). */
    void near(double x, double z, Visit v) {
        int i = (int) (x / sx), j = Noise.floor(z / sx) + nz / 2;
        for (int b = Math.max(0, j - 1), e = Math.min(nz - 1, j + 1); b <= e; b++) for (int a = i - 1; a <= i + 1; a++) {
            Crater c = grid[b * nx + (a < 0 ? a + nx : a >= nx ? a - nx : a)];
            if (c == null) continue;
            double dz = z - c.z, m = c.r * REACH;
            if (dz > m || dz < -m) continue;
            double dx = dx(x, c), d = dx * dx + dz * dz;
            if (d < m * m) v.crater(c, Math.sqrt(d) / c.r, dx, dz);
        }
    }

    /** Tigela com borda alta; nas complexas, chao plano, paredes em degraus. t = distancia / raio. */
    static double profile(Crater c, double t) { return profile(c, t, 1); }

    /** steps: 0 = parede lisa, 1 = tres degraus marcados. */
    static double profile(Crater c, double t, double steps) {
        double d = c.depth, r = c.rim;
        if (t >= 1) {
            double f = (REACH - t) / (REACH - 1);
            return r * f * f * f;
        }
        if (!c.complex) return -d + (d + r) * t * t * (0.55 + 0.45 * t);
        double s = (t - 0.52) / 0.48;
        if (s <= 0) return -d;
        double k = s * 3, i = Math.min(2, Math.floor(k)), f = k - i;
        f = f + ((f < 0.35 ? f * 0.35 : 0.1225 + (f - 0.35) * 1.35) - f) * steps;
        return -d + (d + r) * (i + f) / 3;
    }
}
