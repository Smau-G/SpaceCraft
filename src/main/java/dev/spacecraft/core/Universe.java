package dev.spacecraft.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Vector3d;

/**
 * Onde cada coisa fica dentro da dimensao spacecraft:cosmos.
 * z negativo: espaco, um sistema estelar por celula de {@link #PITCH} blocos.
 * z positivo: superficies, um corpo por celula de 16384 blocos.
 */
public final class Universe {
    public static final double SYSTEM_CELL = 400_000;
    public static final double PLANE_Y = 160;
    public static final int SURFACE_CELL = 16_384;
    private static final int CELLS_ACROSS = 3_400;
    private static final int BODIES_PER_SYSTEM = 32;

    /** Distancia entre centros de sistemas vizinhos; o maior tem estrela companheira a 200 mil u do centro. */
    public static final double PITCH = 500_000;
    private static final int ACROSS = 113, DEEP = 58;

    // antes de SYSTEMS e SOL: a montagem do Sol ja usa estas cores
    private static final int[][] SCENERY = {{0x2A2220, 0x5A4238, 0x8E6A54}, {0x5A2A1E, 0x9A4C34, 0xD08A62}, {0x7A6A50, 0xC0AC84, 0xF0E4C8}, {0x8AA8BC, 0xC8DCE8, 0xF6FAFC}, {0x6E8496, 0xB4C8D4, 0xEAF2F6}};
    private static final int[][] GAS = {{0x8A6A44, 0xD0B080, 0xF2E2C0}, {0x6A4A34, 0xA87C58, 0xDCC0A0}, {0x4E5660, 0x8C96A0, 0xC8D0D6}};

    /** Lugares a partir daqui sao dos sistemas gerados, na ordem em que cada um foi visitado; os de antes sao dos escritos a mao. */
    public static final int FIRST_GENERATED = 256;

    private static final java.util.List<StarSystem> SYSTEMS = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static volatile Slots visited = new Slots(java.util.List.of(), java.util.Map.of(), new java.util.concurrent.atomic.AtomicReferenceArray<>(0));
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

    /** Quantos sistemas gerados cabem abertos ao mesmo tempo num mundo salvo. O universo em si nao tem fim: Home reaproveita os lugares. */
    public static final int GENERATED_ROOM = ACROSS * DEEP - FIRST_GENERATED;

    /** Lugares dados aos sistemas gerados. Cada um so e montado quando alguem precisa dele, para mil visitas nao pesarem na entrada. */
    private record Slots(java.util.List<String> ids, java.util.Map<String, Integer> at, java.util.concurrent.atomic.AtomicReferenceArray<StarSystem> made) {
        StarSystem get(int i) {
            if (i < 0 || i >= ids.size()) return null;
            StarSystem s = made.get(i);
            if (s != null) return s;
            synchronized (this) {
                s = made.get(i);
                if (s == null) made.set(i, s = Generated.build(ids.get(i), FIRST_GENERATED + i, center(FIRST_GENERATED + i)));
                return s;
            }
        }
    }

    public static StarSystem system(int index) {
        if (index >= FIRST_GENERATED) return visited.get(index - FIRST_GENERATED);
        return index >= 0 && index < SYSTEMS.size() ? SYSTEMS.get(index) : null;
    }
    public static StarSystem system(String id) {
        if (id.startsWith("gen/")) { Slots v = visited; Integer i = v.at.get(id); return i == null ? null : v.get(i); }
        for (StarSystem s : SYSTEMS) if (s.id.equals(id)) return s;
        return null;
    }
    /** So os escritos a mao; os gerados se acham pelo id ou pelo lugar. */
    public static java.util.List<StarSystem> systems() { return java.util.Collections.unmodifiableList(SYSTEMS); }

    /** Os sistemas gerados abertos neste mundo salvo. Os que nao mudaram de lugar continuam os mesmos objetos. */
    public static synchronized void generate(long seed, java.util.List<String> ids) {
        Slots old = visited;
        boolean same = seed == generatedSeed;
        if (!same) { Generated.seed(seed); generatedSeed = seed; }
        else if (old.ids.equals(ids)) return;
        var at = new java.util.HashMap<String, Integer>();
        var made = new java.util.concurrent.atomic.AtomicReferenceArray<StarSystem>(ids.size());
        for (int i = 0; i < ids.size(); i++) {
            at.put(ids.get(i), i);
            if (same && i < old.ids.size() && old.ids.get(i).equals(ids.get(i))) made.set(i, old.made.get(i));
        }
        visited = new Slots(java.util.List.copyOf(ids), at, made);
    }
    private static long generatedSeed;

    static int cell(int system, int body) { return system * BODIES_PER_SYSTEM + body; }

    /** Corpo pelo id em qualquer sistema conhecido. */
    public static Body body(String id) {
        if (id.startsWith("gen/")) {
            String[] p = id.split("/", 4);
            StarSystem s = p.length < 3 ? null : system(p[0] + "/" + p[1] + "/" + p[2]);
            return s == null ? null : s.body(id);
        }
        for (StarSystem s : SYSTEMS) { Body b = s.body(id); if (b != null) return b; }
        return null;
    }

    private static Vector3d center(int index) { return new Vector3d(column(index % ACROSS) * PITCH, PLANE_Y, -SYSTEM_CELL - index / ACROSS * PITCH); }

    /** Sistema dono deste ponto do espaco; onde nao ha nenhum vale o Sol, para o ceu nunca ficar sem estrela. */
    public static StarSystem systemAt(double x, double z) {
        int col = (int) Math.round(x / PITCH), row = (int) Math.round((-z - SYSTEM_CELL) / PITCH), c = col >= 0 ? col * 2 : -col * 2 - 1;
        StarSystem s = row < 0 || row >= DEEP || c >= ACROSS ? null : system(row * ACROSS + c);
        return s == null ? SOL : s;
    }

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

    /** O resto de spacecraft/systems.json: estrelas companheiras, mundos com ficha e os que so se veem. */
    private static void fill(StarSystem s, JsonObject o) {
        for (JsonElement e : o.getAsJsonArray("stars")) {
            JsonObject t = e.getAsJsonObject();
            String id = t.get("id").getAsString();
            if (s.body(id) != null) continue;
            int c = WorldDef.hex(t.get("color").getAsString());
            Body b = add(s, id, WorldDef.get(id) != null && s.bodies.isEmpty() ? kind(WorldDef.get(id)) : Body.Kind.STAR, null, 0, 0, WorldDef.num(t, "radius_u", 800), 0, 0, shade(c, 0.62), c, shade(c, 1.5));
            if (t.has("name")) b.name = t.get("name").getAsString();
            if (t.has("offset_u")) { var v = t.getAsJsonArray("offset_u"); b.pos.add(v.get(0).getAsDouble(), v.get(1).getAsDouble(), -v.get(2).getAsDouble()); b.base.set(b.pos); }
        }
        var ids = new java.util.ArrayList<String>();
        for (JsonElement e : o.getAsJsonArray("worlds")) ids.add(e.getAsString());
        // quem orbita um corpo que so se ve entra depois dele
        for (JsonElement e : o.getAsJsonArray("scenery_bodies")) {
            JsonObject t = e.getAsJsonObject();
            JsonObject r = t.getAsJsonObject("orbit");
            String id = t.get("id").getAsString();
            double radius = WorldDef.num(r, "body_radius_u", 300);
            boolean gas = radius >= 400;
            int i = Math.floorMod(id.hashCode(), SCENERY.length);
            Body b = add(s, id, gas ? Body.Kind.GAS_GIANT : Body.Kind.PLANET, s.body(t.get("parent").getAsString()), WorldDef.num(r, "radius_u", 9000), angle(s), radius,
                    id.equals("kepler_16b") ? 1.4 : 0, id.equals("kepler_16b") ? 2 : 0, gas ? GAS[i % GAS.length] : SCENERY[i]);
            b.name = t.get("name").getAsString();
        }
        for (String id : ids) {
            WorldDef d = WorldDef.get(id);
            if (d == null || s.body(id) != null || d.json.get("kind").getAsString().equals("black_hole_interior")) continue;
            Body parent = d.json.has("parent") ? s.body(d.json.get("parent").getAsString()) : null;
            add(s, id, kind(d), parent == null ? s.star() : parent, 0, angle(s), 100, 0, 0);
        }
    }

    /** Poe cada corpo no lugar de origem mais o deslocamento dele e o de quem ele orbita. */
    public static void arrange(java.util.Map<String, Vector3d> shifts) {
        for (StarSystem s : SYSTEMS) for (Body b : s.bodies) {
            Vector3d p = new Vector3d(b.base);
            for (Body q = b; q != null; q = q.parent) { Vector3d d = shifts.get(q.id); if (d != null) p.add(d); }
            b.pos.set(p);
        }
    }

    /** Angulo dourado: corpos seguidos nunca ficam alinhados. */
    private static double angle(StarSystem s) { return (s.bodies.size() * 137.508 + s.index * 53) % 360; }

    static int shade(int c, double k) {
        int r = (int) Math.min(255, (c >> 16 & 255) * k), g = (int) Math.min(255, (c >> 8 & 255) * k), b = (int) Math.min(255, (c & 255) * k);
        return r << 16 | g << 8 | b;
    }

    private static Body.Kind kind(WorldDef d) {
        return switch (d.json.get("kind").getAsString()) {
            case "star" -> Body.Kind.STAR;
            case "moon" -> Body.Kind.MOON;
            case "gas_giant", "ice_giant" -> Body.Kind.GAS_GIANT;
            case "asteroid_field" -> Body.Kind.BELT;
            case "black_hole" -> Body.Kind.BLACK_HOLE;
            default -> Body.Kind.PLANET;
        };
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
        // a ordem de cima ja esta em mundos salvos: quem chega novo entra depois dela
        try (var in = new java.io.InputStreamReader(Universe.class.getResourceAsStream("/spacecraft/systems.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            for (JsonElement q : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("systems")) {
                JsonObject o = q.getAsJsonObject();
                String id = o.get("id").getAsString();
                StarSystem t = id.equals("sol") ? s : new StarSystem(SYSTEMS.size(), id, center(SYSTEMS.size()));
                fill(t, o);
                JsonObject n = o.getAsJsonObject("name");
                t.name = n.get("pt").getAsString();
                t.nameEn = n.get("en").getAsString();
                if (o.has("map_xyz")) for (int i = 0; i < 3; i++) t.positionLy[i] = o.getAsJsonArray("map_xyz").get(i).getAsDouble();
                SYSTEMS.add(t);
            }
        } catch (java.io.IOException x) { throw new java.io.UncheckedIOException(x); }
        return s;
    }
}
