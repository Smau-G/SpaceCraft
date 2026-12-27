package dev.spacecraft.hangar;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;

/** Armas de nave. A principal ("gun") dispara no botao de ataque; a pesada ("pod") na tecla propria e precisa travar no alvo para perseguir. */
public enum Arm {
    //      vaga   pausa  calor  alcance  dano  tipo
    CANNON("gun", 3, 0.022F, 260, 7, ShipDamage.Kind.LASER),
    LASER("gun", 2, 0.034F, 320, 5, ShipDamage.Kind.HEAT),
    TESLA("gun", 18, 0.17F, 110, 16, ShipDamage.Kind.EMP),
    RAIL("gun", 50, 0.52F, 520, 70, ShipDamage.Kind.LASER),
    MISSILE("pod", 50, 0, 420, 48, ShipDamage.Kind.HEAT),
    SWARM("pod", 130, 0, 260, 13, ShipDamage.Kind.HEAT),
    TORPEDO("pod", 260, 0, 520, 210, ShipDamage.Kind.HEAT);

    public final String slot;
    public final int every;
    public final float heat;
    public final double range;
    public final float damage;
    public final ShipDamage.Kind kind;

    Arm(String slot, int every, float heat, double range, float damage, ShipDamage.Kind kind) { this.slot = slot; this.every = every; this.heat = heat; this.range = range; this.damage = damage; this.kind = kind; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public boolean guided() { return slot.equals("pod"); }

    /** Arma montada numa vaga, ou null. O Bico Canhao da Uirapuru vale como metralhadora quando nao ha outra. */
    @Nullable public static Arm on(String ship, CompoundTag parts, String slot) {
        for (Parts.Slot s : Parts.slots(ship)) if (s.id().equals(slot)) {
            String v = Parts.chosen(ship, s, parts);
            for (Arm a : values()) if (a.id().equals(v)) return a;
        }
        return slot.equals("gun") && ShipStats.has(ship, parts, "guns") ? CANNON : null;
    }
}
