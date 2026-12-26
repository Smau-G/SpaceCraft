package dev.spacecraft.client.sky;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Random;
import org.joml.Vector3d;

/** Estrelas quadradas fixas nos eixos do espaco. */
final class StarField {
    private static final int[] TINTS = {0x9DB8FF, 0xBFD2FF, 0xE6EDFF, 0xFFFFFF, 0xFFFFFF, 0xFFF4DC, 0xFFE2A8, 0xFFC27A, 0xFF9A6A};
    private static VertexBuffer stars, cube;

    private StarField() {}

    static VertexBuffer stars() {
        if (stars != null) return stars;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Random r = new Random(10842);
        int n = 0;
        while (n < 7500) {
            double x = r.nextGaussian(), y = r.nextGaussian(), z = r.nextGaussian();
            Vector3d d = new Vector3d(x, y, z).normalize();
            double band = Galaxy.band(d.x, d.y, d.z);
            if (r.nextDouble() > 0.42 + 0.9 * band) continue;
            n++;
            double m = Math.pow(r.nextDouble(), 9);
            int tint = TINTS[r.nextInt(TINTS.length)];
            double size = m > 0.55 ? 0.0052 : m > 0.12 ? 0.0036 : 0.0023;
            float light = (float) Math.min(1, 0.16 + 0.5 * r.nextDouble() * r.nextDouble() + 1.4 * m);
            float phase = r.nextFloat() * 6.28F, speed = 1.5F + r.nextFloat() * 3.5F;
            if (m > 0.9) {
                // as mais fortes ganham uma cruz de pixels
                double s = 0.0036;
                quad(b, d, 0, 0, s, s, tint, 1, phase, speed);
                quad(b, d, 2 * s, 0, s, s, tint, 0.55F, phase, speed); quad(b, d, -2 * s, 0, s, s, tint, 0.55F, phase, speed);
                quad(b, d, 0, 2 * s, s, s, tint, 0.55F, phase, speed); quad(b, d, 0, -2 * s, s, s, tint, 0.55F, phase, speed);
                if (m > 0.96) for (int i = -1; i <= 1; i += 2) { quad(b, d, 4 * s * i, 0, s, s, tint, 0.2F, phase, speed); quad(b, d, 0, 4 * s * i, s, s, tint, 0.2F, phase, speed); }
            } else quad(b, d, 0, 0, size, size, tint, light, phase, speed);
        }
        return stars = upload(b.buildOrThrow());
    }

    /** Quadrado virado para a camera; ox, oy, hw e hh em tangente do angulo. */
    static void quad(VertexConsumer b, Vector3d d, double ox, double oy, double hw, double hh, int rgb, float a, float u, float v) {
        Vector3d e = side(d), t = new Vector3d(d).cross(e);
        int[] sx = {-1, 1, 1, -1}, sy = {-1, -1, 1, 1};
        for (int i = 0; i < 4; i++) {
            double p = ox + hw * sx[i], q = oy + hh * sy[i];
            b.addVertex((float) (d.x + e.x * p + t.x * q), (float) (d.y + e.y * p + t.y * q), (float) (d.z + e.z * p + t.z * q))
                    .setUv(u, v).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (a * 255));
        }
    }

    /** Mesmos eixos da grade de cubo.glsl. */
    static Vector3d side(Vector3d d) {
        return (Math.abs(d.y) > 0.96 ? new Vector3d(1, 0, 0) : new Vector3d(0, 1, 0)).cross(d).normalize();
    }

    /** Cubo em volta da camera, para o que ocupa a tela toda. */
    static VertexBuffer cube() {
        if (cube != null) return cube;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int axis = 0; axis < 3; axis++) for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) {
            float p = i == 0 || i == 3 ? -1 : 1, q = i < 2 ? -1 : 1;
            if (axis == 0) b.addVertex(s, p, q); else if (axis == 1) b.addVertex(p, s, q); else b.addVertex(p, q, s);
        }
        return cube = upload(b.buildOrThrow());
    }

    private static VertexBuffer upload(MeshData m) {
        VertexBuffer v = new VertexBuffer(VertexBuffer.Usage.STATIC);
        v.bind();
        v.upload(m);
        VertexBuffer.unbind();
        return v;
    }
}
