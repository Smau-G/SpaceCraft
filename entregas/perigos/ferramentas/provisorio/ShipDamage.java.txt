package dev.spacecraft.hangar;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** PROVISORIO: o de verdade e da thread das naves. Nao vai na entrega. */
public final class ShipDamage {
    public enum Kind { IMPACT, LASER, BITE, RAM, DRAIN, EMP, HEAT }
    private static final Map<Integer, Float> HULL = new HashMap<>();
    public static void hit(Entity ship, Vec3 at, float amount, Kind kind, @Nullable Entity by) {
        float h = HULL.merge(ship.getId(), amount, Float::sum);
        System.out.println("PERIGO casco " + kind + " " + amount + " restam " + (60 - h));
    }
    public static boolean disabled(Entity ship) { return HULL.getOrDefault(ship.getId(), 0F) >= 60; }
    public static float shield(Entity ship) { return 0; }
}
