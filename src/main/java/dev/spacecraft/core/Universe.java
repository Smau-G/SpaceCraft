package dev.spacecraft.core;

import org.joml.Vector3d;

/**
 * Onde cada coisa fica dentro da dimensao spacecraft:cosmos.
 * z negativo: espaco, um sistema estelar por celula de 400 mil blocos.
 * z positivo: superficies, um corpo por celula de 16384 blocos.
 */
public final class Universe {
    public static final double SYSTEM_CELL = 400_000;
    public static final double PLANE_Y = 160;
    public static final int SURFACE_CELL = 16_384;
    private static final int CELLS_ACROSS = 3_400;
    private static final int BODIES_PER_SYSTEM = 32;

    public static final StarSystem SOL = sol();

    private Universe() {}

    public static double cellX(int cell) { return column(cell % CELLS_ACROSS) * (double) SURFACE_CELL + SURFACE_CELL / 2.0; }
    public static double cellZ(int cell) { return (cell / CELLS_ACROSS + 1) * (double) SURFACE_CELL + SURFACE_CELL / 2.0; }

    /** 0, -1, 1, -2, 2...: os primeiros sistemas ficam perto do meio do mapa, longe da borda e com mais precisao. */
    private static int column(int i) { return (i & 1) == 0 ? i / 2 : -(i + 1) / 2; }

    public static boolean isSpace(double z) { return z < 0; }

    /** Corpo cuja superficie ocupa este ponto do cosmos, ou null. */
    public static Body surfaceAt(double x, double z) {
        if (z < SURFACE_CELL) return null;
        int col = (int) Math.floor(x / SURFACE_CELL), cx = col >= 0 ? col * 2 : -col * 2 - 1, cz = (int) Math.floor(z / SURFACE_CELL) - 1;
        if (cx >= CELLS_ACROSS) return null;
        int cell = cz * CELLS_ACROSS + cx, sys = cell / BODIES_PER_SYSTEM, i = cell % BODIES_PER_SYSTEM;
        StarSystem s = system(sys);
        return s != null && i < s.bodies.size() && s.bodies.get(i).landable() && !s.bodies.get(i).isEarth() ? s.bodies.get(i) : null;
    }

    public static StarSystem system(int index) { return index == 0 ? SOL : null; }

    public static StarSystem systemAt(double x, double z) { return SOL; }

    /** Corpo mais proximo pela superficie, em unidades espaciais. */
    public static Body nearest(Vector3d p) {
        Body best = null;
        double bd = Double.MAX_VALUE;
        for (Body b : systemAt(p.x, p.z).bodies) {
            double d = b.pos.distance(p) - b.radius;
            if (d < bd && b.kind != Body.Kind.BELT) { bd = d; best = b; }
        }
        return best;
    }

    /** Sistema de um corpo so, fora do mapa, para cenas de teste. */
    public static StarSystem lone(String id, Body.Kind kind, double radius, int... palette) {
        StarSystem s = new StarSystem(-1, id, new Vector3d(0, PLANE_Y, -SYSTEM_CELL));
        add(s, id, kind, null, 0, 0, radius, 0, 0, palette);
        return s;
    }

    /** A outra Terra de uma incursao. Nao entra na lista do sistema: quem desenha a poe no lugar certo a cada quadro. */
    public static Body twin(long seed) {
        Body e = SOL.body("earth");
        return new Body("earth_twin", Body.Kind.PLANET, SOL, e.parent, new Vector3d(e.pos), e.radius, null, -1, seed, e.palette, 0, 0);
    }

    /** O que sobra depois do choque, no lugar da Terra. */
    public static Body scar(double radius) {
        Body e = SOL.body("earth");
        return new Body("earth_scar", Body.Kind.BLACK_HOLE, SOL, e.parent, new Vector3d(e.pos), radius, null, -1, 7, new int[] {0x5A1C08, 0xFFB454, 0xFFF3DC}, 0, 0);
    }

    private static Body add(StarSystem s, String id, Body.Kind kind, Body parent, double orbit, double angleDeg, double radius,
                            double rin, double rout, int... palette) {
        WorldDef def = WorldDef.get(id);
        if (def != null && def.json.has("orbit")) {
            var o = def.json.getAsJsonObject("orbit");
            orbit = WorldDef.num(o, "radius_u", orbit);
            radius = WorldDef.num(o, "body_radius_u", radius);
        }
        double a = Math.toRadians(angleDeg);
        Vector3d c = parent == null ? s.center : parent.pos;
        Vector3d p = new Vector3d(c.x + orbit * Math.cos(a), c.y + orbit * 0.02 * Math.sin(a * 2.3), c.z - orbit * Math.sin(a));
        int cell = s.index * BODIES_PER_SYSTEM + s.bodies.size();
        Body b = new Body(id, kind, s, parent, p, radius, def, id.equals("earth") ? -1 : cell, id.hashCode() * 31L + s.index, palette, rin, rout);
        s.bodies.add(b);
        return b;
    }

    private static StarSystem sol() {
        StarSystem s = new StarSystem(0, "sol", new Vector3d(0, PLANE_Y, -SYSTEM_CELL));
        Body sun = add(s, "sun", Body.Kind.STAR, null, 0, 0, 900, 0, 0, 0xE8701A, 0xFFC93C, 0xFFF3B0);
        add(s, "mercury", Body.Kind.PLANET, sun, 3500, 200, 110, 0, 0, 0x4A4440, 0x7A7068, 0xA89C90);
        add(s, "venus", Body.Kind.PLANET, sun, 5600, 310, 230, 0, 0, 0x9A6A2C, 0xD8A850, 0xF4E0A0);
        Body earth = add(s, "earth", Body.Kind.PLANET, sun, 8500, 20, 300, 0, 0, 0x1C3F8A, 0x3F76E4, 0x6AA84F, 0xFFFFFF);
        add(s, "moon", Body.Kind.MOON, earth, 1400, 75, 120, 0, 0, 0x4A4B50, 0x96979B, 0xE3E2DD);
        Body mars = add(s, "mars", Body.Kind.PLANET, sun, 12500, 48, 240, 0, 0, 0x7A3420, 0xC96F42, 0xF0CFA8);
        add(s, "phobos", Body.Kind.MOON, mars, 700, 30, 30, 0, 0, 0x4A4038, 0x6E6054, 0x8E7E70);
        Body jup = add(s, "jupiter", Body.Kind.GAS_GIANT, sun, 30000, 95, 1100, 0, 0, 0x8A4A2A, 0xC98E5C, 0xE8CDA0, 0xF6EBD8);
        add(s, "europa", Body.Kind.MOON, jup, 2800, 250, 110, 0, 0, 0x8A5A40, 0xC8D4DC, 0xF2F6F8);
        add(s, "saturn", Body.Kind.GAS_GIANT, sun, 46000, 150, 950, 1.35, 2.3, 0xA8804A, 0xD8B878, 0xF0DCA8);
        add(s, "uranus", Body.Kind.GAS_GIANT, sun, 65000, 235, 520, 1.6, 1.75, 0x4A9AA8, 0x8AD4DC, 0xC8F0F0);
        add(s, "neptune", Body.Kind.GAS_GIANT, sun, 85000, 285, 500, 0, 0, 0x1A3A9A, 0x3A6AE0, 0x8AB4F8);
        add(s, "pluto", Body.Kind.PLANET, sun, 100000, 330, 90, 0, 0, 0x5A3A2A, 0xB89878, 0xF0E4D4);
        return s;
    }
}
