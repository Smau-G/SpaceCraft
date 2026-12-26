package dev.spacecraft.core;

import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Converte entre o chao plano de um mundo e o espaco. E o que torna a troca invisivel: o mesmo ponto e a mesma
 * orientacao existem nos dois lados, entao a imagem desenhada e identica antes e depois.
 * Chao: +x leste, +y cima, +z sul. O ponto (originX, baseY, originZ) e longitude 0, latitude 0.
 */
public final class Frames {
    /** Blocos no chao por unidade espacial. Corpo de raio 240 u da a volta em ~12288 blocos. */
    public static final double SCALE = 51.2 / (2 * Math.PI);
    /** Altura sobre baseY, em blocos, onde o chao vira espaco e vice-versa. */
    public static final double SWAP_ALTITUDE = 1200;
    /** Quem desce troca um pouco mais baixo, para nao ficar pulando na fronteira. */
    public static final double SWAP_DOWN = 1100;

    private Frames() {}

    /** Mesma curva do relogio do vanilla: 0 = meio-dia, 0.25 = poente, 0.5 = meia-noite. */
    public static double celestial(double dayTime, double dayTicks) {
        double d = dayTime / dayTicks - 0.25;
        d -= Math.floor(d);
        double e = 0.5 - Math.cos(d * Math.PI) / 2;
        return (d * 2 + e) / 3;
    }

    /** Giro do corpo de forma que o Sol fique onde a hora local manda. dayTime e o relogio do Overworld. */
    public static double spin(Body b, double dayTime) {
        Vector3d s = new Vector3d(b.system.star().pos).sub(b.pos);
        double sunLon = Math.atan2(-s.z, s.x);
        return sunLon + 2 * Math.PI * celestial(dayTime, b.dayTicks());
    }

    /** Rotacao que leva eixos do chao (leste, cima, sul) para eixos do espaco. */
    public static Quaterniond rotation(double lon, double lat) {
        double cl = Math.cos(lon), sl = Math.sin(lon), cp = Math.cos(lat), sp = Math.sin(lat);
        Vector3d up = new Vector3d(cl * cp, sp, -sl * cp), east = new Vector3d(-sl, 0, -cl), south = east.cross(up, new Vector3d());
        return new Matrix3d(east, up, south).getNormalizedRotation(new Quaterniond());
    }

    /** Ponto do chao visto no espaco. */
    public record Placed(Vector3d pos, Quaterniond rot) {}

    /** dx, dz: distancia ate a origem do mundo, em blocos. y: altura do bloco. */
    public static Placed toSpace(Body b, double dx, double y, double dz, double dayTime) {
        double r = b.surfaceRadius();
        Quaterniond q = rotation(dx / r + spin(b, dayTime), -dz / r);
        Vector3d p = q.transform(new Vector3d(0, b.radius + (y - b.baseY()) / SCALE, 0)).add(b.pos);
        return new Placed(p, q);
    }

    /** Devolve (dx, y, dz) no chao para um ponto do espaco. dx fica dentro de meia volta. */
    public static Vector3d toSurface(Body b, Vector3d p, double dayTime) {
        Vector3d d = new Vector3d(p).sub(b.pos);
        double len = d.length(), r = b.surfaceRadius();
        double lat = Math.asin(d.y / len), lon = Math.atan2(-d.z, d.x) - spin(b, dayTime);
        lon -= 2 * Math.PI * Math.rint(lon / (2 * Math.PI));
        return new Vector3d(lon * r, (len - b.radius) * SCALE + b.baseY(), -lat * r);
    }
}
