package dev.spacecraft.alien.invasion;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Soma do barulho de radio em volta de um jogador. Satelites, naves e o que mais transmitir somam aqui com add(). */
public final class SignalEvent extends Event {
    public final ServerPlayer player;
    private float signal;

    public SignalEvent(ServerPlayer player, float signal) { this.player = player; this.signal = signal; }

    /** Uma maquina ligada vale 1, uma antena ou satelite vale 6. */
    public void add(float amount) { signal += amount; }
    public float signal() { return Math.max(0, signal); }
}
