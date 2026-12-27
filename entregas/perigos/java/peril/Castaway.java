package dev.spacecraft.peril;

import dev.spacecraft.creature.Ease;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Naufrago: alguem que ficou. Troca o que sabe e o que guardou por ar e comida. Um em cada cinco e isca. */
public class Castaway extends VoidCreature {
    public static final int WAITING = 0, WAVING = 1, GRATEFUL = 2;
    public static final ResourceKey<LootTable> GIFT = ResourceKey.create(Registries.LOOT_TABLE, dev.spacecraft.SpaceCraft.id("gameplay/castaway_gift"));
    private static final int NEEDS = 3;
    public final Ease wave = new Ease(0.08F, 0.8F);
    private int given;
    private boolean bait, sprung;
    private Vec3 home;

    public Castaway(EntityType<? extends Castaway> t, Level l) { super(t, l); setPersistenceRequired(); }
    public static AttributeSupplier.Builder attributes() { return net.minecraft.world.entity.Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20); }
    public void setBait() { bait = true; }

    @Override protected boolean staysInSpace() { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    @Override protected void customServerAiStep() {
        if (home == null) home = position();
        steer(home.add(0, Math.sin(tickCount * 0.04) * 0.12, 0), 0.03, 0.05);
        Player p = level().getNearestPlayer(this, 18);
        if (p == null) { if (state() == WAVING) setState(WAITING); return; }
        aim(p.getEyePosition().subtract(getEyePosition()), 8);
        if (state() == WAITING && hasLineOfSight(p)) setState(WAVING);
        if (state() == GRATEFUL && stateTime > 60) setState(WAITING);
    }

    @Override protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        boolean food = s.has(DataComponents.FOOD), air = s.is(Peril.AIR_GIFTS);
        if (!food && !air || given >= NEEDS) {
            p.displayClientMessage(Component.translatable("spacecraft.castaway." + (given >= NEEDS ? "done" : "need_" + (1 + random.nextInt(3)))), false);
            return InteractionResult.CONSUME;
        }
        s.consume(1, p);
        given++;
        setState(GRATEFUL);
        p.displayClientMessage(Component.translatable("spacecraft.castaway." + (bait ? "bait_" : "thanks_") + given), false);
        ServerLevel l = (ServerLevel) level();
        LootParams lp = new LootParams.Builder(l).withParameter(LootContextParams.ORIGIN, position()).withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT);
        for (ItemStack i : l.getServer().reloadableRegistries().getLootTable(GIFT).getRandomItems(lp)) if (!p.getInventory().add(i)) spawnAtLocation(i);
        if (bait && given == 2 && !sprung) { sprung = true; Encounters.ambush(l, position()); }
        return InteractionResult.CONSUME;
    }

    @Override protected void animate() { wave.tick(state() == WAVING ? 1 : 0); }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("Given", given); t.putBoolean("Bait", bait); t.putBoolean("Sprung", sprung); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); given = t.getInt("Given"); bait = t.getBoolean("Bait"); sprung = t.getBoolean("Sprung"); }
}
