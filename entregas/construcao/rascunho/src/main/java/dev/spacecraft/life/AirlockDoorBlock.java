package dev.spacecraft.life;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** Abre com a mao, fecha sozinha em 2 segundos e nunca deixa o ar passar (tag airtight). */
public class AirlockDoorBlock extends DoorBlock {
    public static final BlockSetType SET = new BlockSetType("spacecraft_airlock", true, true, false, BlockSetType.PressurePlateSensitivity.EVERYTHING,
            SoundType.METAL, Sfx.of("machine.airlock_close"), Sfx.of("machine.airlock_open"), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundEvents.IRON_TRAPDOOR_OPEN,
            SoundEvents.METAL_PRESSURE_PLATE_CLICK_OFF, SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundEvents.STONE_BUTTON_CLICK_ON);

    public AirlockDoorBlock(Properties p) { super(SET, p); }

    private static BlockPos lower(BlockState s, BlockPos p) { return s.getValue(HALF) == DoubleBlockHalf.LOWER ? p : p.below(); }

    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        InteractionResult r = super.useWithoutItem(s, l, p, who, hit);
        if (!l.isClientSide) l.scheduleTick(lower(s, p), this, 40);
        return r;
    }

    @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource rnd) {
        if (!s.getValue(OPEN) || s.getValue(POWERED)) return;
        if (!l.getEntitiesOfClass(Player.class, new AABB(p).expandTowards(0, 1, 0)).isEmpty()) { l.scheduleTick(p, this, 20); return; }
        setOpen(null, l, s, p, false);
    }
}
