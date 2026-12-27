package dev.spacecraft.ship;

import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.world.level.block.state.BlockState;

/** Ponte para o codigo comum perguntar ao cliente sem carregar classes de cliente no servidor. */
public final class ShipClientHooks {
    public static Predicate<ShipEntity> local = s -> false;
    /** Cor media da textura do chao (capim responde com a terra), para a poeira dos motores. */
    public static ToIntFunction<BlockState> soil = s -> 0x8A7F70;
    public static Predicate<ShipEntity> steered = s -> false;
    public static boolean isSteered(ShipEntity s) { return s.level().isClientSide && steered.test(s); }
    public static boolean isLocal(ShipEntity s) { return s.level().isClientSide && local.test(s); }
}
