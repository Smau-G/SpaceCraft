package dev.spacecraft.rift.machine;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.world.ModWorld;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class SiphonEntity extends KineticBlockEntity {
    /** Um dia do Minecraft a 256 giros; mais devagar demora mais, e abaixo de 128 nao puxa nada. */
    public static final int FULL = 24_000 * 256, SLOWEST = 128;
    private int drawn;

    public SiphonEntity(BlockPos p, BlockState s) { super(Machines.SIPHON_ENTITY.get(), p, s); }

    /** Id do mundo onde a maquina esta, ou null onde nao ha chao de mundo nenhum. */
    public static String world(Level l, BlockPos p) {
        if (l.dimension() == Level.OVERWORLD) return "earth";
        if (l.dimension() != ModWorld.COSMOS || Universe.isSpace(p.getZ())) return null;
        Body b = Universe.surfaceAt(p.getX(), p.getZ());
        return b == null ? null : b.id;
    }

    @Override public void tick() {
        super.tick();
        float v = Math.abs(getSpeed());
        if (level == null || v < SLOWEST || drawn >= FULL || world(level, worldPosition) == null) return;
        if (!(level instanceof ServerLevel l)) return;
        int before = drawn / (FULL / 100);
        drawn = Math.min(FULL, drawn + (int) v);
        setChanged();
        if (l.getGameTime() % 10 == 0) l.sendParticles(ParticleTypes.REVERSE_PORTAL, worldPosition.getX() + 0.5, worldPosition.getY() - 0.1, worldPosition.getZ() + 0.5, 6, 1.6, 0.1, 1.6, 0.02);
        if (l.getGameTime() % 100 == 0) l.playSound(null, worldPosition, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 1.6F, 0.5F + drawn * 0.5F / FULL);
        if (drawn / (FULL / 100) != before) sendData();
    }

    InteractionResult take(Player who) {
        if (drawn < FULL) {
            String w = world(level, worldPosition);
            who.displayClientMessage(w == null ? Component.translatable("gui.spacecraft.siphon_nowhere")
                    : Component.translatable("gui.spacecraft.siphon", drawn / (FULL / 100)), true);
            return InteractionResult.SUCCESS;
        }
        ItemStack s = new ItemStack(Machines.HEART.get());
        s.set(Machines.WORLD.get(), world(level, worldPosition));
        if (!who.getInventory().add(s)) Block.popResource(level, worldPosition.above(), s);
        level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1, 0.5F);
        drawn = 0;
        sendData();
        return InteractionResult.SUCCESS;
    }

    @Override public boolean addToGoggleTooltip(List<Component> out, boolean sneaking) {
        super.addToGoggleTooltip(out, sneaking);
        out.add(Component.literal("    ").append(Component.translatable("gui.spacecraft.siphon", drawn / (FULL / 100)).withStyle(ChatFormatting.GOLD)));
        return true;
    }

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) { super.write(t, r, client); t.putInt("drawn", drawn); }
    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) { super.read(t, r, client); drawn = t.getInt("drawn"); }
}
