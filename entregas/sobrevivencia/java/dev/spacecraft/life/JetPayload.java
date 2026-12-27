package dev.spacecraft.life;

import dev.spacecraft.SpaceCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** O jogador ligou (1 sobe, -1 desce) ou desligou (0) o propulsor do traje. */
public record JetPayload(int dir) implements CustomPacketPayload {
    public static final Type<JetPayload> TYPE = new Type<>(SpaceCraft.id("jet"));
    public static final StreamCodec<ByteBuf, JetPayload> CODEC = ByteBufCodecs.VAR_INT.map(JetPayload::new, JetPayload::dir);
    @Override public Type<JetPayload> type() { return TYPE; }
}
