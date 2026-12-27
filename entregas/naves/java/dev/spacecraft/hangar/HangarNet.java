package dev.spacecraft.hangar;

import dev.spacecraft.SpaceCraft;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Mensagens das naves. O cliente liga os dois avisos em {@code HangarClient}. */
public final class HangarNet {
    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC = StreamCodec.of((b, v) -> { b.writeDouble(v.x); b.writeDouble(v.y); b.writeDouble(v.z); }, b -> new Vec3(b.readDouble(), b.readDouble(), b.readDouble()));

    /** Oficina: a nave com as pecas, a pintura, o nome e o genio escolhidos. */
    public record Edit(int ship, CompoundTag parts) implements CustomPacketPayload {
        public static final Type<Edit> TYPE = new Type<>(SpaceCraft.id("ship_edit"));
        static final StreamCodec<RegistryFriendlyByteBuf, Edit> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Edit::ship, ByteBufCodecs.COMPOUND_TAG, Edit::parts, Edit::new);
        @Override public Type<Edit> type() { return TYPE; }
    }
    /** O que o piloto pediu: arma principal, arma pesada, iscas ou esquiva. aim = para onde ele mira; target = alvo travado, ou -1. */
    public record Trigger(int ship, byte act, Vec3 aim, int target) implements CustomPacketPayload {
        public static final Type<Trigger> TYPE = new Type<>(SpaceCraft.id("ship_trigger"));
        static final StreamCodec<RegistryFriendlyByteBuf, Trigger> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Trigger::ship, ByteBufCodecs.BYTE, Trigger::act, VEC, Trigger::aim, ByteBufCodecs.INT, Trigger::target, Trigger::new);
        @Override public Type<Trigger> type() { return TYPE; }
    }
    public record Open(int ship) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(SpaceCraft.id("ship_workshop"));
        static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Open::ship, Open::new);
        @Override public Type<Open> type() { return TYPE; }
    }
    /** Um tiro para desenhar. from so vale quando o tiro nao sai da arma montada (torre e saltos do raio); hit = acertou alguem. */
    public record Shot(int ship, byte weapon, Vec3 from, Vec3 to, boolean hit) implements CustomPacketPayload {
        public static final Type<Shot> TYPE = new Type<>(SpaceCraft.id("ship_shot"));
        static final StreamCodec<RegistryFriendlyByteBuf, Shot> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Shot::ship, ByteBufCodecs.BYTE, Shot::weapon, VEC, Shot::from, VEC, Shot::to, ByteBufCodecs.BOOL, Shot::hit, Shot::new);
        @Override public Type<Shot> type() { return TYPE; }
    }

    /** Missil no ar. state: 0 voando, 1 explodiu, 2 sumiu. */
    public record Rocket(int id, byte arm, byte state, int target, Vec3 pos, Vec3 vel) implements CustomPacketPayload {
        public static final Type<Rocket> TYPE = new Type<>(SpaceCraft.id("ship_rocket"));
        static final StreamCodec<RegistryFriendlyByteBuf, Rocket> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Rocket::id, ByteBufCodecs.BYTE, Rocket::arm, ByteBufCodecs.BYTE, Rocket::state, ByteBufCodecs.INT, Rocket::target, VEC, Rocket::pos, VEC, Rocket::vel, Rocket::new);
        @Override public Type<Rocket> type() { return TYPE; }
    }
    /** Um pedaco se soltou; ALL = a nave inteira explodiu. */
    public record Torn(int ship, byte limb) implements CustomPacketPayload {
        public static final byte ALL = -1;
        public static final Type<Torn> TYPE = new Type<>(SpaceCraft.id("ship_torn"));
        static final StreamCodec<RegistryFriendlyByteBuf, Torn> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Torn::ship, ByteBufCodecs.BYTE, Torn::limb, Torn::new);
        @Override public Type<Torn> type() { return TYPE; }
    }

    public static Consumer<Rocket> onRocket = m -> {};
    public static Consumer<Torn> onTorn = m -> {};
    public static Consumer<Open> onOpen = m -> {};
    public static Consumer<Shot> onShot = m -> {};

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(Edit.TYPE, Edit.CODEC, Workshop::edit);
        r.playToServer(Trigger.TYPE, Trigger.CODEC, ShipArms::trigger);
        r.playToClient(Rocket.TYPE, Rocket.CODEC, (m, c) -> onRocket.accept(m));
        r.playToClient(Torn.TYPE, Torn.CODEC, (m, c) -> onTorn.accept(m));
        r.playToClient(Open.TYPE, Open.CODEC, (m, c) -> onOpen.accept(m));
        r.playToClient(Shot.TYPE, Shot.CODEC, (m, c) -> onShot.accept(m));
    }
}
