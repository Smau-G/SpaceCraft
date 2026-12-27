package dev.spacecraft.alien.entity;

import dev.spacecraft.alien.ModAliens;
import dev.spacecraft.alien.PauruMemory;
import dev.spacecraft.creature.Steps;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Povo fungo de uma memoria so. Curam quem os trata bem; a Raiz-mae nunca sai do lugar e faz brotar os outros. */
public class Pauru extends Folk {
    private int cool, sprouts, gift;
    @Nullable private LivingEntity patient;

    public Pauru(EntityType<? extends Alien> type, Level level) { super(type, level); }

    private boolean rooted() { return is("rootmother"); }

    @Override protected float openness() { return switch (state()) { case CALL, GREET, HURL -> 1; case ALERT -> 0.8F; default -> 0; }; }
    @Override protected boolean angryAt(Player p) { return PauruMemory.of(p) < -20; }

    @Override
    protected void customServerAiStep() {
        clocks();
        if (cool > 0) cool--;
        if (gift > 0) gift--;
        LivingEntity foe = getTarget();
        switch (state()) {
            case STRIKE -> { blow(foe, 13, 28, 2.8, 0.7, 0.55); if (stateTime == 13) dust(24, 1, 0.1); return; }
            case CALL -> { heal(); return; }
            case HURL -> { spores(); return; }
            default -> {}
        }
        if (foe == null && tickCount % 20 == 0 && nearestPrey(rooted() ? 9 : 14) instanceof Player p && PauruMemory.of(p) < -50 && !is("sprout")) setTarget(foe = p);
        if (foe != null) {
            double d = distanceTo(foe);
            if (!foe.isAlive() || d > 26 || foe instanceof Player p && !Steps.prey(p)) setTarget(null);
            else if (rooted()) { if (d < 11 && cool <= 0) { cool = 130; setState(HURL); sound("puff", 1.5F, 0.8F); } return; }
            else if (is("walker")) { if (d < 3.6 && cool <= 0) { cool = 20; getNavigation().stop(); setState(STRIKE); sound("strike", 1.2F, 1); } else if (tickCount % 8 == 0) getNavigation().moveTo(foe, 1.35); return; }
            else { if (is("healer") && d < 5 && cool <= 0) { cool = 160; getNavigation().stop(); setState(HURL); sound("puff", 1, 1.1F); } else fleeFrom(foe, 1.6); return; }
        }
        if (is("healer") && cool <= 0 && tickCount % 10 == 0 && (patient = hurtOne()) != null) {
            if (distanceTo(patient) > 5) { getNavigation().moveTo(patient, 1.1); return; }
            getNavigation().stop();
            setState(CALL);
            sound("heal", 1, 1);
            return;
        }
        if (rooted()) { root(); return; }
        if (attend(6, 44)) return;
        Player p = level().getNearestPlayer(this, 12);
        if (is("sprout") && p != null && !p.isSpectator() && PauruMemory.of(p) >= 0 && distanceTo(p) > 4) { if (getNavigation().isDone()) getNavigation().moveTo(p, 1); return; }   // curioso: vai atras de quem passa
        if (is("sprout") && getNavigation().isDone() && onGround() && random.nextInt(60) == 0) { setDeltaMovement(getDeltaMovement().add(0, 0.32, 0)); return; }
        if (getNavigation().isDone() && random.nextInt(is("walker") ? 160 : 90) == 0) wander(12, is("walker") ? 0.6 : 0.75);
        if (is("walker") && moved.horizontalDistance() > 0.02 && tickCount % 30 == 0) grow();
    }

    /** Por onde o Andarilho passa, o chao que puder brotar brota. */
    private void grow() {
        var at = blockPosition().offset(random.nextInt(5) - 2, -1, random.nextInt(5) - 2);
        var s = level().getBlockState(at);
        if (s.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock b && b.isValidBonemealTarget(level(), at, s) && b.isBonemealSuccess(level(), random, at, s)) b.performBonemeal((ServerLevel) level(), random, at, s);
        particles(ParticleTypes.SPORE_BLOSSOM_AIR, 6, 2.6);
    }

    @Nullable private LivingEntity hurtOne() {
        LivingEntity best = null;
        for (LivingEntity l : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(14, 6, 14))) {
            boolean friend = l instanceof Player p ? Steps.prey(p) && PauruMemory.of(p) >= 0 : l instanceof Alien a && kin(a);
            if (friend && l.isAlive() && l.getHealth() < l.getMaxHealth() - 1 && (best == null || distanceToSqr(l) < distanceToSqr(best))) best = l;
        }
        return best;
    }

    private void heal() {
        if (patient != null) { face(patient.getX(), patient.getZ(), 10); getLookControl().setLookAt(patient, 20, 20); }
        if (stateTime == 22 && patient != null && patient.isAlive() && level() instanceof ServerLevel l) {
            Vec3 a = position().add(0, 2.2, 0), b = patient.getBoundingBox().getCenter();
            for (int i = 0; i <= 14; i++) { Vec3 v = a.lerp(b, i / 14.0); l.sendParticles(ParticleTypes.GLOW, v.x, v.y + Math.sin(i / 14.0 * Math.PI) * 0.8, v.z, 1, 0.05, 0.05, 0.05, 0); }
            int kind = patient instanceof Player p && PauruMemory.of(p) > 40 ? 1 : 0;
            patient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, kind));
            patient.removeEffect(MobEffects.POISON);
            patient.removeEffect(MobEffects.WITHER);
        }
        if (stateTime > 46) { setState(IDLE); cool = 240; patient = null; }
    }

    private void spores() {
        double r = rooted() ? 8 : 4.5;
        if (stateTime >= 10 && stateTime < 34 && stateTime % 3 == 0) particles(ParticleTypes.SPORE_BLOSSOM_AIR, 30, rooted() ? 3 : 1.8);
        if (stateTime == 14 && level() instanceof ServerLevel l) {
            for (int i = 0; i < 40; i++) { double a = i * Math.PI / 20; l.sendParticles(ParticleTypes.GLOW_SQUID_INK, getX() + Math.cos(a) * r * 0.4, getY() + 0.8, getZ() + Math.sin(a) * r * 0.4, 0, Math.cos(a), 0.05, Math.sin(a), 0.25); }
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 3, r), e -> !kin(e) && (e == getTarget() || e instanceof Player p && Steps.prey(p) && angryAt(p)))) {
                e.addEffect(new MobEffectInstance(MobEffects.POISON, rooted() ? 160 : 90), this);
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140), this);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 1), this);
            }
        }
        if (stateTime > 40) setState(IDLE);
    }

    private void root() {
        setYRot(yBodyRot);
        if (attend(9, 70)) return;
        if (++sprouts > 6000) {
            sprouts = 0;
            if (level().getEntitiesOfClass(Pauru.class, getBoundingBox().inflate(24)).size() < 6 && level() instanceof ServerLevel l) {
                Alien s = ModAliens.type("pauru_sprout").create(l);
                double a = random.nextDouble() * Math.PI * 2;
                s.moveTo(getX() + Math.cos(a) * 3, getY(), getZ() + Math.sin(a) * 3, random.nextFloat() * 360, 0);
                if (l.noCollision(s)) { s.finalizeSpawn(l, l.getCurrentDifficultyAt(blockPosition()), MobSpawnType.BREEDING, null); l.addFreshEntity(s); setState(CALL); }
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && isAlive() && (held.is(Items.BONE_MEAL) || held.is(Items.ROTTEN_FLESH) || held.is(Items.GLOW_BERRIES))) {   // adubo e presente
            if (level().isClientSide) return InteractionResult.SUCCESS;
            held.consume(1, p);
            int v = PauruMemory.add(p, 4);
            if (v >= -20) setTarget(null);
            particles(v < 0 ? ParticleTypes.SMOKE : ParticleTypes.HAPPY_VILLAGER, 6, getBbHeight() * 0.8);
            sound(v < 0 ? "refuse" : "greet", 1, 1.1F);
            super.heal(4);
            return InteractionResult.CONSUME;
        }
        if (rooted() && hand == InteractionHand.MAIN_HAND) {
            if (level().isClientSide) return InteractionResult.SUCCESS;
            int v = PauruMemory.of(p);
            p.displayClientMessage(Component.translatable("alien.spacecraft.pauru." + (v < -50 ? "foe" : v < -20 ? "wary" : v < 20 ? "new" : v < 60 ? "friend" : "kin")), true);
            if (v >= 60 && gift <= 0) { gift = 24000; setState(GREET); p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 6000, 2)); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1)); return super.mobInteract(p, hand); }
            return v < -20 ? InteractionResult.CONSUME : super.mobInteract(p, hand);
        }
        return super.mobInteract(p, hand);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean ok = super.hurt(s, amount);
        if (ok && !level().isClientSide && s.getEntity() instanceof Player p && !p.isCreative()) PauruMemory.add(p, isDeadOrDying() ? -40 : -8);
        return ok;
    }

    @Override public boolean isPushable() { return !rooted() && super.isPushable(); }
    @Override public void travel(Vec3 v) { if (rooted()) { setDeltaMovement(0, getDeltaMovement().y, 0); super.travel(Vec3.ZERO); } else super.travel(v); }
    @Override public boolean removeWhenFarAway(double d) { return !rooted() && super.removeWhenFarAway(d); }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("Sprouts", sprouts); t.putInt("Gift", gift); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); sprouts = t.getInt("Sprouts"); gift = t.getInt("Gift"); }
}
