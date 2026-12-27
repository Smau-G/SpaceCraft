package dev.spacecraft.life.env;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Estado do corpo de um jogador. Guardado no mundo; o cliente recebe um resumo por {@link dev.spacecraft.life.VitalsPayload}. */
public final class Vitals {
    public static final Codec<Vitals> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("heat").forGetter(v -> v.heat),
            Codec.FLOAT.fieldOf("dose").forGetter(v -> v.dose)).apply(i, (h, d) -> {
        Vitals v = new Vitals();
        v.heat = h;
        v.dose = d;
        return v;
    }));

    /** -100 congelando, 0 bem, 100 fervendo. */
    public float heat;
    /** Radiacao acumulada, 0 a 100. */
    public float dose;

    // Recalculado a cada meio segundo, nao salvo.
    public transient float outside = 21, felt = 21, pressure = 1, radiation;
    public transient boolean air = true, suited;
    public transient int vacuumTicks;
    public transient int lastWarn = 100;
    public transient int leakTicks;
    /** Altura do sol na ultima conta; NaN antes da primeira. */
    public transient double sun = Double.NaN;
    public transient byte trend;
    /** Temperatura em volta, que muda aos poucos; NaN pega a do lugar na hora. */
    public transient double around = Double.NaN;
    public transient Object world;
    /** Graus que fogo e lava por perto somam. */
    public transient float fire;
}
