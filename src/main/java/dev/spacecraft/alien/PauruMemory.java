package dev.spacecraft.alien;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

/** A memoria unica dos Pauru: o que se faz a um, em qualquer mundo, todos lembram. De -100 a 100. */
public final class PauruMemory extends SavedData {
    private final Map<UUID, Integer> of = new HashMap<>();

    public static PauruMemory get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(new Factory<>(PauruMemory::new, PauruMemory::load), "spacecraft_pauru"); }
    public static int of(Player p) { return p.getServer() == null ? 0 : get(p.getServer()).of.getOrDefault(p.getUUID(), 0); }
    public static int add(Player p, int n) {
        PauruMemory m = get(p.getServer());
        int v = Math.clamp(of(p) + n, -100, 100);
        m.of.put(p.getUUID(), v);
        m.setDirty();
        return v;
    }

    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { of.forEach((u, n) -> t.putInt(u.toString(), n)); return t; }
    private static PauruMemory load(CompoundTag t, HolderLookup.Provider r) { PauruMemory m = new PauruMemory(); for (String k : t.getAllKeys()) m.of.put(UUID.fromString(k), t.getInt(k)); return m; }
}
