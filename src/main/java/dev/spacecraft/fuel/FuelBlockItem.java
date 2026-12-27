package dev.spacecraft.fuel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.loading.FMLEnvironment;

/** Coloca a maquina inteira de uma vez; o bloco clicado vira o meio da frente. */
public class FuelBlockItem extends BlockItem {
    private final FuelBlock fuel;

    public FuelBlockItem(FuelBlock b, Properties p) { super(b, p); fuel = b; }

    @Override public InteractionResult place(BlockPlaceContext c) {
        if (!c.canPlace()) return InteractionResult.FAIL;
        Level l = c.getLevel();
        Direction f = c.getHorizontalDirection().getOpposite();
        FuelMachine m = fuel.machine;
        BlockPos at = c.getClickedPos();
        AABB all = new AABB(at);
        boolean free = true;
        for (int i = 0; i < m.cells.size(); i++) {
            BlockPos p = m.place(at, i, f);
            all = all.minmax(new AABB(p));
            free &= l.isInWorldBounds(p) && l.getWorldBorder().isWithinBounds(p) && l.getBlockState(p).canBeReplaced(BlockPlaceContext.at(c, p, c.getClickedFace()))
                    && l.isUnobstructed(fuel.state(i, f), p, net.minecraft.world.phys.shapes.CollisionContext.empty());
        }
        var who = c.getPlayer();
        if (!free) {
            if (l.isClientSide && FMLEnvironment.dist.isClient()) dev.spacecraft.fuel.client.FuelClient.blocked(all);
            if (who != null && l.isClientSide) who.displayClientMessage(Component.translatable("spacecraft.fuel.space", m.size.getX() + " x " + m.size.getY() + " x " + m.size.getZ()), true);
            return InteractionResult.FAIL;
        }
        if (l.isClientSide) return InteractionResult.SUCCESS;
        put(l, at, fuel, f);
        if (l.getBlockEntity(m.place(at, m.controller, f)) instanceof FuelMachineEntity e) fuel.setPlacedBy(l, e.getBlockPos(), e.getBlockState(), who, c.getItemInHand());
        var s = fuel.defaultBlockState().getSoundType(l, at, who);
        l.playSound(null, at, s.getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS, (s.getVolume() + 1) / 2, s.getPitch() * 0.8f);
        c.getItemInHand().consume(1, who);
        return InteractionResult.SUCCESS;
    }

    /** Monta a maquina com o meio da frente em `at`. */
    public static void put(Level l, BlockPos at, FuelBlock b, Direction f) {
        FuelMachine m = b.machine;
        for (int i = 0; i < m.cells.size(); i++) if (i != m.controller) l.setBlock(m.place(at, i, f), b.state(i, f), Block.UPDATE_ALL);
        l.setBlock(m.place(at, m.controller, f), b.state(m.controller, f), Block.UPDATE_ALL);
    }
}
