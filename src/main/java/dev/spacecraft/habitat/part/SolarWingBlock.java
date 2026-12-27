package dev.spacecraft.habitat.part;

import dev.spacecraft.habitat.HabitatContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

/** Asa solar: um caixote no casco de onde sai um painel comprido, em sanfona, quando a nave esta no espaco. A giratoria gira no proprio eixo atras do sol. */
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
        /** FE por tick de frente para o sol, a distancia da Terra. */
        public static final int FULL = 160;
        /** So no cliente: 0 dobrado, 1 aberto. */
        public float open, openO, turn, turnO;
        public static java.util.function.Consumer<Entity> animate = e -> {};

        public Entity(BlockPos p, BlockState s) { super(HabitatContent.SOLAR_WING_ENTITY.get(), p, s); }

        public boolean tracks() { return getBlockState().is(HabitatContent.SOLAR_TRACKER.get()); }

        /** Parte da luz que o painel aproveita; sun = direcao da estrela nos eixos da nave. */
        public static double aim(Direction d, boolean tracks, org.joml.Vector3d sun) {
            if (tracks) { double along = sun.x * d.getStepX() + sun.y * d.getStepY() + sun.z * d.getStepZ(); return Math.sqrt(Math.max(0, 1 - along * along)); }
            // a fixa so tem celulas de um lado: de costas para o sol quase nao gera
            double face = d.getAxis().isVertical() ? -d.getStepY() * sun.x : sun.y;
            return 0.12 + 0.88 * Math.max(0, face);
        }

        /** Gera pela luz da estrela onde a nave esta de verdade; a energia vai para a bateria da nave. */
        void produce() {
            // a luz muda devagar: conta uma vez por segundo
            if (level.getGameTime() % 20 != 0) return;
            var ship = dev.spacecraft.habitat.Habitats.of(level.getServer()).at(level, worldPosition);
            if (ship == null || ship.leg.kind() != dev.spacecraft.habitat.Leg.Kind.ORBIT && ship.leg.kind() != dev.spacecraft.habitat.Leg.Kind.CRUISE) return;
            int make = (int) (20 * FULL * Math.min(3, dev.spacecraft.habitat.Habitats.sun(level, ship))
                    * aim(getBlockState().getValue(FACING), tracks(), dev.spacecraft.habitat.Habitats.sunward(ship.fix(level.getGameTime(), level.getDayTime()))));
            dev.spacecraft.habitat.Habitats.charge(ship, make);
        }
    }
}
