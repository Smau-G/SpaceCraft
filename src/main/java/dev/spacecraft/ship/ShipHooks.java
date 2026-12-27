package dev.spacecraft.ship;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/** Pontos em que outros pacotes entram no voo, sempre no servidor. */
public final class ShipHooks {
    public interface Impact { void hit(ShipEntity ship, double speed, Vec3 normal); }
    /** Devolve verdadeiro se tratou o golpe; falso deixa a regra comum, que so recolhe a nave com Shift. */
    public interface Hurt { boolean hurt(ShipEntity ship, DamageSource source, float amount); }

    /** A nave bateu em bloco; speed em blocos por segundo, normal para fora do bloco. */
    public static Impact impact = (s, v, n) -> {};
    public static Hurt hurt = (s, d, a) -> false;
    /** Nave apagada: motores calados como de tanque seco, mesmo no criativo. */
    public static java.util.function.Predicate<ShipEntity> broken = s -> false;
    /** A cabine ainda segura o ar. */
    public static java.util.function.Predicate<ShipEntity> airtight = s -> true;
}
