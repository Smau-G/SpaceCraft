package dev.spacecraft.music;

import dev.spacecraft.SpaceCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Avisa quem esta perto de qual sinfonia a jukebox vai tocar. Sai logo antes do evento de som do jogo. */
public record SongPayload(BlockPos pos, UnchartedSong song) implements CustomPacketPayload {
    public static final Type<SongPayload> TYPE = new Type<>(SpaceCraft.id("uncharted_song"));
    public static final StreamCodec<ByteBuf, SongPayload> STREAM_CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, SongPayload::pos, UnchartedSong.STREAM_CODEC, SongPayload::song, SongPayload::new);

    @Override
    public Type<SongPayload> type() { return TYPE; }
}
