package dev.spacecraft.net;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.ship.ShipServer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.joml.Quaternionf;

public final class Net {
    /** Piloto para servidor, a cada tick. jumped: o cliente acabou de trocar chao por espaco dentro do cosmos. */
    public record State(int ship, Vec3 pos, Quaternionf rot, Vec3 vel, byte phase, float main, float vertical, float gear, float heat,
                        boolean jumped) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(SpaceCraft.id("ship_state"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of((b, s) -> {
            b.writeVarInt(s.ship); b.writeVec3(s.pos); b.writeQuaternion(s.rot); b.writeVec3(s.vel); b.writeByte(s.phase);
            b.writeFloat(s.main); b.writeFloat(s.vertical); b.writeFloat(s.gear); b.writeFloat(s.heat); b.writeBoolean(s.jumped);
        }, b -> new State(b.readVarInt(), b.readVec3(), b.readQuaternion(), b.readVec3(), b.readByte(), b.readFloat(), b.readFloat(),
                b.readFloat(), b.readFloat(), b.readBoolean()));
        @Override public Type<State> type() { return TYPE; }
    }

    /** Piloto pede para passar do Overworld ao espaco ou de volta; repetido ate acontecer. */
    public record SwapRequest(int ship, boolean toSpace, int anchorX, int anchorZ) implements CustomPacketPayload {
        public static final Type<SwapRequest> TYPE = new Type<>(SpaceCraft.id("swap_request"));
        static final StreamCodec<RegistryFriendlyByteBuf, SwapRequest> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SwapRequest::ship,
                ByteBufCodecs.BOOL, SwapRequest::toSpace, ByteBufCodecs.INT, SwapRequest::anchorX, ByteBufCodecs.INT, SwapRequest::anchorZ, SwapRequest::new);
        @Override public Type<SwapRequest> type() { return TYPE; }
    }

    /** Servidor avisa, logo antes da troca, para o cliente nao abrir tela nem cortar o som. */
    public record Arm(boolean toSpace, int anchorX, int anchorZ) implements CustomPacketPayload {
        public static final Type<Arm> TYPE = new Type<>(SpaceCraft.id("swap_arm"));
        static final StreamCodec<RegistryFriendlyByteBuf, Arm> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Arm::toSpace,
                ByteBufCodecs.INT, Arm::anchorX, ByteBufCodecs.INT, Arm::anchorZ, Arm::new);
        @Override public Type<Arm> type() { return TYPE; }
    }

    /** Servidor recusou o movimento: o cliente volta para ca. */
    public record Correct(Vec3 pos) implements CustomPacketPayload {
        public static final Type<Correct> TYPE = new Type<>(SpaceCraft.id("ship_correct"));
        static final StreamCodec<RegistryFriendlyByteBuf, Correct> CODEC = StreamCodec.of((b, c) -> b.writeVec3(c.pos), b -> new Correct(b.readVec3()));
        @Override public Type<Correct> type() { return TYPE; }
    }

    /** Preenchidos so no cliente. */
    public static java.util.function.Consumer<Arm> onArm = a -> {};
    public static java.util.function.Consumer<Correct> onCorrect = c -> {};

    public static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(State.TYPE, State.CODEC, ShipServer::state);
        r.playToServer(SwapRequest.TYPE, SwapRequest.CODEC, ShipServer::swap);
        r.playToClient(Arm.TYPE, Arm.CODEC, (p, c) -> onArm.accept(p));
        r.playToClient(Correct.TYPE, Correct.CODEC, (p, c) -> onCorrect.accept(p));
    }
}
