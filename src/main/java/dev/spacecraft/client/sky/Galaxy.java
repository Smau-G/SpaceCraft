package dev.spacecraft.client.sky;

/** Pinta o fundo: faixa da galaxia, poeira escura e nebulosas, em poucos degraus de cor pontilhados. */
final class Galaxy {
    /** Polo da galaxia e direcao do centro, nos eixos do espaco. */
    static final double[] POLE = unit(0.46, 0.62, 0.63), CORE = unit(0.78, -0.62, 0.04);
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    /** Direcao, tamanho e duas cores de cada nebulosa. */
    private static final double[][] CLOUDS = {
            {-0.72, 0.38, 0.58, 0.46, 0x7A2E86, 0x2A6FB0}, {0.25, 0.86, -0.44, 0.34, 0x1E7F86, 0x4A48A8},
            {0.12, -0.42, -0.90, 0.40, 0xA0405A, 0x6A3A9A}, {-0.86, -0.46, -0.20, 0.36, 0x2C5AA8, 0x26908A}};

    static double[] unit(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return new double[] {x / l, y / l, z / l};
    }

    static double band(double x, double y, double z) {
        double h = x * POLE[0] + y * POLE[1] + z * POLE[2], c = x * CORE[0] + y * CORE[1] + z * CORE[2];
        double warp = (Noise3.fbm(x * 3, y * 3, z * 3, 3, 77) - 0.5) * 0.14, wide = 0.13 + 0.11 * Math.max(0, c);
        h += warp;
        return Math.exp(-h * h / (wide * wide)) * (0.5 + 0.5 * Noise3.step(-0.9, 1, c));
    }

    static int argb(double x, double y, double z) {
        double b = band(x, y, z), c = Math.max(0, x * CORE[0] + y * CORE[1] + z * CORE[2]);
        double h = x * POLE[0] + y * POLE[1] + z * POLE[2] + (Noise3.fbm(x * 3, y * 3, z * 3, 3, 77) - 0.5) * 0.14;
        double cloud = Noise3.fbm(x * 6, y * 6, z * 6, 5, 80), dust = Noise3.fbm(x * 4.5 + 4, y * 4.5, z * 4.5, 6, 81);
        double lane = Math.exp(-h * h / 0.0035) * Noise3.step(0.36, 0.56, dust) + 0.75 * Noise3.step(0.5, 0.64, dust) * Math.exp(-h * h / 0.03);
        double v = b * (0.35 + 0.95 * cloud) * (1 - 0.86 * Math.min(1, lane));
        double r = v * (0.30 + 0.38 * c * c), g = v * (0.31 + 0.22 * c * c), bl = v * (0.46 + 0.05 * c);
        r += 0.010; g += 0.012; bl += 0.026;
        for (double[] n : CLOUDS) {
            double d = x * n[0] + y * n[1] + z * n[2], q = Math.acos(Math.min(1, d)) / n[3];
            if (q > 1.6) continue;
            double w = Noise3.fbm(x * 4 + n[0] * 9, y * 4, z * 4, 3, 90) - 0.5;
            double f = Noise3.fbm(x * 7 + w * 5, y * 7 + w * 4, z * 7 - w * 5, 6, 91);
            double fil = 1 - Math.abs(f - 0.5) * 7;
            double a = Noise3.step(1.5, 0.1, q + w * 1.4) * (Noise3.step(0.36, 0.72, f) * 0.8 + Math.max(0, fil) * 0.35);
            int k1 = (int) n[4], k2 = (int) n[5];
            double t = Noise3.step(0.35, 0.65, Noise3.fbm(x * 3, y * 3 + 8, z * 3, 3, 92));
            a *= 0.46;
            r += a * Noise3.lerp(t, k1 >> 16 & 255, k2 >> 16 & 255) / 255; g += a * Noise3.lerp(t, k1 >> 8 & 255, k2 >> 8 & 255) / 255; bl += a * Noise3.lerp(t, k1 & 255, k2 & 255) / 255;
        }
        // degraus com pontilhado 4x4 na grade da propria face
        double[] uv = face(x, y, z);
        double th = (BAYER[((int) (uv[1] * 512) & 3) * 4 + ((int) (uv[0] * 512) & 3)] + 0.5) / 16;
        int lum = 0;
        double[] rgb = {r, g, bl};
        double max = Math.max(r, Math.max(g, bl)), q = Math.floor(max * 22 + th) / 22;
        for (double k : rgb) lum = lum << 8 | (int) Math.min(255, Math.max(0, max > 0 ? k / max * q * 255 : 0));
        double st = Noise3.rnd((int) (uv[0] * 512) + (int) uv[2] * 1000, (int) (uv[1] * 512), 3, 95);
        double lim = 0.0045 + b * 0.012;
        int star = st < lim ? (int) (90 + 165 * Math.pow(1 - st / lim, 2)) : 0;
        return star << 24 | lum;
    }

    private static double[] face(double x, double y, double z) {
        double ax = Math.abs(x), ay = Math.abs(y), az = Math.abs(z), s, t;
        int f;
        if (ax >= ay && ax >= az) { f = x > 0 ? 0 : 1; s = z / ax; t = y / ax; }
        else if (ay >= az) { f = y > 0 ? 2 : 3; s = x / ay; t = z / ay; }
        else { f = z > 0 ? 4 : 5; s = x / az; t = y / az; }
        return new double[] {Math.atan(s) * 2 / Math.PI + 0.5, Math.atan(t) * 2 / Math.PI + 0.5, f};
    }
}
