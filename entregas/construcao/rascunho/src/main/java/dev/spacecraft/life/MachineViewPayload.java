package dev.spacecraft.life;

import dev.spacecraft.SpaceCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Estado de uma maquina para quem esta com a tela dela aberta. */
public record MachineViewPayload(BlockPos pos, CompoundTag view) implements CustomPacketPayload {
    public static final Type<MachineViewPayload> TYPE = new Type<>(SpaceCraft.id("machine_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MachineViewPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MachineViewPayload::pos, ByteBufCodecs.COMPOUND_TAG, MachineViewPayload::view, MachineViewPayload::new);
    @Override public Type<MachineViewPayload> type() { return TYPE; }
}
