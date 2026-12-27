package dev.spacecraft.alien.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.alien.entity.TarvPod;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class PodRenderer extends EntityRenderer<TarvPod> {
    private static final ResourceLocation TEX = SpaceCraft.id("textures/entity/tarv_pod.png"), GLOW = SpaceCraft.id("textures/entity/tarv_pod_glow.png");
    private final ModelPart root;
    private final ModelPart[] petal = new ModelPart[6];
    private final ModelPart core;

    PodRenderer(EntityRendererProvider.Context c) {
        super(c);
        root = c.bakeLayer(AlienClient.layer("tarv_pod"));
        ModelPart body = root.getChild("body");
        for (int i = 0; i < 6; i++) petal[i] = body.getChild("petal_" + (i + 1)).getChild("petal_" + (i + 1) + "_blade");
        core = body.getChild("core");
        shadowRadius = 1.3F;
    }

    @Override public void render(TarvPod e, float yaw, float pt, PoseStack s, MultiBufferSource out, int light) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float o = e.petals.get(pt), sh = e.shake.get(pt), age = e.tickCount + pt;
        for (int i = 0; i < 6; i++) petal[i].xRot = petal[i].getInitialPose().xRot + Mth.clamp(o - i * 0.02F, 0, 1.2F) * 1.62F;
        core.yRot = age * 0.05F;
        core.y += Mth.sin(age * 0.1F) * o;
        s.pushPose();
        if (e.state() == TarvPod.FALLING) s.mulPose(Axis.YP.rotationDegrees(age * 9));
        else s.mulPose(Axis.YP.rotationDegrees(e.getId() * 47 % 360));
        s.mulPose(Axis.ZP.rotation(sh * 0.12F));
        s.scale(-1, -1, 1);
        s.translate(0, -1.501F, 0);
        root.render(s, out.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, OverlayTexture.NO_OVERLAY);
        float g = e.state() == TarvPod.FALLING ? 1 : 0.6F + 0.4F * Mth.sin(age * 0.2F);
        int v = (int) (g * 255);
        root.render(s, out.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFF000000 | v << 16 | v << 8 | v);
        s.popPose();
    }

    @Override public ResourceLocation getTextureLocation(TarvPod e) { return TEX; }
}
