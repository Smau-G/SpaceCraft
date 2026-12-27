package dev.spacecraft.alien.entity;

import dev.spacecraft.creature.Steps;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A fera de carga dos Drenn. Sem dono fica mansa: quem der trigo monta nela. */
public class Hurr extends Folk {
    private int cool;
    private boolean tame;

    public Hurr(EntityType<? extends Alien> type, Level level) { super(type, level); }

    @Override protected float openness() { return isAggressive() ? 0.8F : 0.1F; }
    @Nullable private Drenn rider() { return getFirstPassenger() instanceof Drenn d ? d : null; }

    @Override
    protected void customServerAiStep() {
        clocks();
        if (cool > 0) cool--;
        LivingEntity foe = rider() != null ? rider().getTarget() : getTarget();
        setAggressive(foe != null);
        if (state() == STRIKE) { ram(foe); return; }
        if (foe != null && foe.isAlive() && distanceTo(foe) < 4 && cool <= 0 && inFront(foe, 3.2, 60)) { setState(STRIKE); sound("strike", 1.5F, 1); return; }
        if (isVehicle()) return;
        if (foe != null) {
            if (!foe.isAlive() || distanceTo(foe) > 32 || foe instanceof Player p && !Steps.prey(p)) setTarget(null);
            else if (tickCount % 8 == 0) getNavigation().moveTo(foe, 1.5);
            return;
        }
        Drenn boss = tame ? null : near(Drenn.class, 24, d -> true);
        if (boss != null && distanceTo(boss) > 9) { if (tickCount % 20 == 0) getNavigation().moveTo(boss, 1); return; }
        if (getNavigation().isDone() && random.nextInt(140) == 0) wander(10, 0.6);
    }

    private void ram(@Nullable LivingEntity t) {
        if (stateTime == 6) setDeltaMovement(getDeltaMovement().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.7)));
        if (stateTime == 9 && t != null && inFront(t, 3, 70)) { t.hurt(damageSources().mobAttack(this), (float) attackDamage()); Vec3 f = Vec3.directionFromRotation(0, yBodyRot); fling(t, f.x * 1.1, 0.55, f.z * 1.1); }
        if (stateTime > 22) { setState(IDLE); cool = 60; }
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || rider() != null || getTarget() != null) return InteractionResult.PASS;
        if (held.is(Items.WHEAT) || held.is(Items.HAY_BLOCK) || held.is(ItemTags.FOX_FOOD)) {
            if (level().isClientSide) return InteractionResult.SUCCESS;
            held.consume(1, p);
            heal(8);
            if (!tame && random.nextInt(held.is(Items.HAY_BLOCK) ? 1 : 4) == 0) { tame = true; setPersistenceRequired(); }
            particles(tame ? ParticleTypes.HEART : ParticleTypes.SMOKE, 6, 2);
            return InteractionResult.CONSUME;
        }
        if (isVehicle()) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (tame) { p.setYRot(getYRot()); p.startRiding(this); } else refuse();
        return InteractionResult.CONSUME;
    }

    @Override protected void wronged(LivingEntity by) { if (getFirstPassenger() != by) super.wronged(by); }

    // ------------------------------------------------------------------ montada pelo jogador

    @Nullable @Override public LivingEntity getControllingPassenger() { return getFirstPassenger() instanceof Player p ? p : super.getControllingPassenger(); }
    @Override protected Vec3 getRiddenInput(Player p, Vec3 in) { return new Vec3(p.xxa * 0.4, 0, p.zza < 0 ? p.zza * 0.3 : p.zza); }
    @Override protected float getRiddenSpeed(Player p) { return (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) * (p.isSprinting() ? 1.5F : 1); }
    @Override protected void tickRidden(Player p, Vec3 in) { super.tickRidden(p, in); setRot(p.getYRot(), p.getXRot() * 0.5F); yRotO = yBodyRot = yHeadRot = getYRot(); }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) { return new Vec3(0, 1.62 + (e instanceof Drenn ? 0.35 : 0), -0.45).yRot(-getYRot() * net.minecraft.util.Mth.DEG_TO_RAD); }

    @Override public boolean removeWhenFarAway(double d) { return !tame && super.removeWhenFarAway(d); }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putBoolean("Tame", tame); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); tame = t.getBoolean("Tame"); }
}
