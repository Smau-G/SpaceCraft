package dev.spacecraft.client.ship;

/**
 * Estado visual da nave em um quadro, tudo ja interpolado.
 * Eixos da nave: -Z e o nariz, +Y e o teto, +X e a asa direita. Origem no centro de massa.
 */
public final class ShipPose {
    /** 0 desligado, 1 potencia maxima; pode passar de 1 no impulso de decolagem. */
    public float mainThrust, verticalThrust;
    /** 0 recolhido, 1 baixado e travado. */
    public float gear;
    /** Compressao das pernas ao tocar o chao, 0 a 1. */
    public float gearSquash;
    /** Comandos do piloto, -1 a 1: mexem superficies e jatos de manobra. */
    public float pitch, yaw, roll;
    /** 0 aberta, 1 fechada. */
    public float canopy;
    /** Brasa da reentrada, 0 a 1. */
    public float heat;
    /** 1 na pressao da Terra, 0 no vacuo: a chama abre e fica azul no vacuo. */
    public float air;
    /** Segundos continuos, para luzes piscando e chama tremendo. */
    public float seconds;
    public boolean lights;
}
