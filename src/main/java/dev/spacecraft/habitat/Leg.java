package dev.spacecraft.habitat;

import net.minecraft.nbt.CompoundTag;
import org.joml.Quaterniond;

/**
 * Um trecho da vida da nave. A posicao em qualquer instante e uma conta so com estes numeros ({@link Course}), entao o
 * servidor nao manda posicao por tick e a vista das janelas sai lisa em qualquer computador.
 *
 * Plano: giro que leva os eixos do mundo do Minecraft para o corpo, sem contar a rotacao diaria. O ponto abaixo da nave e
 * plano * cima, e andar na orbita e girar o plano para a frente da nave, por isso ela chega ao chao sem precisar virar.
 *
 * @param start  tick de jogo em que comeca
 * @param length duracao em ticks; 0 = sem fim
 * @param from   corpo de saida (ou o unico, fora da viagem)
 * @param to     corpo de chegada; igual a from fora da viagem
 * @param planeA plano da orbita de saida, com a fase {@link #phaseA} no comeco do trecho
 * @param planeB plano da orbita (ou do local de pouso) de chegada, com a fase {@link #phaseB} no fim do trecho
 * @param altA   altura sobre baseY no comeco, em blocos
 * @param altB   altura sobre baseY no fim, em blocos
 * @param sweep  volta extra dada na saida para a viagem comecar do lado certo do planeta, em radianos
 */
public record Leg(Kind kind, long start, int length, String from, String to, Quaterniond planeA, double phaseA, Quaterniond planeB, double phaseB,
                  double altA, double altB, double sweep) {
    public enum Kind {
        /** Pousada: blocos no chao. */
        LANDED,
        /** Motores acendendo, ainda no chao. */
        IGNITION,
        ASCENT, ORBIT, CRUISE, DESCENT;

        /** Os blocos estao na celula reservada do cosmos, e nao no chao. */
        public boolean aloft() { return ordinal() >= ASCENT.ordinal(); }
    }

    public double progress(double now) { return length <= 0 ? 0 : Math.clamp((now - start) / length, 0, 1); }
    public boolean over(long now) { return length > 0 && now >= start + length; }

    /** touchdown: a nave acabou de descer aqui (guardado em sweep), e nao foi montada no lugar. */
    public static Leg landed(long now, String body, Quaterniond site, double alt, boolean touchdown) {
        return new Leg(Kind.LANDED, now, 0, body, body, site, 0, site, 0, alt, alt, touchdown ? 1 : 0);
    }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("Kind", kind.name());
        t.putLong("Start", start);
        t.putInt("Length", length);
        t.putString("From", from);
        t.putString("To", to);
        quat(t, "A", planeA);
        quat(t, "B", planeB);
        t.putDouble("PhaseA", phaseA);
        t.putDouble("PhaseB", phaseB);
        t.putDouble("AltA", altA);
        t.putDouble("AltB", altB);
        t.putDouble("Sweep", sweep);
        return t;
    }

    static Leg load(CompoundTag t) {
        return new Leg(Kind.valueOf(t.getString("Kind")), t.getLong("Start"), t.getInt("Length"), t.getString("From"), t.getString("To"), quat(t, "A"), t.getDouble("PhaseA"),
                quat(t, "B"), t.getDouble("PhaseB"), t.getDouble("AltA"), t.getDouble("AltB"), t.getDouble("Sweep"));
    }

    private static void quat(CompoundTag t, String k, Quaterniond q) {
        t.putDouble(k + "x", q.x); t.putDouble(k + "y", q.y); t.putDouble(k + "z", q.z); t.putDouble(k + "w", q.w);
    }
    private static Quaterniond quat(CompoundTag t, String k) { return new Quaterniond(t.getDouble(k + "x"), t.getDouble(k + "y"), t.getDouble(k + "z"), t.getDouble(k + "w")); }
}
