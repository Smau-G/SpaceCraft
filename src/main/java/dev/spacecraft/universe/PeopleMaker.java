package dev.spacecraft.universe;

import java.util.HashSet;
import java.util.List;

/** Decide se um mundo gerado tem povo próprio, um dos povos conhecidos, ou ninguém. */
final class PeopleMaker {
    private final Catalog.PeopleRules rules;
    private final Catalog catalog;
    private final NameMaker names;

    PeopleMaker(Catalog catalog) {
        this.catalog = catalog;
        this.rules = catalog.people;
        this.names = new NameMaker(catalog);
    }

    /** null = mundo sem povo. */
    Model.People make(Seed s, SurfaceMaker.Site site, double pressure, boolean deepSea, List<Catalog.Ore> ores) {
        double g = site.gravity();
        boolean own = s.chance("native", rules.nativeChance());
        if (!own && !s.chance("visitor", rules.visitorChance())) return null;
        Catalog.Trait place = pick(s, "settlement", g, pressure);
        int population = s.intIn("population", place.population());
        double x = s.unit("x"), z = 0.15 + 0.7 * s.unit("z");
        if (!own) {
            List<Catalog.Visitor> fit = rules.visitors().stream().filter(v -> v.temperature().contains(site.temperature()) && v.pressure().contains(pressure)
                    && (!v.sea() || deepSea) && (v.stars().isEmpty() || v.stars().contains(site.star().id()))).toList();
            Catalog.Visitor v = Pick.weighted(s.with("who"), fit, Catalog.Visitor::id, Catalog.Visitor::weight);
            return v == null ? null : new Model.People(v.id(), v.name(), false, null, place.id(), population, x, z);
        }
        String name = names.unique(s.with("name"), names.family(s.with("name")), new HashSet<>());
        List<String> skins = catalog.skinClimate.entrySet().stream().filter(e -> e.getValue().contains(site.temperature())).map(java.util.Map.Entry::getKey).toList();
        String skin = Pick.any(s.with("skin"), skins, k -> k);
        Catalog.Pattern pattern = Pick.any(s.with("pattern"), catalog.patterns.stream().filter(p -> p.skins().contains(skin)).toList(), Catalog.Pattern::id);
        double height = Math.min(rules.maxHeight(), s.in("height", rules.height()) * StrictMath.pow(Math.max(g, 0.1), rules.heightGravityPower()));
        Model.Folk folk = new Model.Folk(pick(s, "body", g, pressure).id(), pick(s, "head", g, pressure).id(), pick(s, "limbs", g, pressure).id(),
                skin, pattern.id(), pick(s, "clothes", g, pressure).id(), pick(s, "technology", g, pressure).id(), pick(s, "mood", g, pressure),
                Pick.any(s.with("greeting"), rules.greetings(), t -> t), height, 0.6 + 0.9 * s.unit("voice"),
                Pick.any(s.with("wants"), rules.wants(), t -> t), Pick.any(s.with("offers"), ores, Catalog.Ore::id).drops());
        return new Model.People("own", name, true, folk, place.id(), population, x, z);
    }

    private Catalog.Trait pick(Seed s, String what, double gravity, double pressure) {
        return Pick.weighted(s.with(what), rules.traits().get(what).stream().filter(t -> t.gravity().contains(gravity) && t.pressure().contains(pressure)).toList(),
                Catalog.Trait::id, Catalog.Trait::weight);
    }
}
