package dev.spacecraft.core.terrain;

import dev.spacecraft.core.Body;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Formas que varios mundos usam: placas, dunas, cristas em grade, laminas, domos, caldeiras, linhas longas e patamares. */
abstract class Relief extends Terrain {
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

    /** Uma bacia por vez: soma ao relevo o perfil de cada cratera da camada. */
    final double dents(Craters layer, double x, double z, double strength) {
        double[] h = {0};
        layer.near(x, z, (k, t, dx, dz) -> h[0] += Craters.profile(k, t) * strength);
        return h[0];
    }

    /** Coluna estreita e pontuda, 0..1, com perfil de agulha. */
    static double spike(double t) { return t >= 1 ? 0 : (1 - t) * (1 - t) * 0.75 + (1 - t) * 0.25; }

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
