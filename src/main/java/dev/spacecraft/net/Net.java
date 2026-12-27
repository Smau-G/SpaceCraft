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

    /** A nave do piloto bateu em bloco. */
    public record Impact(int ship, double speed, Vec3 normal) implements CustomPacketPayload {
        public static final Type<Impact> TYPE = new Type<>(SpaceCraft.id("ship_impact"));
        static final StreamCodec<RegistryFriendlyByteBuf, Impact> CODEC = StreamCodec.of((b, i) -> { b.writeVarInt(i.ship); b.writeDouble(i.speed); b.writeVec3(i.normal); },
                b -> new Impact(b.readVarInt(), b.readDouble(), b.readVec3()));
        @Override public Type<Impact> type() { return TYPE; }
    }

    /** Fim da animacao de saida: pode desmontar. */
    public record Leave(int ship) implements CustomPacketPayload {
        public static final Type<Leave> TYPE = new Type<>(SpaceCraft.id("ship_leave"));
        static final StreamCodec<RegistryFriendlyByteBuf, Leave> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Leave::ship, Leave::new);
        @Override public Type<Leave> type() { return TYPE; }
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

    /** O Overworld visto de cima, 512x256, centrado na ancora. Cores repetem muito, entao viaja como paleta e indices comprimidos. */
    public record Earth(byte[] packed) implements CustomPacketPayload {
        public static final Type<Earth> TYPE = new Type<>(SpaceCraft.id("earth_map"));
        static final StreamCodec<RegistryFriendlyByteBuf, Earth> CODEC = StreamCodec.composite(ByteBufCodecs.byteArray(900_000), Earth::packed, Earth::new);
        @Override public Type<Earth> type() { return TYPE; }

        public static Earth of(int[] rgb) {
            var out = new java.io.ByteArrayOutputStream();
            try (var d = new java.io.DataOutputStream(new java.util.zip.DeflaterOutputStream(out))) {
                // canais separados e em diferenca: comprime bem melhor que cor crua
                for (int s = 16; s >= 0; s -= 8) { int last = 0; for (int c : rgb) { int v = c >> s & 255; d.writeByte(v - last); last = v; } }
            } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
            return new Earth(out.toByteArray());
        }

        public int[] rgb() {
            int[] o = new int[512 * 256];
            try (var d = new java.io.DataInputStream(new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(packed)))) {
                for (int s = 16; s >= 0; s -= 8) { int last = 0; for (int i = 0; i < o.length; i++) { last = last + d.readByte() & 255; o[i] |= last << s; } }
            } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
            return o;
        }
    }

    /** O piloto pede o salto ate um sistema. */
    public record WarpAsk(String system) implements CustomPacketPayload {
        public static final Type<WarpAsk> TYPE = new Type<>(SpaceCraft.id("warp_ask"));
        static final StreamCodec<RegistryFriendlyByteBuf, WarpAsk> CODEC = StreamCodec.of((b, c) -> b.writeUtf(c.system, 64), b -> new WarpAsk(b.readUtf(64)));
        @Override public Type<WarpAsk> type() { return TYPE; }
    }

    /** stage: 0 carregando, 1 no tunel, 2 chegou em pos, 3 cancelado. */
    public record Warp(int ship, int stage, String system, Vec3 pos) implements CustomPacketPayload {
        public static final Type<Warp> TYPE = new Type<>(SpaceCraft.id("warp"));
        static final StreamCodec<RegistryFriendlyByteBuf, Warp> CODEC = StreamCodec.of((b, c) -> { b.writeVarInt(c.ship); b.writeByte(c.stage); b.writeUtf(c.system); b.writeVec3(c.pos); }, b -> new Warp(b.readVarInt(), b.readByte(), b.readUtf(), b.readVec3()));
        @Override public Type<Warp> type() { return TYPE; }
    }

    /** Corpos fora do lugar e corpos destruidos. */
    public record Cosmos(java.util.Map<String, org.joml.Vector3d> shifts, java.util.Set<String> destroyed, long seed, java.util.List<String> visited) implements CustomPacketPayload {
        public static final Type<Cosmos> TYPE = new Type<>(SpaceCraft.id("cosmos_state"));
        static final StreamCodec<RegistryFriendlyByteBuf, Cosmos> CODEC = StreamCodec.of((b, c) -> {
            b.writeMap(c.shifts, (o, k) -> o.writeUtf(k), (o, v) -> { o.writeDouble(v.x); o.writeDouble(v.y); o.writeDouble(v.z); });
            b.writeCollection(c.destroyed, (o, v) -> o.writeUtf(v));
            b.writeLong(c.seed);
            b.writeCollection(c.visited, (o, v) -> o.writeUtf(v));
        }, b -> new Cosmos(b.readMap(o -> o.readUtf(), o -> new org.joml.Vector3d(o.readDouble(), o.readDouble(), o.readDouble())), b.readCollection(java.util.HashSet::new, o -> o.readUtf()), b.readLong(), b.readCollection(java.util.ArrayList::new, o -> o.readUtf())));
        @Override public Type<Cosmos> type() { return TYPE; }
    }

    /** Destruidos, como o cliente sabe. */
    public static volatile java.util.Set<String> destroyed = java.util.Set.of();

    /** Preenchidos so no cliente. */
    public static java.util.function.Consumer<Earth> onEarth = m -> {};
    public static java.util.function.Consumer<Warp> onWarp = m -> {};
    public static java.util.function.Consumer<Arm> onArm = a -> {};
    public static java.util.function.Consumer<Correct> onCorrect = c -> {};

    public static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(State.TYPE, State.CODEC, ShipServer::state);
        r.playToServer(Impact.TYPE, Impact.CODEC, ShipServer::impact);
        r.playToServer(Leave.TYPE, Leave.CODEC, ShipServer::leave);
        r.playToServer(SwapRequest.TYPE, SwapRequest.CODEC, ShipServer::swap);
        r.playToServer(WarpAsk.TYPE, WarpAsk.CODEC, dev.spacecraft.ship.Warp::request);
        r.playToClient(Warp.TYPE, Warp.CODEC, (p, c) -> onWarp.accept(p));
        r.playToClient(Earth.TYPE, Earth.CODEC, (p, c) -> onEarth.accept(p));
        r.playToClient(Cosmos.TYPE, Cosmos.CODEC, (p, c) -> { destroyed = p.destroyed(); dev.spacecraft.core.Universe.generate(p.seed(), p.visited()); dev.spacecraft.core.Universe.arrange(p.shifts()); });
        r.playToClient(Arm.TYPE, Arm.CODEC, (p, c) -> onArm.accept(p));
        r.playToClient(Correct.TYPE, Correct.CODEC, (p, c) -> onCorrect.accept(p));
    }
}
