package dev.spacecraft.universe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Transforma o resultado em mapas prontos para JSON. O mundo sai com os mesmos campos de
 * spacecraft/worlds/<id>.json (ver LEIA-ME-convencoes.md) e mais os campos do gerador.
 */
public final class Export {
    private Export() {}

    public static Map<String, Object> system(Model.StarSystem s, Catalog c) {
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("id", s.id());
        o.put("name", s.name());
        o.put("sector", List.of(s.x(), s.y(), s.z()));
        o.put("position_ly", List.of(r(s.positionLy()[0]), r(s.positionLy()[1]), r(s.positionLy()[2])));
        o.put("haven", s.haven());
        o.put("star", star(s.star()));
        if (s.companion() != null) {
            o.put("companion", star(s.companion()));
            o.put("companion_distance_u", r(s.companionDistanceU()));
        }
        o.put("wormhole", s.wormhole() == null ? null : map("to", s.wormhole().other(), "orbit_u", r(s.wormhole().orbitU()),
                "phase_deg", r(s.wormhole().phaseDeg()), "radius_u", s.wormhole().radiusU()));
        o.put("fuel", s.fuelSources(c.giantFuel));
        o.put("rares", s.rares().stream().map(x -> map("id", x.rare().id(), "host", x.hostId(), "amount", x.amount())).toList());
        o.put("belts", s.belts().stream().map(b -> map("id", b.id(), "name", b.name(), "type", b.type().id(), "orbit_u", r(b.orbitU()),
                "half_width_u", r(b.halfWidthU()), "ores", b.type().ores())).toList());
        o.put("planets", s.planets().stream().map(p -> planet(p, c)).toList());
        return o;
    }

    private static Map<String, Object> star(Model.Star s) {
        return map("type", s.type().id(), "light", r(s.light()), "radius_u", r(s.radiusU()), "color", Color.hex(s.type().color()), "temperature_k", r(s.kelvin()));
    }

    private static Map<String, Object> planet(Model.Planet p, Catalog c) {
        Map<String, Object> o = map("id", p.id(), "name", p.name(), "kind", p.moon() ? "moon" : p.size().id(), "orbit_u", r(p.orbitU()),
                "radius_u", r(p.radiusU()), "phase_deg", r(p.phaseDeg()), "tilt_deg", r(p.tiltDeg()), "tidally_locked", p.locked());
        o.put("parking_u", r(parking(p)));
        if (p.ring() != null) o.put("ring_u", List.of(r(p.ring().innerU()), r(p.ring().outerU())));
        if (p.giant() != null) o.put("giant", map("type", p.giant().id(), "color", Color.hex(p.giantColor()), "bands", Color.hex(p.bandColor()), "gravity", r(p.gravity())));
        if (p.surface() != null) o.put("world", world(p, c));
        if (!p.moons().isEmpty()) o.put("moons", p.moons().stream().map(m -> planet(m, c)).toList());
        return o;
    }

    public static Map<String, Object> world(Model.Planet p, Catalog c) {
        Model.Surface s = p.surface();
        Map<String, Integer> pal = s.palette();
        Catalog.Theme t = s.theme();
        Catalog.Biome main = t.biomes().get(0);
        int under = pal.get("under"), ground = pal.get("ground");
        Map<String, Object> o = map("id", p.id(), "name", map("pt_br", p.name(), "en_us", p.name()), "theme", t.id(), "theme_name", t.namePt(),
                "gravity", r(p.gravity()), "pressure", r3(s.pressure()), "breathable", s.atmosphere().breathable(), "atmosphere", s.atmosphere().id(),
                "wind", r(s.wind()), "temperature", r(p.temperature()), "temperature_day_night", List.of(r(s.day()), r(s.night())),
                "day_length", p.dayTicks(), "radiation", s.radiation(), "danger", s.danger(), "access_tier", s.accessTier());
        Map<String, Object> terrain = map("style", t.terrain().style(), "shaper", t.terrain().shaper(), "base", Math.rint(s.terrain().baseY()),
                "amplitude", Math.rint(s.terrain().amplitude()), "frequency", Math.rint(s.terrain().frequency() * 1e5) / 1e5, "roughness", r(s.terrain().roughness()),
                "craters", r(s.terrain().craters()));
        terrain.put("sea_level", s.sea() == null ? null : s.sea().levelY());
        terrain.put("sea_block", s.sea() == null ? null : "spacecraft:gen_sea_" + s.sea().fluid().id());
        if (s.sea() != null) terrain.put("sea_coverage", r(s.sea().coverage()));
        o.put("terrain", terrain);
        o.put("blocks", map("surface", block(main.surface()), "subsurface", block(main.under()), "deep", block("gen_deep_rock"),
                "accent", block(t.biomes().get(t.biomes().size() - 1).surface())));
        o.put("biomes", t.biomes().stream().map(b -> map("id", b.id(), "share", b.share(), "surface", block(b.surface()), "under", block(b.under()))).toList());
        Map<String, Object> tints = new LinkedHashMap<>();
        pal.forEach((k, v) -> tints.put(k, Color.hex(v)));
        o.put("tints", tints);
        boolean air = s.pressure() >= 0.03;
        Map<String, Object> sky = map("zenith", Color.hex(pal.get("sky_top")), "horizon", Color.hex(pal.get("horizon")),
                "sunset", Color.hex(air ? Color.mix(pal.get("horizon"), pal.get("glow"), 0.6) : pal.get("horizon")), "fog", Color.hex(pal.get("horizon")));
        sky.put("clouds", s.pressure() >= 0.5 ? Color.hex(Color.mix(pal.get("horizon"), 0xFFFFFF, 0.5)) : null);
        o.put("sky", sky);
        o.put("space_colors", map("low", Color.hex(s.sea() == null ? pal.get("rock") : pal.get("fluid")), "mid", Color.hex(ground),
                "high", Color.hex(Color.mix(under, 0xFFFFFF, 0.35)), "pole", Color.hex(p.temperature() < 40 ? Color.mix(ground, 0xFFFFFF, 0.75) : pal.get("rock"))));
        o.put("ores", s.ores().stream().map(x -> map("block", "spacecraft:" + x.id(), "drops", x.drops(), "min_y", x.y().min(), "max_y", x.y().max(),
                "size", Math.rint(x.vein().lerp(0.5)), "per_chunk", Math.max(1, Math.rint(x.perChunk().lerp(0.5) * s.richness().get(x.id()))), "richness", r(s.richness().get(x.id())))).toList());
        nature(o, s, c);
        o.put("earth_match", map("percent", r(p.earth().percent()), "cousin", p.cousin(), "off", p.earth().off()));
        o.put("mobs", s.creatures().stream().map(Export::creature).toList());
        o.put("hazards", s.hazards().stream().map(Catalog.Hazard::id).toList());
        double hot = Math.max(s.day(), s.night());
        if (hot >= 50) o.put("heat_haze", map("strength", r(Math.min(1, (hot - 50) / 400 + 0.2)), "when", s.night() >= 50 ? "sempre" : "de dia"));
        o.put("structures", t.structures());
        o.put("people", s.people() == null ? null : people(s.people()));
        Map<String, Object> meteors = new LinkedHashMap<>();
        s.meteorsPerHour().forEach((k, v) -> meteors.put(k, r3(v)));
        o.put("meteors_per_hour", meteors);
        return o;
    }

    /** Órbita de espera da nave habitável, medida do centro: acima do chão e do anel, abaixo da primeira lua. */
    public static double parking(Model.Planet p) {
        double edge = p.ring() == null ? p.radiusU() : p.ring().outerU();
        double wanted = Math.max(p.radiusU() * 1.3, edge + 60);
        if (p.moons().isEmpty()) return wanted;
        Model.Planet first = p.moons().get(0);
        return Math.min(wanted, (edge + first.orbitU() - first.radiusU()) / 2);
    }

    private static Map<String, Object> people(Model.People p) {
        Map<String, Object> o = map("id", p.id(), "name", p.name(), "settlement", p.settlement(), "population", p.population(), "x", r3(p.x()), "z", r3(p.z()));
        Model.Folk f = p.folk();
        if (f != null) o.putAll(map("body", f.body(), "head", f.head(), "limbs", f.limbs(), "skin", f.skin(), "pattern", f.pattern(), "clothes", f.clothes(),
                "technology", f.technology(), "mood", f.mood().id(), "danger", f.mood().danger(), "greeting", f.greeting(), "height", r(f.height()),
                "voice", r(f.voice()), "wants", f.wants(), "offers", f.offers()));
        return o;
    }

    private static void nature(Map<String, Object> o, Model.Surface s, Catalog c) {
        Model.Nature n = s.nature();
        Map<String, Object> gases = new LinkedHashMap<>();
        n.gases().forEach((k, v) -> gases.put(k, r(v)));
        List<Integer> leaf = c.nature.leaves().get(n.conditions().star());
        o.put("conditions", map("gases", gases, "magnetic_field", r(n.magneticField()), "sea", n.conditions().sea(), "life", n.life().stream().map(Catalog.LifeRule::id).toList()));
        o.put("twist", map("id", n.twist().id(), "flora_density", n.twist().floraDensity(), "glow", n.twist().glow()));
        o.put("formations", n.formations().stream().map(g -> map("id", g.kind().id(), "height", List.of(r(g.minHeight()), r(g.maxHeight())))).toList());
        o.put("flora", n.flora().stream().map(g -> map("id", g.kind().id(), "height", List.of(r(g.minHeight()), r(g.maxHeight())),
                "blocks", g.kind().textures().stream().map(Export::block).toList())).toList());
        o.put("leaf_tints", leaf.stream().map(Color::hex).toList());
        o.put("magic_slot", n.arcane());
    }

    private static Map<String, Object> creature(Model.Creature m) {
        return map("entity", "spacecraft:gen_" + m.body().id(), "name", m.name(), "niche", m.niche(), "medium", m.medium(), "head", m.head().id(),
                "back", m.back().id(), "skin", m.skin(), "pattern", m.pattern().id(), "main_tint", m.mainRole(), "size", List.of(r(m.width()), r(m.height())),
                "hp", m.hp(), "damage", m.damage(), "attack", m.attack() == null ? "none" : m.attack().id(), "speed", r3(m.speed()), "behavior", m.behavior().id(),
                "weight", m.niche().equals("giant") ? 1 : 10, "min", m.groupMin(), "max", m.groupMax(), "drops", m.drops().stream().map(Catalog.Drop::id).toList());
    }

    private static String block(String texture) {
        return "spacecraft:" + texture;
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], pairs[i + 1]);
        return m;
    }

    private static double r(double v) {
        return Math.rint(v * 100) / 100;
    }

    private static double r3(double v) {
        return Math.rint(v * 1000) / 1000;
    }

    /** Resumo de uma linha para comparar dois universos no teste. */
    static String fingerprint(Model.StarSystem s, Catalog c) {
        List<Object> all = new ArrayList<>();
        all.add(system(s, c));
        for (Model.Planet p : s.planets()) all.add(p.orbitU() + "/" + p.gravity() + "/" + p.temperature());
        return Json.write(all, 0);
    }
}
