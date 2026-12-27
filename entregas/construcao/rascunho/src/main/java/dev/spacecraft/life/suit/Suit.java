package dev.spacecraft.life.suit;

import dev.spacecraft.life.LifeContent;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** O traje vestido. Ar, energia e modulos ficam no peito. So conta como traje com as quatro pecas. */
public record Suit(SuitTier tier, ItemStack chest) {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** null se faltar alguma peca. O nivel e o da pior peca. */
    public static Suit of(LivingEntity e) {
        SuitTier low = SuitTier.DEEP;
        for (EquipmentSlot s : SLOTS) {
            if (!(e.getItemBySlot(s).getItem() instanceof SuitItem i)) return null;
            if (i.tier.ordinal() < low.ordinal()) low = i.tier;
        }
        return new Suit(low, e.getItemBySlot(EquipmentSlot.CHEST));
    }

    public static boolean helmet(LivingEntity e) { return e.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SuitItem; }

    private SuitTier chestTier() { return ((SuitItem) chest.getItem()).tier; }
    public int maxOxygen() { return chestTier().oxygen; }
    public int maxEnergy() { return chestTier().energy; }
    public int oxygen() { return chest.getOrDefault(LifeContent.OXYGEN, 0); }
    public int energy() { return chest.getOrDefault(LifeContent.ENERGY, 0); }
    public boolean has(SuitModule m) { return chest.getOrDefault(LifeContent.MODULES, List.<String>of()).contains(m.id); }

    /** Devolve quanto coube. */
    public int addOxygen(int n) {
        int now = Math.clamp(oxygen() + n, 0, maxOxygen()), d = now - oxygen();
        if (d != 0) chest.set(LifeContent.OXYGEN, now);
        return d;
    }

    public int addEnergy(int n) {
        int now = Math.clamp(energy() + n, 0, maxEnergy()), d = now - energy();
        if (d != 0) chest.set(LifeContent.ENERGY, now);
        return d;
    }

    public double cold() { return energy() <= 0 ? -40 : tier.cold - (has(SuitModule.THERMAL) ? 60 : 0); }
    public double hot() { return energy() <= 0 ? 60 : tier.hot + (has(SuitModule.REFRACTORY) ? 1200 : has(SuitModule.THERMAL) ? 380 : 0); }
    public double radiation() { return tier.radiation + (has(SuitModule.RADIATION) ? 1 : 0); }
}
