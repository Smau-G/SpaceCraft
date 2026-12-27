package dev.spacecraft.alien.entity;

import dev.spacecraft.creature.Steps;
import dev.spacecraft.creature.WorldSense;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Pedras soltas em volta de um miolo em brasa. No frio da noite viram estatua; o sol, ou um balde de lava, acorda. */
public class Okrun extends Folk {
    /** Mundos quentes de dia e de noite. */
    private static final Set<String> ALWAYS_HOT = Set.of("venus", "janssen");
    private int cool, rock;

    public Okrun(EntityType<? extends Alien> type, Level level) { super(type, level); }

    /** 1 aceso, 0 apagado: o modelo junta as pedras e a brasa some. */
    @Override protected float openness() { return state() == STUN ? 0 : state() == IDLE || state() == GREET ? 0.6F : 1; }
    public boolean statue() { return state() == STUN; }

    private boolean cold() {
        var b = WorldSense.body(level(), getX(), getZ());
        if (isInWaterRainOrBubble() || isInPowderSnow) return true;
        if (b != null && ALWAYS_HOT.contains(b.id) || WorldSense.sun(level(), getX(), getZ()) > -0.05) return false;
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-3, -1, -3), blockPosition().offset(3, 2, 3))) {
            var s = level().getBlockState(p);
            if (s.is(Blocks.LAVA) || s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.FIRE) || s.is(BlockTags.CAMPFIRES)) return false;
        }
        return true;
    }

    @Override
    protected void customServerAiStep() {
        clocks();
        if (cool > 0) cool--;
        if (rock > 0) rock--;
        if (tickCount % 40 == 3 && cold() != statue()) {
            if (statue()) { setState(IDLE); sound("wake", 1.5F, 1); particles(ParticleTypes.LAVA, 8, getBbHeight() / 2); }
            else { getNavigation().stop(); setTarget(null); customer = null; setState(STUN); sound("freeze", 1.5F, 1); particles(ParticleTypes.LARGE_SMOKE, 14, getBbHeight() / 2); }
        }
        if (statue()) { getNavigation().stop(); return; }
        LivingEntity foe = getTarget();
        boolean big = is("colossus");
        switch (state()) {
            case STRIKE -> { strike(foe); return; }
            case HURL -> { hurl(foe); return; }
            case CALL -> { if (stateTime == 14) roar(); if (stateTime > 34) setState(IDLE); return; }
            default -> {}
        }
        if (foe == null && !is("smith") && tickCount % 10 == 0) {
            Player p = nearestPrey(big ? 26 : is("spark") ? 12 : 16);
            if (p != null && (big || hasLineOfSight(p))) { setTarget(foe = p); if (!is("spark")) { getNavigation().stop(); face(p.getX(), p.getZ(), 60); setState(CALL); sound("roar", big ? 4 : 1.5F, 1); return; } }
        }
        if (foe != null) {
            if (!foe.isAlive() || distanceTo(foe) > 40 || foe instanceof Player p && !Steps.prey(p)) { setTarget(null); return; }
            getLookControl().setLookAt(foe, 30, 30);
            double d = distanceTo(foe) - getBbWidth() / 2;
            if (d < reach() && cool <= 0) { getNavigation().stop(); setState(STRIKE); sound("strike", big ? 2 : 1, 1); return; }
            if ((big || is("spark")) && rock <= 0 && d > (big ? 7 : 3.5) && d < 24 && hasLineOfSight(foe)) { getNavigation().stop(); setState(HURL); return; }
            if (is("spark") && d < 5 && rock > 0) { fleeFrom(foe, 1.2); return; }
            if (tickCount % 8 == 0) getNavigation().moveTo(foe, is("guardian") ? 1.15 : 1);
            return;
        }
        if (is("smith") && attend(6, 44)) return;
        if (getNavigation().isDone() && random.nextInt(big ? 200 : 100) == 0) wander(12, 0.7);
        if (is("smith") && getNavigation().isDone() && tickCount % 90 == 0 && random.nextInt(3) == 0) { setState(STRIKE); }   // bate o martelo por costume
    }

    private double reach() { return is("colossus") ? 4 : is("guardian") ? 2.4 : is("spark") ? 1 : 2.4; }
    /** Ticks do golpe, usados tambem pelo modelo. */
    public int hitTick() { return is("colossus") ? 20 : is("smith") ? 14 : is("guardian") ? 11 : 7; }

    private void strike(@Nullable LivingEntity t) {
        int hit = hitTick();
        Vec3 f = Vec3.directionFromRotation(0, yBodyRot);
        if (t != null && stateTime < hit - 3) face(t.getX(), t.getZ(), is("colossus") ? 5 : 12);
        if (stateTime == hit - 2 && is("guardian")) setDeltaMovement(getDeltaMovement().add(f.scale(0.7)));
        if (stateTime == hit) {
            Vec3 at = position().add(f.scale(getBbWidth() / 2 + reach() * 0.6));
            if (is("colossus")) {
                sound("slam", 4, 1);
                ServerLevel l = (ServerLevel) level();
                for (int r = 1; r < 6; r++) for (int i = 0; i < r * 8; i++) { double a = i * Math.PI * 2 / (r * 8); l.sendParticles(ParticleTypes.LAVA, at.x + Math.cos(a) * r, at.y + 0.2, at.z + Math.sin(a) * r, r % 2, 0, 0, 0, 0); }
                dust(120, 3, 0.25);
            } else if (is("smith")) { particles(ParticleTypes.LAVA, 4, 0.3); sound("clang", 1, 1); }
            double r = is("colossus") ? 5.5 : reach();
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, 2.5, r), e -> !kin(e) && (e == t || e instanceof Player p && Steps.prey(p) && t != null)))
                if (e.hurt(damageSources().mobAttack(this), (float) attackDamage())) {
                    if (is("spark") || is("smith")) e.igniteForSeconds(4);
                    fling(e, f.x * (is("guardian") ? 1.3 : 0.6), is("colossus") ? 0.7 : 0.25, f.z * (is("guardian") ? 1.3 : 0.6));
                }
        }
        if (stateTime > hit + (is("colossus") ? 22 : 12)) { setState(IDLE); cool = is("colossus") ? 30 : 16; }
    }

    private void hurl(@Nullable LivingEntity t) {
        if (t == null) { setState(IDLE); return; }
        boolean big = is("colossus");
        face(t.getX(), t.getZ(), big ? 6 : 14);
        int go = big ? 26 : 12;
        if (stateTime == go) {
            Vec3 from = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(getBbWidth() * 0.8)).add(0, big ? 4.4 : 0.6, 0);
            Vec3 to = t.position().add(t.getDeltaMovement().multiply(8, 0, 8)).add(0, 0.6, 0);
            level().addFreshEntity(ToneBolt.rock(level(), this, from, to, big ? 0.9 : 0.75, (float) attackDamage() * (big ? 0.9F : 0.8F), big ? 1.5F : 0.35F, Blocks.MAGMA_BLOCK.defaultBlockState()).burning(big ? 5 : 3));
            sound("hurl", big ? 3 : 1, 1);
        }
        if (stateTime > go + 12) { setState(IDLE); rock = big ? 110 : 50 + random.nextInt(30); }
    }

    private void roar() {
        particles(ParticleTypes.LAVA, 10, getBbHeight() * 0.6);
        for (Okrun o : level().getEntitiesOfClass(Okrun.class, getBoundingBox().inflate(24), o -> o != this && !o.statue() && !o.is("smith") && o.getTarget() == null)) o.setTarget(getTarget());
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand);
        if (statue()) {
            if (!held.is(Items.LAVA_BUCKET) || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (level().isClientSide) return InteractionResult.SUCCESS;
            if (!p.hasInfiniteMaterials()) p.setItemInHand(hand, new ItemStack(Items.BUCKET));
            setState(IDLE);
            tickCount = 4;   // um folego antes de sentir o frio de novo
            particles(ParticleTypes.LAVA, 12, getBbHeight() / 2);
            sound("wake", 1.5F, 1);
            return InteractionResult.CONSUME;
        }
        return is("smith") ? super.mobInteract(p, hand) : InteractionResult.PASS;
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(s, amount);
        if (s.is(DamageTypeTags.IS_FREEZING)) amount *= 3;
        if (statue()) {   // pedra fria: so picareta quebra
            boolean pick = s.getWeaponItem() != null && s.getWeaponItem().is(net.minecraft.tags.ItemTags.PICKAXES);
            if (!pick) { if (!level().isClientSide) { level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.BASALT_HIT, getSoundSource(), 1, 0.7F); dust(3, 0.3, 0.05); } return false; }
            amount *= 1.5F;
        } else if (!level().isClientSide && is("guardian") && state() != STRIKE && s.getSourcePosition() != null && !s.is(DamageTypeTags.BYPASSES_SHIELD)) {
            Vec3 d = s.getSourcePosition().subtract(position());
            float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90;
            if (Math.abs(Mth.wrapDegrees(yaw - yBodyRot)) < 50) { sound("block", 1, 1); if (s.getEntity() instanceof LivingEntity l) setTarget(l); return false; }
        }
        return super.hurt(s, amount);
    }

    @Override protected void wronged(LivingEntity by) { if (!statue()) super.wronged(by); }
    @Override public boolean fireImmune() { return true; }
    @Override public boolean isPushable() { return !statue() && !is("colossus"); }
    @Override protected int stateToSave() { return statue() ? STUN : 0; }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return statue() ? null : super.getAmbientSound(); }
}
