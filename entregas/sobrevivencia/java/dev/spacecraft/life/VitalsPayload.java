package dev.spacecraft.life;

import dev.spacecraft.SpaceCraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** @param air da para respirar sem traje aqui  @param outside graus la fora  @param heat -100 a 100, o corpo  @param danger radiacao que passa do traje  @param trend -1 esfriando, 1 esquentando com a hora do dia */
public record VitalsPayload(boolean air, float pressure, float outside, float heat, float dose, float radiation, float danger, byte trend) implements CustomPacketPayload {
    public static final Type<VitalsPayload> TYPE = new Type<>(SpaceCraft.id("vitals"));
    public static final StreamCodec<FriendlyByteBuf, VitalsPayload> CODEC = StreamCodec.of((b, v) -> {
        b.writeBoolean(v.air); b.writeFloat(v.pressure); b.writeFloat(v.outside); b.writeFloat(v.heat);
        b.writeFloat(v.dose); b.writeFloat(v.radiation); b.writeFloat(v.danger); b.writeByte(v.trend);
    }, b -> new VitalsPayload(b.readBoolean(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readByte()));
    public static final VitalsPayload SAFE = new VitalsPayload(true, 1, 21, 0, 0, 0, 0, (byte) 0);

    @Override public Type<VitalsPayload> type() { return TYPE; }
}
