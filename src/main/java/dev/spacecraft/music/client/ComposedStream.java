package dev.spacecraft.music.client;

import dev.spacecraft.music.Synth;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.BufferUtils;

/** Entrega ao jogo a musica que esta sendo tocada na hora. Mono quando sai de um lugar no mundo. */
final class ComposedStream implements AudioStream {
    private final Synth synth;
    private final boolean mono;
    private final float[] left = new float[1024], right = new float[1024];

    ComposedStream(Synth synth, boolean mono) {
        this.synth = synth;
        this.mono = mono;
    }

    @Override
    public AudioFormat getFormat() { return new AudioFormat(Synth.RATE, 16, mono ? 1 : 2, true, false); }

    @Override
    public ByteBuffer read(int bytes) {
        ByteBuffer out = BufferUtils.createByteBuffer(bytes).order(ByteOrder.nativeOrder());
        int frame = mono ? 2 : 4;
        while (out.remaining() >= left.length * frame) {
            int n = synth.render(left, right);
            if (n == 0) break;
            for (int i = 0; i < n; i++) {
                if (mono) out.putShort((short) ((left[i] + right[i]) * .62f * 32767 > 32767 ? 32767 : Math.max(-32768, (left[i] + right[i]) * .62f * 32767)));
                else out.putShort((short) (left[i] * 32767)).putShort((short) (right[i] * 32767));
            }
        }
        return out.flip();
    }

    @Override
    public void close() {}
}
