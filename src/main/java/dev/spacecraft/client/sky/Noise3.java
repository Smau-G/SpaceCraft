package dev.spacecraft.client.sky;

/** Ruido 3D simples para pintar esferas sem emenda. */
final class Noise3 {
    private Noise3() {}

    static int hash(int x, int y, int z, int s) {
        int h = x * 0x27d4eb2d ^ y * 0x165667b1 ^ z * 0x9e3779b1 ^ s * 0x85ebca6b;
        h = (h ^ h >>> 15) * 0x2c1b3c6d;
        h = (h ^ h >>> 12) * 0x297a2d39;
        return h ^ h >>> 15;
    }

    static double rnd(int x, int y, int z, int s) { return (hash(x, y, z, s) >>> 1) / 2147483647.0; }

    /** 0 a 1. */
    static double value(double x, double y, double z, int s) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        double fx = fade(x - xi), fy = fade(y - yi), fz = fade(z - zi);
        double a = lerp(fy, lerp(fx, rnd(xi, yi, zi, s), rnd(xi + 1, yi, zi, s)), lerp(fx, rnd(xi, yi + 1, zi, s), rnd(xi + 1, yi + 1, zi, s)));
        double b = lerp(fy, lerp(fx, rnd(xi, yi, zi + 1, s), rnd(xi + 1, yi, zi + 1, s)), lerp(fx, rnd(xi, yi + 1, zi + 1, s), rnd(xi + 1, yi + 1, zi + 1, s)));
        return lerp(fz, a, b);
    }

    /** 0 a 1, media 0.5. */
    static double fbm(double x, double y, double z, int oct, int s) {
        double v = 0, a = 0.5, n = 0;
        for (int i = 0; i < oct; i++) {
            v += a * value(x, y, z, s + i * 131);
            n += a;
            a *= 0.5; x = x * 2.03 + 17.1; y = y * 2.03 - 9.7; z = z * 2.03 + 4.3;
        }
        return v / n;
    }

    static double fade(double t) { return t * t * (3 - 2 * t); }
    static double lerp(double t, double a, double b) { return a + (b - a) * t; }
    static double clamp(double v) { return v < 0 ? 0 : Math.min(v, 1); }
    static double step(double a, double b, double x) { return fade(clamp((x - a) / (b - a))); }

    static int mix(int a, int b, double t) {
        t = clamp(t);
        int r = 0;
        for (int s = 0; s <= 16; s += 8) r |= (int) Math.round(lerp(t, a >> s & 255, b >> s & 255)) << s;
        return r;
    }

    static int scale(int c, double f) {
        int r = 0;
        for (int s = 0; s <= 16; s += 8) r |= (int) Math.min(255, Math.max(0, (c >> s & 255) * f)) << s;
        return r;
    }

    /** Rampa de cores em degraus com transicao curta, como sombra de pixel art. */
    static int ramp(int[] p, double t) {
        t = clamp(t) * (p.length - 1);
        int i = Math.min((int) t, p.length - 2);
        if (p.length == 1) return p[0];
        return mix(p[i], p[i + 1], t - i);
    }
}
