package dev.spacecraft.alien.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.alien.entity.Mothership;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Nave-mae feita de blocos inteiros: cada face de bloco usa um quadro de 16 pixels da folha, sem esticar nada. */
final class MothershipRenderer extends EntityRenderer<Mothership> {
    private static final ResourceLocation TEX = SpaceCraft.id("textures/entity/tarv_mothership.png"), GLOW = SpaceCraft.id("textures/entity/tarv_mothership_glow.png");
    /** Quadros da folha 64x64: 4 por linha. */
    private static final int PLATE = 0, PLATE2 = 1, RIB = 2, TIP = 3, FLESH = 4, FLESH2 = 5, LAMP = 6, DARK = 7, RING = 8, EYE = 9, UNDER = 10, SPINE = 11;

    /** Um quadrado de um bloco: canto, dois lados, normal e quadro. */
    private record Quad(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float nx, float ny, float nz, int tile) {}

    private final Quad[] hull = hull(), blade = blade(), small = small();

    MothershipRenderer(EntityRendererProvider.Context c) { super(c); }

    @FunctionalInterface private interface Solid { /** Quadro da face, ou -1 se vazio. face: 0 baixo 1 cima 2 lados. */ int tile(int x, int y, int z, int face); }

    /** So as faces que aparecem. */
    private static Quad[] mesh(int x0, int x1, int y0, int y1, int z0, int z1, Solid s) {
        List<Quad> q = new ArrayList<>();
        for (int x = x0; x < x1; x++) for (int y = y0; y < y1; y++) for (int z = z0; z < z1; z++) {
            if (s.tile(x, y, z, 2) < 0) continue;
            if (s.tile(x, y - 1, z, 2) < 0) q.add(new Quad(x, y, z, 1, 0, 0, 0, 0, 1, 0, -1, 0, s.tile(x, y, z, 0)));
            if (s.tile(x, y + 1, z, 2) < 0) q.add(new Quad(x, y + 1, z, 1, 0, 0, 0, 0, 1, 0, 1, 0, s.tile(x, y, z, 1)));
            if (s.tile(x - 1, y, z, 2) < 0) q.add(new Quad(x, y + 1, z, 0, 0, 1, 0, -1, 0, -1, 0, 0, s.tile(x, y, z, 2)));
            if (s.tile(x + 1, y, z, 2) < 0) q.add(new Quad(x + 1, y + 1, z, 0, 0, 1, 0, -1, 0, 1, 0, 0, s.tile(x, y, z, 2)));
            if (s.tile(x, y, z - 1, 2) < 0) q.add(new Quad(x, y + 1, z, 1, 0, 0, 0, -1, 0, 0, 0, -1, s.tile(x, y, z, 2)));
            if (s.tile(x, y, z + 1, 2) < 0) q.add(new Quad(x, y + 1, z + 1, 1, 0, 0, 0, -1, 0, 0, 0, 1, s.tile(x, y, z, 2)));
        }
        return q.toArray(new Quad[0]);
    }

    private static double r(int x, int z) { return Math.hypot(x + 0.5, z + 0.5); }

    /** Casco: concha em degraus por cima, poco aceso por baixo. */
    private static Quad[] hull() {
        double[] radius = {5.2, 8.2, 10.4, 11.2, 10.2, 8.4, 6.2, 3.8, 1.9};
        return mesh(-13, 13, -4, 7, -13, 13, (x, y, z, f) -> {
            int l = y + 3;
            double d = r(x, z);
            if (l == -1) return d < 2.3 ? EYE : -1;
            if (l < 0 || l >= radius.length || d > radius[l]) return -1;
            if (f == 0) return d < 3.4 ? EYE : l == 0 ? FLESH : (int) d % 3 == 0 ? LAMP : UNDER;
            if (f == 1) return (int) (d + 0.4) % 4 == 0 ? RIB : (x * 7 + z * 3 & 3) == 0 ? PLATE2 : PLATE;
            return l == 3 ? ((int) Math.floor(Math.atan2(z + 0.5, x + 0.5) * 6) & 1) == 0 ? LAMP : RING : l > 6 ? SPINE : l % 2 == 0 ? RIB : PLATE;
        });
    }

    /** Pa do leque: nasce no aro e vai para fora em +z, mais larga no meio. */
    private static Quad[] blade() {
        int[] half = {1, 1, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 1};
        return mesh(-3, 4, 0, 1, 0, 14, (x, y, z, f) -> {
            if (y != 0 || z < 0 || z >= half.length || Math.abs(x) > half[z]) return -1;
            boolean rim = z >= 12 || Math.abs(x) == half[z] && z > 3;
            if (f == 0) return rim ? TIP : x == 0 ? z % 4 == 2 ? LAMP : FLESH2 : FLESH;
            if (f == 1) return rim ? TIP : x == 0 ? SPINE : z % 4 == 0 ? RIB : PLATE;
            return TIP;
        });
    }

    private static Quad[] small() {
        return mesh(-1, 2, 0, 1, 0, 8, (x, y, z, f) -> y != 0 || z < 0 || z > 7 || Math.abs(x) > (z == 7 || z == 0 ? 0 : 1) ? -1 : z > 5 ? TIP : f == 0 ? FLESH2 : f == 1 ? RIB : TIP);
    }

    @Override public void render(Mothership e, float yaw, float pt, PoseStack s, MultiBufferSource out, int light) {
        float open = e.open.get(pt), near = Mth.clamp(e.near.get(pt), 0, 1), age = e.tickCount + pt;
        s.pushPose();
        s.translate(0, Mth.sin(age * 0.02F) * 1.2, 0);
        s.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, e.yRotO, e.getYRot())));
        // luz do ceu do lugar, com um minimo para a silhueta existir de noite
        int lit = LightTexture.pack(9, 15);
        for (int pass = 0; pass < 2; pass++) {
            boolean glow = pass == 1;
            VertexConsumer b = out.getBuffer(glow ? RenderType.eyes(GLOW) : RenderType.entityCutoutNoCull(TEX));
            float beat = 0.6F + 0.4F * Mth.sin(age * 0.06F);
            int c = glow ? (int) (255 * Mth.clamp(mix(0.55F, 1, near) * beat, 0, 1)) : 255, l = glow ? LightTexture.FULL_BRIGHT : lit;
            draw(b, s, hull, c, l);
            for (int i = 0; i < 12; i++) fold(b, s, blade, i * 30, 9.4F, 0.1F, mix(1.28F, 0.10F + Mth.sin(age * 0.03F + i) * 0.03F, Mth.clamp(open * 1.2F - (i % 3) * 0.06F, 0, 1.1F)), c, l);
            for (int i = 0; i < 12; i++) fold(b, s, small, i * 30 + 15, 7.6F, 2.4F, mix(1.35F, 0.55F, Mth.clamp(open * 1.3F - (i % 2) * 0.1F, 0, 1.1F)), c, l);
        }
        s.popPose();
    }

    private static float mix(float a, float b, float f) { return a + (b - a) * f; }

    private static void fold(VertexConsumer b, PoseStack s, Quad[] q, float yaw, float out, float up, float lift, int c, int light) {
        s.pushPose();
        s.mulPose(Axis.YP.rotationDegrees(yaw));
        s.translate(-0.5, up, out);
        s.mulPose(Axis.XP.rotation(-lift));
        draw(b, s, q, c, light);
        s.popPose();
    }

    private static void draw(VertexConsumer b, PoseStack s, Quad[] qs, int c, int light) {
        var p = s.last();
        for (Quad q : qs) {
            float u = (q.tile & 3) / 4F, v = (q.tile >> 2) / 4F, d = 1 / 4F;
            v(b, p, q, 0, 0, u, v, c, light); v(b, p, q, 0, 1, u, v + d, c, light); v(b, p, q, 1, 1, u + d, v + d, c, light); v(b, p, q, 1, 0, u + d, v, c, light);
        }
    }

    private static void v(VertexConsumer b, PoseStack.Pose p, Quad q, int a, int k, float u, float v, int c, int light) {
        b.addVertex(p, q.x + q.ax * a + q.bx * k, q.y + q.ay * a + q.by * k, q.z + q.az * a + q.bz * k).setColor(c, c, c, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, q.nx, q.ny, q.nz);
    }

    @Override public boolean shouldRender(Mothership e, Frustum f, double x, double y, double z) { return true; }
    @Override public ResourceLocation getTextureLocation(Mothership e) { return TEX; }
}
