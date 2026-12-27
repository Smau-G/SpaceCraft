package dev.spacecraft.habitat.part;

import dev.spacecraft.habitat.HabitatContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;

/** Asa solar: um caixote no casco de onde sai um painel comprido, em sanfona, quando a nave esta no espaco. */
public final class SolarWingBlock extends BaseEntityBlock {
    public static final com.mojang.serialization.MapCodec<SolarWingBlock> CODEC = simpleCodec(SolarWingBlock::new);
    public static final DirectionProperty FACING = DirectionalBlock.FACING;

    public SolarWingBlock(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
    @Override protected com.mojang.serialization.MapCodec<SolarWingBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getClickedFace()); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Entity(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return createTickerHelper(t, HabitatContent.SOLAR_WING_ENTITY.get(), l.isClientSide ? (a, b, c, e) -> Entity.animate.accept(e) : (a, b, c, e) -> e.produce());
    }

    public static final class Entity extends BlockEntity {
        /** Pedacos dobraveis de meio bloco. */
        public static final int FOLDS = 28;
        private static final int BUFFER = 40_000, FULL = 160;
        /** So no cliente: 0 dobrado, 1 aberto. */
        public float open, openO;
        public static java.util.function.Consumer<Entity> animate = e -> {};
        public final EnergyStorage energy = new EnergyStorage(BUFFER, 0, 2000);

        public Entity(BlockPos p, BlockState s) { super(HabitatContent.SOLAR_WING_ENTITY.get(), p, s); }

        /** Gera pela luz da estrela onde a nave esta de verdade, e empurra para o vizinho de tras. */
        void produce() {
            var ship = dev.spacecraft.habitat.Habitats.of(level.getServer()).at(level, worldPosition);
            if (ship == null || !ship.leg.kind().aloft()) return;
            int make = (int) (FULL * Math.min(3, dev.spacecraft.habitat.Habitats.sun(level, ship)));
            energy.deserializeNBT(level.registryAccess(), net.minecraft.nbt.IntTag.valueOf(Math.min(BUFFER, energy.getEnergyStored() + make)));
            Direction back = getBlockState().getValue(FACING).getOpposite();
            var to = level.getCapability(Capabilities.EnergyStorage.BLOCK, worldPosition.relative(back), back.getOpposite());
            if (to != null) energy.extractEnergy(to.receiveEnergy(energy.extractEnergy(2000, true), false), false);
        }

        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) { super.saveAdditional(t, p); t.putInt("Energy", energy.getEnergyStored()); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) { super.loadAdditional(t, p); energy.deserializeNBT(p, net.minecraft.nbt.IntTag.valueOf(t.getInt("Energy"))); }
    }
}
