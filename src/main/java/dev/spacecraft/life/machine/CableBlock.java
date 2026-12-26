package dev.spacecraft.life.machine;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Cabo de energia ou cano de fluido. So desenho e ligacao: quem trabalha e {@link Links}. */
public class CableBlock extends PipeBlock {
    public static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
    public final boolean energy;

    public CableBlock(boolean energy, Properties p) {
        super(energy ? 2 / 16f : 3 / 16f, p);
        this.energy = energy;
        BlockState s = stateDefinition.any();
        for (BooleanProperty b : SIDES.values()) s = s.setValue(b, false);
        registerDefaultState(s);
    }

    @Override protected MapCodec<? extends PipeBlock> codec() { return simpleCodec(p -> new CableBlock(energy, p)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { SIDES.values().forEach(b::add); }

    private boolean joins(LevelAccessor l, BlockPos n, Direction toMe) {
        BlockState s = l.getBlockState(n);
        if (s.getBlock() instanceof CableBlock c) return c.energy == energy;
        if (!(l instanceof Level level)) return false;
        return energy ? level.getCapability(Capabilities.EnergyStorage.BLOCK, n, toMe) != null
                : level.getCapability(Capabilities.FluidHandler.BLOCK, n, toMe) != null;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockState s = defaultBlockState();
        for (Direction d : Direction.values()) s = s.setValue(SIDES.get(d), joins(c.getLevel(), c.getClickedPos().relative(d), d.getOpposite()));
        return s;
    }

    @Override protected BlockState updateShape(BlockState s, Direction d, BlockState ns, LevelAccessor l, BlockPos p, BlockPos np) {
        return s.setValue(SIDES.get(d), joins(l, np, d.getOpposite()));
    }

    @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean moved) { if (!old.is(this)) Links.bump(l); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        if (!now.is(this)) Links.bump(l);
        super.onRemove(s, l, p, now, moved);
    }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter g, BlockPos p) { return true; }
}
