package dev.spacecraft.alien.entity;

import dev.spacecraft.alien.Hearing;
import dev.spacecraft.alien.invasion.BlockWounds;
import dev.spacecraft.alien.invasion.Invasions;
import dev.spacecraft.creature.Steps;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Os Tarv nao enxergam. Param, abrem o leque, escutam, e so entao vem. Quem fica quieto some para eles. */
public class Tarv extends Alien implements Enemy {
    public static final int LISTEN_TICKS = 26;

    @Nullable private Vec3 heard;
    /** Ticks desde o ultimo som do alvo. */
    private int silence, cool, call, arrive;
    private boolean struck;
    /** Da invasao: quem o trouxe e para onde marchar. */
    @Nullable public UUID invasion;
    @Nullable private BlockPos goal;

    public Tarv(EntityType<? extends Alien> type, Level level) { super(type, level); }

    @Override public void onAddedToLevel() { super.onAddedToLevel(); if (!level().isClientSide) Hearing.EARS.add(this); }
    @Override public void onRemovedFromLevel() { super.onRemovedFromLevel(); Hearing.EARS.remove(this); }

    public void march(UUID invasion, BlockPos goal) { this.invasion = invasion; this.goal = goal; setPersistenceRequired(); }

    /** Com o leque aberto escuta bem mais longe. */
    public double keenness() { return (state() == ALERT ? 1.5 : 1) * (is("scout") ? 1.5 : is("breaker") ? 0.7 : is("commander") ? 1.4 : 1); }

    @Override protected float openness() {
        return switch (state()) { case ALERT, CALL -> 1; case STRIKE, SHOOT -> 0.75F; default -> deathTime > 0 ? 0 : isAggressive() ? 0.55F : 0.12F; };
    }

    public void hear(Vec3 at, @Nullable Entity who) {
        LivingEntity src = who instanceof LivingEntity l && !(l instanceof Tarv) ? l : null;
        boolean foe = src instanceof Player p ? Steps.prey(p) : src != null && src == getTarget();
        if (foe && (getTarget() == src || heard != null && state() != ALERT)) {   // segundo barulho: ja sabe quem e
            setTarget(src);
            silence = 0;
        }
        if (getTarget() == null || foe) heard = at;
        if (getTarget() == null && state() == IDLE && cool <= 0 && !(goal != null && distanceToSqr(at) > 900)) {
            getNavigation().stop();
            setState(ALERT);
            sound("listen", 0.8F, 1);
        }
    }

    @Override
    protected void customServerAiStep() {
        if (cool > 0) cool--;
        silence++;
        LivingEntity t = getTarget();
        if (t != null && (!t.isAlive() || t instanceof Player p && !Steps.prey(p) || distanceToSqr(t) > 60 * 60 || silence > 110 && distanceTo(t) > 2.5)) { setTarget(null); t = null; }
        // quem encosta nele nao precisa fazer barulho
        if (t == null) { Player near = nearestPrey(1.6 + getBbWidth() / 2); if (near != null) { setTarget(near); silence = 0; t = near; } }
        setAggressive(t != null);
        switch (state()) {
            case ALERT -> listen(t);
            case STRIKE -> strike(t);
            case SHOOT -> shoot(t);
            case CALL -> callOut();
            case STUN -> { if (stateTime > 24) setState(IDLE); }
            default -> { if (t != null) fight(t); else roam(); }
        }
        if (is("commander")) lead();
    }

    private void listen(@Nullable LivingEntity t) {
        getNavigation().stop();
        if (heard != null) face(heard.x, heard.z, 9);
        if (stateTime < LISTEN_TICKS) return;
        setState(IDLE);
        cool = 30;
        if (is("scout") && (t != null || heard != null && nearestPrey(26) != null)) begin(CALL);
    }

    private void roam() {
        if (heard != null) {
            if (position().closerThan(heard, 2.2) || ++arrive > 200) { heard = null; arrive = 0; cool = 0; setState(ALERT); }
            else if (getNavigation().isDone() || tickCount % 20 == 0) if (!walkTo(heard, 1.15) && arrive > 40) heard = null;
            return;
        }
        arrive = 0;
        if (goal != null) {
            double d = Math.sqrt(goal.distToCenterSqr(position()));
            if (d > 5) {
                if (getNavigation().isDone() || tickCount % 40 == 0) walkTo(Vec3.atBottomCenterOf(goal), 1);
                if (is("breaker") && tickCount % 8 == 0 && cool <= 0 && (horizontalCollision || getNavigation().isStuck() || BlockWounds.wallAhead(this))) begin(STRIKE);
            } else if (is("breaker") && cool <= 0 && random.nextInt(60) == 0) begin(STRIKE);
            else if (random.nextInt(120) == 0) wander(6);
            return;
        }
        if (getNavigation().isDone() && random.nextInt(is("scout") ? 50 : 110) == 0) wander(12);
        if (random.nextInt(260) == 0 && cool <= 0) { getNavigation().stop(); setState(ALERT); }
    }

    private void wander(int far) { Vec3 p = DefaultRandomPos.getPos(this, far, 5); if (p != null) walkTo(p, 0.6); }

    private void fight(LivingEntity t) {
        double d = distanceTo(t);
        getLookControl().setLookAt(t, 30, 30);
        boolean sees = hasLineOfSight(t);
        if (is("scout")) {
            if (call <= 0 && invasion == null) { call = 500; begin(CALL); return; }
            call--;
            if (d < 2.6 && cool <= 0) { begin(STRIKE); return; }
            chase(t, d > 5 ? 1.25 : 1.05);
        } else if (is("soldier")) {
            if (d < 2.9 && cool <= 0) { begin(STRIKE); return; }
            if (d > 4 && d < 22 && sees && cool <= 0) { begin(SHOOT); return; }
            if (d > 11 || !sees) chase(t, 1);
            else {   // guarda distancia andando de lado
                if (getNavigation().isDone()) {
                    Vec3 away = position().subtract(t.position()).normalize().yRot((getId() % 2 == 0 ? 1 : -1) * 0.7F).scale(9);
                    walkTo(t.position().add(away), 0.8);
                }
            }
        } else if (is("shieldbearer")) {
            if (d < 3.4 && cool <= 0) { begin(STRIKE); return; }
            chase(t, d < 8 ? 1.35 : 1);
        } else if (is("breaker")) {
            if (d < 4.2 && cool <= 0 || cool <= 0 && BlockWounds.wallAhead(this)) { begin(STRIKE); return; }
            chase(t, 1.1);
        } else {
            if (d < 22 && sees && cool <= 0) { begin(SHOOT); return; }
            if (d > 14 || !sees) chase(t, 1); else if (d < 7) { Vec3 p = DefaultRandomPos.getPosAway(this, 10, 5, t.position()); if (p != null) walkTo(p, 1.2); }
        }
        if (getNavigation().isDone()) face(t.getX(), t.getZ(), 14);
    }

    private void chase(LivingEntity t, double speed) { if (getNavigation().isDone() || tickCount % 10 == 0) getNavigation().moveTo(t, speed); }

    private void begin(int state) {
        getNavigation().stop();
        struck = false;
        setState(state);
        sound(state == STRIKE ? "strike" : state == SHOOT ? "charge" : "horn", state == CALL ? 4 : 1, 1);
    }

    /** Tick do golpe em que o dano acontece. O modelo usa os mesmos numeros. */
    public int hitTick() { return is("breaker") ? 18 : is("shieldbearer") ? 9 : is("scout") ? 7 : 11; }

    private void strike(@Nullable LivingEntity t) {
        if (t != null && stateTime < hitTick() - 2) face(t.getX(), t.getZ(), is("breaker") ? 6 : 14);
        Vec3 fwd = Vec3.directionFromRotation(0, yBodyRot);
        if (stateTime == hitTick() - 3 && !is("breaker")) setDeltaMovement(getDeltaMovement().add(fwd.scale(is("shieldbearer") ? 0.85 : is("scout") ? 0.6 : 0.25)).add(0, is("scout") ? 0.22 : 0.05, 0));
        if (stateTime >= hitTick() && !struck) {
            struck = true;
            if (is("breaker")) slam(fwd);
            else for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.4), e -> !(e instanceof Tarv) && inFront(e, 2.2, 60)))
                if (e == t || e instanceof Player) {
                    e.hurt(damageSources().mobAttack(this), (float) attackDamage());
                    if (is("shieldbearer")) e.knockback(1.6, -fwd.x, -fwd.z);
                }
        }
        if (stateTime >= hitTick() + (is("breaker") ? 20 : 10)) { setState(IDLE); cool = is("breaker") ? 26 : is("shieldbearer") ? 34 : 14; }
    }

    /** O sino bate no chao: onda em volta, parede da frente no chao. */
    private void slam(Vec3 fwd) {
        ServerLevel l = (ServerLevel) level();
        Vec3 at = position().add(fwd.scale(2.4));
        sound("slam", 3, 1);
        dust(60, 1.8, 0.2);
        l.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y + 0.6, at.z, 1, 0, 0, 0, 0);
        for (int i = 0; i < 28; i++) { double a = i * Math.PI / 14; l.sendParticles(ParticleTypes.WAX_ON, at.x + Math.cos(a) * 3, at.y + 0.2, at.z + Math.sin(a) * 3, 1, 0, 0, 0, 0); }
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(4.5, 2.5, 4.5), e -> !(e instanceof Tarv))) {
            double d = e.position().distanceTo(at);
            if (d > 4.8 || !(e instanceof Player) && e != getTarget()) continue;
            if (e.hurt(damageSources().mobAttack(this), (float) (attackDamage() * (1 - d / 7)))) { fling(e, (e.getX() - at.x) * 0.25, 0.45, (e.getZ() - at.z) * 0.25); }
        }
        BlockWounds.smash(l, this, fwd);
    }

    private void shoot(@Nullable LivingEntity t) {
        if (t == null) { setState(IDLE); return; }
        face(t.getX(), t.getZ(), 10);
        getLookControl().setLookAt(t, 30, 30);
        boolean chief = is("commander");
        int first = 20, shots = chief ? 3 : 1;
        for (int i = 0; i < shots; i++) if (stateTime == first + i * 6) {
            Vec3 from = getEyePosition().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.1)).add(0, chief ? 0.2 : -0.5, 0);
            Vec3 to = t.getBoundingBox().getCenter().add(t.getDeltaMovement().multiply(4, 0, 4)).subtract(from);
            ToneBolt b = new ToneBolt(level(), this, from, to.normalize().yRot(chief ? (i - 1) * 0.14F : 0).scale(chief ? 0.95 : 1.05), (float) attackDamage());
            level().addFreshEntity(b);
            sound("tone", 1.4F, chief ? 0.8F + i * 0.2F : 1);
        }
        if (stateTime > first + shots * 6 + 6) { setState(IDLE); cool = chief ? 40 : 34 + random.nextInt(20); }
    }

    private void callOut() {
        if (stateTime == 12 || stateTime == 34) {
            sound("horn", 5, is("scout") ? 1.2F : 0.8F);
            ((ServerLevel) level()).sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.3, getZ(), 5, 0.4, 0.2, 0.4, 1);
        }
        if (stateTime == 40) {
            LivingEntity t = getTarget();
            for (Tarv o : Hearing.EARS.toArray(new Tarv[0]))
                if (o != this && o.level() == level() && o.distanceToSqr(this) < 64 * 64) {
                    if (is("commander")) { o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200)); o.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200)); }
                    if (t != null) { o.heard = t.position(); if (o.getTarget() == null) o.setTarget(t); o.silence = 0; }
                }
            if (is("scout")) Invasions.scoutCalled(this);
        }
        if (stateTime > 50) { setState(IDLE); cool = 20; }
    }

    /** O comandante chama reforco de animo a cada tanto. */
    private void lead() {
        if (state() == IDLE && getTarget() != null && ++call > 320) { call = 0; begin(CALL); }
        // flutua: nao cai, desliza
        if (!onGround() && getDeltaMovement().y < -0.08) setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
        fallDistance = 0;
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (!level().isClientSide && is("shieldbearer") && state() != STUN && s.getSourcePosition() != null && amount > 0 && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD)) {
            Vec3 d = s.getSourcePosition().subtract(position());
            float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90;
            if (Math.abs(Mth.wrapDegrees(yaw - yBodyRot)) < 65) {
                sound("block", 1, 1);
                ((ServerLevel) level()).sendParticles(ParticleTypes.WAX_OFF, getX() + d.x * 0.3, getY() + 1.3, getZ() + d.z * 0.3, 6, 0.3, 0.4, 0.3, 0);
                // golpe de machado abre a guarda, como no escudo do jogador
                if (s.getWeaponItem() != null && s.getWeaponItem().getItem() instanceof net.minecraft.world.item.AxeItem) { setState(STUN); sound("stun", 1, 1); }
                if (s.getEntity() instanceof LivingEntity l) { setTarget(l); silence = 0; }
                return false;
            }
        }
        boolean ok = super.hurt(s, amount);
        if (ok && !level().isClientSide && s.getEntity() instanceof LivingEntity l && !(l instanceof Tarv) && !(l instanceof Player p && !Steps.prey(p))) { setTarget(l); silence = 0; heard = l.position(); }
        return ok;
    }

    @Override public void die(DamageSource s) { super.die(s); if (!level().isClientSide && invasion != null) Invasions.fell(this); }

    @Override public boolean isAlliedTo(Entity e) { return e instanceof Tarv || super.isAlliedTo(e); }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (invasion != null && goal != null) { tag.putUUID("Invasion", invasion); tag.putLong("Goal", goal.asLong()); }
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Invasion")) { invasion = tag.getUUID("Invasion"); goal = BlockPos.of(tag.getLong("Goal")); }
    }
}
