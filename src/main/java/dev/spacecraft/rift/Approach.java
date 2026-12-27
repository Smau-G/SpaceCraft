package dev.spacecraft.rift;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import org.joml.Vector3d;

/** Onde o outro mundo esta. So depende de quanto da incursao ja passou, entao servidor, chao e espaco veem a mesma coisa. */
public final class Approach {
    /** O que aconteceu com a outra Terra. O continente e o mesmo do mundo do jogador: so o destino mudou. */
    public enum Fate { FROZEN, DRY, BURNT, CITY, CRIMSON }

    /** Distancia entre os chaos dos dois mundos no primeiro dia, em unidades espaciais. */
    static final double FAR = 24_000;

    private Approach() {}

    public static Body earth() { return Universe.SOL.body("earth"); }

    /** Vao entre os dois chaos. No comeco e uma estrela a mais; o ultimo terco e que assusta. */
    public static double gap(double progress) {
        double q = 1 - Math.clamp(progress, 0, 1);
        return FAR * Math.pow(q, 2.6);
    }

    /** Fica a 90 graus do Sol, entao passa por cima da cabeca no poente. E la que os dois se tocam. */
    public static Vector3d side() {
        Body e = earth();
        Vector3d s = new Vector3d(e.system.star().pos).sub(e.pos);
        double lon = Math.atan2(-s.z, s.x) + Math.PI / 2;
        return new Vector3d(Math.cos(lon), 0.10, -Math.sin(lon)).normalize();
    }

    /** Centro do outro mundo no espaco. Depois do contato os dois afundam um no outro. */
    public static Vector3d center(double progress, double sunk) {
        Body e = earth();
        return side().mul(e.radius * 2 * (1 - sunk) + gap(progress)).add(e.pos);
    }

    /** Raio do outro mundo visto do chao, em radianos. */
    public static double angle(double progress) {
        double r = earth().radius;
        return Math.asin(r / (r + gap(progress)));
    }

    /** Quanto do peso sobra no chao: o outro mundo puxa para cima. */
    public static double weight(double progress) {
        double r = earth().radius, k = r / (r + gap(progress));
        return 1 - 0.62 * k * k;
    }
}
