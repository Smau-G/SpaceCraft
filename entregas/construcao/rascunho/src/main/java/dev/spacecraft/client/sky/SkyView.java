package dev.spacecraft.client.sky;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.StarSystem;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Tudo que o ceu precisa saber em um quadro.
 *
 * @param cam        camera em coordenadas do espaco (unidades espaciais), exata nos dois lados da troca
 * @param toLocal    leva direcoes do espaco para os eixos do mundo do Minecraft; identidade quando se esta no espaco
 * @param ground     corpo em cujo chao ou ceu estamos; null no espaco
 * @param altitude   blocos acima do chao de ground (baseY); no espaco, infinito
 * @param dayTime    relogio do Overworld com fracao de tick
 * @param seconds    tempo continuo para animacoes
 * @param overworld  true quando o nivel atual e o Overworld
 */
public record SkyView(Vector3d cam, Quaterniond toLocal, StarSystem system, Body ground, double altitude, double dayTime,
                      double seconds, boolean overworld) {}
