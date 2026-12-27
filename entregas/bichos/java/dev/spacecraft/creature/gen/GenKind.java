package dev.spacecraft.creature.gen;

import java.util.List;

/**
 * Uma especie montada por pecas. O corpo diz como ela anda; cabeca, dorso, pele e desenho dizem como ela parece; nicho,
 * jeito e ataque dizem como ela vive. Os numeros ja vem com a gravidade e a pressao do mundo dentro.
 */
public record GenKind(String id, String name, String world, String body, String shape, String head, String back, String skin, String pattern,
                      String niche, String medium, String behavior, String attack, double width, double height, int hp, int damage, double speed,
                      int min, int max, double gravity, Skin.Colors colors, boolean night, List<String> biomes, List<Loot> drops) {
    public record Loot(String item, int min, int max, float chance) {}

    public boolean hunts() { return niche.equals("predator") || niche.equals("ambusher"); }
    public boolean guards() { return niche.equals("guardian"); }
    public boolean giant() { return niche.equals("giant"); }
    public boolean armed() { return !attack.equals("none") && damage > 0 || attack.equals("flash") || attack.equals("snare"); }
    public boolean is(String b) { return behavior.equals(b); }

    /** Corpos que nao pisam no chao, para o modelo nao ser colado nele. */
    public boolean stands() { return !medium.equals("air") && !medium.equals("water") && !medium.equals("hover") || body.equals("bird"); }

    public int seed() { return id.hashCode(); }

    /** Passo de cada corpo, em blocos por tick na gravidade da Terra. */
    static double pace(String body) {
        return switch (body) {
            case "hopper", "quadruped", "stalker" -> 0.15;
            case "serpent", "burrower", "swarm_mite", "crab" -> 0.13;
            case "strider", "tripod", "squat" -> 0.11;
            case "roller" -> 0.12;
            case "plated_crawler", "golem" -> 0.08;
            case "snail" -> 0.035;
            case "glider", "bird" -> 0.26;
            case "floater", "leviathan" -> 0.09;
            case "wisp" -> 0.13;
            case "shoal_fish", "long_fish" -> 0.17;
            default -> 0;
        };
    }
}
