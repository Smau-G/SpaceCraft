package dev.spacecraft.life.machine;

import com.mojang.serialization.MapCodec;
import dev.spacecraft.life.LifeContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

public class MachineBlock extends KineticBlock implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Nivel mostrado na frente da bateria, 0 a 4. */
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, 4);
    private static final VoxelShape PANEL = Block.box(0, 0, 0, 16, 6, 16);
    public final MachineKind kind;

    public MachineBlock(MachineKind kind, Properties p) {
        super(p);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(CHARGE, 0));
    }

    @Override protected MapCodec<? extends Block> codec() { return simpleCodec(p -> new MachineBlock(kind, p)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT, CHARGE); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { 
        Direction front = c.getHorizontalDirection().getOpposite();
        // Como no Create: se ha um eixo vizinho, a maquina ja nasce encaixada nele; agachado, vale para onde se olha.
        if (kind.shaft && (c.getPlayer() == null || !c.getPlayer().isShiftKeyDown())) {
            Direction found = null;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = c.getClickedPos().relative(d);
                BlockState s = c.getLevel().getBlockState(q);
                if (!(s.getBlock() instanceof IRotate r) || !r.hasShaftTowards(c.getLevel(), q, s, d.getOpposite())) continue;
                if (found != null && found.getAxis() != d.getAxis()) { found = null; break; }
                if (found == null || d == front.getOpposite()) found = d;
            }
            if (found != null) front = found.getOpposite();
        }
        return defaultBlockState().setValue(FACING, front);
    }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override public boolean hasShaftTowards(LevelReader l, BlockPos p, BlockState s, Direction face) { return kind.shaft && face == s.getValue(FACING).getOpposite(); }
    @Override public Axis getRotationAxis(BlockState s) { return s.getValue(FACING).getAxis(); }
    @Override public boolean hideStressImpact() { return !kind.shaft; }
    @Override public net.minecraft.world.MenuProvider getMenuProvider(BlockState s, Level l, BlockPos p) { return l.getBlockEntity(p) instanceof MachineEntity m ? m : null; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return kind == MachineKind.SOLAR ? PANEL : super.getShape(s, g, p, c); }

    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return LifeContent.create(kind, p, s); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide && !kind.shaft ? null : (lv, p, st, be) -> ((MachineEntity) be).tick();
    }

    @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
        dev.spacecraft.life.client.LifeSounds.machine(s, p, kind);
        if (!s.getValue(LIT) || r.nextInt(3) != 0) return;
        double a = p.getX() + 0.2 + r.nextDouble() * 0.6, b = p.getZ() + 0.2 + r.nextDouble() * 0.6;
        if (kind == MachineKind.COMBUSTION) l.addParticle(ParticleTypes.SMOKE, a, p.getY() + 1.05, b, 0, 0.03, 0);
        if (kind == MachineKind.ARC_FURNACE) l.addParticle(ParticleTypes.ELECTRIC_SPARK, a, p.getY() + 1.05, b, 0, 0.08, 0);
        if (kind == MachineKind.ELECTROLYZER) l.addParticle(ParticleTypes.BUBBLE_POP, a, p.getY() + 1.05, b, 0, 0.04, 0);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player who, InteractionHand h, BlockHitResult hit) {
        // A chave inglesa gira ou recolhe a maquina em vez de abrir a tela.
        if (AllItems.WRENCH.isIn(st)) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (kind.tanks() > 0 && FluidUtil.getFluidHandler(st).isPresent()) {
            if (l.isClientSide) return ItemInteractionResult.SUCCESS;
            if (FluidUtil.interactWithFluidHandler(who, h, l, p, null)) return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (who instanceof ServerPlayer sp && l.getBlockEntity(p) instanceof MachineEntity m) sp.openMenu(m, p);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override public void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean moved) { super.onPlace(s, l, p, old, moved); if (!old.is(this)) Links.bump(l); }

    @Override public void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        if (!now.is(this)) {
            Links.bump(l);
            if (l.getBlockEntity(p) instanceof MachineEntity m) {
                for (int i = 0; i < m.items.getSlots(); i++) popResource(l, p, m.items.getStackInSlot(i));
                m.dropExtra();
            }
        }
        super.onRemove(s, l, p, now, moved);
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
    /** Comparador: energia guardada, ou o tanque. */
    @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {
        if (!(l.getBlockEntity(p) instanceof MachineEntity m)) return 0;
        if (kind == MachineKind.TANK) return m.tanks[0].getFluidAmount() * 15 / m.tanks[0].getCapacity();
        if (kind == MachineKind.DISTRIBUTOR) return ((DistributorEntity) m).signal();
        return (int) (m.energy.getEnergyStored() * 15L / Math.max(1, kind.energy));
    }
}
