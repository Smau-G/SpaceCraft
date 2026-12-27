package dev.spacecraft.habitat.part;

import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.Habitats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Suporte de vida: com ele a nave tira oxigenio dos tanques, aquece o interior e guarda a energia das asas. Cabos ligados nele usam a mesma bateria. */
public final class SupportBlock extends HorizontalDirectionalBlock {
    public static final com.mojang.serialization.MapCodec<SupportBlock> CODEC = simpleCodec(SupportBlock::new);
    public SupportBlock(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
    @Override protected com.mojang.serialization.MapCodec<SupportBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }

    /** A bateria da nave vista por um cabo. null fora de uma nave. */
    public static IEnergyStorage battery(ServerLevel l, BlockPos p) {
        Habitat h = Habitats.of(l.getServer()).at(l, p);
        return h == null ? null : new IEnergyStorage() {
            @Override public int receiveEnergy(int n, boolean dry) { int k = Math.clamp(getMaxEnergyStored() - h.energy, 0, n); if (!dry) h.energy += k; return k; }
            @Override public int extractEnergy(int n, boolean dry) { int k = Math.clamp(h.energy, 0, n); if (!dry) h.energy -= k; return k; }
            @Override public int getEnergyStored() { return h.energy; }
            @Override public int getMaxEnergyStored() { return Habitats.energyMax(h); }
            @Override public boolean canExtract() { return true; }
            @Override public boolean canReceive() { return true; }
        };
    }
}
