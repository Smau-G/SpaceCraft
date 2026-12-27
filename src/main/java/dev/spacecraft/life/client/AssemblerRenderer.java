package dev.spacecraft.life.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.life.machine.AssemblerEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

/** O projeto flutua girando em cima do hangar e cresce conforme as etapas ficam prontas. */
final class AssemblerRenderer implements BlockEntityRenderer<AssemblerEntity> {
    private final ItemRenderer items;

    AssemblerRenderer(BlockEntityRendererProvider.Context c) { items = c.getItemRenderer(); }

    @Override public void render(AssemblerEntity m, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        Spin.draw(m, ps, buf, light);
        // Projeto ainda sem desenho nao aparece: melhor nada do que o quadrado roxo.
        if (m.shown.isEmpty() || items.getModel(m.shown, m.getLevel(), null, 0).getParticleIcon().contents().name().equals(MissingTextureAtlasSprite.getLocation())) return;
        float t = m.getLevel().getGameTime() % 7200 + pt, s = m.built <= 0 ? 0.4f : 0.5f + 0.6f * m.built;
        ps.pushPose();
        ps.translate(0.5, 1.45 + Math.sin(t / 18) * 0.05, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(t * (m.built > 0 ? 3 : 1)));
        ps.scale(s, s, s);
        items.renderStatic(m.shown, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, overlay, ps, buf, m.getLevel(), 0);
        ps.popPose();
    }

    @Override public AABB getRenderBoundingBox(AssemblerEntity m) { return new AABB(m.getBlockPos()).expandTowards(0, 1.5, 0); }
}
