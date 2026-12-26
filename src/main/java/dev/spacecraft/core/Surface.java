package dev.spacecraft.core;

/**
 * Relevo e cor de um mundo, sem depender do Minecraft: o gerador de chunks usa para construir o chao e o ceu usa para
 * pintar o globo. Os dois lados chamam a mesma conta, entao o que se ve do espaco e o que existe embaixo.
 * dx e dz sao blocos a partir da origem do mundo; dx repete a cada {@link Body#circumference()}.
 */
public interface Surface {
    /** Y do bloco mais alto do chao. */
    int height(double dx, double dz);
    /** Cor media 0xRRGGBB do chao visto de cima, ja com sombreado leve de relevo. */
    int color(double dx, double dz);

    static Surface of(Body b) {
        return dev.spacecraft.core.terrain.Surfaces.get(b);
    }
}
