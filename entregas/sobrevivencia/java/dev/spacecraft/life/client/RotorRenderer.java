package dev.spacecraft.life.client;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** O eixo que gira na frente do dinamo e do motor. */
public class RotorRenderer<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {
    public RotorRenderer(BlockEntityRendererProvider.Context c) { super(c); }
    @Override protected SuperByteBuffer getRotatedModel(T be, BlockState s) { return CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, s); }
}
