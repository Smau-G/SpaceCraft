package dev.spacecraft.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.rift.machine.SocketBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** O coracao do mundo flutuando sobre o pedestal. */
final class SocketRenderer implements BlockEntityRenderer<SocketBlock.Entity> {
    SocketRenderer(BlockEntityRendererProvider.Context c) {}

    @Override public void render(SocketBlock.Entity e, float pt, PoseStack ms, MultiBufferSource buf, int light, int overlay) {
        if (e.heart.isEmpty() || e.getLevel() == null) return;
        float t = e.getLevel().getGameTime() % 72000 + pt + (e.getBlockPos().hashCode() & 63);
        ms.pushPose();
        ms.translate(0.5, 1.45 + Mth.sin(t * 0.06F) * 0.06, 0.5);
        ms.mulPose(Axis.YP.rotationDegrees(t * 1.4F));
        ms.mulPose(Axis.ZP.rotationDegrees(18));
        ms.scale(1.25F, 1.25F, 1.25F);
        Minecraft.getInstance().getItemRenderer().renderStatic(e.heart, ItemDisplayContext.FIXED, light, overlay, ms, buf, e.getLevel(), 0);
        ms.popPose();
    }

    @Override public int getViewDistance() { return 128; }
}
