package dev.spacecraft.music;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** O que o disco de um mundo gerado guarda: de que mundo veio e a ficha de onde a sinfonia sai. */
public record UnchartedSong(String world, String name, Traits traits) {
    private static final Codec<Traits> TRAITS = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("seed").forGetter(Traits::seed),
            Codec.FLOAT.fieldOf("pressure").forGetter(Traits::pressure),
            Codec.FLOAT.fieldOf("wind").forGetter(Traits::wind),
            Codec.FLOAT.fieldOf("celsius").forGetter(Traits::celsius),
            Codec.FLOAT.fieldOf("gravity").forGetter(Traits::gravity),
            Codec.FLOAT.fieldOf("danger").forGetter(Traits::danger),
            Codec.BOOL.fieldOf("sea").forGetter(Traits::sea)).apply(i, Traits::new));
    public static final Codec<UnchartedSong> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("world").forGetter(UnchartedSong::world),
            Codec.STRING.fieldOf("name").forGetter(UnchartedSong::name),
            TRAITS.fieldOf("traits").forGetter(UnchartedSong::traits)).apply(i, UnchartedSong::new));
    public static final StreamCodec<ByteBuf, UnchartedSong> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
