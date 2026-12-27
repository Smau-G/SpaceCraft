package dev.spacecraft.universe;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Tudo que vem dos arquivos JSON, já em tipos. Nenhum número de design fica escrito no código. */
public final class Catalog {
    public record Weighted(String id, double weight) {}
    public record StarType(String id, String name, String spectral, double weight, Range light, Range kelvin, int color,
                           Range radius, int radiation, Range planets, int danger, int accessTier, boolean canBeBinary) {}
    public record SizeClass(String id, String name, Range gravity, Range radius, Range moons, double hot, double mild,
                            double cold, double ringChance) {}
    public record BeltType(String id, String name, double weight, String fuel, List<String> ores) {}
    public record Atmosphere(String id, String name, boolean breathable, Range pressure, Range wind, Range temperature,
                             double weight, String sound) {}
    public record Fluid(String id, String name, Range temperature, double minPressure, String texture, boolean swim) {}
    public record Hazard(String id, String name, int severity, double chance, List<String> when) {}
    public record ColorRule(List<Range> hue, String from, Range shift, Range s, Range v, boolean relative) {}
    public record Biome(String id, String name, double share, String surface, String under) {}
    public record Terrain(String style, String shaper, Range base, Range amplitude, Range frequency, Range roughness, Range craters) {}
    public record Sea(List<Fluid> fluids, Range level, Range coverage) {}
    public record Niche(String niche, List<String> bodies, String where, double chance) {}
    public record Theme(String id, String namePt, String nameEn, String sentence, String wow, double weight, List<String> bodies,
                        List<String> requires, Range temperature, Range gravity, List<Atmosphere> atmospheres, Terrain terrain,
                        Sea sea, List<Biome> biomes, List<String> textures, Map<String, ColorRule> palette, List<Hazard> hazards,
                        List<String> structures, List<Niche> niches) {}
    public record GiantType(String id, String name, boolean ice, Range temperature, double weight, ColorRule horizon, ColorRule bands) {}
    public record Slot(String role, double mean) {}
    public record Contrast(double sky, double plant, double fluid, double accent, double vacuumGroundMinV, double starTint) {}
    public record Body(String id, String name, Range width, Range height, Range gravity, List<String> media, List<String> niches,
                       String headMount, List<String> backMounts, List<String> tags, List<String> skins, double hp, double damage, double speed) {}
    /** Cabeça ou dorso. */
    public record Part(String id, String name, List<String> mounts, List<String> tags, List<String> niches, double minPressure,
                       double maxGravity, String epithet) {}
    public record Pattern(String id, String name, List<String> skins) {}
    public record Move(String id, String name, List<String> needsAny, List<String> media, List<String> niches, double damageMul) {}
    public record NicheStats(String temper, Range group, double scale, double hp, double damage) {}
    public record Drop(String id, List<String> tags, Range count, double chance) {}
    public record Rare(String id, String namePt, double chance, List<String> place, Json conditions, int color, Range perWorld) {}
    public record Ore(String id, String drops, String overlay, int color, Range temperature, Range pressure, Range gravity,
                      double weight, Range perChunk, Range vein, Range y, boolean fuel) {}
    public record Meteor(String id, double weight, double perHour, double maxTemperature) {}
    public record Family(String id, List<String> onsets, List<String> vowels, List<String> codas, List<String> endings, Range syllables) {}

    /** Faixas que um mundo precisa cumprir. sea = precisa de mar em que se nade. */
    public record Limits(Map<String, Range> ranges, List<String> stars, boolean sea) {
        boolean fits(Conditions c) {
            return (!sea || c.sea()) && (stars.isEmpty() || stars.contains(c.star()))
                    && ranges.entrySet().stream().allMatch(e -> e.getValue().contains(c.value(e.getKey())));
        }
    }
    public record LifeRule(String id, String text, Limits when, Map<String, Double> fauna, Map<String, Double> flora) {}
    /** Planta, formação ou vaga de minério mágico. */
    public record Growth(String id, String name, Range height, double weight, Limits when, List<String> textures, String use) {}
    public record Twist(String id, String name, String text, double relief, double faunaScale, double floraScale, double floraDensity, double glow) {}
    public record NatureRules(Map<String, Map<String, Range>> gases, List<LifeRule> life, List<Growth> formations, Range formationCount,
                              List<Growth> flora, Range floraCount, List<Twist> twists, double twistChance, Map<String, List<Integer>> leaves,
                              double arcaneChance, List<Growth> arcane, Range richness) {}

    /** Uma peça ou jeito de povo, com o mundo em que cabe. */
    public record Trait(String id, String name, double weight, Range gravity, Range pressure, int danger, Range population) {}
    public record Visitor(String id, String name, double weight, Range temperature, Range pressure, boolean sea, List<String> stars) {}
    public record PeopleRules(double nativeChance, double visitorChance, double giantChance, String giantPeople, List<Visitor> visitors,
                              Map<String, List<Trait>> traits, List<String> greetings, List<String> wants, Range height,
                              double heightGravityPower, double maxHeight) {}

    public final PeopleRules people;
    public final NatureRules nature;
    public final EarthMatch.Rules earth;
    public final List<StarType> stars;
    public final List<SizeClass> sizes;
    public final List<BeltType> belts;
    public final Json orbits, sector, moons, climate, names, stats, meteorRules;
    public final String giantFuel;
    public final List<Theme> themes;
    public final List<GiantType> giants;
    public final List<Hazard> systemHazards;
    public final Contrast contrast;
    public final Map<String, List<Slot>> textures;
    public final List<Body> bodies;
    public final List<Part> heads, backs;
    public final List<Pattern> patterns;
    public final List<Move> attacks, behaviors;
    public final Map<String, NicheStats> niches;
    public final Map<String, Range> skinClimate;
    public final Map<String, Drop> skinDrops;
    public final List<Drop> tagDrops;
    public final List<String> sandTextures;
    public final double airMinPressure;
    public final List<Rare> rares;
    public final List<Ore> ores;
    public final List<Meteor> meteors;
    public final List<Family> families;

    /** source recebe o nome do arquivo ("temas.json") e devolve o texto dele. */
    public Catalog(Function<String, String> source) {
        Json star = read(source, "estrelas.json"), theme = read(source, "temas.json"), tex = read(source, "texturas-base.json");
        Json cr = read(source, "criaturas.json"), ra = read(source, "raros.json");

        orbits = star.get("orbits");
        sector = star.get("sector");
        moons = star.get("moons");
        climate = star.get("climate");
        names = star.get("names");
        giantFuel = star.str("giant_fuel");
        stars = map(star, "stars", j -> new StarType(j.str("id"), j.get("name").str("pt"), j.str("spectral"), j.num("weight"),
                j.range("light"), j.range("temperature_k"), Color.parse(j.str("color")), j.range("radius_u"), (int) j.num("radiation"),
                j.range("planets"), (int) j.num("danger"), (int) j.num("access_tier"), j.bool("can_be_binary")));
        sizes = map(star, "size_classes", j -> new SizeClass(j.str("id"), j.str("name"), j.range("gravity"), j.range("radius_u"),
                j.range("moons"), j.num("weight_hot"), j.num("weight_mild"), j.num("weight_cold"), j.num("ring_chance")));
        belts = map(star, "belts", j -> new BeltType(j.str("id"), j.str("name"), j.num("weight"), j.has("fuel") ? j.str("fuel") : null, j.strings("ores")));
        families = map(names, "families", j -> new Family(j.str("id"), j.strings("onsets"), j.strings("vowels"), j.strings("codas"),
                j.strings("endings"), j.range("syllables")));

        Map<String, List<Slot>> slots = new LinkedHashMap<>();
        for (Json j : tex.list("textures"))
            slots.put(j.str("id"), map(j, "slots", s -> new Slot(s.str("role"), s.num("mean"))));
        textures = slots;

        Map<String, Atmosphere> atmospheres = new LinkedHashMap<>();
        for (Json j : theme.list("atmospheres"))
            atmospheres.put(j.str("id"), new Atmosphere(j.str("id"), j.str("name"), j.bool("breathable"), j.range("pressure"),
                    j.range("wind"), j.range("temperature"), j.num("weight"), j.str("sound")));
        Map<String, Fluid> fluids = new LinkedHashMap<>();
        for (Json j : theme.list("fluids"))
            fluids.put(j.str("id"), new Fluid(j.str("id"), j.str("name"), j.range("temperature"), j.num("min_pressure"), j.str("texture"), j.bool("swim")));
        Json c = theme.get("contrast_rules");
        contrast = new Contrast(c.num("sky_ground"), c.num("plant_ground"), c.num("fluid_ground"), c.num("accent_ground"),
                c.num("vacuum_ground_min_v"), c.num("star_tint"));
        systemHazards = map(theme, "system_hazards", Catalog::hazard);
        giants = map(theme, "giants", j -> new GiantType(j.str("id"), j.str("name"), j.bool("ice"), j.range("temperature"), j.num("weight"),
                colorRule(j.get("horizon")), colorRule(j.get("bands"))));
        themes = map(theme, "themes", j -> theme(j, atmospheres, fluids));

        stats = cr.get("stats");
        airMinPressure = cr.get("media_rules").num("air_min_pressure");
        sandTextures = cr.get("media_rules").strings("sand_textures");
        bodies = map(cr, "bodies", j -> new Body(j.str("id"), j.get("name").str("pt"), j.range("width"), j.range("height"), j.range("gravity"),
                j.strings("media"), j.strings("niches"), j.str("head_mount"), j.strings("back_mounts"), j.strings("tags"), j.strings("skins"),
                j.num("hp"), j.num("damage"), j.num("speed")));
        heads = map(cr, "heads", Catalog::part);
        backs = map(cr, "backs", Catalog::part);
        patterns = map(cr, "patterns", j -> new Pattern(j.str("id"), j.str("name"), j.strings("skins")));
        attacks = map(cr, "attacks", j -> new Move(j.str("id"), j.str("name"), j.strings("needs_any"), j.strings("media"), List.of(), j.num("damage_mul")));
        behaviors = map(cr, "behaviors", j -> new Move(j.str("id"), j.str("name"), j.strings("needs_any"), List.of(), j.strings("niches"), 1));
        niches = new LinkedHashMap<>();
        cr.get("niches").map().forEach((k, j) -> niches.put(k, new NicheStats(j.str("temper"), j.range("group"), j.num("scale"), j.num("hp"), j.num("damage"))));
        skinClimate = new LinkedHashMap<>();
        cr.get("skin_climate").map().forEach((k, j) -> skinClimate.put(k, j.range()));
        skinDrops = new LinkedHashMap<>();
        for (Json j : cr.get("drops").list("by_skin"))
            skinDrops.put(j.str("skin"), new Drop(j.str("id"), List.of(), j.range("count"), j.num("chance")));
        tagDrops = map(cr.get("drops"), "by_tag", j -> new Drop(j.str("id"), j.strings("from_tags"), j.range("count"), j.num("chance")));

        rares = map(ra, "rares", j -> new Rare(j.str("id"), j.get("name").str("pt"), j.num("chance"), j.strings("place"), j.get("conditions"),
                Color.parse(j.str("color")), j.range("per_world")));
        ores = map(ra, "common_ores", j -> new Ore(j.str("id"), j.str("drops"), j.str("overlay"), Color.parse(j.str("color")), j.range("temperature"),
                j.range("pressure"), j.range("gravity"), j.num("weight"), j.range("per_chunk"), j.range("vein"), j.range("y"), j.bool("fuel")));
        meteorRules = ra.get("meteors");
        meteors = map(meteorRules, "types", j -> new Meteor(j.str("id"), j.num("weight"), j.num("per_hour"),
                j.has("max_temperature") ? j.num("max_temperature") : Double.POSITIVE_INFINITY));
        people = people(read(source, "povos.json").get("generated"));
        Json conditions = read(source, "condicoes.json");
        nature = nature(conditions);
        earth = earth(conditions.get("earth_match"));
        check();
    }

    private static NatureRules nature(Json j) {
        Map<String, Map<String, Range>> gases = new LinkedHashMap<>();
        j.get("gases").map().forEach((air, mix) -> {
            Map<String, Range> parts = new LinkedHashMap<>();
            mix.map().forEach((gas, r) -> parts.put(gas, r.range()));
            gases.put(air, parts);
        });
        Map<String, List<Integer>> leaves = new LinkedHashMap<>();
        j.get("leaf_by_star").map().forEach((star, c) -> leaves.put(star, c.strings().stream().map(Color::parse).toList()));
        return new NatureRules(gases,
                map(j, "life_rules", r -> new LifeRule(r.str("id"), r.str("life"), limits(r.get("when")), numbers(r.get("fauna")), numbers(r.get("flora")))),
                map(j, "formations", Catalog::growth), j.range("formation_count"), map(j, "flora", Catalog::growth), j.range("flora_count"),
                map(j, "twists", t -> new Twist(t.str("id"), t.str("name"), t.str("life"), t.num("relief"), t.num("fauna_scale"), t.num("flora_scale"),
                        t.num("flora_density"), t.num("glow"))),
                j.num("twist_chance"), leaves, j.num("arcane_chance"), map(j, "arcane_wild", Catalog::growth), j.range("trace_richness"));
    }

    private static EarthMatch.Rules earth(Json j) {
        Map<String, EarthMatch.Measure> measures = new LinkedHashMap<>();
        j.get("measures").map().forEach((k, v) -> measures.put(k, new EarthMatch.Measure(v.list().get(0).num(), v.list().get(1).num())));
        return new EarthMatch.Rules(measures, j.num("candidate_chance"), j.range("closeness"), j.range("candidate_base_c"), j.strings("guaranteed_ores"));
    }

    private static Growth growth(Json j) {
        return new Growth(j.str("id"), j.has("name") ? j.str("name") : j.str("id"), j.has("height") ? j.range("height") : new Range(0, 0), j.num("weight"), limits(j),
                j.has("textures") ? j.strings("textures") : List.of(), j.has("use") ? j.str("use") : "");
    }

    private static Limits limits(Json j) {
        Map<String, Range> ranges = new LinkedHashMap<>();
        for (String k : List.of("gravity", "pressure", "temperature", "day", "night", "swing", "o2", "radiation", "wind"))
            if (j.has(k)) ranges.put(k, j.range(k));
        return new Limits(ranges, j.has("star") ? j.strings("star") : List.of(), j.has("sea") && j.bool("sea"));
    }

    private static Map<String, Double> numbers(Json j) {
        Map<String, Double> out = new LinkedHashMap<>();
        j.map().forEach((k, v) -> out.put(k, v.num()));
        return out;
    }

    private static PeopleRules people(Json j) {
        Range any = new Range(0, 1000);
        Map<String, List<Trait>> traits = new LinkedHashMap<>();
        for (String kind : List.of("body", "head", "limbs", "clothes", "technology", "mood", "settlement"))
            traits.put(kind, map(j, kind, t -> new Trait(t.str("id"), t.str("name"), t.num("weight"), t.has("gravity") ? t.range("gravity") : any,
                    t.has("pressure") ? t.range("pressure") : any, t.has("danger") ? (int) t.num("danger") : 0, t.has("population") ? t.range("population") : any)));
        return new PeopleRules(j.num("native_chance"), j.num("visitor_chance"), j.num("giant_chance"), j.str("giant_people"),
                map(j, "visitors", v -> new Visitor(v.str("id"), v.str("name"), v.num("weight"), v.range("temperature"), v.range("pressure"),
                        v.has("sea") && v.bool("sea"), v.has("stars") ? v.strings("stars") : List.of())),
                traits, j.strings("greeting"), j.strings("wants"), j.range("height"), j.num("height_gravity_power"), j.num("max_height"));
    }

    private void check() {
        for (LifeRule r : nature.life()) {
            for (String b : r.fauna().keySet()) if (bodies.stream().noneMatch(x -> x.id().equals(b))) throw new IllegalArgumentException(r.id() + ": corpo " + b);
            for (String p : r.flora().keySet()) if (nature.flora().stream().noneMatch(x -> x.id().equals(p))) throw new IllegalArgumentException(r.id() + ": planta " + p);
        }
        for (Growth p : nature.flora()) for (String t : p.textures()) if (!textures.containsKey(t)) throw new IllegalArgumentException(p.id() + ": textura " + t);
        for (StarType s : stars) if (!nature.leaves().containsKey(s.id())) throw new IllegalArgumentException("Sem cor de folha: " + s.id());
        for (Theme t : themes) for (Atmosphere a : t.atmospheres()) if (!nature.gases().containsKey(a.id())) throw new IllegalArgumentException("Sem gases: " + a.id());
        for (String id : earth.guaranteedOres()) if (ores.stream().noneMatch(o -> o.id().equals(id))) throw new IllegalArgumentException("earth_match: minério " + id);
        for (Theme t : themes) {
            for (String id : t.textures()) if (!textures.containsKey(id)) throw new IllegalArgumentException(t.id() + ": textura sem cadastro " + id);
            for (Biome b : t.biomes())
                if (!textures.containsKey(b.surface()) || !textures.containsKey(b.under())) throw new IllegalArgumentException(b.id() + ": textura sem cadastro");
            for (Niche n : t.niches()) for (String id : n.bodies()) {
                Body body = bodies.stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException(t.id() + ": corpo sem cadastro " + id));
                if (!body.niches().contains(n.niche())) throw new IllegalArgumentException(t.id() + ": " + id + " não serve de " + n.niche());
            }
        }
    }

    private static Json read(Function<String, String> source, String file) {
        return Json.parse(source.apply(file), file);
    }

    private static <T> List<T> map(Json parent, String key, Function<Json, T> f) {
        return parent.list(key).stream().map(f).toList();
    }

    private static Hazard hazard(Json j) {
        return new Hazard(j.str("id"), j.str("name"), (int) j.num("severity"), j.num("chance"), j.has("when") ? j.strings("when") : List.of());
    }

    private static ColorRule colorRule(Json j) {
        boolean relative = j.has("s_mul");
        return new ColorRule(j.has("hue") ? map(j, "hue", Json::range) : List.of(), j.has("from") ? j.str("from") : null,
                j.has("shift") ? j.range("shift") : new Range(0, 0), j.range(relative ? "s_mul" : "s"), j.range(relative ? "v_mul" : "v"), relative);
    }

    private static Part part(Json j) {
        return new Part(j.str("id"), j.str("name"), j.strings("mounts"), j.strings("tags"), j.has("niches") ? j.strings("niches") : List.of(),
                j.has("min_pressure") ? j.num("min_pressure") : 0, j.has("max_gravity") ? j.num("max_gravity") : 9, j.has("epithet") ? j.str("epithet") : null);
    }

    private static Theme theme(Json j, Map<String, Atmosphere> atmospheres, Map<String, Fluid> fluids) {
        Json t = j.get("terrain");
        Map<String, ColorRule> palette = new LinkedHashMap<>();
        j.get("palette").map().forEach((k, v) -> palette.put(k, colorRule(v)));
        Sea sea = null;
        if (j.has("sea")) {
            Json s = j.get("sea");
            sea = new Sea(s.strings("fluids").stream().map(id -> need(fluids, id)).toList(), s.range("level_offset"), s.range("coverage"));
        }
        return new Theme(j.str("id"), j.get("name").str("pt"), j.get("name").str("en"), j.str("theme"), j.str("wow"), j.num("weight"),
                j.strings("bodies"), j.strings("requires"), j.range("temperature"), j.range("gravity"),
                j.strings("atmospheres").stream().map(id -> need(atmospheres, id)).toList(),
                new Terrain(t.str("style"), t.str("shaper"), t.range("base_y"), t.range("amplitude"), t.range("frequency"), t.range("roughness"), t.range("craters")),
                sea, map(j, "biomes", b -> new Biome(b.str("id"), b.str("name"), b.num("share"), b.str("surface"), b.str("under"))),
                j.strings("textures"), palette, map(j, "hazards", Catalog::hazard), j.list("structures").stream().map(s -> s.str("id")).toList(),
                map(j, "creatures", n -> new Niche(n.str("niche"), n.strings("chassis"), n.str("where"), n.num("chance"))));
    }

    private static <T> T need(Map<String, T> map, String id) {
        T v = map.get(id);
        if (v == null) throw new IllegalArgumentException("Id sem cadastro: " + id);
        return v;
    }
}
