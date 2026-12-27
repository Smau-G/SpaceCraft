package dev.spacecraft.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.util.concurrent.ExecutorService;

/**
 * Textura de uma esfera em 6 faces de cubo (atlas 3x2) com niveis menores. Pintada fora da thread de desenho; ate ficar pronta usa
 * uma cor lisa. O angulo dentro da face e uniforme, entao os pixels tem quase o mesmo tamanho em toda a esfera, sem polo esticado.
 */
final class MapTexture {
    interface Painter {
        /** Direcao unitaria nos eixos do corpo -> 0xAARRGGBB. */
        int argb(double x, double y, double z);
    }

    private static final ExecutorService WORKER = new java.util.concurrent.ThreadPoolExecutor(1, 1, 0, java.util.concurrent.TimeUnit.SECONDS, new java.util.concurrent.LinkedBlockingDeque<>() {
        // o pedido mais novo vai na frente: quem chega a um sistema quer ver os mundos dele, nao os que ficaram para tras
        @Override public boolean offer(Runnable r) { return offerFirst(r); }
    }, r -> {
        Thread t = new Thread(r, "SpaceCraft mapas do ceu");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private static boolean uploadedThisFrame;

    final int size, levels;
    private final int flat;
    private int id = -1;
    private volatile NativeImage[] ready;
    private volatile int version;

    MapTexture(int size, int flat) {
        this.size = size;
        this.flat = flat;
        this.levels = size == 1 ? 0 : Integer.numberOfTrailingZeros(size) - 2;
    }

    static void newFrame() { uploadedThisFrame = false; }

    static void run(Runnable r) { WORKER.execute(r); }

    /** O pintor antigo continua valendo ate o novo terminar. */
    MapTexture paint(java.util.function.Supplier<Painter> make) {
        int mine = ++version;
        WORKER.execute(() -> {
            if (mine != version) return;
            try {
                NativeImage[] n = build(make.get(), mine);
                if (n != null) ready = n;
            } catch (Throwable t) {
                com.mojang.logging.LogUtils.getLogger().error("Mapa do ceu falhou", t);
            }
        });
        return this;
    }

    boolean isReady() { return id != -1; }

    static double[] direction(int face, double u, double v) {
        double s = Math.tan((u * 2 - 1) * Math.PI / 4), t = Math.tan((v * 2 - 1) * Math.PI / 4), n = 1 / Math.sqrt(1 + s * s + t * t);
        s *= n; t *= n;
        return switch (face) {
            case 0 -> new double[] {n, t, s};
            case 1 -> new double[] {-n, t, s};
            case 2 -> new double[] {s, n, t};
            case 3 -> new double[] {s, -n, t};
            case 4 -> new double[] {s, t, n};
            default -> new double[] {s, t, -n};
        };
    }

    private NativeImage[] build(Painter p, int mine) {
        int[] px = new int[size * 3 * size * 2];
        int w = size * 3;
        for (int f = 0; f < 6; f++) for (int j = 0; j < size; j++) {
            if (mine != version) return null;
            for (int i = 0; i < size; i++) {
                double[] d = direction(f, (i + 0.5) / size, (j + 0.5) / size);
                px[(f / 3 * size + j) * w + f % 3 * size + i] = p.argb(d[0], d[1], d[2]);
            }
        }
        NativeImage[] out = new NativeImage[levels + 1];
        int h = size * 2;
        for (int l = 0; l <= levels; l++) {
            NativeImage n = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int c = px[y * w + x];
                n.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF);
            }
            out[l] = n;
            if (l == levels) break;
            int[] q = new int[w / 2 * (h / 2)];
            for (int y = 0; y < h / 2; y++) for (int x = 0; x < w / 2; x++) {
                int r = 0;
                for (int s = 0; s < 32; s += 8) {
                    int sum = (px[2 * y * w + 2 * x] >>> s & 255) + (px[2 * y * w + 2 * x + 1] >>> s & 255)
                            + (px[(2 * y + 1) * w + 2 * x] >>> s & 255) + (px[(2 * y + 1) * w + 2 * x + 1] >>> s & 255);
                    r |= (sum + 2 >> 2) << s;
                }
                q[y * (w / 2) + x] = r;
            }
            px = q; w /= 2; h /= 2;
        }
        return out;
    }

    /** No maximo um envio para a placa por quadro. */
    int id() {
        if (ready != null && !uploadedThisFrame) {
            NativeImage[] n = ready;
            ready = null;
            uploadedThisFrame = true;
            if (id == -1) {
                id = TextureUtil.generateTextureId();
                TextureUtil.prepareImage(id, levels, size * 3, size * 2);
            }
            GlStateManager._bindTexture(id);
            for (int l = 0; l < n.length; l++) n[l].upload(l, 0, 0, 0, 0, n[l].getWidth(), n[l].getHeight(), levels > 0, true);
        }
        return id != -1 ? id : flat(flat);
    }

    private static final java.util.Map<Integer, Integer> FLATS = new java.util.HashMap<>();

    private static int flat(int argb) {
        return FLATS.computeIfAbsent(argb, c -> {
            int t = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(t, 0, 3, 2);
            NativeImage n = new NativeImage(3, 2, false);
            n.fillRect(0, 0, 3, 2, c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF);
            GlStateManager._bindTexture(t);
            n.upload(0, 0, 0, true);
            return t;
        });
    }

    /** 1 enquanto so existe a cor lisa. */
    int activeSize() { return id != -1 ? size : 1; }
    int activeLevels() { return id != -1 ? levels : 0; }
}
