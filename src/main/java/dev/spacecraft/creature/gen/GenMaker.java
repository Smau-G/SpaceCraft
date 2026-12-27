package dev.spacecraft.creature.gen;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.universe.Catalog;
import dev.spacecraft.universe.Model;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/** Dos bichos sorteados de um planeta gerado para especies montadas, com cores tiradas da paleta do proprio planeta. */
public final class GenMaker {
    private static final int[] HORNS = {0xE8E0C8, 0xD8C8A8, 0xC8C4C0, 0x5A5058, 0xF0E8D8};
    private static final int LIGHT = 0xF0E8D8, DARK = 0x2A2630;

    private record Made(Model.Planet planet, List<GenKind> kinds) {}
    private static final Map<String, Made> MADE = new ConcurrentHashMap<>();

    private GenMaker() {}

    /** Especies do mundo sorteado deste id; outro mundo salvo da outro planeta com o mesmo id, por isso a conferencia. */
    public static List<GenKind> of(String world) {
        Body b = Universe.body(world);
        if (b == null || b.planet == null) return List.of();
        return MADE.compute(world, (w, m) -> m != null && m.planet == b.planet ? m : new Made(b.planet, of(b.planet))).kinds;
    }

    public static List<GenKind> of(Model.Planet p) {
        if (p.surface() == null) return List.of();
        List<GenKind> out = new ArrayList<>();
        List<Integer> used = new ArrayList<>();
        Map<String, Integer> pal = p.surface().palette();
        for (Model.Creature c : p.surface().creatures()) {
            Random rnd = new Random(c.id().hashCode() * 31L + 7);
            int main = main(pal, c, used, rnd);
            used.add(main);
            List<GenKind.Loot> loot = new ArrayList<>();
            for (Catalog.Drop d : c.drops()) loot.add(new GenKind.Loot(d.id(), (int) d.count().min(), (int) d.count().max(), (float) d.chance()));
            String body = c.body().id();
            out.add(new GenKind(c.id(), c.name(), p.id(), body, body, GenKinds.face(body, c.head().id()), c.back().id(), c.skin(), c.pattern().id(),
                    c.niche(), c.medium(), c.behavior().id(), c.attack() == null ? "none" : c.attack().id(), GenKinds.girth(body, c.width(), c.height()), c.height(), c.hp(), c.damage(),
                    GenKind.pace(body) * Math.pow(Math.max(0.15, Math.min(2, p.gravity())), -0.1), c.groupMin(), c.groupMax(), p.gravity(),
                    new Skin.Colors(main, second(pal, main, rnd), HORNS[rnd.nextInt(HORNS.length)], glow(pal)), rnd.nextInt(5) == 0 && c.niche().equals("predator"), List.of(), loot));
        }
        return out;
    }

    /** O papel dele na paleta, mexido ate ficar longe das cores dos vizinhos. */
    private static int main(Map<String, Integer> pal, Model.Creature c, List<Integer> used, Random rnd) {
        int base = pal.getOrDefault(c.mainRole(), pal.getOrDefault("plant", 0x808080)), best = base;
        double far = -1;
        String[] roles = {c.mainRole(), "plant", "accent", "rock", "under"};
        for (int i = 0; i < 14; i++) {
            float[] h = hsv(pal.getOrDefault(roles[i < 6 ? 0 : i % roles.length], base));
            float wide = c.mainRole().equals("ground") ? 0.02F : 0.03F + 0.012F * i;
            // quem espera parado quer sumir no chao; os outros querem ser vistos
            int t = rgb(h[0] + (rnd.nextFloat() * 2 - 1) * wide, clamp(h[1] * (0.65F + rnd.nextFloat() * 0.35F), 0, 0.64F), clamp(h[2] * (0.75F + rnd.nextFloat() * 0.5F), 0.18F, 0.93F));
            double near = 0.42;
            for (int u : used) near = Math.min(near, gap(t, u));
            if (near > far + 0.02) { far = near; best = t; }
            if (far >= 0.42) break;
        }
        return best;
    }

    private static int second(Map<String, Integer> pal, int main, Random rnd) {
        int best = LIGHT;
        double far = -1;
        for (int c : new int[] {pal.getOrDefault("ground", LIGHT), pal.getOrDefault("rock", DARK), pal.getOrDefault("accent", LIGHT), pal.getOrDefault("plant", DARK), LIGHT, DARK}) {
            double d = Math.min(1.3, gap(c, main)) + rnd.nextDouble() * 0.5;
            if (d > far) { far = d; best = c; }
        }
        return best;
    }

    private static int glow(Map<String, Integer> pal) {
        float[] h = hsv(pal.getOrDefault("glow", pal.getOrDefault("accent", 0x60E0FF)));
        return rgb(h[0], Math.min(0.75F, h[1]), 1);
    }

    private static double gap(int a, int b) {
        return (Math.abs((a >> 16 & 255) - (b >> 16 & 255)) * 0.9 + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) * 1.2 + Math.abs((a & 255) - (b & 255)) * 0.7) / 255;
    }

    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
    private static float[] hsv(int c) { return java.awt.Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null); }
    private static int rgb(float h, float s, float v) { return java.awt.Color.HSBtoRGB(h, s, v) & 0xFFFFFF; }
}
