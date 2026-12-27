package dev.spacecraft.universe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Monta os bichos de um mundo só com peças que combinam entre si, com a gravidade e com o ar. */
final class CreatureMaker {
    /** O que o corpo precisa saber do mundo. */
    record Habitat(double gravity, double pressure, double temperature, boolean swimmable, boolean loose, int danger,
                   double o2, List<Catalog.LifeRule> life, double scale) {}

    private static final Range VARIETY = new Range(9, 14);

    private static final List<String> LOVES_OXYGEN = List.of("swarm_mite", "stalker", "crab"), LOVES_THICK_AIR = List.of("floater", "glider", "leviathan", "bird");

    private final Catalog catalog;

    CreatureMaker(Catalog catalog) {
        this.catalog = catalog;
    }

    List<Model.Creature> make(Seed seed, String worldId, Catalog.Theme theme, Habitat habitat) {
        List<Model.Creature> out = new ArrayList<>();
        for (int i = 0; i < theme.niches().size(); i++) {
            Catalog.Niche niche = theme.niches().get(i);
            Seed s = seed.with(niche.niche()).with(i);
            boolean lastCall = out.size() + theme.niches().size() - i <= 2; // nunca menos de 2 espécies
            if (!s.chance("present", niche.chance()) && !lastCall) continue;
            List<Catalog.Body> options = catalog.bodies.stream()
                    .filter(b -> niche.bodies().contains(b.id()) && fits(b, habitat) && open(out, b, niche.niche())).toList();
            Catalog.Body body = choose(s, options, out, habitat);
            if (body != null) add(out, s, worldId, body, niche.niche(), habitat);
        }
        // Além dos nichos do tema, mais moradores até a meta: mundo cheio. Um corpo aparece no máximo duas vezes, e em ofícios diferentes.
        int wanted = seed.intIn("variety", VARIETY);
        for (int i = 0; out.size() < wanted; i++) {
            Seed s = seed.with("extra").with(i);
            List<Catalog.Body> options = catalog.bodies.stream().filter(b -> fits(b, habitat) && b.niches().stream().anyMatch(n -> open(out, b, n))).toList();
            Catalog.Body body = choose(s, options, out, habitat);
            if (body == null) break;
            add(out, s, worldId, body, Pick.any(s.with("niche"), body.niches().stream().filter(n -> open(out, body, n)).toList(), n -> n), habitat);
        }
        return out;
    }

    /** Cabe mais um com este corpo neste ofício? No máximo dois gigantes por mundo. */
    private static boolean open(List<Model.Creature> out, Catalog.Body b, String niche) {
        long same = out.stream().filter(m -> m.body() == b).count();
        return same < 2 && out.stream().noneMatch(m -> m.body() == b && m.niche().equals(niche))
                && (!niche.equals("giant") || out.stream().filter(m -> m.niche().equals("giant")).count() < 2);
    }

    /** As condições do mundo puxam o sorteio, e corpo que já apareceu fica para o fim. */
    private static Catalog.Body choose(Seed s, List<Catalog.Body> options, List<Model.Creature> out, Habitat h) {
        return Pick.weighted(s.with("body"), options, Catalog.Body::id,
                b -> NatureMaker.pull(h.life(), b.id(), true) * (out.stream().anyMatch(m -> m.body() == b) ? 0.15 : 1));
    }

    private void add(List<Model.Creature> out, Seed s, String worldId, Catalog.Body body, String niche, Habitat h) {
        boolean second = out.stream().anyMatch(m -> m.body() == body);
        Model.Creature m = assemble(s, worldId + "/" + body.id() + (second ? "/2" : ""), body, niche, h);
        out.add(out.stream().anyMatch(o -> o.name().equals(m.name())) ? m.renamed(body.name() + " " + TRADES.get(niche)) : m);
    }

    private static final java.util.Map<String, String> TRADES = java.util.Map.of("grazer", "de Pasto", "scavenger", "de Carniça", "predator", "de Caça",
            "ambusher", "de Tocaia", "guardian", "de Guarda", "swarm", "de Enxame", "giant", "de Porte");

    boolean fits(Catalog.Body b, Habitat h) {
        return b.gravity().contains(h.gravity()) && !media(b, h).isEmpty() && !skins(b, h).isEmpty();
    }

    private List<String> media(Catalog.Body b, Habitat h) {
        return b.media().stream().filter(m -> switch (m) {
            case "air" -> h.pressure() >= catalog.airMinPressure;
            case "water" -> h.swimmable();
            case "sand" -> h.loose();
            default -> true;
        }).toList();
    }

    private List<String> skins(Catalog.Body b, Habitat h) {
        return b.skins().stream().filter(k -> catalog.skinClimate.get(k).contains(h.temperature())).toList();
    }

    Model.Creature assemble(Seed s, String id, Catalog.Body body, String niche, Habitat h) {
        Catalog.NicheStats role = catalog.niches.get(niche);
        String medium = Pick.any(s.with("medium"), media(body, h), m -> m);
        Catalog.Part head = pick(s, "head", catalog.heads, p -> p.mounts().contains(body.headMount()) && p.niches().contains(niche)
                && (role.temper().equals("pacífico") || !attacks(medium, role, join(body.tags(), p.tags())).isEmpty())); // bravo sempre tem com o que atacar
        Catalog.Part back = pick(s, "back", catalog.backs, p -> body.backMounts().stream().anyMatch(p.mounts()::contains)
                && h.pressure() >= p.minPressure() && h.gravity() <= p.maxGravity());
        String skin = Pick.any(s.with("skin"), skins(body, h), k -> k);
        Catalog.Pattern pattern = pick(s, "pattern", catalog.patterns, p -> p.skins().contains(skin));

        List<String> tags = new ArrayList<>(body.tags());
        tags.addAll(head.tags());
        tags.addAll(back.tags());
        Catalog.Move behavior = pick(s, "behavior", catalog.behaviors, m -> m.niches().contains(niche) && suits(m, tags));
        Catalog.Move attack = Pick.any(s.with("attack"), attacks(medium, role, tags), Catalog.Move::id);

        Json st = catalog.stats;
        double g = st.range("g_clamp").clamp(h.gravity()), t = s.unit("size"), level = h.danger() - 1;
        double size = role.scale() * h.scale() * (h.o2() >= 25 && LOVES_OXYGEN.contains(body.id()) ? st.num("oxygen_insect") : 1)
                * (h.pressure() >= 2 && LOVES_THICK_AIR.contains(body.id()) ? st.num("thick_air_flyer") : 1);
        double width = body.width().lerp(t) * size * StrictMath.pow(g, st.num("width_g"));
        double height = body.height().lerp(t) * size * StrictMath.pow(g, -st.num("height_g"));
        if (h.gravity() > 1.3) height = Math.min(height, st.num("max_height_high_g"));
        double hp = body.hp() * role.hp() * (0.75 + 0.5 * t) * (1 + st.num("hp_per_danger") * level) * StrictMath.pow(g, st.num("hp_g"));
        double damage = attack == null ? 0 : Math.min(st.num("max_damage"),
                body.damage() * role.damage() * attack.damageMul() * (1 + st.num("damage_per_danger") * level) * StrictMath.pow(g, st.num("damage_g")));
        double speed = Math.min(st.num("max_speed"), body.speed() * StrictMath.pow(g, -st.num("speed_g")));

        List<Catalog.Drop> drops = new ArrayList<>();
        drops.add(catalog.skinDrops.get(skin));
        for (Catalog.Drop d : catalog.tagDrops) if (d.tags().stream().anyMatch(tags::contains)) drops.add(d);
        String epithet = back.epithet() == null || head.epithet() != null && s.chance("epithet", 0.5) ? head.epithet() : back.epithet();
        String color = switch (niche) {
            case "predator", "guardian" -> "accent";
            case "ambusher" -> "ground";
            default -> "plant";
        };
        return new Model.Creature(id, named(body, epithet), body, niche, medium, head, back, skin, pattern,
                behavior, attack, width, height, (int) Math.max(1, StrictMath.floor(hp + 0.5)), (int) StrictMath.floor(damage + 0.5), speed,
                (int) role.group().min(), (int) role.group().max(), color, List.copyOf(drops));
    }

    private List<Catalog.Move> attacks(String medium, Catalog.NicheStats role, List<String> tags) {
        return catalog.attacks.stream().filter(m -> m.media().contains(medium) && suits(m, tags) && (!m.id().equals("flash") || !role.temper().equals("hostil"))).toList();
    }

    private static List<String> join(List<String> a, List<String> b) {
        return java.util.stream.Stream.concat(a.stream(), b.stream()).toList();
    }

    private static boolean suits(Catalog.Move m, List<String> tags) {
        return m.needsAny().isEmpty() || m.needsAny().stream().anyMatch(tags::contains);
    }

    private static <T extends Record> T pick(Seed s, String what, List<T> all, Predicate<T> ok) {
        return Pick.any(s.with(what), all.stream().filter(ok).toList(), CreatureMaker::idOf);
    }

    private static String idOf(Object o) {
        return switch (o) {
            case Catalog.Part p -> p.id();
            case Catalog.Pattern p -> p.id();
            case Catalog.Move m -> m.id();
            default -> throw new IllegalArgumentException(o.toString());
        };
    }

    /** "Rolador Cego", mas "Serpente Cega": corpo com a marca feminine leva o apelido no feminino. */
    private static String named(Catalog.Body body, String epithet) {
        if (epithet == null) return body.name();
        boolean agrees = body.tags().contains("feminine") && !epithet.startsWith("de ") && epithet.endsWith("o");
        return body.name() + " " + (agrees ? epithet.substring(0, epithet.length() - 1) + "a" : epithet);
    }
}
