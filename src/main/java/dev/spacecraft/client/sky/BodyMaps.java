package dev.spacecraft.client.sky;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import java.util.IdentityHashMap;
import java.util.Map;

/** Mapas pintados de cada corpo e das suas nuvens. */
final class BodyMaps {
    private static final Map<Body, MapTexture> MAPS = new IdentityHashMap<>(), CLOUDS = new IdentityHashMap<>();
    private static MapTexture sky;
    private static Body earth;

    private BodyMaps() {}

    static MapTexture of(Body b) {
        return MAPS.computeIfAbsent(b, k -> {
            if (b.isEarth()) earth = b;
            return new MapTexture(b.earthLike() && !b.isEarth() ? 512 : b.kind == Body.Kind.MOON && !b.landable() ? 128 : 256, 0xFF000000 | b.palette[b.palette.length / 2]).paint(() -> painter(b));
        });
    }

    static void repaintEarth() {
        com.mojang.blaze3d.systems.RenderSystem.recordRenderCall(() -> {
            if (earth != null && MAPS.containsKey(earth)) { Body b = earth; MAPS.get(b).paint(() -> painter(b)); }
        });
    }

    /** null quando o corpo nao tem nuvens. */
    static MapTexture clouds(Body b) {
        if (!hasClouds(b)) return null;
        return CLOUDS.computeIfAbsent(b, k -> new MapTexture(256, 0).paint(() -> b.earthLike() ? BodyMaps::earthClouds : thickClouds(b)));
    }

    static boolean hasClouds(Body b) { return b.earthLike() || b.def != null && b.def.pressure > 10; }

    /** Fundo da galaxia; alfa = estrelas pintadas, usadas so quando o buraco negro entorta a luz. */
    static MapTexture sky() {
        if (sky == null) sky = new MapTexture(512, 0xFF000000).paint(() -> Galaxy::argb);
        return sky;
    }

    private static MapTexture.Painter painter(Body b) {
        if (b.isEarth()) return EarthMap.painter(b);
        if (b.earthLike()) return TwinMap.painter(Incursions.fate(), EarthMap.painter(b));
        int s = (int) (b.seed ^ b.seed >>> 32);
        if (b.kind == Body.Kind.GAS_GIANT) return (x, y, z) -> gas(b, s, x, y, z);
        if (b.landable()) {
            Surface f = Surface.of(b);
            double r = b.surfaceRadius();
            boolean flat = true;
            for (int i = 1; i < 64 && flat; i++) flat = f.color(i * 97.3, i * 53.1) == f.color(0, 0);
            if (!flat) return (x, y, z) -> 0xFF000000 | f.color(Math.atan2(-z, x) * r, -Math.asin(y) * r);
        }
        return (x, y, z) -> 0xFF000000 | rocky(b, s, x, y, z);
    }

    private static int rocky(Body b, int s, double x, double y, double z) {
        double big = Noise3.fbm(x * 1.7, y * 1.7, z * 1.7, 4, s), fine = Noise3.fbm(x * 9, y * 9, z * 9, 4, s + 40);
        double t = 0.5 + (big - 0.5) * 1.9 + (fine - 0.5) * 0.6;
        t = 0.12 + 0.62 * Noise3.clamp(t);
        double[] scale = {2.6, 6, 14, 30};
        for (int k = 0; k < 4; k++) t += crater(x * scale[k], y * scale[k], z * scale[k], s + 70 + k, scale[k]) * (0.42 - k * 0.05);
        if (b.pressure() > 0.001 && Math.abs(y) > 0.9 + (fine - 0.5) * 0.2) t = 1;
        return Noise3.ramp(b.palette, Math.round(t * 14) / 14.0);
    }

    /** Tigela escura com borda clara do lado do noroeste. */
    private static double crater(double x, double y, double z, int s, double scale) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        double out = 0;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -1; k <= 1; k++) {
            int a = xi + i, c = yi + j, d = zi + k;
            if (Noise3.rnd(a, c, d, s) > 0.45) continue;
            double px = a + Noise3.rnd(a, c, d, s + 1), py = c + Noise3.rnd(a, c, d, s + 2), pz = d + Noise3.rnd(a, c, d, s + 3);
            double l = scale / Math.sqrt(px * px + py * py + pz * pz);
            if (l < 0.8 || l > 1.25) continue;
            double r = 0.16 + 0.34 * Noise3.rnd(a, c, d, s + 4), dx = x - px * l, dy = y - py * l, dz = z - pz * l;
            double q = Math.sqrt(dx * dx + dy * dy + dz * dz) / r;
            if (q > 1.35) continue;
            double side = (dy + dx * 0.6) / r;
            out += q < 0.82 ? -0.45 - side * 0.35 : q < 1.08 ? 0.55 + side * 0.3 : 0.18 * (1.35 - q) / 0.27;
        }
        return Math.max(-0.7, Math.min(0.8, out));
    }

    private static int gas(Body b, int s, double x, double y, double z) {
        boolean calm = b.id.equals("uranus"), saturn = b.id.equals("saturn"), blue = b.id.equals("neptune");
        double lat = Math.asin(y), storm = calm ? 0.02 : saturn ? 0.035 : 0.1;
        double w1 = Noise3.fbm(x * 3, y * 9, z * 3, 4, s) - 0.5, w2 = Noise3.fbm(x * 8 + w1 * 3, y * 26, z * 8 + w1 * 3, 4, s + 9) - 0.5;
        double l = lat + (w1 * 0.7 + w2 * 0.55) * storm;
        double t = 0;
        double[] f = calm ? new double[] {1.5, 3} : new double[] {4.1, 9.3, 21};
        for (int i = 0; i < f.length; i++) t += (Noise3.value(l * f[i] + 40, i * 7.7, 0.5, s + 20 + i) - 0.5) / (1 + i * 0.7);
        t = 0.55 + t * (calm ? 0.5 : saturn ? 0.75 : 1.15) + w2 * (calm ? 0.05 : 0.22);
        t -= Noise3.step(0.75, 1.0, Math.abs(y)) * (calm ? -0.25 : 0.3);
        if (b.id.equals("jupiter") || blue) {
            double lon = Math.atan2(-z, x), dx = (lon - 0.6) * Math.cos(lat) / (blue ? 0.22 : 0.27), dy = (lat + 0.38) / (blue ? 0.1 : 0.13), q = dx * dx + dy * dy;
            if (q < 1.9) {
                double swirl = Math.sin(Math.sqrt(q) * 9 + Math.atan2(dy, dx) * 2) * 0.08;
                if (q < 1) return 0xFF000000 | Noise3.mix(blue ? 0x122A78 : 0xB4472A, blue ? 0x1D3C9A : 0xDE7A4A, Math.round((q * 0.7 + 0.15 + swirl) * 6) / 6.0);
                t = Math.max(t, 0.95 - (q - 1) * 0.4);
            }
        }
        if (blue && Noise3.fbm(x * 5, y * 30, z * 5, 3, s + 60) > 0.68) t = 1;
        return 0xFF000000 | Noise3.ramp(b.palette, Math.round(t * 18) / 18.0);
    }

    private static int earthClouds(double x, double y, double z) {
        double wx = Noise3.fbm(x * 2.5, y * 2.5, z * 2.5, 3, 901) - 0.5, wz = Noise3.fbm(x * 2.5 + 7, y * 2.5, z * 2.5, 3, 902) - 0.5;
        double swirl = wx * 2.4, c = Math.cos(swirl), sn = Math.sin(swirl);
        double px = x * c - z * sn, pz = x * sn + z * c;
        double n = Noise3.fbm(px * 3 + wz, y * 5.2 + wx * 1.4, pz * 3 + wx, 6, 903);
        double lat = Math.abs(y), belt = 0.05 * Math.cos(lat * 9.5);
        double v = n + belt;
        int a = v > 0.625 ? 255 : v > 0.59 ? 205 : v > 0.566 ? 130 : 0;
        int col = v > 0.66 ? 0xFFFFFF : v > 0.61 ? 0xF1F5FA : 0xDDE6F0;
        return a << 24 | col;
    }

    private static MapTexture.Painter thickClouds(Body b) {
        int s = b.id.hashCode();
        int[] p = {Noise3.mix(b.def.skyHorizon, b.palette[b.palette.length / 2], 0.45), b.def.skyHorizon, Noise3.mix(b.def.skyHorizon, 0xFFF4D8, 0.55), 0xFFF6DC};
        return (x, y, z) -> {
            double w = Noise3.fbm(x * 2, y * 4, z * 2, 4, s) - 0.5;
            // faixas em V como as de Venus
            double n = Noise3.fbm(x * 2.2 + w * 1.6, (y + Math.abs(y) * 0.6) * 9 + w * 4, z * 2.2 - w * 1.6, 5, s + 3);
            return 0xFF000000 | Noise3.ramp(p, Math.round(Noise3.clamp(0.5 + (n - 0.5) * 2.6) * 10) / 10.0);
        };
    }
}
