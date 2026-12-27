package dev.spacecraft.client.sky;

import dev.spacecraft.core.Body;

/**
 * Mapa da Terra visto do espaco, 512x256, 0xRRGGBB, projecao retangular: a linha 0 e o norte (z = -um quarto de volta) e a coluna 0 e
 * dx = -meia volta. O centro da imagem e a ancora do Overworld (dx = dz = 0).
 */
public final class EarthMap {
    public static final int WIDTH = 512, HEIGHT = 256;
    private static volatile int[] rgb;

    private EarthMap() {}

    /** Troca o mapa. Pode ser chamado de qualquer thread; o globo antigo fica na tela ate o novo estar pintado. null volta ao inventado. */
    public static void set(int[] pixels) {
        if (pixels != null && pixels.length != WIDTH * HEIGHT) throw new IllegalArgumentException("esperava 512x256");
        rgb = pixels == null ? null : pixels.clone();
        BodyMaps.repaintEarth();
    }

    public static int[] get() { return rgb; }

    static MapTexture.Painter painter(Body b) {
        int[] map = rgb;
        if (map == null) return EarthMap::invented;
        return (x, y, z) -> {
            double u = Math.atan2(-z, x) / (2 * Math.PI) + 0.5, v = 0.5 - Math.asin(y) / Math.PI;
            int c = map[Math.min(HEIGHT - 1, (int) (v * HEIGHT)) * WIDTH + Math.floorMod((int) Math.floor(u * WIDTH), WIDTH)];
            boolean water = (c & 255) > (c >> 16 & 255) * 1.4 && (c & 255) > (c >> 8 & 255);
            return 255 - (water ? 0 : cities(x, y, z, 0.5)) << 24 | c & 0xFFFFFF;
        };
    }

    private static final int S = 4217;

    /** Luzes de cidade em grupos, 0 a 255. */
    private static int cities(double x, double y, double z, double coast) {
        double region = Noise3.fbm(x * 5, y * 5, z * 5, 3, S + 50);
        if (region < 0.52 - coast * 0.05) return 0;
        double d = Noise3.value(x * 60, y * 60, z * 60, S + 51) * 0.6 + Noise3.rnd((int) Math.floor(x * 160), (int) Math.floor(y * 160), (int) Math.floor(z * 160), S + 52) * 0.6;
        return (int) (Noise3.step(0.72, 1.0, d) * 255);
    }

    private static double elevation(double x, double y, double z) {
        double wx = Noise3.fbm(x * 2.2 + 5, y * 2.2, z * 2.2, 4, S) - 0.5, wy = Noise3.fbm(x * 2.2, y * 2.2 + 9, z * 2.2, 4, S + 1) - 0.5, wz = Noise3.fbm(x * 2.2, y * 2.2, z * 2.2 + 3, 4, S + 2) - 0.5;
        double c = Noise3.fbm(x * 1.35 + wx * 1.5 + 3.3, y * 1.35 + wy * 1.5, z * 1.35 + wz * 1.5, 2, S + 3);
        return (c - 0.5) * 1.5 + (Noise3.fbm(x * 7, y * 7, z * 7, 5, S + 4) - 0.5) * 0.42;
    }

    static int invented(double x, double y, double z) {
        double e = elevation(x, y, z) + 0.03, lat = Math.abs(y);
        double temp = 1 - lat * 1.12 + (Noise3.fbm(x * 4, y * 4, z * 4, 4, S + 5) - 0.5) * 0.4;
        double wet = Noise3.fbm(x * 3 + 11, y * 3, z * 3, 4, S + 6);
        int c;
        int light = 0;
        if (e < 0) {
            c = e < -0.22 ? 0x1B3A86 : e < -0.13 ? 0x22479C : e < -0.065 ? 0x2B58B8 : e < -0.022 ? 0x3769D2 : 0x4F93DE;
            if (temp > 0.75 && e > -0.022) c = 0x46B4D0;
            if (temp < 0.05) c = e > -0.1 || temp < 0.0 ? 0xE4EEF6 : 0xA9C9EA;
            else if (temp < 0.12 && Noise3.fbm(x * 30, y * 30, z * 30, 2, S + 9) > 0.55) c = 0xD5E4F2;
        } else {
            double m = Noise3.fbm(x * 9 + 2, y * 9, z * 9, 4, S + 7), ridge = 1 - Math.abs(m - 0.5) * 6;
            boolean mountain = ridge > 0.45 && Noise3.fbm(x * 3, y * 3 + 7, z * 3, 2, S + 8) > 0.5;
            if (temp < 0.1) c = mountain ? 0xC3CFDA : 0xF2F6FA;
            else if (temp < 0.26) c = mountain ? 0xDDE4EA : wet > 0.48 ? 0x47684A : 0x7F9272;
            else if (temp > 0.66 && wet < 0.5) c = wet < 0.44 ? 0xDDCF9B : 0xC9B87A;
            else if (temp > 0.66 && wet < 0.55) c = 0xA6A84E;
            else if (temp > 0.6 && wet > 0.58) c = 0x3E8A2B;
            else c = wet > 0.52 ? 0x4C8238 : 0x77A84C;
            if (mountain && temp >= 0.26) c = ridge > 0.82 ? 0xE9EDF0 : ridge > 0.62 ? 0x8E8E8C : 0x74776C;
            if (e < 0.012 && temp > 0.26) c = 0xDCD19C;
            light = temp > 0.2 && !mountain ? cities(x, y, z, 1 - Math.min(1, e * 8)) : 0;
            // luz de relevo vinda de noroeste
            double k = elevation(x + 0.012, y - 0.012, z) - elevation(x - 0.012, y + 0.012, z);
            c = Noise3.scale(c, 1 - Math.max(-0.14, Math.min(0.14, k * 1.6)));
        }
        double j = Noise3.rnd((int) Math.floor(x * 163), (int) Math.floor(y * 163), (int) Math.floor(z * 163), S + 10) - 0.5;
        return 255 - light << 24 | Noise3.scale(c, 1 + j * (e < 0 ? 0.05 : 0.13));
    }
}
