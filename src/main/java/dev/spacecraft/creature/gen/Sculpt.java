package dev.spacecraft.creature.gen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Um bicho montado no tamanho certo. As caixas crescem em pixels inteiros em vez de esticar o modelo, entao a pele de um
 * bicho de 9 blocos tem o mesmo grao da de um bicho de meio bloco.
 */
public final class Sculpt {
    public static final class Box {
        public float x, y, z;
        public int w, h, d, u, v;
        char tint;
        /** De quem e: 0 corpo, 1 cabeca, 2 dorso. */
        int part;
        final List<int[]> stamps = new ArrayList<>();

        int faceW(int k) { return k == 2 || k == 3 ? d : w; }
        int faceH(int k) { return k >= 4 ? d : h; }
    }

    public static final class Bone {
        public String name;
        public Bone parent;
        public final List<Bone> children = new ArrayList<>();
        public float x, y, z, rx, ry, rz;
        public final List<Box> boxes = new ArrayList<>();
        /** Osso para o modelo, na pose de repouso: 3 linhas de 4. */
        double[] m;
    }

    public final List<Bone> bones = new ArrayList<>();
    private final Map<String, Bone> named = new HashMap<>();
    public int texture = 64;
    /** Limites do corpo em repouso, em pixels do modelo. */
    double minY = 1e9, maxY = -1e9, minZ = 1e9, maxZ = -1e9, maxX;

    /** width e height em blocos; heavy: gravidade do mundo, que engrossa as pernas. */
    public static Sculpt build(Shapes shapes, String body, String head, String back, double width, double height, double heavy, boolean stands) {
        Sculpt s = new Sculpt();
        Shapes.Part b = shapes.bodies.get(body);
        float sx = (float) (width * 16 / b.width()), sy = (float) (height * 16 / b.height());
        // desproporcao demais entorta as juntas: cada corpo cede so ate certo ponto
        double most = switch (body) { case "roller" -> 1.15; case "snail", "golem", "bird" -> 1.35; default -> 1.7; };
        float mean = (float) Math.sqrt(sx * sy), lean = (float) Math.min(most, Math.max(1 / most, sx / sy));
        sx = mean * (float) Math.sqrt(lean);
        sy = mean / (float) Math.sqrt(lean);
        float legs = (float) Math.min(1.5, Math.max(0.7, Math.pow(heavy, 0.3)));
        s.add(b, 0, null, new float[] {sx, sy, sx}, legs);

        float even = (float) Math.cbrt(sx * sx * sy);
        Shapes.Part h = shapes.heads.get(head), k = shapes.backs.get(back);
        for (Shapes.Mount m : b.mounts()) {
            float[] v = m.v();
            if (m.name().equals("head") && h != null) {
                Bone at = s.mount("mount_head", m.parent(), v, sx, sy, v.length > 4 ? v[4] : 0, 0);
                float q = v[3] * even;
                s.add(h, 1, at, new float[] {q, q, q}, 1);
            }
        }
        if (k != null) for (Shapes.Mount m : s.places(b, back)) {
            float[] v = m.v();
            boolean tail = m.name().equals("tail"), right = m.name().endsWith("right"), left = m.name().endsWith("left");
            Bone at = s.mount("mount_" + m.name(), m.parent(), v, sx, sy, tail ? -90 : 0, right ? -90 : left ? 90 : m.name().equals("bottom") ? 180 : 0);
            float qx = tail ? v[3] * sx : v[3] / 10 * sx, qz = tail ? qx : v[4] / 16 * sx;
            s.add(k, 2, at, new float[] {qx, (float) Math.sqrt(qx * qz), qz}, 1);
        }
        s.measure();
        if (stands) {
            float drop = (float) (24 - s.maxY);
            for (Bone o : s.bones) if (o.parent == null) o.y += drop;
            s.measure();
        }
        s.pack();
        return s;
    }

    /** Onde este dorso encaixa. Os do lado vao aos pares; os outros, no primeiro lugar que o corpo oferece. */
    private List<Shapes.Mount> places(Shapes.Part body, String back) {
        List<String> order = switch (back) {
            case "plain" -> List.of();
            case "club_tail" -> List.of("tail");
            case "spine_row" -> List.of("top", "tail");
            case "fin_pair" -> List.of("side");
            case "veil" -> List.of("tail", "side", "bottom");
            case "light_sacs", "egg_pouch" -> List.of("top", "side", "bottom");
            default -> List.of("top", "side");
        };
        for (String want : order) {
            List<Shapes.Mount> found = body.mounts().stream().filter(m -> m.name().startsWith(want)).toList();
            if (!found.isEmpty()) return found;
        }
        return List.of();
    }

    private Bone mount(String name, String parent, float[] v, float sx, float sy, float rx, float rz) {
        Bone o = new Bone();
        o.name = name;
        o.x = v[0] * sx;
        o.y = v[1] * sy;
        o.z = v[2] * sx;
        o.rx = rad(rx);
        o.rz = rad(rz);
        attach(o, named.get(parent));
        return o;
    }

    private void attach(Bone o, Bone parent) {
        o.parent = parent;
        if (parent != null) parent.children.add(o);
        bones.add(o);
        named.put(o.name, o);
    }

    private void add(Shapes.Part p, int part, Bone root, float[] s, float legs) {
        String mark = root == null ? "" : part == 1 ? "head/" : root.name + "/";
        for (Shapes.Joint j : p.joints()) {
            Bone o = new Bone();
            o.name = mark + j.name();
            boolean ground = root == null && j.parent() == null;
            o.x = j.at()[0] * s[0];
            o.y = ground ? 24 - (24 - j.at()[1]) * s[1] : j.at()[1] * s[1];
            o.z = j.at()[2] * s[2];
            o.rx = rad(j.turn()[0]);
            o.ry = rad(j.turn()[1]);
            o.rz = rad(j.turn()[2]);
            attach(o, j.parent() == null ? root : named.get(mark + j.parent()));
            float thick = j.name().startsWith("leg") ? legs : 1;
            for (Shapes.Cube c : j.cubes()) {
                Box b = new Box();
                b.w = grow(c.w(), s[0] * thick);
                b.h = grow(c.h(), s[1]);
                b.d = grow(c.d(), s[2] * thick);
                b.x = (c.x() + c.w() / 2) * s[0] - b.w / 2F;
                b.y = (c.y() + c.h() / 2) * s[1] - b.h / 2F;
                b.z = (c.z() + c.d() / 2) * s[2] - b.d / 2F;
                b.tint = c.tint();
                b.part = part;
                for (Shapes.Stamp t : c.stamps()) stamp(b, c, t);
                o.boxes.add(b);
            }
        }
    }

    private static int grow(float size, float by) { return size == 0 ? 0 : Math.max(1, Math.round(size * by)); }

    private static void stamp(Box b, Shapes.Cube c, Shapes.Stamp t) {
        float fw = t.face() == 2 || t.face() == 3 ? c.d() : c.w(), fh = t.face() >= 4 ? c.d() : c.h();
        float kx = b.faceW(t.face()) / fw, ky = b.faceH(t.face()) / fh;
        int x0 = (int) (t.x() * kx + 0.01F), y0 = (int) (t.y() * ky + 0.01F);
        int x1 = Math.max(x0 + 1, Math.round((t.x() + t.w()) * kx)), y1 = Math.max(y0 + 1, Math.round((t.y() + t.h()) * ky));
        // o brilho do olho some quando o olho inteiro cabe num pixel
        if (t.color() == 'w' && !b.stamps.isEmpty()) {
            int[] last = b.stamps.get(b.stamps.size() - 1);
            if (last[5] == 'k' && last[0] == t.face() && last[3] * last[4] <= (x1 - x0) * (y1 - y0)) return;
        }
        b.stamps.add(new int[] {t.face(), x0, y0, x1 - x0, y1 - y0, t.color()});
    }

    private static float rad(float deg) { return (float) Math.toRadians(deg); }

    private void measure() {
        minY = minZ = 1e9;
        maxY = maxZ = -1e9;
        maxX = 0;
        for (Bone o : bones) {
            double cx = Math.cos(o.rx), sx = Math.sin(o.rx), cy = Math.cos(o.ry), sy = Math.sin(o.ry), cz = Math.cos(o.rz), sz = Math.sin(o.rz);
            double[] l = {cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx, o.x, sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx, o.y, -sy, cy * sx, cy * cx, o.z};
            if (o.parent != null) {
                double[] p = o.parent.m, r = new double[12];
                for (int i = 0; i < 3; i++) for (int j = 0; j < 4; j++)
                    r[i * 4 + j] = p[i * 4] * l[j] + p[i * 4 + 1] * l[4 + j] + p[i * 4 + 2] * l[8 + j] + (j == 3 ? p[i * 4 + 3] : 0);
                l = r;
            }
            o.m = l;
            for (Box b : o.boxes) {
                if (b.part != 0) continue;
                for (int c = 0; c < 8; c++) {
                    double[] q = at(o, b.x + (c & 1) * b.w, b.y + (c >> 1 & 1) * b.h, b.z + (c >> 2) * b.d);
                    minY = Math.min(minY, q[1]);
                    maxY = Math.max(maxY, q[1]);
                    minZ = Math.min(minZ, q[2]);
                    maxZ = Math.max(maxZ, q[2]);
                    maxX = Math.max(maxX, Math.abs(q[0]));
                }
            }
        }
    }

    static double[] at(Bone o, double x, double y, double z) {
        double[] m = o.m;
        return new double[] {m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7], m[8] * x + m[9] * y + m[10] * z + m[11]};
    }

    /** Arruma as caixas abertas em prateleiras; dobra a folha ate caber. */
    private void pack() {
        List<Box> all = new ArrayList<>();
        for (Bone o : bones) all.addAll(o.boxes);
        all.sort(Comparator.comparingInt((Box b) -> -(b.h + b.d)).thenComparingInt(b -> -(b.w + b.d)));
        for (texture = 64; ; texture *= 2) {
            // cada prateleira guarda x usado; caixas mais baixas ainda entram nas prateleiras ja abertas
            List<int[]> shelves = new ArrayList<>();
            int next = 0;
            boolean fits = true;
            for (Box b : all) {
                int w = 2 * (b.w + b.d), h = b.h + b.d;
                int[] spot = null;
                for (int[] s : shelves) if (s[2] >= h && s[1] + w <= texture) { spot = s; break; }
                if (spot == null) {
                    if (w > texture || next + h > texture) { fits = false; break; }
                    shelves.add(spot = new int[] {next, 0, h});
                    next += h;
                }
                b.u = spot[1];
                b.v = spot[0];
                spot[1] += w;
            }
            if (fits || texture >= 2048) return;
        }
    }
}
