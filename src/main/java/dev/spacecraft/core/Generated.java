package dev.spacecraft.core;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.spacecraft.universe.Catalog;
import dev.spacecraft.universe.Export;
import dev.spacecraft.universe.Model;
import dev.spacecraft.universe.UniverseGenerator;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.joml.Vector3d;

/** Liga o gerador de sistemas (que nao conhece o jogo) aos corpos e fichas daqui. Servidor e cliente montam o mesmo sistema so com a semente e o id. */
public final class Generated {
    /** Blocos dos mundos sorteados, na ordem do arquivo de texturas: id e papel de cor de cada camada. */
    public record Tint(String id, String shape, String kind, int variants, int light, String[] roles, double[] mean) {}

    public static final Map<String, Tint> TINTS = tints();
    private static Catalog catalog;
    private static UniverseGenerator generator;
    private static long seed;

    private Generated() {}

    public static synchronized Catalog catalog() { return catalog == null ? catalog = new Catalog(Generated::text) : catalog; }

    /** Troca de universo: todo mundo salvo tem o seu. */
    static synchronized void seed(long s) { seed = s; generator = null; }
    public static synchronized UniverseGenerator generator() { return generator == null ? generator = new UniverseGenerator(seed, catalog()) : generator; }

    private static String text(String name) {
        try (InputStream in = Generated.class.getResourceAsStream("/spacecraft/generator/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public record Sea(String id, String texture, boolean swim) {}
    public static List<Sea> seas() {
        return JsonParser.parseString(text("temas.json")).getAsJsonObject().getAsJsonArray("fluids").asList().stream().map(JsonElement::getAsJsonObject)
                .map(o -> new Sea(o.get("id").getAsString(), o.get("texture").getAsString(), o.get("swim").getAsBoolean())).toList();
    }

    private static Map<String, Tint> tints() {
        Map<String, Tint> m = new java.util.LinkedHashMap<>();
        for (JsonElement e : JsonParser.parseString(text("texturas-base.json")).getAsJsonObject().getAsJsonArray("textures")) {
            JsonObject o = e.getAsJsonObject();
            var slots = o.getAsJsonArray("slots");
            String[] r = new String[slots.size()];
            double[] v = new double[r.length];
            for (int i = 0; i < r.length; i++) { r[i] = slots.get(i).getAsJsonObject().get("role").getAsString(); v[i] = slots.get(i).getAsJsonObject().get("mean").getAsDouble(); }
            String id = o.get("id").getAsString();
            m.put(id, new Tint(id, o.get("shape").getAsString(), o.get("kind").getAsString(), o.get("variants").getAsInt(), o.get("light").getAsInt(), r, v));
        }
        return m;
    }

    /** Sistemas sorteados mais perto de um ponto da galaxia, do mais perto ao mais longe. */
    public static List<Model.StarSystem> near(double[] ly, int sectors, int most) {
        double size = catalog().sector.num("size_ly");
        int x = (int) Math.floor(ly[0] / size), y = (int) Math.floor(ly[1] / size), z = (int) Math.floor(ly[2] / size);
        TreeMap<Double, Model.StarSystem> out = new TreeMap<>();
        for (int a = x - sectors; a <= x + sectors; a++) for (int b = y - sectors; b <= y + sectors; b++) for (int c = z - sectors; c <= z + sectors; c++)
            for (int i = 0, n = generator().systemCount(a, b, c); i < n; i++) {
                Model.StarSystem s = generator().system(a, b, c, i);
                double[] p = s.positionLy();
                out.put(Math.sqrt((p[0] - ly[0]) * (p[0] - ly[0]) + (p[1] - ly[1]) * (p[1] - ly[1]) + (p[2] - ly[2]) * (p[2] - ly[2])), s);
            }
        return new ArrayList<>(out.values()).subList(0, Math.min(most, out.size()));
    }

    /** Sistema sorteado pelo id, ou null se ele nao existir neste universo. */
    public static Model.StarSystem find(String id) {
        try {
            var b = dev.spacecraft.universe.BodyId.parse(id);
            return b.planet() != 0 || b.belt() != 0 || b.system() < 0 || b.system() >= generator().systemCount(b.x(), b.y(), b.z()) ? null : generator().system(b.x(), b.y(), b.z(), b.system());
        } catch (IllegalArgumentException e) { return null; }
    }

    static StarSystem build(String id, int slot, Vector3d center) {
        String[] p = id.split("/"), q = p[1].split("_");
        Model.StarSystem m = generator().system(Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(p[2]));
        StarSystem s = new StarSystem(slot, id, center);
        s.name = m.name();
        s.positionLy = m.positionLy().clone();
        s.model = m;
        star(s, m.star(), id + "/s", m.name(), 0);
        if (m.companion() != null) star(s, m.companion(), id + "/s2", m.name() + " B", m.companionDistanceU());
        for (Model.Planet x : m.planets()) {
            Body b = body(s, x, s.star());
            for (Model.Planet y : x.moons()) body(s, y, b);
        }
        return s;
    }

    private static void star(StarSystem s, Model.Star t, String id, String name, double away) {
        int c = t.type().color();
        boolean hole = t.type().id().equals("black_hole");
        Vector3d p = new Vector3d(s.center).add(away, 0, 0);
        Body b = new Body(id, hole ? Body.Kind.BLACK_HOLE : Body.Kind.STAR, s, null, p, t.radiusU(), null, -1, seed ^ id.hashCode() * 31L, new int[] {Universe.shade(c, 0.62), c, Universe.shade(c, 1.5)}, 0, 0);
        b.name = name;
        s.bodies.add(b);
    }

    private static Body body(StarSystem s, Model.Planet m, Body parent) {
        double a = Math.toRadians(m.phaseDeg()), o = m.orbitU();
        Vector3d p = new Vector3d(parent.pos.x + o * Math.cos(a), parent.pos.y + o * 0.02 * Math.sin(a * 2.3), parent.pos.z - o * Math.sin(a));
        if (parent == s.star()) p.x = s.center.x + o * Math.cos(a);
        boolean giant = m.giant() != null;
        int[] pal = giant ? new int[] {Universe.shade(m.bandColor(), 0.75), m.bandColor(), m.giantColor(), Universe.shade(m.giantColor(), 1.18)} : new int[] {0x808080};
        Body b = new Body(m.id(), giant ? Body.Kind.GAS_GIANT : m.moon() ? Body.Kind.MOON : Body.Kind.PLANET, s, parent, p, m.radiusU(), giant ? null : WorldDef.of(m.id(), sheet(m)),
                Universe.cell(s.index, s.bodies.size()), seed ^ m.id().hashCode() * 0x9E3779B97F4A7C15L, pal, m.ring() == null ? 0 : m.ring().innerU() / m.radiusU(), m.ring() == null ? 0 : m.ring().outerU() / m.radiusU());
        b.name = m.name();
        b.planet = m;
        s.bodies.add(b);
        return b;
    }

    /** Poe a ficha sorteada no formato das fichas escritas a mao. */
    private static JsonObject sheet(Model.Planet m) {
        JsonObject w = new Gson().toJsonTree(Export.world(m, catalog())).getAsJsonObject(), tints = w.getAsJsonObject("tints");
        JsonObject o = w.deepCopy();
        o.add("name", obj("pt", m.name(), "en", m.name()));
        o.addProperty("theme_id", w.get("theme").getAsString());
        o.addProperty("day_ticks", m.dayTicks() <= 0 ? 24000 : m.dayTicks());
        o.addProperty("locked", m.locked());
        JsonObject air = new JsonObject();
        air.addProperty("type", w.get("atmosphere").getAsString());
        air.addProperty("pressure", w.get("pressure").getAsDouble());
        air.addProperty("breathable", w.get("breathable").getAsBoolean());
        air.addProperty("wind", w.get("wind").getAsDouble());
        o.add("atmosphere", air);
        JsonObject heat = new JsonObject();
        heat.add("day", w.getAsJsonArray("temperature_day_night").get(0));
        heat.add("night", w.getAsJsonArray("temperature_day_night").get(1));
        o.add("temperature", heat);
        double thick = m.surface().pressure();
        JsonObject sky = w.getAsJsonObject("sky").deepCopy();
        sky.add("top", thick < 0.03 ? JsonParser.parseString("\"#05060A\"") : sky.get("zenith"));
        if (thick < 0.03) sky.addProperty("horizon", "#0A0B10");
        String near = sky.get("sunset").getAsString();
        JsonArray set = new JsonArray();
        set.add(near);
        set.add(sky.get("horizon").getAsString());
        sky.add("sunset", set);
        sky.addProperty("stars_by_day", thick < 0.03);
        sky.addProperty("fog_end_chunks", thick < 0.03 ? 40 : Math.max(10, 32 - thick * 3));
        o.add("sky", sky);
        JsonObject t = o.getAsJsonObject("terrain");
        t.add("base_y", t.get("base"));
        JsonArray pal = new JsonArray();
        for (String r : new String[] {"rock", "under", "ground", "plant", "accent"}) if (tints.has(r)) pal.add(tints.get(r).getAsString());
        o.add("palette", pal);
        // todos os blocos que o tema usa, mais os que as pecas do relevo podem pedir; a cor ja sai pintada
        JsonArray blocks = new JsonArray();
        for (Tint x : TINTS.values()) {
            if (x.shape.equals("overlay") || x.shape.equals("fluid")) continue;
            blocks.add(block(x.id, x, tints));
        }
        if (t.has("sea_block") && !t.get("sea_block").isJsonNull()) {
            String sea = t.get("sea_block").getAsString();
            blocks.add(block(sea.substring(sea.indexOf(':') + 1), TINTS.get("gen_fluid_still"), tints));
        }
        o.add("blocks", blocks);
        String theme = w.get("theme").getAsString();
        JsonArray biomes = new JsonArray();
        for (JsonElement e : w.getAsJsonArray("biomes")) {
            JsonObject b = e.getAsJsonObject().deepCopy();
            b.addProperty("id", "gen_" + theme);
            b.addProperty("zone", e.getAsJsonObject().get("id").getAsString());
            b.addProperty("surface", bare(b.get("surface").getAsString()));
            b.addProperty("under", bare(b.get("under").getAsString()));
            biomes.add(b);
        }
        o.add("biomes", biomes);
        JsonArray ores = new JsonArray();
        String[] hosts = biomes.asList().stream().map(b -> b.getAsJsonObject().get("under").getAsString()).distinct().toArray(String[]::new);
        for (JsonElement e : w.getAsJsonArray("ores")) {
            JsonObject r = e.getAsJsonObject();
            JsonObject n = new JsonObject();
            JsonArray y = new JsonArray();
            y.add((int) r.get("min_y").getAsDouble());
            y.add((int) r.get("max_y").getAsDouble());
            n.addProperty("block", bare(r.get("block").getAsString()));
            n.add("drops", r.get("drops"));
            n.addProperty("host", hosts[0]);
            n.add("y", y);
            n.add("vein", r.get("size"));
            n.add("per_chunk", r.get("per_chunk"));
            ores.add(n);
        }
        o.add("ores", ores);
        return o;
    }

    private static JsonObject block(String id, Tint x, JsonObject tints) {
        JsonObject b = new JsonObject();
        b.addProperty("id", id);
        JsonArray c = new JsonArray();
        String role = tints.has(x.roles[x.shape.equals("top_side") ? 1 : 0]) ? x.roles[x.shape.equals("top_side") ? 1 : 0] : "ground";
        c.add(String.format("#%06X", Universe.shade(WorldDef.hex(tints.get(role).getAsString()), x.mean[0])));
        b.add("colors", c);
        return b;
    }

    /** Cor de um papel (ground, plant...) neste mundo; -1 se ele nao for sorteado. */
    public static int color(Body b, String role) {
        if (b == null || b.def == null || !b.def.json.has("tints")) return -1;
        JsonObject t = b.def.json.getAsJsonObject("tints");
        return t.has(role) ? WorldDef.hex(t.get(role).getAsString()) : -1;
    }

    private static String bare(String id) { return id.substring(id.indexOf(':') + 1); }

    private static JsonObject obj(String a, String x, String b, String y) {
        JsonObject o = new JsonObject();
        o.addProperty(a, x);
        o.addProperty(b, y);
        return o;
    }
}
