package dev.spacecraft.universe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** O que o gerador devolve. Tudo imutável, pode ser lido de qualquer thread. */
public final class Model {
    private Model() {}

    public record StarSystem(String id, int x, int y, int z, int index, String name, double[] positionLy, Star star, Star companion,
                             double companionDistanceU, boolean haven, Wormhole wormhole, List<Planet> planets, List<Belt> belts, List<RareFind> rares) {
        /** Planetas e luas em que dá para pousar, na ordem das órbitas. */
        public List<Planet> landable() {
            List<Planet> out = new ArrayList<>();
            for (Planet p : planets) {
                if (p.surface() != null) out.add(p);
                out.addAll(p.moons());
            }
            return out;
        }

        /** Onde se arruma combustível neste sistema. Vazio = sistema seco. */
        public List<String> fuelSources(String giantFuel) {
            List<String> out = new ArrayList<>();
            for (Planet p : planets) if (p.giant() != null) out.add(p.id() + " " + giantFuel);
            for (Belt b : belts) if (b.type().fuel() != null) out.add(b.id() + " " + b.type().fuel());
            for (Planet p : landable()) for (Catalog.Ore o : p.surface().ores()) if (o.fuel()) out.add(p.id() + " " + o.drops());
            return out;
        }
    }

    public record Star(Catalog.StarType type, double light, double radiusU, double kelvin) {}

    /** Planeta ou lua. Gigante tem giant; mundo de pouso tem surface e earth. Lua não tem moons. */
    public record Planet(String id, String name, boolean moon, Catalog.SizeClass size, double orbitU, double halfWidthU, double radiusU,
                         double phaseDeg, double tiltDeg, double gravity, int dayTicks, boolean locked, double temperature,
                         Ring ring, Catalog.GiantType giant, int giantColor, int bandColor, Surface surface, EarthMatch earth, List<Planet> moons) {
        /** Prima da Terra: rara, só com todas as medidas muito perto das da Terra. */
        public boolean cousin() {
            return earth != null && earth.cousin();
        }
    }

    public record Ring(double innerU, double outerU) {}

    public record Belt(String id, String name, Catalog.BeltType type, double orbitU, double halfWidthU, double temperature) {}

    public record Surface(Catalog.Theme theme, Catalog.Atmosphere atmosphere, double pressure, double wind, double day, double night,
                          int radiation, int danger, int accessTier, Terrain terrain, Sea sea, Map<String, Integer> palette,
                          List<Catalog.Hazard> hazards, List<Creature> creatures, List<Catalog.Ore> ores, Map<String, Double> richness,
                          Map<String, Double> meteorsPerHour, People people, Nature nature) {}

    /** Condições medidas e o que nasce delas. magneticField: 1 = Terra. arcane = vaga de minério do mod de magia, ou null. */
    public record Nature(Conditions conditions, Map<String, Double> gases, double magneticField, List<Catalog.LifeRule> life, Catalog.Twist twist,
                         List<Growth> formations, List<Growth> flora, String arcane) {}

    /** Planta ou formação de pedra com a altura já ajustada a este mundo, em blocos. */
    public record Growth(Catalog.Growth kind, double minHeight, double maxHeight) {}

    /** Esfera que dá no sistema other, onde há outra igual que volta. */
    public record Wormhole(String other, double orbitU, double phaseDeg, double radiusU) {}

    /** Quem mora no mundo. id é "own" para povo só dali, ou o id de um povo conhecido (aí folk é null). x e z: vila principal, em fração do mundo. */
    public record People(String id, String name, boolean own, Folk folk, String settlement, int population, double x, double z) {}

    public record Folk(String body, String head, String limbs, String skin, String pattern, String clothes, String technology, Catalog.Trait mood,
                       String greeting, double height, double voice, String wants, String offers) {}

    public record Terrain(double baseY, double amplitude, double frequency, double roughness, double craters) {}

    public record Sea(Catalog.Fluid fluid, int levelY, double coverage) {}

    public record Creature(String id, String name, Catalog.Body body, String niche, String medium, Catalog.Part head, Catalog.Part back,
                           String skin, Catalog.Pattern pattern, Catalog.Move behavior, Catalog.Move attack, double width, double height,
                           int hp, int damage, double speed, int groupMin, int groupMax, String mainRole, List<Catalog.Drop> drops) {
        Creature renamed(String other) {
            return new Creature(id, other, body, niche, medium, head, back, skin, pattern, behavior, attack, width, height, hp, damage, speed,
                    groupMin, groupMax, mainRole, drops);
        }
    }

    /** x e z em fração do tamanho do mundo; musicSeed é a semente da sinfonia. */
    public record Disc(double x, double z, long musicSeed) {}

    public record RareFind(Catalog.Rare rare, String hostId, int amount) {}
}
