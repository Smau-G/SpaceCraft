package dev.spacecraft.core.terrain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Linhas sinuosas (canions, tubos de lava) com busca rapida do trecho mais proximo. */
final class Paths {
    static final class Node {
        final double x, z, w, y, tag;
        Node(double x, double z, double w, double y, double tag) { this.x = x; this.z = z; this.w = w; this.y = y; this.tag = tag; }
    }
    /** t = distancia / meia largura. */
    static final class Hit { double t = 99, d, w, y, tag, along; int path; }

    private static final double B = 64;
    private final List<Node[]> segs = new ArrayList<>();
    private final List<double[]> meta = new ArrayList<>();
    private int[][] grid;
    private final double circ, halfZ, bx;
    private final int nx, nz;
    int count;

    Paths(double circ, double halfZ) {
        this.circ = circ; this.halfZ = halfZ;
        nx = (int) Math.round(circ / B); bx = circ / nx;
        nz = (int) Math.ceil(2 * halfZ / B);
    }

    void add(List<Node> n) {
        double u = 0;
        for (int i = 0; i + 1 < n.size(); i++) {
            Node a = n.get(i), b = n.get(i + 1);
            segs.add(new Node[] {a, b});
            double l = Math.hypot(b.x - a.x, b.z - a.z);
            meta.add(new double[] {u, l, count});
            u += l;
        }
        count++;
    }

    /** reach: ate quantas meias larguras a linha influencia; pad: folga em blocos para a distorcao. */
    void build(double reach, double pad) {
        grid = new int[nx * nz][];
        for (int s = 0; s < segs.size(); s++) {
            Node a = segs.get(s)[0], b = segs.get(s)[1];
            double m = Math.max(a.w, b.w) * reach + pad;
            int i0 = Noise.floor((Math.min(a.x, b.x) - m) / bx), i1 = Noise.floor((Math.max(a.x, b.x) + m) / bx);
            int j0 = Math.max(0, Noise.floor((Math.min(a.z, b.z) - m + halfZ) / B)), j1 = Math.min(nz - 1, Noise.floor((Math.max(a.z, b.z) + m + halfZ) / B));
            for (int j = j0; j <= j1; j++) for (int i = i0; i <= i1; i++) {
                int k = j * nx + Math.floorMod(i, nx);
                int[] old = grid[k];
                int[] g = old == null ? new int[1] : Arrays.copyOf(old, old.length + 1);
                g[g.length - 1] = s;
                grid[k] = g;
            }
        }
    }

    /** Todos os nos: x, z, w, y, tag, ordem. */
    List<double[]> nodes() {
        List<double[]> l = new ArrayList<>();
        for (Node[] s : segs) l.add(new double[] {s[0].x, s[0].z, s[0].w, s[0].y, s[0].tag, l.size()});
        return l;
    }

    /** O trecho mais proximo de cada linha que influencia o ponto; devolve quantos achou. */
    int all(double x, double z, Hit[] out) {
        int i = Noise.floor(x / bx), j = Noise.floor((z + halfZ) / B), n = 0;
        if (j < 0 || j >= nz) return 0;
        int[] g = grid[j * nx + Math.floorMod(i, nx)];
        if (g == null) return 0;
        for (int s : g) {
            int p = (int) meta.get(s)[2], k = 0;
            while (k < n && out[k].path != p) k++;
            if (k == n) {
                if (n == out.length) continue;
                out[n] = new Hit();
                out[n++].path = p;
            }
            segment(s, x, z, out[k]);
        }
        return n;
    }

    /** Preenche o trecho com menor t; devolve false se nada influencia o ponto. */
    boolean nearest(double x, double z, Hit h) {
        h.t = 99;
        int i = Noise.floor(x / bx), j = Noise.floor((z + halfZ) / B);
        if (j < 0 || j >= nz) return false;
        int[] g = grid[j * nx + Math.floorMod(i, nx)];
        if (g == null) return false;
        for (int s : g) segment(s, x, z, h);
        return h.t < 99;
    }

    private void segment(int s, double x, double z, Hit h) {
        Node[] n = segs.get(s);
        Node a = n[0], b = n[1];
        double px = (x - a.x) % circ;
        if (px > circ / 2) px -= circ; else if (px < -circ / 2) px += circ;
        double pz = z - a.z, vx = b.x - a.x, vz = b.z - a.z;
        double f = (px * vx + pz * vz) / (vx * vx + vz * vz);
        f = f < 0 ? 0 : f > 1 ? 1 : f;
        double ex = px - vx * f, ez = pz - vz * f, w = a.w + (b.w - a.w) * f, d = Math.sqrt(ex * ex + ez * ez), t = d / w;
        if (t < h.t) {
            h.t = t; h.d = d; h.w = w; h.y = a.y + (b.y - a.y) * f; h.tag = a.tag + (b.tag - a.tag) * f;
            double[] m = meta.get(s);
            h.along = m[0] + m[1] * f; h.path = (int) m[2];
        }
    }
}
