package dev.spacecraft.universe;

/**
 * Semente imutável que se divide por nome, no estilo SplitMix64.
 * Não existe "próximo número": cada valor vem do caminho até ele. Por isso mudar ou
 * acrescentar um passo não muda nenhum outro, e a ordem das perguntas não importa.
 */
public record Seed(long state) {
    private static final long GOLDEN = 0x9E3779B97F4A7C15L;

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public Seed with(long part) {
        return new Seed(mix(state * 0xD6E8FEB86659FD93L + mix(part + GOLDEN)));
    }

    public Seed with(String part) {
        long h = 0xCBF29CE484222325L; // FNV-1a de 64 bits: igual em qualquer máquina
        for (int i = 0; i < part.length(); i++) h = (h ^ part.charAt(i)) * 0x100000001B3L;
        return with(h);
    }

    /** Número em [0, 1). */
    public double unit() {
        return (mix(state + GOLDEN) >>> 11) * 0x1.0p-53;
    }

    public double unit(String what) {
        return with(what).unit();
    }

    public boolean chance(String what, double probability) {
        return unit(what) < probability;
    }

    public double in(String what, Range range) {
        return range.lerp(unit(what));
    }

    /** Inteiro entre min e max, incluindo os dois. */
    public int intIn(String what, Range range) {
        int min = (int) range.min(), max = (int) range.max();
        return min + (int) (unit(what) * (max - min + 1));
    }
}
