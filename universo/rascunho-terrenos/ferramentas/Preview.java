import dev.spacecraft.core.*;
import dev.spacecraft.core.terrain.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/** Ve o relevo sem abrir o jogo. Uso: tools/preview.sh map|view|scan ... */
public class Preview {
    public static void main(String[] a) throws Exception {
        Body b = body(a[1]);
        Surface s = Surface.of(b);
        switch (a[0]) {
            case "map" -> map(s, d(a[2]), d(a[3]), i(a[4]), i(a[5]), d(a[6]), a[7]);
            case "view" -> view((Terrain) s, d(a[2]), d(a[3]), d(a[4]), d(a[5]), d(a[6]), d(a[7]), i(a[8]), a[9]);
            case "scan" -> scan((Terrain) s);
            case "marks" -> ((Terrain) s).landmarks().forEach((k, v) -> System.out.println(k + " " + java.util.Arrays.toString(v) + " y " + s.height(v[0], v[1])));
        }
    }
    static Body body(String id) {
        Body b = Universe.SOL.body(id);
        return b != null ? b : Universe.lone(id, Body.Kind.PLANET, 100).body(id);
    }
    static final java.util.concurrent.ConcurrentHashMap<Integer, java.util.concurrent.ConcurrentHashMap<Integer, Integer>> TREES = new java.util.concurrent.ConcurrentHashMap<>();
    static Terrain S;
    static double d(String s) { return Double.parseDouble(s); }
    static int i(String s) { return Integer.parseInt(s); }

    static void map(Surface s, double cx, double cz, int w, int h, double bpp, String out) throws Exception {
        BufferedImage im = new BufferedImage(w, h, 1);
        long t = System.nanoTime();
        IntStream.range(0, h).parallel().forEach(j -> { for (int i = 0; i < w; i++) im.setRGB(i, j, s.color(cx + (i - w / 2) * bpp, cz + (j - h / 2) * bpp)); });
        System.out.printf("map %d px %d ms%n", w * h, (System.nanoTime() - t) / 1000000);
        ImageIO.write(im, "png", new File(out));
    }

    /** Camera do jogo (yaw 0 = sul, pitch para baixo). Voxels com sombra de sol e nevoa leve. y relativo ao chao. */
    static void view(Terrain s, double x, double up, double z, double yaw, double pitch, double fov, int range, String out) throws Exception {
        S = s;
        int R = range / 16 + 1, cx = (int) Math.floor(x / 16), cz = (int) Math.floor(z / 16), N = (2 * R + 1) * 16;
        Terrain.Column[] g = new Terrain.Column[N * N];
        IntStream.range(0, (2 * R + 1) * (2 * R + 1)).parallel().forEach(k -> {
            int i = k % (2 * R + 1), j = k / (2 * R + 1);
            var c = s.chunk((cx - R + i) * 16, (cz - R + j) * 16);
            for (int q = 0; q < 256; q++) g[(j * 16 + q / 16) * N + i * 16 + q % 16] = c[q];
            var one = new java.util.ArrayList<int[]>();
            s.singles((cx - R + i) * 16, (cz - R + j) * 16, (cx - R + i) * 16 + 15, (cz - R + j) * 16 + 15, one);
            for (int[] o : one) { int X = o[0] - (cx - R) * 16, Z = o[2] - (cz - R) * 16; if (X >= 0 && Z >= 0 && X < N && Z < N) TREES.computeIfAbsent(Z * N + X, k2 -> new java.util.concurrent.ConcurrentHashMap<>()).put(o[1], o[3]); }
        });
        double ox = x - (cx - R) * 16, oz = z - (cz - R) * 16, y0 = up < -100 ? -up - 100 : s.height(x, z) + 1 + up;
        int W = 1100, H = 620;
        BufferedImage im = new BufferedImage(W, H, 1);
        double cy = Math.cos(Math.toRadians(yaw)), sy = Math.sin(Math.toRadians(yaw)), cp = Math.cos(Math.toRadians(pitch)), sp = Math.sin(Math.toRadians(pitch));
        double[] f = {-sy * cp, -sp, cy * cp}, r = {-cy, 0, -sy}, u = {f[1] * r[2] - f[2] * r[1], f[2] * r[0] - f[0] * r[2], f[0] * r[1] - f[1] * r[0]};
        if (u[1] < 0) for (int k = 0; k < 3; k++) u[k] = -u[k];
        double tf = Math.tan(Math.toRadians(fov / 2));
        int sky = s.body.def.skyHorizon;
        double[] sun = {-0.62, 0.55, -0.5};
        IntStream.range(0, H).parallel().forEach(j -> { for (int i = 0; i < W; i++) {
            double a = (i - W / 2.0) / (H / 2.0) * tf, e = -(j - H / 2.0) / (H / 2.0) * tf;
            double[] v = {f[0] + r[0] * a + u[0] * e, f[1] + r[1] * a + u[1] * e, f[2] + r[2] * a + u[2] * e};
            double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
            for (int k = 0; k < 3; k++) v[k] /= l;
            double[] hit = trace(g, N, ox, y0, oz, v, range);
            int c = sky;
            if (hit != null) {
                var col = g[(int) hit[2] * N + (int) hit[0]];
                int y = (int) hit[1]; var tr = TREES.get((int) hit[2] * N + (int) hit[0]); int bl = tr != null && y > col.top && tr.containsKey(y) ? tr.get(y) : s.block(col, Math.min(y, col.top));
                int face = (int) hit[3];
                double li = face == 1 ? 1 : face == 0 ? 0.62 : 0.8;
                double n = face == 1 ? sun[1] : face == 0 ? -Math.signum(v[0]) * sun[0] : -Math.signum(v[2]) * sun[2];
                boolean lit = n > 0 && trace(g, N, hit[4] - v[0] * .01, hit[5] - v[1] * .01, hit[6] - v[2] * .01, sun, 220) == null;
                li *= lit ? 1.12 : 0.62;
                int m = Math.floorMod(((int) hit[0] * 73 ^ y * 31 ^ (int) hit[2] * 179) * 7919 >> 4, 9);
                c = scale(bl < 0 ? 0x202020 : s.blockColor(bl), li * (0.96 + m * 0.01));
                double fog = Math.min(1, Math.pow(hit[7] / range, 3));
                c = mix(c, sky, fog);
            }
            im.setRGB(i, j, c);
        } });
        ImageIO.write(im, "png", new File(out));
    }

    static double[] trace(Terrain.Column[] g, int N, double x, double y, double z, double[] v, double max) {
        int i = (int) Math.floor(x), j = (int) Math.floor(z);
        double t = 0, tx = v[0] > 0 ? (i + 1 - x) / v[0] : v[0] < 0 ? (i - x) / v[0] : 1e9, tz = v[2] > 0 ? (j + 1 - z) / v[2] : v[2] < 0 ? (j - z) / v[2] : 1e9;
        double dx = Math.abs(1 / v[0]), dz = Math.abs(1 / v[2]);
        int face = 0;
        while (t < max) {
            if (i < 0 || j < 0 || i >= N || j >= N) return null;
            double top = g[j * N + i].top + 1, yy = y + v[1] * t, t2 = Math.min(tx, tz), y2 = y + v[1] * t2;
            var tr = TREES.isEmpty() ? null : TREES.get(j * N + i);
            if (tr != null) {
                int ya = (int) Math.floor(yy), yb = (int) Math.floor(y2), st = yb >= ya ? 1 : -1;
                for (int k = ya; ; k += st) {
                    if (k >= top && tr.containsKey(k)) {
                        double q = k == ya ? t : ((st > 0 ? k : k + 1) - y) / v[1];
                        if (q > 0.001) return new double[] {i, k, j, k == ya ? face : 1, x + v[0] * q, y + v[1] * q, z + v[2] * q, q};
                    }
                    if (k == yb) break;
                }
            }
            var col = g[j * N + i];
            if (col.spans > 0 && t > 0) {
                int ya = (int) Math.floor(yy), yb = (int) Math.floor(y2), st = yb >= ya ? 1 : -1;
                for (int k = ya; ; k += st) {
                    if (k < top && !(col.open(k) && S.block(col, k) == Terrain.AIR) && k > -64) {
                        double q = k == ya ? t : ((st > 0 ? k : k + 1) - y) / v[1];
                        return new double[] {i, k, j, k == ya ? face : 1, x + v[0] * q, y + v[1] * q, z + v[2] * q, q};
                    }
                    if (k == yb || k < -64) break;
                }
            } else if (yy < top && t > 0) return new double[] {i, Math.floor(yy), j, face, x + v[0] * t, yy, z + v[2] * t, t};
            if (col.spans == 0 && y2 < top && v[1] < 0) { double q = (top - y) / v[1]; return new double[] {i, top - 1, j, 1, x + v[0] * q, top, z + v[2] * q, q}; }
            if (y2 > 330 && v[1] > 0) return null;
            t = t2;
            if (tx < tz) { i += v[0] > 0 ? 1 : -1; tx += dx; face = 0; } else { j += v[2] > 0 ? 1 : -1; tz += dz; face = 2; }
        }
        return null;
    }

    static void scan(Terrain s) {
        double c = s.body.circumference();
        int[] n = new int[s.biomes.size()], lo = new int[n.length], hi = new int[n.length];
        java.util.Arrays.fill(lo, 999);
        int tot = 0;
        for (double z = -c / 4; z < c / 4; z += 16) for (double x = 0; x < c; x += 16) {
            int b = s.biome(x, z), h = s.height(x, z);
            n[b]++; tot++; lo[b] = Math.min(lo[b], h); hi[b] = Math.max(hi[b], h);
        }
        for (int i = 0; i < n.length; i++) System.out.printf("%s %.3f y %d..%d%n", s.biomes.get(i), n[i] / (double) tot, lo[i], hi[i]);
        int bad = 0;
        for (int k = 0; k < 20000; k++) { double x = Math.random() * c, z = (Math.random() - .5) * c / 2; if (s.color(x, z) != s.color(x - c, z)) bad++; }
        System.out.println("emendas diferentes: " + bad + " de 20000");
        for (int rep = 0; rep < 3; rep++) {
            long t = System.nanoTime(); long q = 0;
            for (int k = 0; k < 200000; k++) q += s.color((k * 7919L) % (long) c, k % 2000 - 1000);
            long t1 = System.nanoTime();
            for (int k = 0; k < 500; k++) { var cs = s.chunk(k * 16, 160); for (var col : cs) for (int y = -64; y <= col.top; y++) q += s.block(col, y); }
            System.out.printf("cor %.2f us, chunk (sem mundo) %.2f ms %d%n", (t1 - t) / 2e8, (System.nanoTime() - t1) / 5e8, q & 1);
        }
    }

    static int scale(int rgb, double l) {
        return Math.min(255, (int) ((rgb >> 16 & 255) * l)) << 16 | Math.min(255, (int) ((rgb >> 8 & 255) * l)) << 8 | Math.min(255, (int) ((rgb & 255) * l));
    }
    static int mix(int a, int b, double t) {
        int r = 0;
        for (int s = 16; s >= 0; s -= 8) r |= (int) ((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        return r;
    }
}
