package dev.spacecraft.universe;

import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * Sorteio com peso por "rendezvous": cada opção recebe a própria nota, tirada do seu id.
 * Acrescentar uma opção nova só muda quem passa a escolher a nova; o resto do universo fica igual.
 */
public final class Pick {
    private Pick() {}

    public static <T> T weighted(Seed seed, List<T> options, Function<T, String> id, ToDoubleFunction<T> weight) {
        T best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (T option : options) {
            double w = weight.applyAsDouble(option);
            if (w <= 0) continue;
            double score = -StrictMath.log(1.0 - seed.with(id.apply(option)).unit()) / w;
            if (score < bestScore) {
                bestScore = score;
                best = option;
            }
        }
        return best;
    }

    public static <T> T any(Seed seed, List<T> options, Function<T, String> id) {
        return weighted(seed, options, id, o -> 1);
    }
}
