package dev.spacecraft.alien;

/** Numeros de um tipo de alienigena. speed em blocos por tick; hear multiplica o alcance da audicao. */
public record Kind(String id, String people, float width, float height, double hp, double damage, double armor, double speed, double steady, int xp) {
    public Kind(String id, String people, float width, float height, double hp, double damage, double armor, double speed, double steady) {
        this(id, people, width, height, hp, damage, armor, speed, steady, (int) (hp / 4));
    }
}
