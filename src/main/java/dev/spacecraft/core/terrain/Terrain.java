package dev.spacecraft.core.terrain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.WorldDef;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Relevo de um mundo com chao: alem de altura e cor, diz qual bloco vai em cada y. Sem estado mutavel depois de criado. */
public abstract class Terrain implements Surface {
    public static final int AIR = -1, BEDROCK = -2;
    public static final int MIN_Y = -64, MAX_Y = 319;

    /** Uma coluna de 1x1. Os campos s* sao de uso livre de cada receita. */
    public static final class Column {
        public double x, z, h, slope;
        public int top, biome;
        /** Vaos de caverna, pares (primeiro ar, ultimo ar). */
        public final int[] lo = new int[5], hi = new int[5];
        public int spans;
        double sa, sb, sc, sd, se;
        int ka, kb;

        void clear(double x, double z) { this.x = x; this.z = z; h = slope = sa = sb = sc = sd = se = 0; top = biome = spans = ka = kb = 0; }
        void span(double a, double b) {
            if (spans < 5 && b >= a) { lo[spans] = (int) Math.ceil(a); hi[spans++] = (int) Math.floor(b); }
        }
        public boolean open(int y) {
            for (int i = 0; i < spans; i++) if (y >= lo[i] && y <= hi[i]) return true;
            return false;
        }
    }

    /** Pedra solta: elipsoide semienterrado que o gerador coloca por cima do relevo. */
    public record Boulder(int x, int y, int z, double r, int block, int seed) {}

    public final Body body;
    protected final double circ, halfZ;
    protected final long seed;
    /** Nomes de bloco, com estado opcional: "spacecraft:mars_layered_rock[layer=2]". */
    public final List<String> blocks = new ArrayList<>();
    private int[] colors = new int[0];
    public final List<String> biomes = new ArrayList<>();
    private final Map<String, Integer> jsonColors = new HashMap<>();
    protected double lightStep = 2;
    /** Altura do mar (ultimo bloco cheio) e o bloco dele; seaBlock AIR quer dizer mundo sem mar. */
    protected int sea = MIN_Y, seaBlock = AIR;

    public final int sea() { return sea; }
    public final int seaBlock() { return seaBlock; }

    protected Terrain(Body b) {
        body = b; circ = b.circumference(); halfZ = circ / 4; seed = b.seed;
        for (JsonElement e : b.def.json.getAsJsonArray("blocks")) {
            JsonObject o = e.getAsJsonObject();
            int r = 0, g = 0, bl = 0, n = 0;
            for (JsonElement c : o.getAsJsonArray("colors")) {
                int v = WorldDef.hex(c.getAsString()), w = n == 0 ? 2 : 1;
                r += (v >> 16 & 255) * w; g += (v >> 8 & 255) * w; bl += (v & 255) * w; n += w;
            }
            jsonColors.put(o.get("id").getAsString(), r / n << 16 | g / n << 8 | bl / n);
        }
        for (JsonElement e : b.def.json.getAsJsonArray("biomes")) biomes.add(e.getAsJsonObject().get("id").getAsString());
    }

    protected final int block(String id) { return block(id, jsonColors.getOrDefault(id, 0x808080)); }

    protected final int block(String id, int color) {
        blocks.add(id.contains(":") ? id : "spacecraft:" + id);
        colors = java.util.Arrays.copyOf(colors, blocks.size());
        colors[blocks.size() - 1] = color;
        return blocks.size() - 1;
    }

    public final int blockColor(int b) { return colors[b]; }

    /** Preenche h, biome e o que a receita precisar. x ja em [0, circ). */
    protected abstract void sample(double x, double z, Column c);

    /** Bloco em y <= top; pode devolver AIR nas cavernas. */
    public abstract int block(Column c, int y);

    /** Pedras soltas com centro nesta area. */
    public void boulders(int x0, int z0, int x1, int z1, List<Boulder> out) {}

    /** Pecas grandes e plantas por cima do relevo. Tem que dar o mesmo resultado para vizinhos: sorteie por celula de grade. */
    public void features(Sink out) {}

    /** Blocos unicos (o tesouro raro) do mundo dentro da area: {x, y, z, bloco}. */
    public void singles(int x0, int z0, int x1, int z1, List<int[]> out) {}

    /** Lugares marcantes: nome -> {dx, dz}. Serve para cenas de teste, comandos e estruturas. */
    public Map<String, double[]> landmarks() { return Map.of(); }

    private double wrap(double x) { x %= circ; return x < 0 ? x + circ : x; }

    private void at(double x, double z, Column c) {
        x = wrap(x);
        if (x >= circ) x = 0;
        c.clear(x, z);
        sample(x, z, c);
        c.top = Math.max(MIN_Y + 5, Math.min(MAX_Y - 2, Noise.floor(c.h)));
    }

    @Override public final int height(double dx, double dz) { return seaBlock == AIR ? floor(dx, dz) : Math.max(sea, floor(dx, dz)); }

    /** Y do chao, mesmo debaixo do mar. */
    public final int floor(double dx, double dz) { return column(dx, dz).top; }

    protected final Column column(double dx, double dz) {
        Column c = new Column();
        at(dx, dz, c);
        return c;
    }

    public final int biome(double dx, double dz) {
        Column c = new Column();
        at(dx, dz, c);
        return c.biome;
    }

    /** As 256 colunas de um chunk (indice z * 16 + x), com inclinacao medida nos quatro vizinhos. */
    public final Column[] chunk(double x0, double z0) {
        Column[] g = new Column[18 * 18], out = new Column[256];
        for (int j = 0; j < 18; j++) for (int i = 0; i < 18; i++) {
            if ((i == 0 || i == 17) && (j == 0 || j == 17)) continue;
            at(x0 + i - 1, z0 + j - 1, g[j * 18 + i] = new Column());
        }
        for (int j = 1; j < 17; j++) for (int i = 1; i < 17; i++) {
            Column c = g[j * 18 + i];
            double h = c.h, s = Math.max(Math.abs(g[j * 18 + i - 1].h - h), Math.abs(g[j * 18 + i + 1].h - h));
            c.slope = Math.max(s, Math.max(Math.abs(g[j * 18 - 18 + i].h - h), Math.abs(g[j * 18 + 18 + i].h - h)));
            out[(j - 1) * 16 + i - 1] = c;
        }
        return out;
    }

    /** Ajuste fino da cor vista de cima, para detalhes menores que um bloco medio. */
    protected int tint(Column c, int rgb) { return rgb; }

    @Override public final int color(double dx, double dz) {
        Column c = new Column(), e = new Column();
        at(dx, dz, c);
        if (seaBlock != AIR && c.top < sea) return scale(colors[seaBlock], 1 - 0.35 * Math.min(1, (sea - c.top) / 30.0));
        at(dx + lightStep, dz, e);
        double gx = (e.h - c.h) / lightStep;
        at(dx, dz + lightStep, e);
        double gz = (e.h - c.h) / lightStep;
        c.slope = Math.max(Math.abs(gx), Math.abs(gz));
        int b = block(c, c.top);
        int rgb = tint(c, b >= 0 ? colors[b] : 0x202020);
        // luz de noroeste, como nos mapas; so um toque para o relevo aparecer
        double l = 1 + 0.30 * (gx + gz * 0.7) / Math.sqrt(1 + gx * gx + gz * gz);
        return scale(rgb, l);
    }

    static int scale(int rgb, double l) {
        int r = (int) ((rgb >> 16 & 255) * l), g = (int) ((rgb >> 8 & 255) * l), b = (int) ((rgb & 255) * l);
        return Math.max(0, Math.min(255, r)) << 16 | Math.max(0, Math.min(255, g)) << 8 | Math.max(0, Math.min(255, b));
    }

    static int mix(int a, int b, double t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        return r << 16 | g << 8 | (int) ((a & 255) * (1 - t) + (b & 255) * t);
    }

    static double step(double a, double b, double v) {
        double t = (v - a) / (b - a);
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3 - 2 * t);
    }

    static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    protected final double wrapDx(double d) {
        d %= circ;
        return d > circ / 2 ? d - circ : d < -circ / 2 ? d + circ : d;
    }

    protected static boolean bedrock(Column c, int y) {
        return y == MIN_Y || y < MIN_Y + 4 && Noise.rand((int) c.x * 31 + y, (int) c.z, 5) < 0.6 - (y - MIN_Y) * 0.15;
    }
}
