package dev.spacecraft.universe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Dá tema, ar, relevo, cor, perigo, minério e bicho a um mundo em que dá para pousar. */
final class SurfaceMaker {
    /** O que já se sabe do mundo antes de escolher o tema. twin = medidas perto das da Terra, ou null. */
    record Site(boolean moon, boolean locked, boolean hasMoon, double gravity, double temperature,
                Catalog.StarType star, boolean binary, boolean belt, boolean gentle, EarthMatch.Twin twin) {}

    static final double COLDEST = -262;
    private static final int WORLD_TOP = 310;

    private final Catalog catalog;
    private final PaletteMaker palettes;
    private final CreatureMaker creatures;
    private final PeopleMaker peoples;
    private final NatureMaker nature;

    SurfaceMaker(Catalog catalog) {
        this.catalog = catalog;
        this.palettes = new PaletteMaker(catalog);
        this.creatures = new CreatureMaker(catalog);
        this.peoples = new PeopleMaker(catalog);
        this.nature = new NatureMaker(catalog);
    }

    List<Catalog.Theme> candidates(Site site) {
        return catalog.themes.stream().filter(t -> t.temperature().contains(site.temperature()) && t.gravity().contains(site.gravity())
                && t.bodies().contains(site.moon() ? "moon" : "planet")
                && t.requires().contains("earthlike") == (site.twin() != null)
                && (!t.requires().contains("locked") || site.locked()) && (!t.requires().contains("has_moon") || site.hasMoon())
                && !airs(t, site.temperature()).isEmpty()).toList();
    }

    /** Ares possíveis no tema com esta temperatura. Tema com mar exige ar que deixe algum fluido líquido. */
    private static List<Catalog.Atmosphere> airs(Catalog.Theme t, double temperature) {
        return t.atmospheres().stream().filter(a -> a.temperature().contains(temperature)
                && (t.sea() == null || !fluids(t, temperature, a.pressure().min()).isEmpty())).toList();
    }

    private static List<Catalog.Fluid> fluids(Catalog.Theme t, double temperature, double pressure) {
        return t.sea().fluids().stream().filter(f -> f.temperature().contains(temperature) && pressure >= f.minPressure()).toList();
    }

    Model.Surface make(Seed seed, String worldId, Site site, List<String> themesInSystem) {
        List<Catalog.Theme> options = candidates(site);
        List<Catalog.Theme> fresh = options.stream().filter(t -> !themesInSystem.contains(t.id())).toList();
        Catalog.Theme theme = Pick.weighted(seed.with("theme"), fresh.isEmpty() ? options : fresh, Catalog.Theme::id, Catalog.Theme::weight);
        if (theme == null) throw new IllegalStateException("Nenhum tema serve para " + site);

        Seed s = seed.with(theme.id());
        double g = site.gravity(), mean = site.temperature();
        Catalog.Atmosphere air = Pick.weighted(s.with("air"), airs(theme, mean), Catalog.Atmosphere::id, Catalog.Atmosphere::weight);
        EarthMatch.Twin twin = site.twin();
        double pressure = twin != null ? twin.pressure() : s.in("pressure", air.pressure());
        // Sem ar o calor não fica: o dia ferve e a noite congela. No refúgio (gentle) a diferença é contida.
        double swing = (pressure < 0.03 ? 125 : pressure < 0.6 ? 45 : pressure < 2 ? 14 : 3) * (0.6 + 0.8 * s.unit("swing"));
        if (site.gentle()) swing = Math.min(swing, 80);
        if (twin != null) swing = twin.swing() / 2;
        double day = mean + swing, night = Math.max(mean - swing, COLDEST);

        Catalog.Twist twist = nature.twist(s.with("twist"));
        Catalog.Terrain t = theme.terrain();
        double base = s.in("base", t.base());
        double lightness = 1 - (g - theme.gravity().min()) / (theme.gravity().max() - theme.gravity().min()); // leve = relevo mais alto
        double amplitude = Math.min(WORLD_TOP - base, twist.relief() * t.amplitude().lerp(0.5 * s.unit("amplitude") + 0.5 * lightness));
        Model.Terrain terrain = new Model.Terrain(base, amplitude, s.in("frequency", t.frequency()), s.in("roughness", t.roughness()),
                s.in("craters", t.craters()) * (pressure > 2 ? 0.4 : 1));

        Model.Sea sea = null;
        if (theme.sea() != null) {
            Catalog.Fluid fluid = Pick.any(s.with("fluid"), fluids(theme, mean, pressure), Catalog.Fluid::id);
            sea = new Model.Sea(fluid, (int) StrictMath.floor(base + s.in("sea_level", theme.sea().level())), twin != null ? twin.water() : s.in("coverage", theme.sea().coverage()));
        }

        List<Catalog.Hazard> hazards = hazards(s.with("hazards"), theme, site);
        int radiation = Math.max(0, Math.min(3, site.star().radiation() + (pressure < 0.03 ? 1 : 0) - (pressure >= 0.5 ? 1 : 0) - (pressure >= 5 ? 1 : 0)));
        int danger = danger(site, hazards, pressure, radiation, day, night);

        boolean loose = theme.biomes().stream().anyMatch(b -> catalog.sandTextures.contains(b.surface()));
        boolean swim = sea != null && sea.fluid().swim();
        double wind = s.in("wind", air.wind());
        Map<String, Double> gases = nature.gases(s.with("gases"), air.id(), twin == null ? -1 : twin.o2());
        Conditions conditions = new Conditions(g, pressure, mean, day, night, gases.getOrDefault("O2", 0.0), radiation, wind, site.star().id(), swim);
        List<Catalog.LifeRule> life = nature.life(conditions);
        CreatureMaker.Habitat habitat = new CreatureMaker.Habitat(g, pressure, mean, swim, loose, danger, conditions.o2(), life, twist.faunaScale());
        Map<String, Integer> palette = palettes.make(s.with("palette"), theme, pressure, site.star().color(), sea != null);
        List<Catalog.Ore> ores = ores(s.with("ores"), site, pressure);
        return new Model.Surface(theme, air, pressure, wind, day, night, radiation, danger, site.star().accessTier(),
                terrain, sea, palette, hazards, creatures.make(s.with("creatures"), worldId, theme, habitat), ores,
                nature.richness(s.with("richness"), ores), meteors(site, pressure), peoples.make(seed.with("people"), site, pressure, swim, ores),
                nature.make(s.with("nature"), conditions, gases, life, twist, air.breathable(), site.locked(), twin));
    }

    private List<Catalog.Hazard> hazards(Seed s, Catalog.Theme theme, Site site) {
        List<Catalog.Hazard> out = new ArrayList<>();
        for (Catalog.Hazard h : theme.hazards()) if (s.chance(h.id(), h.chance())) out.add(h);
        if (out.isEmpty()) out.add(theme.hazards().get(0));
        for (Catalog.Hazard h : catalog.systemHazards) {
            boolean applies = h.when().contains(site.star().id()) || site.binary() && h.when().contains("binary");
            if (applies && s.chance(h.id(), h.chance())) out.add(h);
        }
        return out;
    }

    /** 1 = passeio, 5 = só com o melhor traje. */
    private int danger(Site site, List<Catalog.Hazard> hazards, double pressure, int radiation, double day, double night) {
        Range suit = catalog.climate.range("suit_c");
        int points = hazards.stream().mapToInt(Catalog.Hazard::severity).max().orElse(1) - 1;
        if (hazards.size() > 2) points++;
        if (!suit.contains(day) || !suit.contains(night)) points++;
        if (radiation >= 2) points++;
        if (site.gravity() > 1.3) points++;
        if (pressure > 10) points++;
        if (site.star().danger() >= 3) points++;
        return Math.min(5, 1 + points);
    }

    private List<Catalog.Ore> ores(Seed s, Site site, double pressure) {
        List<Catalog.Ore> fit = catalog.ores.stream().filter(o -> o.temperature().contains(site.temperature())
                && o.pressure().contains(pressure) && o.gravity().contains(site.gravity())).toList();
        List<Catalog.Ore> out = new ArrayList<>(fit.stream().filter(o -> o.weight() == 0).toList());
        if (site.twin() != null) fit.stream().filter(o -> o.weight() > 0 && catalog.earth.guaranteedOres().contains(o.id())).forEach(out::add);
        List<Catalog.Ore> rest = new ArrayList<>(fit.stream().filter(o -> o.weight() > 0 && !out.contains(o)).toList());
        int extra = s.intIn("count", new Range(5, 8));
        for (int i = 0; i < extra && !rest.isEmpty(); i++) {
            Catalog.Ore o = Pick.weighted(s, rest, Catalog.Ore::id, Catalog.Ore::weight);
            out.add(o);
            rest.remove(o);
        }
        return out;
    }

    private Map<String, Double> meteors(Site site, double pressure) {
        Json rule = catalog.meteorRules;
        Json stars = rule.get("star_mul");
        double mul = (site.belt() ? rule.num("belt_mul") : 1) * (pressure > rule.num("thin_air_limit") ? rule.num("thick_air_mul") : 1)
                * (stars.has(site.star().id()) ? stars.num(site.star().id()) : 1);
        Map<String, Double> out = new LinkedHashMap<>();
        catalog.meteors.stream().filter(m -> site.temperature() <= m.maxTemperature()).sorted(Comparator.comparing(Catalog.Meteor::id))
                .forEach(m -> out.put(m.id(), m.perHour() * mul));
        return out;
    }
}
