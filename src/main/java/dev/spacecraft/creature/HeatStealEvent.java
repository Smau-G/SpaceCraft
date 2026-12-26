package dev.spacecraft.creature;

import dev.spacecraft.creature.entity.ShadeWisp;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/**
 * O Vulto Frio puxou calor do jogador (so no servidor, uma vez por segundo). Quem cuida da temperatura do traje escuta,
 * baixa os graus e cancela; sem ninguem cancelar, o jogador congela como na neve fofa.
 */
public final class HeatStealEvent extends Event implements ICancellableEvent {
    private final Player player;
    private final ShadeWisp wisp;
    private final float degrees;

    public HeatStealEvent(Player player, ShadeWisp wisp, float degrees) { this.player = player; this.wisp = wisp; this.degrees = degrees; }

    public Player getPlayer() { return player; }
    public ShadeWisp getWisp() { return wisp; }
    public float getDegrees() { return degrees; }
}
