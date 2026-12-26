package dev.spacecraft.life.suit;

/** oxygen em mB: o traje gasta 2 mB por segundo. */
public enum SuitTier {
    SPACE("space_suit", 1200, 200_000, 2, -150, 130, 1, 25, new int[]{2, 5, 4, 2}, 0, "aluminum_plate"),
    EXPLORER("explorer_suit", 3000, 500_000, 4, -200, 260, 2, 40, new int[]{3, 7, 6, 3}, 1.5f, "carbon_fiber"),
    DEEP("deep_suit", 7200, 1_500_000, 6, -270, 520, 3, 60, new int[]{4, 9, 7, 4}, 3, "iridium_alloy_plate");

    public final String id, repair;
    public final int oxygen, energy, slots, cold, hot, radiation, durability;
    public final float toughness;
    /** Capacete, peito, pernas, botas. */
    public final int[] defense;

    SuitTier(String id, int oxygen, int energy, int slots, int cold, int hot, int radiation, int durability, int[] defense, float toughness, String repair) {
        this.id = id; this.oxygen = oxygen; this.energy = energy; this.slots = slots; this.cold = cold; this.hot = hot;
        this.radiation = radiation; this.durability = durability; this.defense = defense; this.toughness = toughness; this.repair = repair;
    }
}
