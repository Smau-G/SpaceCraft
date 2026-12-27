package dev.spacecraft.alien.invasion;

import dev.spacecraft.alien.ModAliens;
import dev.spacecraft.alien.entity.Tarv;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O que os Tarv quebram e como volta. So na invasao, e nunca algo que guarde itens. */
public final class BlockWounds {
    public record Wound(BlockPos pos, BlockState state) {}

    private BlockWounds() {}

    static boolean breakable(Level l, BlockPos p, BlockState s) {
        float h = s.getDestroySpeed(l, p);
        return !s.isAir() && !s.hasBlockEntity() && h >= 0 && h <= 12 && s.getFluidState().isEmpty() && !s.is(ModAliens.TARV_SPARE);
    }

    /** Parede quebravel logo a frente. */
    public static boolean wallAhead(Tarv t) {
        if (t.invasion == null || InvasionConfig.damage() == InvasionConfig.Damage.NONE) return false;
        Vec3 f = Vec3.directionFromRotation(0, t.yBodyRot);
        int hits = 0;
        for (int y = 0; y < 3; y++) {
            BlockPos p = BlockPos.containing(t.getX() + f.x * (t.getBbWidth() / 2 + 0.8), t.getY() + 0.3 + y, t.getZ() + f.z * (t.getBbWidth() / 2 + 0.8));
            BlockState s = t.level().getBlockState(p);
            if (!s.getCollisionShape(t.level(), p).isEmpty() && breakable(t.level(), p, s)) hits++;
        }
        return hits >= 2;
    }

    /** Abre um vao de 3 por 3, dois blocos de fundo, na altura dele. Nunca abaixo dos pes. */
    public static void smash(ServerLevel l, Tarv t, Vec3 f) {
        InvasionConfig.Damage mode = InvasionConfig.damage();
        Invasion inv = t.invasion == null ? null : Invasions.get(l.getServer()).byId(t.invasion);
        if (mode == InvasionConfig.Damage.NONE || inv == null) return;
        Vec3 side = new Vec3(-f.z, 0, f.x);
        int base = Mth.floor(t.getY() + 0.2);
        for (double d = 1.2; d <= 3.3; d += 0.7) for (int s = -1; s <= 1; s++) for (int y = 0; y < 3; y++) {
            Vec3 at = t.position().add(f.scale(d)).add(side.scale(s));
            BlockPos p = new BlockPos(Mth.floor(at.x), base + y, Mth.floor(at.z));
            BlockState st = l.getBlockState(p);
            if (breakable(l, p, st)) take(l, p, st, mode == InvasionConfig.Damage.REBUILD ? inv.wounds : null, mode == InvasionConfig.Damage.PERMANENT);
        }
        Invasions.get(l.getServer()).setDirty();
    }

    /** Tira o bloco e tambem anota o que cair junto: a outra metade da porta, a tocha na parede. */
    private static void take(ServerLevel l, BlockPos p, BlockState st, List<Wound> wounds, boolean drop) {
        List<Wound> near = new ArrayList<>();
        for (Direction d : Direction.values()) { BlockPos q = p.relative(d); BlockState s = l.getBlockState(q); if (!s.isAir() && !s.hasBlockEntity()) near.add(new Wound(q, s)); }
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 14, 0.3, 0.3, 0.3, 0.12);
        SoundType so = st.getSoundType(l, p, null);
        l.playSound(null, p, so.getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1, so.getPitch() * 0.8F);
        if (drop) { l.destroyBlock(p, true); return; }
        l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        if (wounds == null) return;
        wounds.add(new Wound(p, st));
        boolean fell = false;
        for (Wound w : near) if (l.getBlockState(w.pos).isAir()) { wounds.add(w); fell = true; }
        // o que caiu junto volta na reconstrucao, entao nao pode virar item tambem
        if (fell) for (ItemEntity i : l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(1.6), i -> i.tickCount == 0)) i.discard();
    }

    /** Refaz alguns blocos por tick, do primeiro ao ultimo que caiu ao contrario. Devolve false quando acaba. */
    static boolean mend(ServerLevel l, List<Wound> wounds, int n) {
        for (int i = 0; i < n && !wounds.isEmpty(); i++) {
            Wound w = wounds.remove(wounds.size() - 1);
            if (!l.isLoaded(w.pos)) { wounds.add(0, w); return true; }
            if (!l.getBlockState(w.pos).canBeReplaced()) continue;   // o jogador ja pos outra coisa ali
            l.setBlock(w.pos, w.state, 2 | 16);
            l.sendParticles(ParticleTypes.WAX_ON, w.pos.getX() + 0.5, w.pos.getY() + 0.5, w.pos.getZ() + 0.5, 5, 0.4, 0.4, 0.4, 0.5);
            if (i == 0) l.playSound(null, w.pos, w.state.getSoundType(l, w.pos, null).getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.1F);
        }
        return !wounds.isEmpty();
    }
}
