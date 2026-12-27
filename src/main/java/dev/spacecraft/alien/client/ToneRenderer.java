package dev.spacecraft.alien.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.alien.entity.ToneBolt;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Tres aneis de tamanhos inteiros em pixels (16, 12 e 8), um atras do outro. */
final class ToneRenderer extends EntityRenderer<ToneBolt> {
    private static final ResourceLocation TEX = SpaceCraft.id("textures/entity/tone_bolt.png");
    private final net.minecraft.client.model.geom.ModelPart harpoon, arrow;
    ToneRenderer(EntityRendererProvider.Context c) { super(c); harpoon = c.bakeLayer(AlienClient.layer("drenn_harpoon")); arrow = c.bakeLayer(AlienClient.layer("sarn_arrow")); }

    @Override public void render(ToneBolt e, float yaw, float pt, PoseStack s, MultiBufferSource out, int light) {
        float age = e.tickCount + pt;
        if (e.size() < 0) {
            boolean h = e.size() == ToneBolt.HARPOON;
            s.pushPose();
            s.translate(0, 0.25, 0);
            s.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, e.yRotO, e.getYRot())));
            s.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(pt, e.xRotO, e.getXRot())));
            s.mulPose(Axis.ZP.rotationDegrees(age * 20));
            s.scale(-1, -1, 1);
            s.translate(0, -1.5, 0);
            (h ? harpoon : arrow).render(s, out.getBuffer(RenderType.entityCutoutNoCull(SpaceCraft.id("textures/entity/" + (h ? "drenn_harpoon" : "sarn_arrow") + ".png"))), light, OverlayTexture.NO_OVERLAY);
            s.popPose();
            if (h && e.getOwner() != null) rope(e, pt, s, out);
            return;
        }
        if (e.block() != null) {
            float k = e.size();
            s.pushPose();
            s.translate(0, 0.25, 0);
            s.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, e.yRotO, e.getYRot())));
            s.mulPose(Axis.XP.rotationDegrees(age * 17));
            s.mulPose(Axis.ZP.rotationDegrees(age * 7));
            s.scale(k, k, k);
            s.translate(-0.5, -0.5, -0.5);
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(e.block(), s, out, light, OverlayTexture.NO_OVERLAY);
            s.popPose();
            return;
        }
        s.pushPose();
        s.translate(0, 0.25, 0);
        s.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, e.yRotO, e.getYRot())));
        s.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(pt, e.xRotO, e.getXRot())));
        VertexConsumer b = out.getBuffer(RenderType.entityTranslucentEmissive(TEX));
        for (int i = 0; i < 3; i++) {
            s.pushPose();
            s.translate(0, 0, -i * 0.28 + Mth.sin(age * 1.2F - i) * 0.05);
            s.mulPose(Axis.ZP.rotationDegrees(age * (i % 2 == 0 ? 14 : -14)));
            float r = (16 - i * 4) / 32F, u0 = i * 16 / 64F, u = (i * 16 + 16) / 64F;
            r = 0.5F;   // cada anel ja vem desenhado no tamanho certo dentro de um quadro de 16
            var p = s.last();
            v(b, p, -r, -r, u0, 1); v(b, p, r, -r, u, 1); v(b, p, r, r, u, 0); v(b, p, -r, r, u0, 0);
            s.popPose();
        }
        s.popPose();
    }

    /** A corda do arpao, com um pouco de barriga. */
    private static void rope(ToneBolt e, float pt, PoseStack s, MultiBufferSource out) {
        var a = e.getPosition(pt).add(0, 0.25, 0);
        var b = e.getOwner().getEyePosition(pt).add(0, -0.5, 0).subtract(a);
        VertexConsumer l = out.getBuffer(RenderType.lines());
        var p = s.last();
        for (int i = 0; i < 12; i++) for (int k = 0; k < 2; k++) {
            float f = (i + k) / 12F;
            var q = b.scale(f).add(0, 0.25 - Math.sin(f * Math.PI) * 0.35, 0);
            l.addVertex(p, (float) q.x, (float) q.y, (float) q.z).setColor(0x7C, 0x54, 0x38, 255).setNormal(p, (float) (b.x / b.length()), (float) (b.y / b.length()), (float) (b.z / b.length()));
        }
    }

    private static void v(VertexConsumer b, PoseStack.Pose p, float x, float y, float u, float v) {
        b.addVertex(p, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
    }

    @Override public boolean shouldRender(ToneBolt e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return e.size() == ToneBolt.HARPOON || super.shouldRender(e, f, x, y, z); }
    @Override public ResourceLocation getTextureLocation(ToneBolt e) { return TEX; }
}
