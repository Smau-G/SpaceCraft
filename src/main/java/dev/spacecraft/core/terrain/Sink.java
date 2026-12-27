package dev.spacecraft.core.terrain;

/** Onde as pecas grandes (arvores, arcos, ossos) escrevem os blocos. Coordenadas do mundo; o que cai fora do pedaco pedido e ignorado. */
public interface Sink {
    int x0();
    int z0();
    /** Lado do pedaco, a partir de x0 e z0. */
    int size();
    /** Troca o bloco, por cima do que houver. AIR abre buraco. */
    void set(int x, int y, int z, int block);
    /** true se ainda nao ha nada ali. */
    boolean empty(int x, int y, int z);
}
