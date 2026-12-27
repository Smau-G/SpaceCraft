package dev.spacecraft.fuel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Marca as partes por onde passa fluido ou item. Nao guarda nada: os canos e funis do Create so se ligam a blocos que tenham uma entidade. */
public class PortEntity extends BlockEntity {
    public PortEntity(BlockPos p, BlockState s) { super(FuelContent.PORT.get(), p, s); }
}
