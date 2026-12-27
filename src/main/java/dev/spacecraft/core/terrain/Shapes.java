package dev.spacecraft.core.terrain;

/** Formas cheias desenhadas em blocos. Cada uma so percorre a parte que cai dentro do pedaco. */
final class Shapes {
    interface Pick { int at(int x, int y, int z, double inside); }

    private final Sink out;
    private final double x0, z0, x1, z1;

    Shapes(Sink out) { this.out = out; x0 = out.x0(); z0 = out.z0(); x1 = x0 + out.size() - 1; z1 = z0 + out.size() - 1; }

    boolean misses(double x, double z, double r) { return x + r < x0 || x - r > x1 + 1 || z + r < z0 || z - r > z1 + 1; }

    private void put(int x, int y, int z, int b) { if (y > Terrain.MIN_Y + 4 && y <= Terrain.MAX_Y - 2) out.set(x, y, z, b); }

    /** Tronco entre dois pontos, com um raio em cada ponta. */
    void limb(double ax, double ay, double az, double bx, double by, double bz, double ra, double rb, int block) {
        limb(ax, ay, az, bx, by, bz, ra, rb, (x, y, z, d) -> block);
    }

    void limb(double ax, double ay, double az, double bx, double by, double bz, double ra, double rb, Pick p) {
        double m = Math.max(ra, rb) + 1, dx = bx - ax, dy = by - ay, dz = bz - az, l = dx * dx + dy * dy + dz * dz;
        int i0 = (int) Math.max(x0, Math.floor(Math.min(ax, bx) - m)), i1 = (int) Math.min(x1, Math.ceil(Math.max(ax, bx) + m));
        int k0 = (int) Math.max(z0, Math.floor(Math.min(az, bz) - m)), k1 = (int) Math.min(z1, Math.ceil(Math.max(az, bz) + m));
        if (i0 > i1 || k0 > k1) return;
        for (int y = (int) Math.floor(Math.min(ay, by) - m), e = (int) Math.ceil(Math.max(ay, by) + m); y <= e; y++)
            for (int z = k0; z <= k1; z++) for (int x = i0; x <= i1; x++) {
                double px = x + 0.5 - ax, py = y + 0.5 - ay, pz = z + 0.5 - az, t = l == 0 ? 0 : (px * dx + py * dy + pz * dz) / l;
                t = t < 0 ? 0 : t > 1 ? 1 : t;
                double r = ra + (rb - ra) * t;
                px -= dx * t; py -= dy * t; pz -= dz * t;
                double d = Math.sqrt(px * px + py * py + pz * pz);
                if (d > r) continue;
                int b = p.at(x, y, z, r - d);
                if (b != Integer.MIN_VALUE) put(x, y, z, b);
            }
    }

    /** Elipsoide; inside vai de 0 na casca a 1 no centro. */
    void blob(double cx, double cy, double cz, double rx, double ry, double rz, Pick p) {
        if (misses(cx, cz, Math.max(rx, rz) + 1)) return;
        for (int y = (int) Math.floor(cy - ry); y <= cy + ry; y++)
            for (int z = (int) Math.max(z0, Math.floor(cz - rz)); z <= Math.min(z1, cz + rz); z++)
                for (int x = (int) Math.max(x0, Math.floor(cx - rx)); x <= Math.min(x1, cx + rx); x++) {
                    double ux = (x + 0.5 - cx) / rx, uy = (y + 0.5 - cy) / ry, uz = (z + 0.5 - cz) / rz, d = ux * ux + uy * uy + uz * uz;
                    if (d > 1) continue;
                    int b = p.at(x, y, z, 1 - Math.sqrt(d));
                    if (b != Integer.MIN_VALUE) put(x, y, z, b);
                }
    }

    void blob(double cx, double cy, double cz, double rx, double ry, double rz, int block) { blob(cx, cy, cz, rx, ry, rz, (x, y, z, d) -> block); }

    /** Curva de Bezier de tres pontos feita de troncos curtos. */
    void curve(double ax, double ay, double az, double mx, double my, double mz, double bx, double by, double bz, double ra, double rb, int n, Pick p) {
        double px = ax, py = ay, pz = az;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n, u = 1 - t, a = u * u, b = 2 * u * t, c = t * t;
            double qx = a * ax + b * mx + c * bx, qy = a * ay + b * my + c * by, qz = a * az + b * mz + c * bz;
            double r0 = ra + (rb - ra) * (i - 1) / n, r1 = ra + (rb - ra) * t;
            if (!misses((px + qx) / 2, (pz + qz) / 2, Math.hypot(qx - px, qz - pz) / 2 + Math.max(r0, r1) + 1)) limb(px, py, pz, qx, qy, qz, r0, r1, p);
            px = qx; py = qy; pz = qz;
        }
    }
}
