package dev.spacecraft.core.terrain;

/** Ruido de gradiente 2D que se repete em x a cada volta do mundo. */
final class Noise {
    private static final double[] GX = new double[16], GZ = new double[16];
    static {
        for (int i = 0; i < 16; i++) { GX[i] = Math.cos(i * Math.PI / 8 + 0.2); GZ[i] = Math.sin(i * Math.PI / 8 + 0.2); }
    }
    private final int seed, nx, octaves;
    private final double fx, fz, gain, norm;

    Noise(long seed, double circ, double wavelength) { this(seed, circ, wavelength, 1, 0.5); }

    Noise(long seed, double circ, double wavelength, int octaves, double gain) {
        this.seed = (int) (seed * 0x9E3779B97F4A7C15L >>> 32);
        this.octaves = octaves; this.gain = gain;
        nx = (int) Math.max(1, Math.round(circ / wavelength));
        fx = nx / circ;
        fz = 1 / wavelength;
        double s = 0, a = 1;
        for (int i = 0; i < octaves; i++) { s += a; a *= gain; }
        norm = 1.55 / s;
    }

    static int floor(double v) { int i = (int) v; return v < i ? i - 1 : i; }

    static int hash(int a, int b, int s) {
        int h = a * 0x1B873593 ^ b * 0x27D4EB2F ^ s;
        h ^= h >>> 15; h *= 0x85EBCA6B; h ^= h >>> 13; h *= 0xC2B2AE35;
        return h ^ h >>> 16;
    }

    /** 0..1 */
    static double rand(int a, int b, int s) { return (hash(a, b, s) >>> 8) / (double) (1 << 24); }

    private double one(double u, double v, int n, int s) {
        int i = floor(u), j = floor(v);
        double x = u - i, z = v - j;
        int i0 = i % n; if (i0 < 0) i0 += n;
        int i1 = i0 + 1 == n ? 0 : i0 + 1;
        int a = hash(i0, j, s) & 15, b = hash(i1, j, s) & 15, c = hash(i0, j + 1, s) & 15, d = hash(i1, j + 1, s) & 15;
        double sx = x * x * x * (x * (x * 6 - 15) + 10), sz = z * z * z * (z * (z * 6 - 15) + 10);
        double p = GX[a] * x + GZ[a] * z, q = GX[b] * (x - 1) + GZ[b] * z;
        double r = GX[c] * x + GZ[c] * (z - 1), t = GX[d] * (x - 1) + GZ[d] * (z - 1);
        double e = p + (q - p) * sx, f = r + (t - r) * sx;
        return e + (f - e) * sz;
    }

    /** Cerca de -1..1. */
    double at(double x, double z) {
        double u = x * fx, v = z * fz, s = 0, a = 1;
        int n = nx;
        for (int o = 0; o < octaves; o++) {
            s += a * one(u, v, n, seed + o * 7919);
            u *= 2; v *= 2; n *= 2; a *= gain;
        }
        return s * norm;
    }

    /** Macicos de crista arredondada, 0..1. */
    double massif(double x, double z) {
        double u = x * fx, v = z * fz, s = 0, a = 1, t = 0, w = 1;
        int n = nx;
        for (int o = 0; o < octaves; o++) {
            double r = one(u, v, n, seed + o * 7919) * 2.0;
            r = 1.06 - Math.sqrt(r * r + 0.0036 + 0.012 * o);
            r = r < 0 ? 0 : r;
            s += a * r * w; t += a; w = Math.min(1, r * 1.1);
            u *= 2; v *= 2; n *= 2; a *= gain;
        }
        return Math.min(1, s / t);
    }

    /** Cristas finas, 0..1 com 1 na crista. */
    double ridge(double x, double z) {
        double u = x * fx, v = z * fz, s = 0, a = 1, t = 0, w = 1;
        int n = nx;
        for (int o = 0; o < octaves; o++) {
            double r = 1 - Math.min(1, Math.abs(one(u, v, n, seed + o * 7919)) * 2.2);
            r *= r;
            s += a * r * w; t += a; w = r;
            u *= 2; v *= 2; n *= 2; a *= gain;
        }
        return s / t;
    }
}
