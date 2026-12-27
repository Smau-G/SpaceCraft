package dev.spacecraft.habitat;

import dev.spacecraft.SpaceCraft;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class HabitatNet {
    /** A ficha inteira de uma nave; vai para todos quando ela muda de trecho, e para quem entra no jogo. */
    public record Sheet(Habitat ship) implements CustomPacketPayload {
        public static final Type<Sheet> TYPE = new Type<>(SpaceCraft.id("habitat_sheet"));
        static final StreamCodec<RegistryFriendlyByteBuf, Sheet> CODEC = Habitat.CODEC.map(Sheet::new, Sheet::ship);
        @Override public Type<Sheet> type() { return TYPE; }
    }

    /** Vai logo antes do teleporte: os blocos sairam de from e agora estao em to. */
    public record Shift(UUID ship, BlockPos from, BlockPos to, boolean otherLevel) implements CustomPacketPayload {
        public static final Type<Shift> TYPE = new Type<>(SpaceCraft.id("habitat_shift"));
        static final StreamCodec<RegistryFriendlyByteBuf, Shift> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Shift::ship, BlockPos.STREAM_CODEC, Shift::from,
                BlockPos.STREAM_CODEC, Shift::to, net.minecraft.network.codec.ByteBufCodecs.BOOL, Shift::otherLevel, Shift::new);
        @Override public Type<Shift> type() { return TYPE; }
    }

    public record Gone(UUID ship) implements CustomPacketPayload {
        public static final Type<Gone> TYPE = new Type<>(SpaceCraft.id("habitat_gone"));
        static final StreamCodec<RegistryFriendlyByteBuf, Gone> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Gone::ship, Gone::new);
        @Override public Type<Gone> type() { return TYPE; }
    }

    /** Mostradores de quem esta a bordo; open abre a mesa do painel. */
    public record Gauges(UUID ship, net.minecraft.nbt.CompoundTag tag, boolean open) implements CustomPacketPayload {
        public static final Type<Gauges> TYPE = new Type<>(SpaceCraft.id("habitat_gauges"));
        static final StreamCodec<RegistryFriendlyByteBuf, Gauges> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Gauges::ship, net.minecraft.network.codec.ByteBufCodecs.TRUSTED_COMPOUND_TAG, Gauges::tag,
                net.minecraft.network.codec.ByteBufCodecs.BOOL, Gauges::open, Gauges::new);
        @Override public Type<Gauges> type() { return TYPE; }
    }

    /** O piloto apertou o botao: pousar, ou decolar/partir para body ("" = so ficar em orbita). */
    public record Order(UUID ship, boolean land, String body) implements CustomPacketPayload {
        public static final Type<Order> TYPE = new Type<>(SpaceCraft.id("habitat_order"));
        static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Order::ship, net.minecraft.network.codec.ByteBufCodecs.BOOL, Order::land,
                net.minecraft.network.codec.ByteBufCodecs.stringUtf8(64), Order::body, Order::new);
        @Override public Type<Order> type() { return TYPE; }
    }

    /** O cliente ve uma nave voando e nao tem a imagem dela. */
    public record Ask(UUID ship) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(SpaceCraft.id("habitat_ask"));
        static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Ask::ship, Ask::new);
        @Override public Type<Ask> type() { return TYPE; }
    }

    public record Look(UUID ship, byte[] blocks) implements CustomPacketPayload {
        public static final Type<Look> TYPE = new Type<>(SpaceCraft.id("habitat_look"));
        static final StreamCodec<RegistryFriendlyByteBuf, Look> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Look::ship, net.minecraft.network.codec.ByteBufCodecs.byteArray(1 << 20), Look::blocks, Look::new);
        @Override public Type<Look> type() { return TYPE; }
    }

    /** Preenchidos so no cliente. */
    public static Consumer<Look> onLook = l -> {};
    public static Consumer<Gauges> onGauges = g -> {};
    public static Consumer<Habitat> onSheet = h -> {};
    public static Consumer<Shift> onShift = s -> {};
    public static Consumer<UUID> onGone = i -> {};

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("habitat1");
        r.playToClient(Sheet.TYPE, Sheet.CODEC, (p, c) -> onSheet.accept(p.ship));
        r.playToClient(Shift.TYPE, Shift.CODEC, (p, c) -> onShift.accept(p));
        r.playToClient(Gauges.TYPE, Gauges.CODEC, (p, c) -> onGauges.accept(p));
        r.playToServer(Order.TYPE, Order.CODEC, (p, c) -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) Habitats.order(p, sp); });
        r.playToServer(Ask.TYPE, Ask.CODEC, (p, c) -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) Habitats.look(p, sp); });
        r.playToClient(Look.TYPE, Look.CODEC, (p, c) -> onLook.accept(p));
        r.playToClient(Gone.TYPE, Gone.CODEC, (p, c) -> onGone.accept(p.ship));
    }
}
