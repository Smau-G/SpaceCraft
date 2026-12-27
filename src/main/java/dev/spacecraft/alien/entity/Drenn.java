package dev.spacecraft.alien.entity;

import dev.spacecraft.creature.Steps;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Saqueadores dos mundos de vento. O cavaleiro procura montaria, o arpoador puxa quem foge, o domador toca o sino. */
public class Drenn extends Folk {
    private int cool, bell = 60;
    private boolean done;

    public Drenn(EntityType<? extends Alien> type, Level level) { super(type, level); }

    /** Quanto a vela se abre: correndo ou em briga. */
    @Override protected float openness() { return state() == CALL ? 1 : isPassenger() || moved.horizontalDistance() > 0.16 ? 0.9F : isAggressive() ? 0.65F : 0.1F; }

    @Override
    protected void customServerAiStep() {
        clocks();
        if (cool > 0) cool--;
        if (bell > 0) bell--;
        LivingEntity foe = getTarget();
        if (foe == null && tickCount % 10 == 0) { Player p = nearestPrey(isPassenger() ? 30 : 22); if (p != null && hasLineOfSight(p)) setTarget(foe = p); }
        if (foe != null && (!foe.isAlive() || distanceTo(foe) > 48 || foe instanceof Player p && !Steps.prey(p))) { setTarget(null); foe = null; }
        setAggressive(foe != null);
        if (is("rider") && !isPassenger() && tickCount % 10 == 0) mount();
        switch (state()) {
            case STRIKE -> { strike(foe); return; }
            case SHOOT -> { shoot(foe); return; }
            case CALL -> { ring(); return; }
            default -> {}
        }
        if (foe == null) { if (getNavigation().isDone() && random.nextInt(90) == 0) wander(isPassenger() ? 20 : 12, 0.7); return; }
        getLookControl().setLookAt(foe, 30, 30);
        double d = distanceTo(foe);
        boolean sees = hasLineOfSight(foe);
        if (is("tamer")) {
            if (bell <= 0 && near(Alien.class, 24, this::kin) != null) { bell = 320; getNavigation().stop(); setState(CALL); sound("bell", 2, 1); return; }
            if (d < 2.6 && cool <= 0) { begin(STRIKE); return; }
            if (d < 9) fleeFrom(foe, 1.15); else if (d > 16) chase(foe, 1);
        } else if (is("harpooner")) {
            if (d < 2.4 && cool <= 0) { begin(STRIKE); return; }
            if (d > 4 && d < 26 && sees && cool <= 0) { begin(SHOOT); return; }
            if (d > 15 || !sees) chase(foe, 1); else if (d < 6) fleeFrom(foe, 1.2);
        } else {   // cavaleiro: passa a galope, golpeia e segue reto antes de voltar
            boolean riding = isPassenger();
            if (d < (riding ? 4.6 : 3.2) && cool <= 0) { if (!riding) getNavigation().stop(); struck(); setState(STRIKE); return; }
            if (riding && cool > 26) { if (getNavigation().isDone()) { Vec3 on = position().add(position().subtract(foe.position()).normalize().yRot(0.4F).scale(14)); walkTo(on, 1.5); } }
            else chase(foe, riding ? 1.7 : 1.15);
        }
        if (getNavigation().isDone()) face(foe.getX(), foe.getZ(), 14);
    }

    private void chase(LivingEntity t, double speed) { if (getNavigation().isDone() || tickCount % 8 == 0) getNavigation().moveTo(t, speed); }
    private void struck() { done = false; sound("strike", 1, 1); }
    private void begin(int s) { getNavigation().stop(); done = false; setState(s); sound(s == SHOOT ? "draw" : "strike", 1, 1); }

    private void mount() {
        Hurr h = near(Hurr.class, 14, o -> !o.isVehicle());
        if (h == null) return;
        if (distanceTo(h) < 3) startRiding(h); else getNavigation().moveTo(h, 1.2);
    }

    private void strike(@Nullable LivingEntity t) {
        if (t != null && !isPassenger() && stateTime < 7) face(t.getX(), t.getZ(), 14);
        if (stateTime >= 9 && !done && t != null) {
            double reach = isPassenger() ? 4.8 : 3;
            if (distanceTo(t) < reach + 0.6) {
                done = true;
                boolean fast = isPassenger();
                if (t.hurt(damageSources().mobAttack(this), (float) attackDamage() * (fast ? 1.4F : 1))) { Vec3 f = t.position().subtract(position()).normalize(); fling(t, f.x * (fast ? 1.2 : 0.4), fast ? 0.35 : 0.1, f.z * (fast ? 1.2 : 0.4)); }
            }
        }
        if (stateTime > 20) { setState(IDLE); cool = is("rider") && isPassenger() ? 60 : 22; }
    }

    private void shoot(@Nullable LivingEntity t) {
        if (t == null) { setState(IDLE); return; }
        face(t.getX(), t.getZ(), 10);
        if (stateTime == 18) {
            Vec3 from = getEyePosition().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.2)).add(0, -0.4, 0), to = t.getBoundingBox().getCenter().add(t.getDeltaMovement().multiply(3, 0, 3));
            ToneBolt b = ToneBolt.shaft(level(), this, from, to, 1.5, (float) attackDamage(), ToneBolt.HARPOON);
            level().addFreshEntity(b);
            sound("harpoon", 1.5F, 1);
            push(-Math.sin(-yBodyRot * 0.0174) * 0.15, 0, -Math.cos(yBodyRot * 0.0174) * 0.15);
        }
        if (stateTime > 34) { setState(IDLE); cool = 60 + random.nextInt(20); }
    }

    /** O sino do domador: os seus correm mais e as feras soltas atacam. */
    private void ring() {
        if (stateTime == 10 || stateTime == 20 || stateTime == 30) particles(ParticleTypes.SNOWFLAKE, 16, 2.4);
        if (stateTime == 20) for (Alien a : level().getEntitiesOfClass(Alien.class, getBoundingBox().inflate(28), this::kin)) {
            a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160));
            a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100));
            if (a.getTarget() == null) a.setTarget(getTarget());
        }
        if (stateTime > 40) setState(IDLE);
    }

    /** O arpao pegou: puxa a vitima. */
    static void reel(ToneBolt b, LivingEntity hit) {
        if (!(b.getOwner() instanceof Drenn d) || !(hit.level() instanceof ServerLevel)) return;
        Vec3 v = d.position().subtract(hit.position());
        double n = Math.min(1.5, v.length() * 0.13);
        d.fling(hit, v.normalize().x * n, 0.32, v.normalize().z * n);
    }

    @Override public boolean removeWhenFarAway(double d) { return super.removeWhenFarAway(d); }
}
