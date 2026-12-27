package dev.spacecraft.fuel;

import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

import java.util.List;

/** Uma parte de uma maquina de combustivel. So a parte controladora guarda dados e recebe o eixo; quebrar qualquer uma leva todas. */
public class FuelBlock extends KineticBlock implements IBE<FuelMachineEntity>, IProxyHoveringInformation, IWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** O construtor de Block pede as propriedades antes de os campos existirem. */
    private static final ThreadLocal<FuelMachine> BUILDING = new ThreadLocal<>();
    private static boolean removing;

    public final FuelMachine machine;
    public final IntegerProperty part;

    public static FuelBlock create(FuelMachine m, Properties p) {
        BUILDING.set(m);
        try { return new FuelBlock(m, p); } finally { BUILDING.remove(); }
    }

    private FuelBlock(FuelMachine m, Properties p) {
        super(p);
        machine = m;
        part = (IntegerProperty) stateDefinition.getProperty("part");
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(part, m.controller));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, IntegerProperty.create("part", 0, BUILDING.get().cells.size() - 1));
    }

    public BlockState state(int p, Direction facing) { return defaultBlockState().setValue(part, p).setValue(FACING, facing); }
    public boolean main(BlockState s) { return s.getValue(part) == machine.controller; }
    public BlockPos controller(BlockPos p, BlockState s) { return machine.at(p, s.getValue(part), machine.controller, s.getValue(FACING)); }
    public FuelMachineEntity entity(BlockGetter l, BlockPos p, BlockState s) { return l.getBlockEntity(controller(p, s)) instanceof FuelMachineEntity m ? m : null; }

    // ------------------------------------------------ eixo

    @Override public boolean hasShaftTowards(LevelReader l, BlockPos p, BlockState s, Direction side) {
        return machine.shaft != null && main(s) && side == shaft(s);
    }
    private Direction shaft(BlockState s) { return FuelMachine.turn(s.getValue(FACING)).rotate(machine.shaft); }
    @Override public Direction.Axis getRotationAxis(BlockState s) { return machine.shaft == null ? Direction.Axis.Y : shaft(s).getAxis(); }

    // ------------------------------------------------ corpo

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return machine.shape(s.getValue(part), s.getValue(FACING)); }
    @Override protected VoxelShape getOcclusionShape(BlockState s, BlockGetter g, BlockPos p) { return net.minecraft.world.phys.shapes.Shapes.empty(); }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter g, BlockPos p) { return true; }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter g, BlockPos p) { return 1; }
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }

    @Override public Class<FuelMachineEntity> getBlockEntityClass() { return FuelMachineEntity.class; }
    @Override public BlockEntityType<? extends FuelMachineEntity> getBlockEntityType() { return FuelContent.ENTITIES_BY_MACHINE.get(machine).get(); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        if (main(s)) return IBE.super.newBlockEntity(p, s);
        return machine.opens(s.getValue(part)) ? new PortEntity(p, s) : null;
    }
    @Override public <S extends BlockEntity> BlockEntityTicker<S> getTicker(Level l, BlockState s, BlockEntityType<S> t) { return main(s) ? IBE.super.getTicker(l, s, t) : null; }

    @Override public void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        if (main(s)) IBE.onRemove(s, l, p, now);
        super.onRemove(s, l, p, now, moved);
        if (now.is(this) || removing || l.isClientSide) return;
        removing = true;
        try {
            Direction f = s.getValue(FACING);
            for (int i = 0; i < machine.cells.size(); i++) {
                BlockPos q = machine.at(p, s.getValue(part), i, f);
                if (l.getBlockState(q) == state(i, f)) l.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        } finally { removing = false; }
    }

    /** Uma estrutura inteira nao gira no lugar; a chave agachado desmonta como nas maquinas do Create. */
    @Override public InteractionResult onWrenched(BlockState s, UseOnContext c) { return InteractionResult.PASS; }

    // ------------------------------------------------ uso

    @Override protected ItemInteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player who, InteractionHand h, BlockHitResult hit) {
        FuelMachineEntity m = entity(l, p, s);
        if (m == null || st.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (FluidUtil.getFluidHandler(st.copyWithCount(1)).isPresent()) {
            if (l.isClientSide) return ItemInteractionResult.SUCCESS;
            return FluidUtil.interactWithFluidHandler(who, h, m.hand()) ? ItemInteractionResult.CONSUME : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (machine.slots > 0 && m.wants(st)) {
            if (!l.isClientSide) who.setItemInHand(h, m.insert(st));
            return ItemInteractionResult.sidedSuccess(l.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        FuelMachineEntity m = machine.slots > 0 ? entity(l, p, s) : null;
        if (m == null || !m.holds()) return InteractionResult.PASS;
        if (!l.isClientSide) m.take(who);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {
        FuelMachineEntity m = entity(l, p, s);
        return m == null ? 0 : m.signal();
    }

    @Override public BlockPos getInformationSource(Level l, BlockPos p, BlockState s) { return controller(p, s); }

    @Override public void appendHoverText(ItemStack st, Item.TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable("block.spacecraft." + machine.id + ".tip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
