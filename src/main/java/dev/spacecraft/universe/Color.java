package dev.spacecraft.universe;

/** Cor em HSV (h em graus, s e v de 0 a 1), com conversão para RGB e para OKLab. */
public record Color(double h, double s, double v) {
    public Color {
        h = ((h % 360) + 360) % 360;
        s = Math.max(0, Math.min(1, s));
        v = Math.max(0, Math.min(1, v));
    }

    public int rgb() {
        double c = v * s, x = c * (1 - Math.abs((h / 60) % 2 - 1)), m = v - c;
        double r = 0, g = 0, b = 0;
        switch ((int) (h / 60)) {
            case 0 -> { r = c; g = x; }
            case 1 -> { r = x; g = c; }
            case 2 -> { g = c; b = x; }
            case 3 -> { g = x; b = c; }
            case 4 -> { r = x; b = c; }
            default -> { r = c; b = x; }
        }
        return (byteOf(r + m) << 16) | (byteOf(g + m) << 8) | byteOf(b + m);
    }

    private static int byteOf(double d) {
        return (int) Math.max(0, Math.min(255, StrictMath.floor(d * 255 + 0.5)));
    }

    public static Color ofRgb(int rgb) {
        double r = (rgb >> 16 & 255) / 255.0, g = (rgb >> 8 & 255) / 255.0, b = (rgb & 255) / 255.0;
        double max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
        double h = d == 0 ? 0 : max == r ? 60 * ((g - b) / d) : max == g ? 60 * ((b - r) / d + 2) : 60 * ((r - g) / d + 4);
        return new Color(h, max == 0 ? 0 : d / max, max);
    }

    public static int parse(String hex) {
        return Integer.parseInt(hex.substring(1), 16);
    }

    public static String hex(int rgb) {
        return "#" + String.format(java.util.Locale.ROOT, "%06X", rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            double x = (a >> shift & 255), y = (b >> shift & 255);
            out |= byteOf((x + (y - x) * t) / 255) << shift;
        }
        return out;
    }

    /** Como o jogo pinta: cinza da textura vezes a cor. */
    public static int tinted(int rgb, double textureMean) {
        return mix(0, rgb, textureMean);
    }

    /** {L, a, b} em OKLab. L vai de 0 (preto) a 1 (branco). */
    public static double[] oklab(int rgb) {
        double r = linear(rgb >> 16 & 255), g = linear(rgb >> 8 & 255), b = linear(rgb & 255);
        double l = StrictMath.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = StrictMath.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = StrictMath.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        return new double[]{0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7825627960 * m - 0.8086757660 * s};
    }

    private static double linear(int c) {
        double v = c / 255.0;
        return v <= 0.04045 ? v / 12.92 : StrictMath.pow((v + 0.055) / 1.055, 2.4);
    }

    public static double lightnessGap(int a, int b) {
        return Math.abs(oklab(a)[0] - oklab(b)[0]);
    }

    public static double distance(int a, int b) {
        double[] p = oklab(a), q = oklab(b);
        double dl = p[0] - q[0], da = p[1] - q[1], db = p[2] - q[2];
        return Math.sqrt(dl * dl + da * da + db * db);
    }
}
