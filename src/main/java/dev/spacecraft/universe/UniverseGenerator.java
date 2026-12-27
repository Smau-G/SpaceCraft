package dev.spacecraft.universe;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * O universo inteiro como função de (semente, setor, índice). Sem estado: pode ser chamado de qualquer
 * thread e em qualquer ordem. Gerar um sistema não olha para nenhum outro.
 */
public final class UniverseGenerator {
    /** Muda só quando a conta muda; vai junto com o que for salvo. */
    public static final int VERSION = 3;

    private final Catalog catalog;
    private final Seed root;
    private final NameMaker names;
    private final SurfaceMaker surfaces;

    public UniverseGenerator(long universeSeed, Catalog catalog) {
        this.catalog = catalog;
        this.root = new Seed(universeSeed).with("spacecraft");
        this.names = new NameMaker(catalog);
        this.surfaces = new SurfaceMaker(catalog);
    }

    Catalog catalog() {
        return catalog;
    }

    // ---------------------------------------------------------------- setores

    public int systemCount(int x, int y, int z) {
        if (reserved(x, y, z)) return 0;
        List<Catalog.Weighted> counts = catalog.sector.list("systems").stream()
                .map(j -> new Catalog.Weighted(Integer.toString((int) j.num("count")), j.num("weight"))).toList();
        return Integer.parseInt(Pick.weighted(at("count", x, y, z), counts, Catalog.Weighted::id, Catalog.Weighted::weight).id());
    }

    public boolean reserved(int x, int y, int z) {
        for (Json j : catalog.sector.list("reserved")) {
            List<Json> p = j.list();
            if (p.get(0).num() == x && p.get(1).num() == y && p.get(2).num() == z) return true;
        }
        return false;
    }

    /** Cada cubo de setores tem um setor refúgio: o sistema 0 dele sempre tem pouso ameno e combustível. */
    public boolean haven(int x, int y, int z) {
        int size = (int) catalog.sector.num("haven_cell"), total = size * size * size;
        int cx = Math.floorDiv(x, size), cy = Math.floorDiv(y, size), cz = Math.floorDiv(z, size);
        int start = (int) (at("haven", cx, cy, cz).unit() * total);
        for (int i = 0; i < total; i++) {
            int n = (start + i) % total;
            int hx = cx * size + n % size, hy = cy * size + n / size % size, hz = cz * size + n / (size * size);
            if (!reserved(hx, hy, hz)) return hx == x && hy == y && hz == z;
        }
        return false;
    }

    /** Setor refúgio de um cubo. */
    private int[] havenOf(int cx, int cy, int cz) {
        int size = (int) catalog.sector.num("haven_cell");
        for (int i = 0; i < size * size * size; i++) {
            int x = cx * size + i % size, y = cy * size + i / size % size, z = cz * size + i / (size * size);
            if (haven(x, y, z)) return new int[]{x, y, z};
        }
        return null;
    }

    /**
     * Refúgios de um bloco de 16x16x16 cubos se ligam aos pares: o par de cada um é o número dele XOR um número do bloco,
     * então a ida e a volta dão no mesmo lugar sem precisar guardar nada.
     */
    private Model.Wormhole wormhole(int x, int y, int z, List<Model.Planet> planets, List<Model.Belt> belts) {
        int size = (int) catalog.sector.num("haven_cell");
        int cx = Math.floorDiv(x, size), cy = Math.floorDiv(y, size), cz = Math.floorDiv(z, size);
        Seed block = at("wormholes", cx >> 4, cy >> 4, cz >> 4);
        int mask = 1 + (int) (block.unit("mask") * 4095);
        int me = (cx & 15) | (cy & 15) << 4 | (cz & 15) << 8, other = me ^ mask;
        if (!block.with(Math.min(me, other)).chance("open", catalog.orbits.num("wormhole_chance_per_haven"))) return null;
        int[] to = havenOf(cx & ~15 | other & 15, cy & ~15 | other >> 4 & 15, cz & ~15 | other >> 8);
        if (to == null) return null;
        double edge = 0; // fica depois do último corpo, longe de qualquer órbita
        for (Model.Planet p : planets) edge = Math.max(edge, p.orbitU() + p.halfWidthU());
        for (Model.Belt b : belts) edge = Math.max(edge, b.orbitU() + b.halfWidthU());
        Seed here = at("wormhole", x, y, z);
        return new Model.Wormhole(BodyId.system(to[0], to[1], to[2], 0), Math.min(edge + 3000 + 6000 * here.unit("gap"), 189_000), 360 * here.unit("phase"), 60);
    }

    private Seed at(String what, int x, int y, int z) {
        return root.with(what).with(x).with(y).with(z);
    }

    // ---------------------------------------------------------------- busca por id

    /** Planeta ou lua pelo id, ou null se não existir neste universo. */
    public Model.Planet body(String id) {
        BodyId b = BodyId.parse(id);
        if (b.belt() > 0 || b.system() < 0 || b.system() >= systemCount(b.x(), b.y(), b.z())) return null;
        List<Model.Planet> planets = system(b.x(), b.y(), b.z(), b.system()).planets();
        if (b.planet() < 1 || b.planet() > planets.size()) return null;
        Model.Planet p = planets.get(b.planet() - 1);
        if (b.moon() == 0) return p;
        return b.moon() < 0 || b.moon() > p.moons().size() ? null : p.moons().get(b.moon() - 1);
    }

    /**
     * O único disco de um mundo gerado: lugar (frações da volta e da largura do mundo, 0 a 1) e a semente da sinfonia.
     * Só depende do id do corpo.
     */
    public Model.Disc disc(String bodyId) {
        Seed s = root.with("disc").with(bodyId);
        return new Model.Disc(s.unit("x"), 0.15 + 0.7 * s.unit("z"), s.with("music").state());
    }

    /** Povo que vive nas nuvens de um gigante gerado, ou null. */
    public String giantPeople(Model.Planet p) {
        return p.giant() != null && root.with("giant_people").with(p.id()).unit() < catalog.people.giantChance() ? catalog.people.giantPeople() : null;
    }

    // ---------------------------------------------------------------- sistema

    public Model.StarSystem system(int x, int y, int z, int index) {
        if (index < 0 || index >= systemCount(x, y, z)) throw new IllegalArgumentException("Não há sistema " + BodyId.system(x, y, z, index));
        Seed s = at("system", x, y, z).with(index);
        String id = BodyId.system(x, y, z, index);
        boolean haven = index == 0 && haven(x, y, z);
        Json rule = catalog.orbits;

        Model.Star star = star(s.with("star"), catalog.stars.stream().filter(t -> !haven || t.danger() == 0).toList());
        Model.Star companion = null;
        double separation = 0;
        if (star.type().canBeBinary() && s.chance("binary", rule.num("binary_chance"))) {
            companion = star(s.with("companion"), catalog.stars.stream().filter(t -> t.canBeBinary() && t.light().max() <= star.type().light().max()).toList());
            separation = (star.radiusU() + companion.radiusU()) * s.in("separation", rule.range("binary_separation_radii"));
        }
        double light = star.light() + (companion == null ? 0 : companion.light());

        Seed naming = s.with("name");
        Catalog.Family family = names.family(naming);
        Set<String> taken = new HashSet<>(); // só para perguntar "já existe?", nunca percorrido
        String name;
        if (naming.chance("catalog", catalog.names.num("catalog_chance"))) taken.add(name = names.catalogNumber(naming));
        else name = names.unique(naming.with("star"), family, taken);

        List<Model.Planet> planets = new ArrayList<>();
        List<Model.Belt> belts = new ArrayList<>();
        layOut(s, id, name, haven, star, companion, separation, light, family, taken, planets, belts);
        double size = catalog.sector.num("size_ly");
        double[] position = {(x + s.unit("px")) * size, (y + s.unit("py")) * size, (z + s.unit("pz")) * size};
        List<Model.RareFind> rares = rares(s.with("rares"), id, star.type(), companion != null, planets, belts);
        return new Model.StarSystem(id, x, y, z, index, name, position, star, companion, separation, haven,
                haven ? wormhole(x, y, z, planets, belts) : null, List.copyOf(planets), List.copyOf(belts), rares);
    }

    private Model.Star star(Seed s, List<Catalog.StarType> options) {
        Catalog.StarType t = Pick.weighted(s.with("type"), options, Catalog.StarType::id, Catalog.StarType::weight);
        double u = s.unit("size"); // a mais brilhante do tipo é também a maior e a mais quente
        return new Model.Star(t, t.light().lerp(u), t.radius().lerp(u), t.kelvin().lerp(u));
    }

    /** Põe planetas e cinturões de dentro para fora. Cada um começa depois da borda do anterior. */
    private void layOut(Seed s, String id, String systemName, boolean haven, Model.Star star, Model.Star companion, double separation, double light,
                        Catalog.Family family, Set<String> taken, List<Model.Planet> planets, List<Model.Belt> belts) {
        Json rule = catalog.orbits;
        double au = rule.num("au_u"), gap = rule.num("gap_u"), farthest = rule.num("max_u");
        double unitAu = au * Math.sqrt(light); // aqui a luz é igual à que a Terra recebe
        double edge = companion == null ? star.radiusU() : separation + star.radiusU() + companion.radiusU();
        double next = Math.max(rule.num("min_u"), Math.max(edge * rule.num("min_star_radii"),
                unitAu * s.in("first", haven ? new Range(1.15, 1.3) : rule.range("first_au_per_sqrt_light"))));
        double lastEdge = edge;
        int bodies = 0;
        int slots = Math.max(haven ? 2 : 1, s.intIn("slots", star.type().planets()));
        List<Slot> plan = new ArrayList<>();
        for (int i = 0; i < slots; i++) {
            Seed slot = s.with("slot").with(i);
            boolean refuel = haven && i == 1; // no refúgio, a segunda órbita sempre tem combustível
            boolean belt = refuel ? slot.chance("refuel_belt", 0.5) : i > 0 && slot.chance("belt", rule.num("belt_chance"));
            Catalog.SizeClass size = belt ? null : sizeClass(slot.with("class"), baseCelsius(light, next / au), haven && i == 0 ? "rocky" : refuel ? "giant" : null);
            double radius = belt ? 0 : slot.in("radius", size.radius());
            Moonlets moons = belt ? null : moonlets(slot, size, radius);
            double half = belt ? slot.in("belt_width", rule.range("belt_half_width_u")) : moons.reach();
            double orbit = Math.max(next, lastEdge + gap + half);
            bodies += 1 + (belt ? 0 : moons.orbits().size());
            if ((orbit + half > farthest || bodies > rule.num("max_bodies")) && i >= (haven ? 2 : 1)) break;
            plan.add(new Slot(slot, belt, refuel, size, radius, moons, orbit, half));
            lastEdge = orbit + half;
            next = orbit * slot.in("spacing", rule.range("spacing"));
        }
        boolean anyBelt = plan.stream().anyMatch(Slot::belt);
        List<String> themes = new ArrayList<>();
        for (Slot p : plan) {
            double celsius = baseCelsius(light, p.orbit() / au);
            if (p.belt()) {
                Catalog.BeltType type = p.refuel() ? catalog.belts.stream().filter(b -> b.fuel() != null).findFirst().orElseThrow()
                        : Pick.weighted(p.seed().with("belt_type"), catalog.belts, Catalog.BeltType::id, Catalog.BeltType::weight);
                belts.add(new Model.Belt(id + "/c" + (belts.size() + 1), "Cinturão de " + systemName, type, p.orbit(), p.half(), celsius));
            } else {
                planets.add(planet(p, id + "/" + (planets.size() + 1), celsius, p.orbit() / unitAu, star, companion != null, anyBelt, haven, family, taken, themes));
            }
        }
    }

    private record Slot(Seed seed, boolean belt, boolean refuel, Catalog.SizeClass size, double radius, Moonlets moons, double orbit, double half) {}

    /** Anel e luas de um planeta, medidos do centro dele. */
    private record Moonlets(Model.Ring ring, List<Double> orbits, List<Double> radii, double reach) {}

    /** Temperatura sem efeito estufa. */
    private double baseCelsius(double light, double distanceAu) {
        return catalog.climate.num("base_k") * Math.sqrt(Math.sqrt(light)) / Math.sqrt(distanceAu) - 273.15;
    }

    private Catalog.SizeClass sizeClass(Seed s, double celsius, String forced) {
        if (forced != null) return catalog.sizes.stream().filter(c -> c.id().equals(forced)).findFirst().orElseThrow();
        Range mild = catalog.climate.range("mild_c");
        return Pick.weighted(s, catalog.sizes, Catalog.SizeClass::id, c -> celsius > mild.max() ? c.hot() : celsius < mild.min() ? c.cold() : c.mild());
    }

    private Moonlets moonlets(Seed s, Catalog.SizeClass size, double radius) {
        Model.Ring ring = s.chance("ring", size.ringChance()) ? new Model.Ring(radius * 1.35, radius * (1.7 + 0.7 * s.unit("ring_width"))) : null;
        double edge = ring == null ? radius : ring.outerU();
        List<Double> orbits = new ArrayList<>(), radii = new ArrayList<>();
        int count = s.intIn("moons", size.moons());
        for (int i = 0; i < count; i++) {
            Seed m = s.with("moon").with(i);
            double r = Math.min(m.in("radius", catalog.moons.range("radius_u")), radius * 0.45);
            double orbit = edge + r + m.in("gap", catalog.moons.range(i == 0 ? "first_gap_u" : "gap_u"));
            orbits.add(orbit);
            radii.add(r);
            edge = orbit + r;
        }
        return new Moonlets(ring, orbits, radii, edge);
    }

    private Model.Planet planet(Slot p, String id, double baseCelsius, double lightDistance, Model.Star star, boolean binary, boolean belt, boolean haven,
                                Catalog.Family family, Set<String> taken, List<String> themes) {
        Seed s = p.seed();
        String name = names.unique(s.with("name"), family, taken);
        boolean hasMoon = !p.moons().orbits().isEmpty(), giant = p.size().id().equals("giant");
        boolean locked = !giant && lightDistance < catalog.orbits.num("lock_au_per_sqrt_light") * 2
                && catalog.orbits.strings("lock_stars").contains(star.type().id()) && s.chance("lock", lockChance(lightDistance));
        EarthMatch.Twin twin = p.size().id().equals("rocky") && catalog.earth.sunLike(star) && !binary && catalog.earth.candidateBase().contains(baseCelsius)
                && s.chance("earthlike", catalog.earth.candidateChance()) ? EarthMatch.Twin.roll(s.with("twin"), catalog.earth) : null;
        locked &= twin == null;
        double gravity = twin != null ? twin.gravity() : s.in("gravity", p.size().gravity());
        int day = twin != null ? twin.dayTicks() : locked ? 0 : s.intIn("day", catalog.orbits.range("day_ticks"));
        double phase = 360 * s.unit("phase"), tilt = 60 * s.unit("tilt") * s.unit("tilt2");

        double celsius = baseCelsius;
        Catalog.GiantType giantType = null;
        int color = 0, bands = 0;
        Model.Surface surface = null;
        EarthMatch earth = null;
        if (giant) {
            giantType = Pick.weighted(s.with("giant"), catalog.giants.stream().filter(g -> g.temperature().contains(baseCelsius)).toList(),
                    Catalog.GiantType::id, Catalog.GiantType::weight);
            color = PaletteMaker.roll(s.with("horizon"), giantType.horizon(), java.util.Map.of()).rgb();
            bands = PaletteMaker.roll(s.with("bands"), giantType.bands(), java.util.Map.of()).rgb();
        } else {
            celsius = twin != null ? twin.temperature() : warmed(s, gravity, baseCelsius);
            surface = surfaces.make(s.with("surface"), id, new SurfaceMaker.Site(false, locked, hasMoon, gravity, celsius, star.type(), binary, belt, haven, twin), themes);
            themes.add(surface.theme().id());
            earth = EarthMatch.of(catalog.earth, star, false, locked, day, surface);
        }

        List<Model.Planet> moons = new ArrayList<>();
        for (int i = 0; i < p.moons().orbits().size(); i++) {
            Seed m = s.with("moon").with(i);
            double r = p.moons().radii().get(i), g = m.in("gravity", catalog.moons.range("gravity"));
            double moonCelsius = warmed(m, g, baseCelsius);
            String moonId = id + "/" + (i + 1);
            Model.Surface ms = surfaces.make(m.with("surface"), moonId, new SurfaceMaker.Site(true, false, false, g, moonCelsius, star.type(), binary, belt, haven, null), themes);
            themes.add(ms.theme().id());
            int moonDay = m.intIn("day", catalog.orbits.range("day_ticks"));
            moons.add(new Model.Planet(moonId, names.unique(m.with("name"), family, taken), true, null, p.moons().orbits().get(i), r, r,
                    360 * m.unit("phase"), 0, g, moonDay, false, moonCelsius, null, null, 0, 0, ms,
                    EarthMatch.of(catalog.earth, star, true, false, moonDay, ms), List.of()));
        }
        return new Model.Planet(id, name, false, p.size(), p.orbit(), p.half(), p.radius(), phase, tilt, gravity, day, locked, celsius,
                p.moons().ring(), giantType, color, bands, surface, earth, List.copyOf(moons));
    }

    /** Quanto mais perto da estrela, mais provável ter uma face sempre virada para ela. */
    private double lockChance(double lightDistance) {
        double near = catalog.orbits.num("lock_au_per_sqrt_light");
        return catalog.orbits.num("lock_chance") * (lightDistance <= near ? 1 : 2 - lightDistance / near);
    }

    private double warmed(Seed s, double gravity, double baseCelsius) {
        for (Json j : catalog.climate.list("greenhouse")) {
            if (gravity <= j.num("max_gravity")) {
                double c = baseCelsius + s.in("greenhouse", j.range("add"));
                return Math.max(catalog.climate.num("min_c"), Math.min(catalog.climate.num("max_c"), c));
            }
        }
        throw new IllegalStateException("greenhouse não cobre a gravidade " + gravity);
    }

    // ---------------------------------------------------------------- raros

    private List<Model.RareFind> rares(Seed s, String systemId, Catalog.StarType star, boolean binary, List<Model.Planet> planets, List<Model.Belt> belts) {
        List<Model.RareFind> out = new ArrayList<>();
        for (Catalog.Rare rare : catalog.rares) {
            Json c = rare.conditions();
            if (c.has("stars") && !c.strings("stars").contains(star.id())) continue;
            if (c.has("binary") && !binary) continue;
            Seed r = s.with(rare.id());
            if (!r.chance("present", rare.chance())) continue;
            List<String> hosts = new ArrayList<>();
            if (rare.place().contains("landable")) {
                for (Model.Planet p : planets) {
                    if (p.surface() != null && suits(c, p)) hosts.add(p.id());
                    for (Model.Planet m : p.moons()) if (suits(c, m)) hosts.add(m.id());
                }
            }
            if (rare.place().contains("belt") && !c.has("themes") && !c.has("hazards"))
                for (Model.Belt b : belts) if (!c.has("temperature") || c.range("temperature").contains(b.temperature())) hosts.add(b.id());
            if (hosts.isEmpty() && rare.place().contains("orbit")) hosts.add(systemId + "/orbit");
            if (!hosts.isEmpty()) out.add(new Model.RareFind(rare, Pick.any(r.with("host"), hosts, h -> h), r.intIn("amount", rare.perWorld())));
        }
        return out;
    }

    private static boolean suits(Json c, Model.Planet p) {
        if (c.has("temperature") && !c.range("temperature").contains(p.temperature())) return false;
        if (c.has("gravity") && !c.range("gravity").contains(p.gravity())) return false;
        if (c.has("themes") && !c.strings("themes").contains(p.surface().theme().id())) return false;
        return !c.has("hazards") || p.surface().hazards().stream().anyMatch(h -> c.strings("hazards").contains(h.id()));
    }
}
