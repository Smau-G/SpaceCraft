package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Formas que varios mundos usam: placas, dunas, cristas em grade, laminas, domos, caldeiras, linhas longas e patamares. */
abstract class Relief extends Terrain {
    /** Distorcao de borda (wx, wz) e aspereza de um bloco: quase toda receita usa. */
    final Noise bentX = noise(901, 75, 3), bentZ = noise(902, 75, 3), grain = noise(903, 17, 2);

    Relief(Body b) { super(b); }

    /** Ruido proprio desta receita; key diferente = desenho diferente. */
    final Noise noise(int key, double wave, int octaves) { return new Noise(seed + key * 131L, circ, wave, octaves, 0.5); }

    /** Coloca x em [0, circ), para pontos deslocados por distorcao. */
    final double lap(double x) { return x < 0 ? x + circ : x >= circ ? x - circ : x; }

    /** Ruido (-1..1) para 0..1 com distribuicao quase uniforme: serve para dar a cada bioma a sua parte. */
    static double even(double n) { return 1 / (1 + Math.exp(-6.2 * n)); }

    interface Allowed { boolean at(double x, double z); }

    /** Formas redondas espalhadas, uma por celula no maximo. power maior = mais pequenas do que grandes. */
    final Craters scatter(int key, double cell, double chance, double rMin, double rMax, double power, Allowed ok) {
        return new Craters(seed + key * 977L, circ, 8192, cell, (c, r) -> {
            if (r.getAsDouble() > chance || Math.abs(c.z) > halfZ || !ok.at(c.x, c.z)) return false;
            c.r = rMin + (rMax - rMin) * Math.pow(r.getAsDouble(), power);
            c.age = r.getAsDouble();
            c.depth = Math.min(c.r * 0.38, 12 + c.r * 0.2) * (1 - 0.55 * c.age);
            c.rim = c.depth * 0.28;
            c.complex = c.r > 60;
            return true;
        });
    }

    /** Linhas que caminham quase retas. bend: quanto viram a cada passo. tag de cada linha: 0..1, sempre o mesmo nela toda. */
    final Paths walks(int key, int count, int len, double stride, double wMin, double wMax, double bend, double reach, Allowed ok) {
        Paths p = new Paths(circ, halfZ + 200);
        Random r = new Random(seed * 31 + key);
        for (int i = 0, made = 0; i < count * 20 && made < count; i++) {
            double x = r.nextDouble() * circ, z = (r.nextDouble() * 2 - 1) * halfZ, a = r.nextDouble() * 6.283, turn = 0;
            double w = wMin + (wMax - wMin) * r.nextDouble(), tag = r.nextDouble();
            if (!ok.at(lap(x), z)) continue;
            List<Paths.Node> n = new ArrayList<>();
            for (int k = 0; k < len; k++) {
                double end = Math.min(1, Math.min(k, len - 1 - k) / (len * 0.12) + 0.25);
                n.add(new Paths.Node(x, z, w * end, 0, tag));
                turn = turn * 0.85 + r.nextGaussian() * bend;
                a += turn;
                x += Math.cos(a) * stride; z += Math.sin(a) * stride;
                if (Math.abs(z) > halfZ + 100 || !ok.at(((x % circ) + circ) % circ, z)) break;
            }
            if (n.size() < 4) continue;
            p.add(n);
            made++;
        }
        p.build(reach, 12);
        return p;
    }

    /** Fase 0..1 de linhas paralelas com volta fechada em x. along: comprimento de onda em x (0 = linhas correm em x); across: em z. */
    final double phase(double x, double z, double along, double across, double bend) {
        double u = (along == 0 ? 0 : Math.round(circ / along) * x / circ) + (across == 0 ? 0 : z / across) + bend;
        return u - Math.floor(u);
    }

    /** Duna: sobe devagar pelo lado do vento e escorrega do outro. f = fase, devolve 0..1. */
    static double dune(double f) {
        return f < 0.7 ? 0.5 - 0.5 * Math.cos(Math.PI * f / 0.7) : 1 - step(0.7, 1, f);
    }

    /** Crista arredondada no meio da fase, 0..1; k maior = mais fina. */
    static double crest(double f, double k) { return Math.pow(Math.sin(Math.PI * f), k); }

    /** Encosta continua em patamares de altura size; wall = fracao do patamar que vira parede. */
    static double terrace(double h, double size, double wall) {
        double i = Math.floor(h / size), f = h / size - i;
        return size * (i + (f < 1 - wall ? f / (1 - wall) * 0.15 : 0.15 + (f - 1 + wall) / wall * 0.85));
    }

    /** Disco de topo plano e beira redonda, 0..1. */
    static double pancake(double t) { return t >= 1 ? 0 : t < 0.8 ? 1 - 0.06 * t : 0.952 * Math.sqrt(Math.max(0, 1 - Math.pow((t - 0.8) / 0.2, 2))); }

    /** Montanha larga de encosta concava, 0..1. */
    static double cone(double t, double power) { return t >= 1 ? 0 : Math.pow(1 - t, power); }

    /** Placas irregulares (Voronoi) que fecham a volta. */
    final class Cells {
        final double size;
        private final int n, key;

        Cells(int key, double size) { n = (int) Math.max(3, Math.round(circ / size)); this.size = circ / n; this.key = (int) seed + key * 7919; }

        /** near = distancia ao centro; edge = distancia ate a borda, em blocos; dx, dz = posicao dentro da placa. */
        void at(double x, double z, Cell o) {
            double u = x / size, v = z / size, a = 9, b = 9;
            int i = Noise.floor(u), j = Noise.floor(v);
            for (int q = j - 1; q <= j + 1; q++) for (int p = i - 1; p <= i + 1; p++) {
                int w = Math.floorMod(p, n);
                double dx = u - p - 0.12 - 0.76 * Noise.rand(w, q, key), dz = v - q - 0.12 - 0.76 * Noise.rand(w, q, key + 1), d = Math.sqrt(dx * dx + dz * dz);
                if (d < a) { b = a; a = d; o.i = w; o.j = q; o.dx = dx * size; o.dz = dz * size; } else if (d < b) b = d;
            }
            o.near = a * size;
            o.edge = (b - a) * 0.5 * size;
        }

        /** Sorteio fixo da placa, 0..1. */
        double rand(Cell o, int what) { return Noise.rand(o.i, o.j, key + 10 + what); }

        /** Altura do topo de uma placa tombada, relativa ao centro. tilt em blocos por bloco. */
        double tilted(Cell o, double tilt) {
            double a = rand(o, 7) * 6.283, k = tilt * (0.3 + 0.7 * rand(o, 8));
            return (o.dx * Math.cos(a) + o.dz * Math.sin(a)) * k;
        }
    }

    static final class Cell { double near, edge, dx, dz; int i, j; }

    /** Placas hexagonais que fecham a volta: distancia ate a borda em o.edge, sorteio em rand(). size = largura. */
    final void hex(double x, double z, double size, Cell o) {
        int n = (int) Math.max(4, Math.round(circ / size));
        double w = circ / n, v = w * 0.8660254, a = 1e9, b = 1e9;
        int j0 = Noise.floor(z / v);
        for (int j = j0 - 1; j <= j0 + 2; j++) {
            double off = (j & 1) == 0 ? 0 : 0.5;
            int i0 = Noise.floor(x / w - off);
            for (int i = i0; i <= i0 + 1; i++) {
                double dx = x - (i + off) * w, dz = z - j * v, d = Math.sqrt(dx * dx + dz * dz);
                if (d < a) { b = a; a = d; o.i = Math.floorMod(i, n); o.j = j; o.dx = dx; o.dz = dz; } else if (d < b) b = d;
            }
        }
        o.near = a; o.edge = (b - a) * 0.5;
    }

    /** Uma bacia por vez: soma ao relevo o perfil de cada cratera da camada. */
    final double dents(Craters layer, double x, double z, double strength) {
        double[] h = {0};
        layer.near(x, z, (k, t, dx, dz) -> h[0] += Craters.profile(k, t) * strength);
        return h[0];
    }

    /** Menor distancia (em raios) a uma forma da camada; 9 se nenhuma alcanca. */
    static double closest(Craters layer, double x, double z) {
        double[] t = {9};
        layer.near(x, z, (k, u, dx, dz) -> t[0] = Math.min(t[0], u));
        return t[0];
    }

    /** Numero fixo desta coluna, 0..1. */
    static double dice(Column c) { return Noise.rand((int) c.x, (int) c.z, 43); }

    /** Coluna estreita e pontuda, 0..1, com perfil de agulha. */
    static double spike(double t) { return t >= 1 ? 0 : (1 - t) * (1 - t) * 0.75 + (1 - t) * 0.25; }

    enum Shape { TABLE, GIANT, NEEDLE, FLAG, ARCH, FAN, ROUND }

    /** Arvore a plantar numa coluna. height = altura do tronco; root = largura do tronco (1 a 5). */
    record Tree(Shape shape, int height, int root, int log, int leaves) {}

    /** Arvore que nasce nesta coluna, ou null. pick = sorteio 0..1 da vaga. So e chamada nas vagas de {@link #treeGap}. */
    Tree tree(Column c, double pick) { return null; }

    /** Distancia media entre vagas de arvore, em blocos. 0 = mundo sem arvore. */
    int treeGap = 0;

    /** Raio maximo de copa que atravessa a borda do chunk. */
    private static final int CROWN = 11;

    /** Arvores saem como blocos unicos: cada chunk calcula as que nascem ate CROWN blocos fora dele e guarda so a sua parte. */
    @Override public void singles(int x0, int z0, int x1, int z1, List<int[]> out) {
        if (treeGap == 0) return;
        int g = treeGap, turn = (int) Math.floor(circ / g);
        for (int j = Math.floorDiv(z0 - CROWN, g); j <= Math.floorDiv(z1 + CROWN, g); j++) for (int i = Math.floorDiv(x0 - CROWN, g); i <= Math.floorDiv(x1 + CROWN, g); i++) {
            int w = Math.floorMod(i, turn), id = Noise.hash(w, j, (int) seed + 611);
            int x = i * g + (id >>> 4) % g, z = j * g + (id >>> 14 & 0xFFF) % g;
            if (x < x0 - CROWN || x > x1 + CROWN || z < z0 - CROWN || z > z1 + CROWN) continue;
            Column c = new Column(), e = new Column();
            c.clear(((x % circ) + circ) % circ, z);
            sample(c.x, z, c);
            Tree t = c.spans > 0 ? null : tree(c, Noise.rand(w, j, 612));
            if (t == null) continue;
            e.clear((c.x + 2) % circ, z + 2);
            sample(e.x, e.z, e);
            if (Math.abs(e.h - c.h) > 3) continue; // nada de arvore pendurada em paredao
            grow(t, x, Noise.floor(c.h), z, id, (px, py, pz, b) -> { if (px >= x0 && px <= x1 && pz >= z0 && pz <= z1 && py < MAX_Y) out.add(new int[] {px, py, pz, b}); });
        }
    }

    private interface Put { void at(int x, int y, int z, int block); }

    private static void grow(Tree t, int x, int y, int z, int id, Put put) {
        int h = t.height, w = t.root, lo = -(w - 1) / 2, hi = w / 2;
        double lean = (id >>> 20 & 255) / 255.0;
        // copa primeiro, tronco depois: o tronco ganha
        switch (t.shape) {
            case TABLE -> { for (int k = 0; k < 3; k++) disc(put, x, y + h - k * 3 + 1, z, 4.5 + w * 0.8 + (k == 0 ? 1.5 : 0) - k * 1.1, k == 0 ? 2 : 1, t.leaves, id + k); }
            case GIANT -> {
                blob(put, x, y + h, z, 7.5, 4.2, t.leaves, id);
                for (int k = 0; k < 4; k++) { double a = k * 1.57 + lean * 6; int bx = x + (int) Math.round(Math.cos(a) * 5), bz = z + (int) Math.round(Math.sin(a) * 5); blob(put, bx, y + h - 5 - k * 2, bz, 4.2, 2.6, t.leaves, id + k); line(put, x, y + h - 9 - k * 2, z, bx, y + h - 5 - k * 2, bz, t.log); }
            }
            case NEEDLE -> { for (int k = 0; k <= h - 2; k++) { double r = k == 0 ? 0.6 : Math.min(4.2, 0.6 + k * 0.24) * (k % 3 == 2 ? 0.55 : 1); disc(put, x, y + h + 1 - k, z, r, 1, t.leaves, id + k); } }
            case FLAG -> { for (int k = 0; k < 4; k++) blob(put, x + h / 3 + 1 + k * 2, y + h - k / 2, z, 2.6 - k * 0.35, 1.3, t.leaves, id + k); }
            case ARCH -> blob(put, x, y + h, z, 4.6, 2.2, t.leaves, id);
            case FAN -> { boolean alongX = lean < 0.5; for (int u = -7; u <= 7; u++) for (int v = 0; v <= 8; v++) { double r = Math.hypot(u, v * 1.05); if (r <= 7.6 && r > 1.4 && Math.floorMod((int) Math.round(Math.atan2(v, u) * 9), 4) != 0) put.at(alongX ? x + u : x, y + h + v - 1, alongX ? z : z + u, t.leaves); } }
            default -> blob(put, x, y + h, z, 3.4 + w * 0.4, 2.9, t.leaves, id);
        }
        if (t.shape == Shape.ARCH) {
            // raizes em arco: o tronco so comeca a 8 blocos do chao
            int top = Math.max(5, h - 5);
            for (int k = 0; k < 5; k++) { double a = k * 1.2566 + lean * 6; for (int s = 0; s <= 12; s++) { double q = s / 12.0, r = 5.2 * Math.sin(q * 1.5708); put.at(x + (int) Math.round(Math.cos(a) * r), y + 1 + (int) Math.round(top * Math.cos(q * 1.5708)) - (s == 12 ? 1 : 0), z + (int) Math.round(Math.sin(a) * r), t.log); } }
            for (int k = top; k <= h; k++) put.at(x, y + k, z, t.log);
            return;
        }
        for (int k = -1; k <= h; k++) {
            int ox = t.shape == Shape.FLAG ? k * k / (3 * Math.max(1, h)) : 0;
            double keep = w > 2 ? w * 0.5 + 0.35 : 9;
            for (int i = lo; i <= hi; i++) for (int j = lo; j <= hi; j++) if (Math.hypot(i - (lo + hi) / 2.0, j - (lo + hi) / 2.0) <= keep) put.at(x + i + ox, y + k, z + j, t.log);
        }
        // contrafortes nas largas
        if (w >= 3) for (int k = 0; k < 4; k++) { int dx = k == 0 ? 1 : k == 1 ? -1 : 0, dz = k == 2 ? 1 : k == 3 ? -1 : 0; for (int s = 1; s <= 3; s++) for (int v = -1; v <= 4 - s; v++) put.at(x + dx * (hi + s), y + v, z + dz * (hi + s), t.log); }
    }

    private static void disc(Put put, int x, int y, int z, double r, int thick, int b, int id) {
        int n = (int) Math.ceil(r);
        for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) { double d = Math.hypot(i, j) + (Noise.rand(i + id, j, 9) - 0.5) * 0.9; for (int v = 0; v < thick; v++) if (d <= r - v * 1.4) put.at(x + i, y + v, z + j, b); }
    }

    private static void blob(Put put, int x, int y, int z, double r, double rv, int b, int id) {
        int n = (int) Math.ceil(r), m = (int) Math.ceil(rv);
        for (int v = -m; v <= m; v++) for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++)
            if ((i * i + j * j) / (r * r) + v * v / (rv * rv) + (Noise.rand(i * 7 + id, j * 13 + v, 9) - 0.5) * 0.45 <= 1) put.at(x + i, y + v, z + j, b);
    }

    private static void line(Put put, int x, int y, int z, int bx, int by, int bz, int b) {
        int n = Math.max(Math.abs(bx - x), Math.max(Math.abs(by - y), Math.abs(bz - z)));
        for (int i = 0; i <= n; i++) put.at(x + (bx - x) * i / n, y + (by - y) * i / n, z + (bz - z) * i / n, b);
    }

    /** Pedras soltas onde pick devolver um bloco (ou -1 para nenhuma). */
    final void rocks(int x0, int z0, int x1, int z1, int spacing, double chance, double rMax, java.util.function.ToIntFunction<Column> pick, List<Boulder> out) {
        for (int j = Math.floorDiv(z0, spacing); j <= Math.floorDiv(z1, spacing); j++) for (int i = Math.floorDiv(x0, spacing); i <= Math.floorDiv(x1, spacing); i++) {
            int w = Math.floorMod(i * spacing, (int) circ) / spacing;
            if (Noise.rand(w, j, 90) > chance) continue;
            int x = i * spacing + (int) (Noise.rand(w, j, 91) * spacing), z = j * spacing + (int) (Noise.rand(w, j, 92) * spacing);
            if (x < x0 || x > x1 || z < z0 || z > z1) continue;
            Column c = new Column();
            c.clear(((x % circ) + circ) % circ, z);
            sample(c.x, z, c);
            int b = c.spans > 0 ? -1 : pick.applyAsInt(c);
            if (b >= 0) out.add(new Boulder(x, (int) Math.floor(c.h), z, 0.9 + (rMax - 0.9) * Math.pow(Noise.rand(w, j, 94), 3), b, Noise.hash(w, j, 95)));
        }
    }

    /** Ate max lugares bem espalhados que cumprem a condicao, para landmarks(). */
    final void marks(java.util.Map<String, double[]> m, String name, int max, java.util.function.Predicate<Column> want) {
        Random r = new Random(seed + name.hashCode());
        Column c = new Column();
        for (int i = 0, n = 0; i < 6000 && n < max; i++) {
            double x = r.nextDouble() * circ, z = (r.nextDouble() * 1.7 - 0.85) * halfZ;
            c.clear(x, z);
            sample(x, z, c);
            if (want.test(c)) m.put(name + n++, new double[] {x, z});
        }
    }
}
