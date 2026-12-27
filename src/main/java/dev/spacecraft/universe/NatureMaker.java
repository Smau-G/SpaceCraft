package dev.spacecraft.universe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Gases, regras de vida, formações, plantas e a mudança geral de um mundo, tudo tirado das condições dele. */
final class NatureMaker {
    private static final double TALLEST_FORMATION = 120, TALLEST_PLANT = 48;

    private final Catalog.NatureRules rules;

    NatureMaker(Catalog catalog) {
        this.rules = catalog.nature;
    }

    /** Porcentagem de cada gás, somando 100. Vazio = sem ar. o2 >= 0 fixa o oxigênio e o resto se ajeita em volta. */
    Map<String, Double> gases(Seed s, String atmosphere, double o2) {
        Map<String, Double> parts = new LinkedHashMap<>(), out = new LinkedHashMap<>();
        rules.gases().get(atmosphere).forEach((gas, range) -> parts.put(gas, s.in(gas, range)));
        if (o2 >= 0) {
            parts.remove("O2");
            parts.put("O2", parts.values().stream().mapToDouble(v -> v).sum() * o2 / (100 - o2));
        }
        double sum = parts.values().stream().mapToDouble(v -> v).sum();
        parts.forEach((gas, v) -> out.put(gas, 100 * v / sum));
        return out;
    }

    Catalog.Twist twist(Seed s) {
        List<Catalog.Twist> special = rules.twists().stream().filter(t -> !t.id().equals("none")).toList();
        return s.chance("special", rules.twistChance()) ? Pick.any(s, special, Catalog.Twist::id)
                : rules.twists().stream().filter(t -> t.id().equals("none")).findFirst().orElseThrow();
    }

    List<Catalog.LifeRule> life(Conditions c) {
        return rules.life().stream().filter(r -> r.when().fits(c)).toList();
    }

    /** Quanto as condições puxam a chance de um corpo ou de uma planta. */
    static double pull(List<Catalog.LifeRule> life, String id, boolean fauna) {
        double w = 1;
        for (Catalog.LifeRule r : life) w *= (fauna ? r.fauna() : r.flora()).getOrDefault(id, 1.0);
        return Math.max(0.1, Math.min(9, w));
    }

    Model.Nature make(Seed s, Conditions c, Map<String, Double> gases, List<Catalog.LifeRule> life, Catalog.Twist twist, boolean breathable, boolean locked, EarthMatch.Twin twin) {
        double lift = StrictMath.pow(Math.max(0.15, c.gravity()), -0.35); // gravidade baixa deixa crescer mais alto
        List<Model.Growth> formations = new ArrayList<>(), flora = new ArrayList<>();
        List<Catalog.Growth> rocks = new ArrayList<>(rules.formations().stream().filter(f -> f.when().fits(c)).toList());
        for (int i = s.intIn("formations", rules.formationCount()); i > 0 && !rocks.isEmpty(); i--)
            take(s.with("formation"), rocks, Catalog.Growth::weight, lift * twist.relief(), TALLEST_FORMATION, formations);

        List<Catalog.Growth> plants = new ArrayList<>(rules.flora().stream().filter(f -> f.when().fits(c)).toList());
        Seed f = s.with("flora");
        double scale = lift * twist.floraScale();
        int count = s.intIn("flora_count", rules.floraCount());
        // Ar que se respira sempre vem com madeira; mar sempre vem com algo crescendo nele.
        if (breathable) takeFrom(f, plants, plants.stream().filter(p -> p.use().contains("adeira")).toList(), life, scale, flora);
        if (twin != null) takeFrom(f, plants, plants.stream().filter(p -> p.id().equals("grass")).toList(), life, scale, flora);
        if (c.sea()) takeFrom(f, plants, plants.stream().filter(p -> p.when().sea()).toList(), life, scale, flora);
        while (flora.size() < count && !plants.isEmpty()) takeFrom(f, plants, plants, life, scale, flora);

        String arcane = null;
        if (s.chance("arcane", rules.arcaneChance())) {
            Catalog.Growth slot = Pick.weighted(s.with("arcane"), rules.arcane().stream().filter(a -> a.when().fits(c)).toList(), Catalog.Growth::id, Catalog.Growth::weight);
            if (slot != null) arcane = slot.id();
        }
        double m = s.unit("magnetic");
        return new Model.Nature(c, gases, twin != null ? twin.magnetic() : 2.2 * m * m * (locked ? 0.3 : 1), life, twist, List.copyOf(formations), List.copyOf(flora), arcane);
    }

    private static void takeFrom(Seed s, List<Catalog.Growth> left, List<Catalog.Growth> options, List<Catalog.LifeRule> life, double scale, List<Model.Growth> out) {
        int before = out.size();
        take(s, new ArrayList<>(options), p -> p.weight() * pull(life, p.id(), false), scale, TALLEST_PLANT, out);
        if (out.size() > before) left.remove(out.get(before).kind());
    }

    private static void take(Seed s, List<Catalog.Growth> from, java.util.function.ToDoubleFunction<Catalog.Growth> weight, double scale, double top, List<Model.Growth> out) {
        Catalog.Growth g = Pick.weighted(s, from, Catalog.Growth::id, weight);
        if (g == null) return;
        from.remove(g);
        double max = Math.min(top, Math.max(1, g.height().max() * scale));
        out.add(new Model.Growth(g, Math.max(1, Math.min(max, g.height().min() * scale)), max));
    }

    /** Uma marca mineral por mundo: um minério de sobra e um que quase falta; o resto varia pouco. */
    Map<String, Double> richness(Seed s, List<Catalog.Ore> ores) {
        List<Catalog.Ore> optional = new ArrayList<>(ores.stream().filter(o -> o.weight() > 0).toList());
        Map<String, Double> out = new LinkedHashMap<>();
        for (Catalog.Ore o : ores) out.put(o.id(), 0.75 + 0.5 * s.with(o.id()).unit("amount"));
        Catalog.Ore rich = Pick.any(s.with("rich"), optional, Catalog.Ore::id);
        optional.remove(rich);
        Catalog.Ore poor = Pick.any(s.with("poor"), optional, Catalog.Ore::id);
        if (rich != null) out.put(rich.id(), rules.richness().max());
        if (poor != null) out.put(poor.id(), rules.richness().min());
        return out;
    }
}
