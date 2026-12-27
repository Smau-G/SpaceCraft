package dev.spacecraft.universe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * O quanto um mundo se parece com a Terra. cousin = prima da Terra: todas as medidas dentro da folga.
 * off = medidas fora da folga, pelos nomes de condicoes.json, mais "air", "water_kind" e "locked".
 */
public record EarthMatch(double percent, boolean cousin, List<String> off) {
    /** Medida da Terra e folga aceita. */
    public record Measure(double earth, double tolerance) {}

    public record Rules(Map<String, Measure> measures, double candidateChance, Range closeness, Range candidateBase, List<String> guaranteedOres) {
        boolean sunLike(Model.Star star) {
            Measure k = measures.get("star_k");
            return Math.abs(star.kelvin() - k.earth()) <= k.tolerance();
        }
    }

    /** Medidas já escolhidas para um planeta que nasce perto da Terra. */
    record Twin(double gravity, double pressure, double temperature, double swing, double o2, double magnetic, int dayTicks, double water) {
        static Twin roll(Seed s, Rules rules) {
            double k = s.in("closeness", rules.closeness());
            return new Twin(near(s, rules, "gravity", k), Math.max(0.8, Math.min(1.2, near(s, rules, "pressure", k))), near(s, rules, "temperature", k),
                    near(s, rules, "swing", Math.min(1, k)), near(s, rules, "o2", k), near(s, rules, "magnetic_field", k), (int) near(s, rules, "day_ticks", k),
                    near(s, rules, "water", Math.min(1, k)));
        }

        private static double near(Seed s, Rules rules, String key, double closeness) {
            Measure m = rules.measures().get(key);
            return m.earth() + m.tolerance() * closeness * (2 * s.unit(key) - 1);
        }
    }

    static EarthMatch of(Rules rules, Model.Star star, boolean moon, boolean locked, int dayTicks, Model.Surface surface) {
        Conditions c = surface.nature().conditions();
        boolean water = surface.sea() != null && surface.sea().fluid().id().equals("water");
        List<String> off = new ArrayList<>();
        double sum = 0;
        for (Map.Entry<String, Measure> e : rules.measures().entrySet()) {
            double value = switch (e.getKey()) {
                case "magnetic_field" -> surface.nature().magneticField();
                case "day_ticks" -> locked ? 0 : dayTicks;
                case "water" -> water ? surface.sea().coverage() : 0;
                case "star_k" -> star.kelvin();
                default -> c.value(e.getKey());
            };
            double far = Math.abs(value - e.getValue().earth()) / e.getValue().tolerance();
            sum += Math.max(0, 1 - 0.1 * far);
            if (far > 1) off.add(e.getKey());
        }
        if (!surface.atmosphere().breathable()) off.add("air");
        if (!water) off.add("water_kind");
        if (locked) off.add("locked");
        return new EarthMatch(100 * sum / rules.measures().size(), !moon && off.isEmpty(), List.copyOf(off));
    }
}
