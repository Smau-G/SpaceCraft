package dev.spacecraft.music;

/**
 * O que a musica precisa saber de um mundo. So numeros simples, para caber no disco e viajar pela rede.
 *
 * @param seed      semente da sinfonia (Model.Disc.musicSeed)
 * @param pressure  1 = Terra, 0 = vacuo
 * @param wind      0 a 1
 * @param celsius   temperatura media
 * @param gravity   1 = Terra
 * @param danger    0 a 1
 * @param sea       tem mar de algum fluido
 */
public record Traits(long seed, float pressure, float wind, float celsius, float gravity, float danger, boolean sea) {}
