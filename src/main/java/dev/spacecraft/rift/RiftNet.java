package dev.spacecraft.rift;

import dev.spacecraft.SpaceCraft;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class RiftNet {
    public record State(Incursion.Phase phase, double elapsed, double total, int inPhase, Approach.Fate fate, long seed) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(SpaceCraft.id("incursion"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of((b, s) -> {
            b.writeEnum(s.phase); b.writeDouble(s.elapsed); b.writeDouble(s.total); b.writeVarInt(s.inPhase); b.writeEnum(s.fate); b.writeLong(s.seed);
        }, b -> new State(b.readEnum(Incursion.Phase.class), b.readDouble(), b.readDouble(), b.readVarInt(), b.readEnum(Approach.Fate.class), b.readLong()));
        @Override public Type<State> type() { return TYPE; }
    }

    /** Os dois mundos se puxaram: tremor, som e o anel no ceu. */
    public record Pulse(float force) implements CustomPacketPayload {
        public static final Type<Pulse> TYPE = new Type<>(SpaceCraft.id("incursion_pulse"));
        static final StreamCodec<RegistryFriendlyByteBuf, Pulse> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Pulse::force, Pulse::new);
        @Override public Type<Pulse> type() { return TYPE; }
    }

    /** Preenchidos so no cliente. */
    public static Consumer<State> onState = s -> {};
    public static Consumer<Pulse> onPulse = p -> {};

    private RiftNet() {}

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("rift1");
        r.playToClient(State.TYPE, State.CODEC, (p, c) -> onState.accept(p));
        r.playToClient(Pulse.TYPE, Pulse.CODEC, (p, c) -> onPulse.accept(p));
    }
}
