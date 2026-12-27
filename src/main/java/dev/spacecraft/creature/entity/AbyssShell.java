package dev.spacecraft.creature.entity;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.terrain.Terrain;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.WorldSense;
import dev.spacecraft.creature.gen.GenKinds;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A concha gigante no ponto mais fundo de cada regiao do mar. So abre com o canto, e cada uma guarda uma perola so. */
final class AbyssShell extends Habit {
    /** Lado da regiao que tem uma concha: 400 chunks. */
    private static final int REGION = 320, OPEN = 1200;

    private int open;

    AbyssShell(GenCreature e) { super(e); }

    /** Regioes cuja perola ja foi colhida. */
    private static final class Taken extends SavedData {
        final LongOpenHashSet cells = new LongOpenHashSet();

        static Taken of(ServerLevel l) {
            return l.getDataStorage().computeIfAbsent(new Factory<>(Taken::new, (t, p) -> { Taken d = new Taken(); for (long c : t.getLongArray("Cells")) d.cells.add(c); return d; }, null), SpaceCraft.ID + "_shells");
        }

        @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider p) { t.putLongArray("Cells", cells.toLongArray()); return t; }
    }

    private static long cell(double x, double z) { return ChunkPos.asLong((int) Math.floor(x / REGION), (int) Math.floor(z / REGION)); }

    /** Fundo do mar da concha ainda cheia mais proxima; nulo se este mundo nao tem mar embaixo do gelo. */
    @Nullable
    static Vec3 nearest(ServerLevel l, Vec3 from) {
        Body b = WorldSense.body(l, from.x, from.z);
        if (b == null || !(Surface.of(b) instanceof Terrain t)) return null;
        Taken taken = Taken.of(l);
        Vec3 best = null;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            double x0 = (Math.floor(from.x / REGION) + i) * REGION, z0 = (Math.floor(from.z / REGION) + j) * REGION;
            if (taken.cells.contains(cell(x0 + 1, z0 + 1))) continue;
            Vec3 low = null;
            for (int u = 1; u < 6; u++) for (int v = 1; v < 6; v++) {
                double x = Math.floor((x0 + u * REGION / 6.0) / 16) * 16, z = Math.floor((z0 + v * REGION / 6.0) / 16) * 16;
                if (WorldSense.body(l, x, z) != b) continue;
                int y = bed(t, x - b.originX(), z - b.originZ());
                if (y > Terrain.MIN_Y && (low == null || y < low.y)) low = new Vec3(x + 0.5, y, z + 0.5);
            }
            if (low != null && (best == null || from.distanceToSqr(low) < from.distanceToSqr(best))) best = low;
        }
        return best;
    }

    /** Primeira agua de baixo para cima. */
    private static int bed(Terrain t, double x, double z) {
        Terrain.Column c = t.chunk(x, z)[0];
        for (int y = Terrain.MIN_Y + 2; y < t.sea() || y < 60; y++) {
            int k = t.block(c, y);
            if (k >= 0 && t.blocks.get(k).contains("water")) return y;
        }
        return Terrain.MIN_Y;
    }

    /** A concha deste lugar; nasce na primeira vez que alguem chega perto. */
    @Nullable
    static AbyssShell at(ServerLevel l, Vec3 site) {
        for (GenCreature g : l.getEntitiesOfClass(GenCreature.class, new AABB(BlockPos.containing(site)).inflate(10, 24, 10))) if (g.habit() instanceof AbyssShell s) return s;
        GenCreature g = ModCreatures.GEN.get("sessile").get().create(l);
        if (g == null || GenKinds.get("abyss_shell") == null) return null;
        g.become(GenKinds.get("abyss_shell"));
        double y = WorldSense.ground(l, site.x, site.y, site.z, 0, 0);
        g.moveTo(site.x, Double.isNaN(y) ? site.y : y, site.z, l.random.nextInt(8) * 45, 0);
        g.setPersistenceRequired();
        BuiltInRegistries.ITEM.getOptional(SpaceCraft.id("abyssal_pearl")).ifPresent(i -> g.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(i)));
        l.addFreshEntity(g);
        return (AbyssShell) g.habit();
    }

    void answer() {
        open = OPEN;
        e.playSound(SoundEvents.CONDUIT_ACTIVATE, 2, 0.7F);
    }

    @Override
    boolean tick() {
        e.still();
        if (open > 0) open--;
        e.setState(open > 0 ? GenCreature.SHOW : GenCreature.IDLE);
        if (open > 0 && e.tickCount % 6 == 0 && !e.getMainHandItem().isEmpty())
            ((ServerLevel) e.level()).sendParticles(ParticleTypes.GLOW, e.getX(), e.getY() + 1.1, e.getZ(), 2, 0.4, 0.3, 0.4, 0.01);
        return true;
    }

    @Override
    boolean use(Player p, InteractionHand hand) {
        ItemStack pearl = e.getMainHandItem();
        if (e.state() != GenCreature.SHOW || pearl.isEmpty()) return false;
        if (e.level() instanceof ServerLevel l) {
            e.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            if (!p.addItem(pearl)) p.drop(pearl, false);
            Taken t = Taken.of(l);
            t.cells.add(cell(e.getX(), e.getZ()));
            t.setDirty();
            open = 40;
            e.playSound(SoundEvents.CONDUIT_DEACTIVATE, 1.5F, 0.8F);
        }
        return true;
    }

    @Override boolean shrug(DamageSource s) { return !s.is(DamageTypes.FELL_OUT_OF_WORLD) && !s.is(DamageTypes.GENERIC_KILL); }
    @Override void save(CompoundTag t) { t.putInt("Open", open); }
    @Override void load(CompoundTag t) { open = t.getInt("Open"); }
}
