package dev.spacecraft.life.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.spacecraft.life.probe.DialBlock;
import dev.spacecraft.life.probe.DialEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/** O ponteiro do Create, no nosso mostrador. */
public class DialRenderer extends SafeBlockEntityRenderer<DialEntity> {
    public DialRenderer(BlockEntityRendererProvider.Context c) {}

    @Override protected void renderSafe(DialEntity e, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        float pivot = 5.75f / 16, at = Mth.lerp(pt, e.before, e.needle);
        CachedBuffers.partial(AllPartialModels.GAUGE_DIAL, e.getBlockState())
                .rotateCentered((float) ((-e.getBlockState().getValue(DialBlock.FACING).toYRot() - 90) / 180 * Math.PI), Direction.UP)
                .translate(0, pivot, pivot).rotate((float) (Math.PI / 2 * -at), Direction.EAST).translate(0, -pivot, -pivot)
                .light(light).renderInto(ps, buf.getBuffer(RenderType.solid()));
    }
}
