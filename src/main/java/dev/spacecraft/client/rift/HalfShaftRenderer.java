package dev.spacecraft.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.spacecraft.rift.machine.DriveBlock;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** O meio eixo do Create girando na unica face que recebe rotacao. */
final class HalfShaftRenderer<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {
    HalfShaftRenderer(BlockEntityRendererProvider.Context c) { super(c); }

    @Override protected void renderSafe(T be, float pt, PoseStack ms, MultiBufferSource buf, int light, int overlay) {
        var s = be.getBlockState();
        Direction d = s.hasProperty(DriveBlock.FACING) ? s.getValue(DriveBlock.FACING) : Direction.UP;
        renderRotatingBuffer(be, CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, s, d), ms, buf.getBuffer(RenderType.solid()), light);
    }
}
