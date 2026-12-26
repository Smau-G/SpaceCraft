package dev.spacecraft.ship;

import java.util.function.Predicate;

/** Ponte para o codigo comum perguntar ao cliente sem carregar classes de cliente no servidor. */
public final class ShipClientHooks {
    public static Predicate<ShipEntity> local = s -> false;
    public static boolean isLocal(ShipEntity s) { return s.level().isClientSide && local.test(s); }
}
