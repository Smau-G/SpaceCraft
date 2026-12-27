package dev.spacecraft.alien.invasion;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Uma invasao em andamento, do batedor ate a base refeita. */
public final class Invasion {
    /** SCOUT: da para evitar matando o batedor. COUNTDOWN: da para evitar calando a base. MENDING: a base se refaz. */
    public enum Stage { SCOUT, COUNTDOWN, WAVES, MENDING }

    public final UUID id, player;
    public final ResourceKey<Level> dim;
    public final BlockPos center;
    public Stage stage = Stage.SCOUT;
    public int timer, wave, waveSize, away;
    /** Capsulas ainda no ar. */
    public int falling;
    public boolean lost;
    public final Set<UUID> alive = new HashSet<>();
    public final List<BlockWounds.Wound> wounds = new ArrayList<>();

    public Invasion(UUID id, UUID player, ResourceKey<Level> dim, BlockPos center) { this.id = id; this.player = player; this.dim = dim; this.center = center; }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("Id", id); t.putUUID("Player", player); t.putString("Dim", dim.location().toString()); t.putLong("Center", center.asLong());
        t.putString("Stage", stage.name()); t.putInt("Timer", timer); t.putInt("Wave", wave); t.putInt("Size", waveSize); t.putInt("Away", away); t.putInt("Falling", falling); t.putBoolean("Lost", lost);
        ListTag a = new ListTag();
        for (UUID u : alive) a.add(NbtUtils.createUUID(u));
        t.put("Alive", a);
        ListTag w = new ListTag();
        for (BlockWounds.Wound x : wounds) { CompoundTag c = new CompoundTag(); c.putLong("P", x.pos().asLong()); c.put("S", NbtUtils.writeBlockState(x.state())); w.add(c); }
        t.put("Wounds", w);
        return t;
    }

    static Invasion load(CompoundTag t) {
        Invasion i = new Invasion(t.getUUID("Id"), t.getUUID("Player"), ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("Dim"))), BlockPos.of(t.getLong("Center")));
        i.stage = Stage.valueOf(t.getString("Stage")); i.timer = t.getInt("Timer"); i.wave = t.getInt("Wave"); i.waveSize = t.getInt("Size"); i.away = t.getInt("Away"); i.falling = t.getInt("Falling"); i.lost = t.getBoolean("Lost");
        for (Tag a : t.getList("Alive", Tag.TAG_INT_ARRAY)) i.alive.add(NbtUtils.loadUUID(a));
        for (Tag w : t.getList("Wounds", Tag.TAG_COMPOUND)) { CompoundTag c = (CompoundTag) w; i.wounds.add(new BlockWounds.Wound(BlockPos.of(c.getLong("P")), NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), c.getCompound("S")))); }
        return i;
    }
}
