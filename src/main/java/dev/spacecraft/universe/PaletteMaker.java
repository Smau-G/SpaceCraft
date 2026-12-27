package dev.spacecraft.universe;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntToDoubleFunction;

/** Sorteia as cores do mundo pelas regras do tema e garante que uma coisa não some na outra. */
final class PaletteMaker {
    private static final List<String> ORDER = List.of("ground", "under", "rock", "accent", "plant", "glow", "fluid", "horizon", "sky_top");
    private static final int VACUUM_HORIZON = 0x07080F, VACUUM_TOP = 0x040509;
    private static final double SKY_NEEDS_PRESSURE = 0.03;

    private final Catalog catalog;

    PaletteMaker(Catalog catalog) {
        this.catalog = catalog;
    }

    Map<String, Integer> make(Seed seed, Catalog.Theme theme, double pressure, int starColor, boolean hasFluid) {
        Catalog.Contrast rule = catalog.contrast;
        boolean airless = pressure < SKY_NEEDS_PRESSURE;
        Map<String, Color> colors = new LinkedHashMap<>();
        for (String role : ORDER) {
            Catalog.ColorRule r = theme.palette().get(role);
            if (r == null || role.equals("fluid") && !hasFluid) continue;
            Color c = roll(seed.with(role), r, colors);
            if (airless && role.equals("horizon")) c = Color.ofRgb(VACUUM_HORIZON);
            else if (airless && role.equals("sky_top")) c = Color.ofRgb(VACUUM_TOP);
            else if (airless && role.equals("ground") && c.v() < rule.vacuumGroundMinV()) c = new Color(c.h(), c.s(), rule.vacuumGroundMinV());
            else if (role.equals("horizon")) {
                Color lit = Color.ofRgb(Color.mix(c.rgb(), starColor, rule.starTint()));
                c = fit(lit, rgb -> skyGap(theme, colors, rgb), rule.sky());
            } else if (role.equals("plant") || role.equals("accent") || role.equals("fluid")) {
                int ground = seen(theme.biomes().get(0).surface(), colors);
                double need = role.equals("plant") ? rule.plant() : role.equals("fluid") ? rule.fluid() : rule.accent();
                c = fit(c, rgb -> Color.distance(Color.tinted(rgb, meanOf(role)), ground), need);
            }
            colors.put(role, c);
        }
        if (airless) liftFromBlackSky(theme, colors, rule.sky());
        Map<String, Integer> out = new LinkedHashMap<>();
        colors.forEach((k, v) -> out.put(k, v.rgb()));
        return out;
    }

    /** Sem ar o céu é preto: quem clareia é o chão de cada bioma, até aparecer contra ele. */
    private void liftFromBlackSky(Catalog.Theme theme, Map<String, Color> colors, double need) {
        for (Catalog.Biome b : theme.biomes()) {
            Catalog.Slot slot = catalog.textures.get(b.surface()).get(0);
            String role = colors.containsKey(slot.role()) ? slot.role() : "ground";
            colors.put(role, fit(colors.get(role), rgb -> Color.lightnessGap(Color.tinted(rgb, slot.mean()), VACUUM_HORIZON), need));
        }
    }

    /** Menor diferença de claridade entre o céu e o chão de cada bioma. */
    double skyGap(Catalog.Theme theme, Map<String, Color> colors, int sky) {
        double min = 1;
        for (Catalog.Biome b : theme.biomes()) min = Math.min(min, gapWith(b.surface(), colors, sky));
        return min;
    }

    private double gapWith(String texture, Map<String, Color> colors, int sky) {
        return Color.lightnessGap(seen(texture, colors), sky);
    }

    /** Cor média do bloco como o jogador vê. Papéis ainda não sorteados (planta, realce) usam o chão no lugar. */
    private int seen(String texture, Map<String, Color> colors) {
        Catalog.Slot slot = catalog.textures.get(texture).get(0);
        Color c = colors.getOrDefault(slot.role(), colors.get("ground"));
        return Color.tinted(c.rgb(), slot.mean());
    }

    static double meanOf(String role) {
        return role.equals("fluid") ? 0.86 : 0.8;
    }

    static Color roll(Seed seed, Catalog.ColorRule r, Map<String, Color> done) {
        Color base = r.from() == null ? null : done.get(r.from());
        double h;
        if (base != null) h = base.h() + seed.in("hue", r.shift());
        else {
            double total = 0;
            for (Range x : r.hue()) total += x.max() - x.min();
            double at = seed.unit("hue") * total;
            h = r.hue().get(0).min();
            for (Range x : r.hue()) {
                double w = x.max() - x.min();
                if (at <= w) {
                    h = x.min() + at;
                    break;
                }
                at -= w;
            }
        }
        double s = seed.in("s", r.s()), v = seed.in("v", r.v());
        return r.relative() ? new Color(h, base.s() * s, base.v() * v) : new Color(h, s, v);
    }

    /** A cor mais próxima da sorteada, no mesmo matiz, que atinge a diferença pedida. Sem solução: a melhor que existir. */
    private static Color fit(Color wanted, IntToDoubleFunction gap, double need) {
        if (gap.applyAsDouble(wanted.rgb()) >= need) return wanted;
        Color best = wanted;
        double bestCost = Double.POSITIVE_INFINITY, widest = -1;
        for (int i = 2; i <= 50; i++) {
            for (int j = 0; j <= 4; j++) {
                Color c = new Color(wanted.h(), wanted.s() * (1 - j * 0.2), i / 50.0);
                double g = gap.applyAsDouble(c.rgb());
                double cost = Math.abs(c.v() - wanted.v()) + Math.abs(c.s() - wanted.s()) * 0.7;
                if (g >= need ? cost < bestCost : bestCost == Double.POSITIVE_INFINITY && g > widest) {
                    if (g >= need) bestCost = cost;
                    widest = g;
                    best = c;
                }
            }
        }
        return best;
    }
}
