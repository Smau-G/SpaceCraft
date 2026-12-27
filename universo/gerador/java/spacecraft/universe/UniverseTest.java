package spacecraft.universe;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;

/** java spacecraft.universe.UniverseTest <pasta dos JSON> [relatorio.txt] [exemplos.json] */
public final class UniverseTest {
    private static final long SEED = 20260114L;
    private static final int SYSTEMS = Integer.getInteger("systems", 20_000); // -Dsystems=2000 para uma volta rápida

    private final StringBuilder report = new StringBuilder();
    private int failures;

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args[0]);
        Catalog catalog = new Catalog(f -> {
            try {
                return Files.readString(dir.resolve(f));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        UniverseTest t = new UniverseTest();
        t.run(catalog);
        if (args.length > 1) Files.writeString(Path.of(args[1]), t.report);
        if (args.length > 2) Files.writeString(Path.of(args[2]), examples(catalog));
        System.exit(t.failures == 0 ? 0 : 1);
    }

    private record Address(int x, int y, int z, int i) {}

    private void run(Catalog c) {
        UniverseGenerator gen = new UniverseGenerator(SEED, c);
        line("Teste do gerador, versão %d, semente %d, Java %s", UniverseGenerator.VERSION, SEED, System.getProperty("java.version"));
        List<Address> addresses = new ArrayList<>();
        int half = 11;
        for (int x = -half; x <= half; x++) for (int y = -half; y <= half; y++) for (int z = -half; z <= half; z++)
            for (int i = 0; i < gen.systemCount(x, y, z); i++) addresses.add(new Address(x, y, z, i));
        int inCube = addresses.size();
        Collections.shuffle(addresses, new Random(1)); // só no teste
        addresses = new ArrayList<>(addresses.subList(0, Math.min(SYSTEMS, inCube)));
        long start = System.nanoTime();
        List<Model.StarSystem> systems = new ArrayList<>();
        for (Address a : addresses) systems.add(gen.system(a.x, a.y, a.z, a.i));
        double seconds = (System.nanoTime() - start) / 1e9;
        line("%d sistemas sorteados de um cubo de %d setores de lado (%d sistemas no cubo); %.2f ms por sistema, uma thread", systems.size(), 2 * half + 1, inCube, seconds * 1000 / systems.size());
        line("");
        check("quantidade", systems.size() == SYSTEMS, systems.size() + " sistemas gerados");

        determinism(c, systems);
        orbits(systems);
        List<Model.Planet> planets = new ArrayList<>(), all = new ArrayList<>();
        for (Model.StarSystem s : systems) for (Model.Planet p : s.landable()) {
            all.add(p);
            if (!p.moon()) planets.add(p);
        }
        limits(c, all);
        discs(gen, all);
        contrast(c, all);
        names(c, systems);
        themes("planetas", c, planets, 1);
        themes("planetas e luas", c, all, 0.2); // alguns temas só existem em planeta
        coverage(c);
        creatures(c, all);
        nature(c, all);
        wormholes(gen, systems);
        peoples(gen, systems, all);
        rares(systems);
        starts(gen, c);
        seeds(c);
        endless(c);
        cousins(c, systems, planets, all);
        statistics(c, systems, planets, all);
        line("");
        line(failures == 0 ? "RESULTADO: tudo passou." : "RESULTADO: %d verificações falharam.", failures);
    }

    private void determinism(Catalog c, List<Model.StarSystem> systems) {
        UniverseGenerator other = new UniverseGenerator(SEED, c);
        List<Integer> order = new ArrayList<>(IntStream.range(0, systems.size()).boxed().toList());
        Collections.shuffle(order, new Random(99));
        long different = order.parallelStream().filter(n -> {
            Model.StarSystem a = systems.get(n);
            return !Export.fingerprint(a, c).equals(Export.fingerprint(other.system(a.x(), a.y(), a.z(), a.index()), c));
        }).count();
        check("determinismo", different == 0, "segunda geração em outra ordem e em várias threads: " + different + " sistemas diferentes");
        int wrong = 0, looked = 0;
        for (Model.StarSystem s : systems.subList(0, Math.min(2000, systems.size()))) for (Model.Planet p : s.landable()) {
            looked++;
            Model.Planet q = other.body(p.id());
            if (q == null || !Json.write(Export.world(q, c), 0).equals(Json.write(Export.world(p, c), 0))) wrong++;
        }
        check("busca pelo id", wrong == 0, looked + " mundos refeitos só pelo id, " + wrong + " diferentes");
    }

    private void orbits(List<Model.StarSystem> systems) {
        int overlaps = 0, moonOverlaps = 0, inStar = 0, far = 0;
        double closest = Double.MAX_VALUE, farthest = 0;
        int crowded = 0, most = 0, wide = 0;
        for (Model.StarSystem s : systems) {
            int bodies = s.planets().size() + s.belts().size() + s.planets().stream().mapToInt(p -> p.moons().size()).sum();
            most = Math.max(most, bodies);
            if (bodies > 32) crowded++;
            for (Model.Planet p : s.landable()) if (p.radiusU() < 20 || p.radiusU() > 320) wide++;
            List<double[]> bands = new ArrayList<>();
            for (Model.Planet p : s.planets()) bands.add(new double[]{p.orbitU() - p.halfWidthU(), p.orbitU() + p.halfWidthU()});
            for (Model.Belt b : s.belts()) bands.add(new double[]{b.orbitU() - b.halfWidthU(), b.orbitU() + b.halfWidthU()});
            bands.sort((a, b) -> Double.compare(a[0], b[0]));
            double edge = s.star().radiusU() + (s.companion() == null ? 0 : s.companionDistanceU() + s.companion().radiusU());
            if (bands.get(0)[0] <= edge) inStar++;
            for (int i = 1; i < bands.size(); i++) {
                double gap = bands.get(i)[0] - bands.get(i - 1)[1];
                closest = Math.min(closest, gap);
                if (gap <= 0) overlaps++;
            }
            farthest = Math.max(farthest, bands.get(bands.size() - 1)[1]);
            if (bands.get(bands.size() - 1)[1] > 190_000) far++;
            for (Model.Planet p : s.planets()) {
                double last = p.ring() == null ? p.radiusU() : p.ring().outerU();
                for (Model.Planet m : p.moons()) {
                    if (m.orbitU() - m.radiusU() <= last) moonOverlaps++;
                    last = m.orbitU() + m.radiusU();
                }
                if (last > p.halfWidthU() + 1e-6) moonOverlaps++;
            }
        }
        check("medidas do código", crowded + wide == 0, crowded + " sistemas com mais de 32 corpos (maior: " + most + "), " + wide + " mundos com raio fora de 20 a 320 u");
        check("órbitas", overlaps + moonOverlaps + inStar + far == 0, String.format(Locale.ROOT,
                "%d cruzamentos entre planetas/cinturões, %d entre luas e anéis, %d dentro da estrela, %d além de 190000 u; menor folga %.0f u, mais longe %.0f u",
                overlaps, moonOverlaps, inStar, far, closest, farthest));
    }

    private void limits(Catalog c, List<Model.Planet> all) {
        int gravity = 0, temperature = 0, swing = 0, air = 0, sea = 0, height = 0, rule = 0;
        for (Model.Planet p : all) {
            Model.Surface s = p.surface();
            Catalog.Theme t = s.theme();
            if (!t.gravity().contains(p.gravity())) gravity++;
            if (p.gravity() < 0.03 || p.gravity() > 2) rule++;
            if (!t.temperature().contains(p.temperature())) temperature++;
            if (s.night() > p.temperature() || s.day() < p.temperature() || s.night() < SurfaceMaker.COLDEST || s.day() - s.night() > 360) swing++;
            if (!s.atmosphere().temperature().contains(p.temperature()) || !s.atmosphere().pressure().contains(s.pressure())) air++;
            if ((t.sea() == null) != (s.sea() == null) || s.sea() != null && (!s.sea().fluid().temperature().contains(p.temperature()) || s.pressure() < s.sea().fluid().minPressure())) sea++;
            if (s.terrain().baseY() + s.terrain().amplitude() > 320 || s.terrain().baseY() < 0) height++;
        }
        check("limites dos temas", gravity + temperature + swing + air + sea + height + rule == 0, String.format(Locale.ROOT,
                "%d mundos; fora do limite: gravidade %d, temperatura %d, dia/noite %d, ar %d, mar %d, altura %d, regra geral de 0,03 a 2,0 g %d", all.size(), gravity, temperature, swing, air, sea, height, rule));
    }

    /** Um disco por mundo, sempre no mesmo lugar, e nenhuma sinfonia repetida. */
    private void discs(UniverseGenerator gen, List<Model.Planet> all) {
        UniverseGenerator again = new UniverseGenerator(SEED, gen.catalog());
        Set<Long> music = new HashSet<>();
        int moved = 0, out = 0;
        for (Model.Planet p : all) {
            Model.Disc d = gen.disc(p.id());
            music.add(d.musicSeed());
            if (!d.equals(again.disc(p.id()))) moved++;
            if (d.x() < 0 || d.x() >= 1 || d.z() < 0.15 || d.z() > 0.85) out++;
        }
        check("discos", moved + out == 0 && music.size() == all.size(), all.size() + " mundos, " + music.size() + " sinfonias diferentes, " + moved + " fora do lugar na segunda conta");
    }

    private static int seen(Catalog c, Model.Surface s, String texture) {
        Catalog.Slot slot = c.textures.get(texture).get(0);
        Integer tint = s.palette().get(slot.role());
        return Color.tinted(tint == null ? s.palette().get("ground") : tint, slot.mean());
    }

    private void contrast(Catalog c, List<Model.Planet> all) {
        double sky = 1, skyAny = 1, plant = 1, fluid = 1, accent = 1;
        String worst = "", worstAny = "";
        int bad = 0, badAny = 0;
        for (Model.Planet p : all) {
            Model.Surface s = p.surface();
            int ground = seen(c, s, s.theme().biomes().get(0).surface()), horizon = s.palette().get("horizon");
            double g = Color.lightnessGap(ground, horizon);
            if (g < sky) { sky = g; worst = s.theme().id(); }
            for (Catalog.Biome b : s.theme().biomes()) {
                double x = Color.lightnessGap(seen(c, s, b.surface()), horizon);
                if (x < skyAny) { skyAny = x; worstAny = b.id(); }
                if (x < c.contrast.sky() - 0.005) badAny++;
            }
            double pl = Color.distance(Color.tinted(s.palette().get("plant"), PaletteMaker.meanOf("plant")), ground);
            double ac = Color.distance(Color.tinted(s.palette().get("accent"), PaletteMaker.meanOf("accent")), ground);
            double fl = s.sea() == null ? 1 : Color.distance(Color.tinted(s.palette().get("fluid"), PaletteMaker.meanOf("fluid")), ground);
            plant = Math.min(plant, pl);
            accent = Math.min(accent, ac);
            fluid = Math.min(fluid, fl);
            if (g < c.contrast.sky() - 0.005 || pl < c.contrast.plant() - 0.005 || ac < c.contrast.accent() - 0.005 || fl < c.contrast.fluid() - 0.005) bad++;
        }
        check("contraste", bad == 0, String.format(Locale.ROOT, "%d mundos abaixo do mínimo; piores casos: céu/chão %.3f (%s, mínimo %.2f), planta/chão %.3f, fluido/chão %.3f, realce/chão %.3f",
                bad, sky, worst, c.contrast.sky(), plant, fluid, accent));
        check("contraste do céu em todos os biomas", badAny == 0, String.format(Locale.ROOT, "%d biomas abaixo do mínimo; pior %.3f (%s)", badAny, skyAny, worstAny));
    }

    private void names(Catalog c, List<Model.StarSystem> systems) {
        int repeated = 0, blocked = 0, ids = 0;
        NameMaker maker = new NameMaker(c);
        Set<String> systemNames = new HashSet<>(), seenIds = new HashSet<>();
        for (Model.StarSystem s : systems) {
            Set<String> names = new HashSet<>(Set.of(s.name()));
            systemNames.add(s.name());
            if (!s.name().contains("-") && !maker.accepted(s.name())) blocked++;
            for (Model.Planet p : s.planets()) {
                List<Model.Planet> family = new ArrayList<>(p.moons());
                family.add(p);
                for (Model.Planet q : family) {
                    if (!names.add(q.name())) repeated++;
                    if (!maker.accepted(q.name())) blocked++;
                    if (!seenIds.add(q.id()) || !q.id().matches("[a-z0-9/._-]+")) ids++;
                }
            }
        }
        check("nomes", repeated + blocked + ids == 0, repeated + " repetidos dentro de um sistema, " + blocked + " com pedaço proibido, " + ids + " ids repetidos ou inválidos");
        line("       %d nomes de sistema diferentes em %d (repetir entre sistemas distantes é permitido, o id não repete)", systemNames.size(), systems.size());
        StringBuilder sample = new StringBuilder("       amostra:");
        for (int i = 0; i < 14; i++) sample.append(' ').append(systems.get(i * 31 % systems.size()).planets().isEmpty() ? systems.get(i * 31 % systems.size()).name() : systems.get(i * 31 % systems.size()).planets().get(0).name());
        line("%s", sample);
    }

    private void themes(String what, Catalog c, List<Model.Planet> worlds, double floor) {
        Map<String, Integer> count = new TreeMap<>();
        for (Catalog.Theme t : c.themes) if (!t.requires().contains("earthlike")) count.put(t.id(), 0);
        for (Model.Planet p : worlds) count.computeIfPresent(p.surface().theme().id(), (k, v) -> v + 1);
        int min = Collections.min(count.values()), max = Collections.max(count.values());
        double lo = 100.0 * min / worlds.size(), hi = 100.0 * max / worlds.size();
        check("distribuição dos temas, " + what, lo >= floor && hi <= 10, String.format(Locale.ROOT, "%d mundos, %d temas, menor %.2f%%, maior %.2f%%", worlds.size(), count.size(), lo, hi));
        StringBuilder sb = new StringBuilder("       ");
        count.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).forEach(e -> sb.append(String.format(Locale.ROOT, "%s %.1f%%, ", e.getKey(), 100.0 * e.getValue() / worlds.size())));
        line("%s", sb.substring(0, sb.length() - 2));
    }

    /** Todo ponto de temperatura x gravidade que o gerador pode sortear tem tema, mesmo sem trava de maré e sem lua. */
    private void coverage(Catalog c) {
        SurfaceMaker maker = new SurfaceMaker(c);
        Catalog.StarType star = c.stars.get(0);
        int empty = 0, points = 0, thin = 0;
        String first = "";
        for (boolean moon : new boolean[]{false, true}) {
            Range g = moon ? c.moons.range("gravity") : new Range(c.sizes.get(0).gravity().min(), c.sizes.get(2).gravity().max());
            for (int i = 0; i <= 100; i++) for (int j = 0; j <= 225; j++) {
                double celsius = c.climate.num("min_c") + j * 5;
                if (celsius > c.climate.num("max_c")) continue;
                points++;
                int n = maker.candidates(new SurfaceMaker.Site(moon, false, false, g.lerp(i / 100.0), celsius, star, false, false, false, null)).size();
                if (n < 3) thin++;
                if (n == 0 && empty++ == 0) first = String.format(Locale.ROOT, " (primeiro: %s %.2f g, %.0f °C)", moon ? "lua" : "planeta", g.lerp(i / 100.0), celsius);
            }
        }
        check("cobertura", empty == 0, empty + " de " + points + " combinações de gravidade e temperatura sem tema" + first + "; " + thin + " com menos de 3 temas");
    }

    private void creatures(Catalog c, List<Model.Planet> all) {
        int few = 0, broken = 0, total = 0, noAttack = 0, sameBody = 0, tall = 0;
        Set<String> looks = new HashSet<>();
        Map<Integer, Integer> perWorld = new TreeMap<>();
        for (Model.Planet p : all) {
            Model.Surface s = p.surface();
            perWorld.merge(s.creatures().size(), 1, Integer::sum);
            if (s.creatures().size() < 8) few++;
            Set<String> bodies = new HashSet<>(), names = new HashSet<>();
            for (Model.Creature m : s.creatures()) {
                total++;
                looks.add(m.body().id() + m.head().id() + m.back().id() + m.pattern().id());
                if (!bodies.add(m.body().id() + m.niche()) || !names.add(m.name())) sameBody++;
                boolean ok = m.body().gravity().contains(p.gravity()) && m.head().mounts().contains(m.body().headMount())
                        && m.back().mounts().stream().anyMatch(m.body().backMounts()::contains) && m.pattern().skins().contains(m.skin())
                        && !(m.medium().equals("air") && s.pressure() < c.airMinPressure) && !(m.medium().equals("water") && (s.sea() == null || !s.sea().fluid().swim()))
                        && s.pressure() >= m.back().minPressure() && p.gravity() <= m.back().maxGravity();
                if (!ok) broken++;
                if (m.attack() == null && !c.niches.get(m.niche()).temper().equals("pacífico")) noAttack++;
                if (p.gravity() > 1.3 && m.height() > 2) tall++;
            }
        }
        check("criaturas", few + broken + noAttack + sameBody + tall == 0, String.format("%d bichos; %d mundos com menos de 8, %d montagens quebradas, %d bravos sem ataque, %d corpos no mesmo ofício ou nomes repetidos no mundo, %d altos demais para a gravidade",
                total, few, broken, noAttack, sameBody, tall));
        line("       %d combinações diferentes de corpo, cabeça, dorso e pele; espécies por mundo: %s", looks.size(), perWorld);
    }

    /** Todo mundo tem ar que soma 100, plantas, formações e minérios; e dois mundos quase nunca se parecem. */
    private void nature(Catalog c, List<Model.Planet> all) {
        int gas = 0, flora = 0, wood = 0, rocks = 0, ores = 0, breath = 0, arcane = 0, unfit = 0;
        Map<Integer, Integer> plants = new TreeMap<>();
        Map<String, Integer> life = new TreeMap<>(), twists = new TreeMap<>();
        Map<String, Integer> looks = new TreeMap<>();
        for (Model.Planet p : all) {
            Model.Surface s = p.surface();
            Model.Nature n = s.nature();
            double sum = n.gases().values().stream().mapToDouble(v -> v).sum();
            if (s.pressure() > 0.03 && Math.abs(sum - 100) > 1e-6) gas++;
            if (s.atmosphere().breathable()) {
                breath++;
                if (n.conditions().o2() < 16 || n.conditions().o2() > 35) gas++;
                if (n.flora().stream().noneMatch(g -> g.kind().use().contains("adeira"))) wood++;
            }
            plants.merge(n.flora().size(), 1, Integer::sum);
            if (n.flora().size() < 5) flora++;
            if (n.formations().size() < 3) rocks++;
            if (s.ores().size() < 6) ores++;
            if (n.arcane() != null) arcane++;
            for (Model.Growth g : n.flora()) if (!g.kind().when().fits(n.conditions())) unfit++;
            n.life().forEach(r -> life.merge(r.id(), 1, Integer::sum));
            twists.merge(n.twist().id(), 1, Integer::sum);
            looks.merge(s.theme().id() + n.formations().stream().map(g -> g.kind().id()).sorted().toList() + n.flora().stream().map(g -> g.kind().id()).sorted().toList()
                    + s.ores().stream().map(Catalog.Ore::id).sorted().toList(), 1, Integer::sum);
        }
        check("natureza", gas + flora + wood + rocks + ores + unfit == 0, String.format(Locale.ROOT, "%d ares errados, %d mundos com menos de 5 plantas, %d de %d respiráveis sem madeira, "
                + "%d com menos de 3 formações, %d com menos de 6 minérios, %d plantas fora do lugar", gas, flora, wood, breath, rocks, ores, unfit));
        double alike = 100.0 * (all.size() - looks.size()) / all.size();
        check("mundos diferentes", alike < 0.5, String.format(Locale.ROOT, "%.3f%% repetem ao mesmo tempo tema, formações, plantas e minérios de outro", alike));
        double share = 100.0 * arcane / all.size();
        check("vaga de magia", share > 25 && share < 40, String.format(Locale.ROOT, "em %.1f%% dos mundos (alvo perto de 33)", share));
        line("       plantas por mundo: %s", plants);
        line("       regras de vida: %s", percent(life, all.size()));
        line("       mudança geral: %s", percent(twists, all.size()));
    }

    private void wormholes(UniverseGenerator gen, List<Model.StarSystem> systems) {
        int count = 0, oneWay = 0, near = 0;
        double far = 0;
        for (Model.StarSystem s : systems) {
            Model.Wormhole w = s.wormhole();
            if (w == null) continue;
            count++;
            BodyId b = BodyId.parse(w.other());
            Model.StarSystem o = gen.system(b.x(), b.y(), b.z(), b.system());
            if (o.wormhole() == null || !o.wormhole().other().equals(s.id())) oneWay++;
            if (w.orbitU() > 190_000 || s.planets().stream().anyMatch(p -> w.orbitU() < p.orbitU() + p.halfWidthU() + 100)) near++;
            far = Math.max(far, Math.sqrt(Math.pow(o.positionLy()[0] - s.positionLy()[0], 2) + Math.pow(o.positionLy()[1] - s.positionLy()[1], 2) + Math.pow(o.positionLy()[2] - s.positionLy()[2], 2)));
        }
        double every = (double) systems.size() / Math.max(1, count);
        check("buracos de minhoca", oneWay + near == 0 && every > 28 && every < 55, String.format(Locale.ROOT, "1 a cada %.0f sistemas (alvo 40); %d sem volta, %d perto demais de um corpo; o mais comprido liga %.0f anos-luz", every, oneWay, near, far));
    }

    /** Quantos mundos têm povo, se ninguém está pelado no vácuo, e se a órbita de espera não bate em nada. */
    private void peoples(UniverseGenerator gen, List<Model.StarSystem> systems, List<Model.Planet> all) {
        int own = 0, naked = 0, noOffer = 0, tight = 0, giants = 0, elui = 0, hostile = 0;
        double tightest = 1e9;
        Map<String, Integer> known = new TreeMap<>();
        Set<String> looks = new HashSet<>();
        for (Model.Planet p : all) {
            Model.People q = p.surface().people();
            if (q == null) continue;
            if (!q.own()) { known.merge(q.id(), 1, Integer::sum); continue; }
            own++;
            Model.Folk f = q.folk();
            looks.add(f.body() + "/" + f.head() + "/" + f.limbs() + "/" + f.skin() + "/" + f.clothes() + "/" + f.technology());
            if (p.surface().pressure() < 0.05 && !List.of("sealed_suit", "mineral_crust").contains(f.clothes())) naked++;
            if (p.surface().ores().stream().noneMatch(o -> o.drops().equals(f.offers()))) noOffer++;
            if (f.mood().id().equals("hostile")) hostile++;
        }
        for (Model.StarSystem s : systems) for (Model.Planet p : s.planets()) {
            if (p.giant() != null) { giants++; if (gen.giantPeople(p) != null) elui++; }
            double at = Export.parking(p), edge = p.ring() == null ? p.radiusU() : p.ring().outerU();
            double room = Math.min(at - edge, p.moons().isEmpty() ? 1e9 : p.moons().get(0).orbitU() - p.moons().get(0).radiusU() - at);
            tightest = Math.min(tightest, room);
            if (room < 15) tight++;
        }
        double share = 100.0 * own / all.size();
        int guests = known.values().stream().mapToInt(i -> i).sum();
        check("povos", Math.abs(share - 12.5) < 1.5 && naked + noOffer == 0, String.format(Locale.ROOT,
                "%.1f%% dos mundos com povo próprio (alvo 12.5), %d aparências diferentes em %d, %d hostis; %.1f%% com povo conhecido; %d sem roupa no vácuo, %d sem o que trocar; Elui em %.1f%% dos gigantes",
                share, looks.size(), own, hostile, 100.0 * guests / all.size(), naked, noOffer, 100.0 * elui / Math.max(1, giants)));
        line("       povos conhecidos: %s", known);
        check("órbita de espera", tight == 0, String.format(Locale.ROOT, "%d planetas com menos de 15 u de folga; menor folga %.0f u", tight, tightest));
    }

    private void rares(List<Model.StarSystem> systems) {
        Map<String, Integer> count = new TreeMap<>();
        int wrongStar = 0, orphan = 0;
        for (Model.StarSystem s : systems) {
            Set<String> hosts = new HashSet<>(Set.of(s.id() + "/orbit"));
            s.belts().forEach(b -> hosts.add(b.id()));
            s.landable().forEach(p -> hosts.add(p.id()));
            for (Model.RareFind r : s.rares()) {
                count.merge(r.rare().id(), 1, Integer::sum);
                if (!hosts.contains(r.hostId())) orphan++;
                if (r.rare().id().equals("strange_matter") && !List.of("neutron", "pulsar", "black_hole").contains(s.star().type().id())) wrongStar++;
            }
        }
        double warp = (double) count.getOrDefault("dobra_crystal", 0) / systems.size();
        check("dobra_crystal", warp > 0.145 && warp < 0.19, String.format(Locale.ROOT, "em %.1f%% dos sistemas, 1 a cada %.1f (alvo: 1 a cada 6)", warp * 100, 1 / warp));
        check("strange_matter", wrongStar == 0 && count.getOrDefault("strange_matter", 0) > 0, count.get("strange_matter") + " sistemas, " + wrongStar + " fora de estrela de nêutrons, pulsar ou buraco negro; " + orphan + " raros sem lugar");
        StringBuilder sb = new StringBuilder("       raros, % dos sistemas:");
        count.forEach((k, v) -> sb.append(String.format(Locale.ROOT, " %s %.2f,", k, 100.0 * v / systems.size())));
        line("%s", sb.substring(0, sb.length() - 1));
    }

    /** 2000 pontos de partida ao acaso, perto e longe: a até 1 setor de distância tem de haver sistema com pouso e combustível. */
    private void starts(UniverseGenerator gen, Catalog c) {
        Random random = new Random(7);
        int without = 0, noFuel = 0, harsh = 0, natural = 0, starts = 2000;
        double sum = 0, worst = 0;
        for (int n = 0; n < starts; n++) {
            int span = n % 2 == 0 ? 6 : 1_000_000;
            int x = random.nextInt(2 * span) - span, y = random.nextInt(2 * span) - span, z = random.nextInt(2 * span) - span;
            Model.StarSystem haven = null;
            boolean other = false;
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                int count = gen.systemCount(x + dx, y + dy, z + dz);
                for (int i = 0; i < count; i++) {
                    if (other && !(i == 0 && gen.haven(x + dx, y + dy, z + dz))) continue;
                    Model.StarSystem s = gen.system(x + dx, y + dy, z + dz, i);
                    if (s.haven() && haven == null) haven = s;
                    if (!s.haven() && !s.landable().isEmpty() && !s.fuelSources(c.giantFuel).isEmpty()) other = true;
                }
            }
            if (other) natural++;
            if (haven == null || haven.landable().isEmpty()) {
                without++;
                continue;
            }
            if (haven.fuelSources(c.giantFuel).isEmpty()) noFuel++;
            Model.Planet first = haven.planets().get(0);
            Range suit = c.climate.range("suit_c");
            if (first.surface() == null || !suit.contains(first.surface().day()) || !suit.contains(first.surface().night()) || first.gravity() > 1.3) harsh++;
            double size = c.sector.num("size_ly");
            double dx = haven.positionLy()[0] - (x + 0.5) * size, dy = haven.positionLy()[1] - (y + 0.5) * size, dz = haven.positionLy()[2] - (z + 0.5) * size;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            sum += d;
            worst = Math.max(worst, d);
        }
        check("região de partida", without + noFuel + harsh == 0, String.format(Locale.ROOT, "%d partidas: %d sem refúgio a 1 setor, %d sem combustível, %d com pouso duro; distância média %.1f anos-luz, maior %.1f",
                starts, without, noFuel, harsh, sum / starts, worst));
        line("       mesmo sem contar refúgios, %d de %d partidas têm outro sistema com pouso e combustível", natural, starts);
    }

    /** Sementes diferentes dão universos diferentes, e outras sementes também não quebram. */
    private void seeds(Catalog c) {
        int broken = 0, equal = 0;
        for (long seed : new long[]{0, 1, -1, Long.MAX_VALUE, Long.MIN_VALUE, 42}) {
            UniverseGenerator g = new UniverseGenerator(seed, c), h = new UniverseGenerator(seed + 1, c);
            for (int n = 0; n < 500; n++) {
                try {
                    if (Export.fingerprint(g.system(n + 1, 0, -n, 0), c).equals(Export.fingerprint(h.system(n + 1, 0, -n, 0), c))) equal++;
                } catch (RuntimeException e) {
                    broken++;
                }
            }
        }
        check("outras sementes", broken + equal == 0, "6 sementes x 500 sistemas: " + broken + " erros, " + equal + " sistemas iguais entre sementes vizinhas");
    }

    /** O espaço não acaba: sistemas muito longe do Sol existem, são os mesmos na segunda conta e não repetem os de perto. */
    private void endless(Catalog c) {
        UniverseGenerator g = new UniverseGenerator(SEED, c), h = new UniverseGenerator(SEED, c);
        int broken = 0, moved = 0, worlds = 0;
        Set<String> seen = new HashSet<>();
        int[] far = {1_000, 50_000, 1_000_000, 100_000_000, 1_000_000_000};
        for (int d : far) for (int n = 0; n < 200; n++) {
            int x = (n & 1) == 0 ? d + n : -d - n, y = (n & 2) == 0 ? n : -d / 2 + n, z = (n & 4) == 0 ? d / 3 + n : -d + n;
            try {
                for (int i = 0; i < g.systemCount(x, y, z); i++) {
                    Model.StarSystem s = g.system(x, y, z, i);
                    if (!Export.fingerprint(s, c).equals(Export.fingerprint(h.system(x, y, z, i), c))) moved++;
                    for (Model.Planet p : s.landable()) {
                        worlds++;
                        seen.add(p.name() + p.gravity() + p.temperature());
                        if (!g.body(p.id()).equals(p)) moved++;
                    }
                }
            } catch (RuntimeException e) {
                broken++;
            }
        }
        check("sem fim", broken + moved == 0 && seen.size() == worlds, String.format(Locale.ROOT, "%d mundos em setores de mil a 1 bilhão de distância do Sol: %d erros, %d mudaram na segunda conta, %d repetidos",
                worlds, broken, moved, worlds - seen.size()));
    }

    /** Prima da Terra é rara, passa em todas as medidas e dá para recomeçar a vida nela. */
    private void cousins(Catalog c, List<Model.StarSystem> systems, List<Model.Planet> planets, List<Model.Planet> all) {
        int near = 0, wrong = 0, poor = 0;
        double lowest = 100, bestOther = 0;
        List<Model.Planet> found = new ArrayList<>();
        Map<String, Integer> kinds = new TreeMap<>(), missed = new TreeMap<>();
        for (Model.Planet p : all) {
            Model.Surface s = p.surface();
            boolean earthlike = s.theme().requires().contains("earthlike");
            if (!p.cousin()) {
                bestOther = Math.max(bestOther, p.earth().percent());
                if (earthlike) {
                    near++;
                    p.earth().off().forEach(k -> missed.merge(k, 1, Integer::sum));
                }
                continue;
            }
            found.add(p);
            kinds.merge(s.theme().namePt(), 1, Integer::sum);
            lowest = Math.min(lowest, p.earth().percent());
            Conditions k = s.nature().conditions();
            if (p.moon() || p.locked() || !s.atmosphere().breathable() || Math.abs(p.gravity() - 1) > 0.1 || Math.abs(k.pressure() - 1) > 0.15 || Math.abs(k.o2() - 21) > 2.5
                    || Math.abs(p.temperature() - 15) > 6 || Math.abs(p.dayTicks() - 24000) > 3000 || !s.sea().fluid().id().equals("water")) wrong++;
            boolean ores = c.earth.guaranteedOres().stream().allMatch(id -> s.ores().stream().anyMatch(o -> o.id().equals(id)));
            boolean wood = s.nature().flora().stream().anyMatch(f -> f.kind().use().contains("adeira")), seed = s.nature().flora().stream().anyMatch(f -> f.kind().id().equals("grass"));
            boolean meat = s.creatures().stream().anyMatch(m -> m.drops().stream().anyMatch(d -> d.id().equals("alien_meat")));
            if (!ores || !wood || !seed || !meat || s.danger() > 2) poor++;
        }
        double every = found.isEmpty() ? Double.POSITIVE_INFINITY : (double) systems.size() / found.size();
        check("primas da Terra", !found.isEmpty() && every >= 200 && every <= 1000 && wrong == 0 && poor == 0, String.format(Locale.ROOT,
                "%d em %d sistemas (1 a cada %.0f); %d fora das medidas, %d sem minério, madeira, semente ou carne; semelhança mínima %.1f%%; %d quase primas; a mais parecida que não é prima: %.1f%%",
                found.size(), systems.size(), every, wrong, poor, lowest, near, bestOther));
        line("       tipos %s; o que faltou às quase primas %s", kinds, missed);
        for (Model.Planet p : found.subList(0, Math.min(5, found.size()))) line("       %s %s", p.id(), p.name());
    }

    private void statistics(Catalog c, List<Model.StarSystem> systems, List<Model.Planet> planets, List<Model.Planet> all) {
        Map<String, Integer> stars = new TreeMap<>(), danger = new TreeMap<>();
        int binary = 0, belts = 0, empty = 0, dry = 0, breathable = 0, locked = 0, rings = 0, giants = 0;
        for (Model.StarSystem s : systems) {
            stars.merge(s.star().type().id(), 1, Integer::sum);
            if (s.companion() != null) binary++;
            belts += s.belts().size();
            if (s.landable().isEmpty()) empty++;
            if (s.fuelSources(c.giantFuel).isEmpty()) dry++;
            for (Model.Planet p : s.planets()) {
                if (p.ring() != null) rings++;
                if (p.giant() != null) giants++;
                if (p.locked()) locked++;
            }
        }
        for (Model.Planet p : all) {
            danger.merge("nível " + p.surface().danger(), 1, Integer::sum);
            if (p.surface().atmosphere().breathable()) breathable++;
        }
        double n = systems.size();
        double neutron = 100.0 * (stars.getOrDefault("neutron", 0) + stars.getOrDefault("pulsar", 0)) / n, hole = 100.0 * stars.getOrDefault("black_hole", 0) / n;
        check("nêutrons e buracos negros", neutron > 3 && neutron < 6 && hole > 1.5 && hole < 3.5, String.format(Locale.ROOT, "nêutrons e pulsares %.2f%% (alvo 3 a 6), buracos negros %.2f%% (alvo 1,5 a 3,5)", neutron, hole));
        line("");
        line("Números gerais (não são teste):");
        line("  estrelas: %s", percent(stars, n));
        line("  binárias %.1f%%; planetas por sistema %.2f (gigantes: %d); luas por sistema %.2f; cinturões por sistema %.2f; %d planetas com anel", 100 * binary / n,
                (planets.size() + giants) / n, giants, (all.size() - planets.size()) / n, belts / n, rings);
        line("  sistemas sem nenhum pouso %.2f%%; sem combustível %.2f%%", 100 * empty / n, 100 * dry / n);
        line("  mundos com ar respirável %.2f%%; planetas com uma face presa na estrela %.2f%% dos de pouso", 100.0 * breathable / all.size(), 100.0 * locked / planets.size());
        line("  perigo: %s", percent(danger, all.size()));
    }

    private static String percent(Map<String, Integer> m, double n) {
        StringBuilder sb = new StringBuilder();
        m.forEach((k, v) -> sb.append(sb.isEmpty() ? "" : ", ").append(k).append(String.format(Locale.ROOT, " %.1f%%", 100 * v / n)));
        return sb.toString();
    }

    /** Doze sistemas: um refúgio, um de cada tipo especial de estrela e o resto variado. */
    private static String examples(Catalog c) {
        UniverseGenerator gen = new UniverseGenerator(SEED, c);
        List<String> wanted = new ArrayList<>(List.of("haven", "black_hole", "pulsar", "neutron", "red_giant", "white_dwarf", "blue_star", "white_star", "binary", "red_dwarf", "orange_star", "dobra_crystal"));
        List<Object> out = new ArrayList<>();
        for (int n = 1; !wanted.isEmpty() && n < 4000; n++) {
            Model.StarSystem s = gen.system(n % 17 - 8, n / 17 % 5, n / 85 + 1, 0);
            if (s.landable().size() < 2 || s.landable().size() > 6) continue;
            String kind = s.haven() ? "haven" : s.companion() != null ? "binary" : wanted.contains(s.star().type().id()) ? s.star().type().id()
                    : s.rares().stream().anyMatch(r -> r.rare().id().equals("dobra_crystal")) ? "dobra_crystal" : "";
            if (wanted.remove(kind)) out.add(Export.system(s, c));
        }
        Map<String, Object> root = new TreeMap<>();
        root.put("seed", SEED);
        root.put("systems", out);
        return Json.write(root, 4) + "\n";
    }

    private void check(String name, boolean ok, String detail) {
        if (!ok) failures++;
        line("%s  %s: %s", ok ? "PASSOU" : "FALHOU", name, detail);
    }

    private void line(String format, Object... args) {
        String s = args.length == 0 ? format : String.format(Locale.ROOT, format, args);
        report.append(s).append('\n');
        System.out.println(s);
    }
}
