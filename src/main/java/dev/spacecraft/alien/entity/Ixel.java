package dev.spacecraft.alien.entity;

import dev.spacecraft.alien.ModAliens;
import dev.spacecraft.creature.Steps;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sozinhos fogem de luz; juntos viram corpo. Cada corpo se desfaz em bichinhos quando apanha, e os bichinhos se juntam de novo. */
public class Ixel extends Alien implements Enemy {
    /** Quantos bichinhos cada corpo vale. */
    private static int worth(String id) { return id.endsWith("swarm") ? 1 : id.endsWith("walker") ? 4 : id.endsWith("claw") ? 8 : 14; }

    private int cool, shed, thrown;
    private boolean young = true;

    public Ixel(EntityType<? extends Alien> type, Level level) { super(type, level); }

    /** 1 com todos agarrados firme, 0 frouxos. */
    @Override protected float openness() { return state() == CALL ? 0 : isAggressive() ? 1 : 0.6F; }

    @Override
    protected void customServerAiStep() {
        if (cool > 0) cool--;
        if (thrown > 0 && (onGround() || --thrown == 0)) thrown = 0;
        LivingEntity foe = getTarget();
        if (foe == null && tickCount % 10 == 0) { Player p = nearestPrey(is("tower") ? 30 : 18); if (p != null && hasLineOfSight(p)) setTarget(foe = p); }
        if (foe != null && (!foe.isAlive() || distanceTo(foe) > 40 || foe instanceof Player p && !Steps.prey(p))) { setTarget(null); foe = null; }
        setAggressive(foe != null);
        switch (state()) {
            case CALL -> { if (stateTime == 1) sound("gather", 1.2F, 1); if (stateTime > 30) { setState(IDLE); cool = 10; } return; }
            case STRIKE -> { strike(foe); return; }
            case HURL -> { hurl(foe); return; }
            default -> {}
        }
        if (tickCount > 60 && tickCount % 20 == getId() % 20 && gather()) return;
        if (foe == null) { if (getNavigation().isDone() && random.nextInt(50) == 0) wanderNear(); return; }
        getLookControl().setLookAt(foe, 40, 40);
        double d = distanceTo(foe) - getBbWidth() / 2;
        if (is("swarm")) {
            if (d < 3.4 && onGround() && cool <= 0) { cool = 24 + random.nextInt(16); Vec3 v = foe.position().subtract(position()).normalize(); setDeltaMovement(v.x * 0.55, 0.36 * net.minecraft.util.Mth.clamp(worldGravity(), 0.4, 1), v.z * 0.55); setState(STRIKE); sound("leap", 0.6F, 1.2F); return; }
            if (tickCount % 6 == 0) getNavigation().moveTo(foe, 1.25);
            return;
        }
        if (is("tower")) { if (cool <= 0 && d < 30 && d > 3) { setState(HURL); sound("hurl", 2, 0.8F); } else if (d < 3.4 && cool <= 0) setState(STRIKE); else if (d > 22 && tickCount % 10 == 0) getNavigation().moveTo(foe, 1); face(foe.getX(), foe.getZ(), 5); return; }
        if (d < (is("claw") ? 3.4 : 2.2) && cool <= 0) { getNavigation().stop(); setState(STRIKE); sound("strike", 1, 1); return; }
        if (tickCount % 6 == 0) getNavigation().moveTo(foe, 1.1);
    }

    private void wanderNear() { Vec3 p = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPos(this, 9, 4); if (p != null) walkTo(p, 0.8); }

    /** Tick do golpe, usado tambem no modelo. */
    public int hitTick() { return is("swarm") ? 6 : is("walker") ? 9 : is("claw") ? 14 : 12; }

    private void strike(@Nullable LivingEntity t) {
        int hit = hitTick();
        if (t != null && stateTime < hit - 2 && !is("swarm")) face(t.getX(), t.getZ(), 12);
        if (is("swarm")) {
            if (stateTime < 14 && t != null && getBoundingBox().inflate(0.25).intersects(t.getBoundingBox()) && t.hurt(damageSources().mobAttack(this), (float) attackDamage())) stateTime = 14;
        } else if (stateTime == hit) {
            double r = is("tower") ? 4 : is("claw") ? 3.6 : 2.4;
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), e -> !(e instanceof Ixel) && (e == t || e instanceof Player p && Steps.prey(p)) && (is("tower") || inFront(e, r, 65))))
                if (e.hurt(damageSources().mobAttack(this), (float) attackDamage())) { Vec3 v = e.position().subtract(position()).normalize(); fling(e, v.x * 0.6, is("claw") ? 0.5 : 0.2, v.z * 0.6); }
        }
        if (stateTime > hit + 12) { setState(IDLE); cool = is("claw") ? 26 : 14; }
    }

    /** A Torre joga os proprios corpos. */
    private void hurl(@Nullable LivingEntity t) {
        if (t == null) { setState(IDLE); return; }
        face(t.getX(), t.getZ(), 8);
        if ((stateTime == 16 || stateTime == 24) && level() instanceof ServerLevel l) {
            Ixel s = spit(l, new Vec3(0, 4.2, 0));
            if (s != null) {
                Vec3 d = t.position().subtract(s.position());
                double n = Math.max(10, d.horizontalDistance() / 0.8), g = s.getGravity();
                s.setDeltaMovement(d.x / n * 1.15, d.y / n + g * n / 2, d.z / n * 1.15);
                s.thrown = 60;
                s.setTarget(t);
            }
        }
        if (stateTime > 36) { setState(IDLE); cool = level().getEntitiesOfClass(Ixel.class, getBoundingBox().inflate(24), o -> o.is("swarm")).size() > 8 ? 200 : 80; }
    }

    @Nullable private Ixel spit(ServerLevel l, Vec3 off) {
        if (!(ModAliens.type("ixel_swarm").create(l) instanceof Ixel s)) return null;
        s.moveTo(getX() + off.x, getY() + off.y, getZ() + off.z, random.nextFloat() * 360, 0);
        s.finalizeSpawn(l, l.getCurrentDifficultyAt(blockPosition()), MobSpawnType.REINFORCEMENT, null);
        s.young = false;
        s.xpReward = 0;
        l.addFreshEntity(s);
        return s;
    }

    /** Bichinhos por perto se juntam num corpo novo; corpos engolem os soltos e crescem. */
    private boolean gather() {
        if (!(level() instanceof ServerLevel l) || is("tower") || thrown > 0) return false;
        List<Ixel> loose = l.getEntitiesOfClass(Ixel.class, getBoundingBox().inflate(7, 3, 7), o -> o != this && o.is("swarm") && o.isAlive() && o.tickCount > 60 && o.thrown == 0);
        String next = is("swarm") ? "ixel_walker" : is("walker") ? "ixel_claw" : "ixel_tower";
        int need = worth(next) - worth(kind().id());
        if (loose.size() < need) return false;
        if (is("swarm") && loose.stream().anyMatch(o -> o.getId() < getId())) return false;   // um so comanda
        for (Ixel o : loose.subList(0, need)) {
            for (int i = 0; i < 5; i++) { Vec3 v = o.position().lerp(position(), i / 5.0); l.sendParticles(ParticleTypes.WITCH, v.x, v.y + 0.3, v.z, 1, 0.1, 0.1, 0.1, 0); }
            o.discard();
        }
        Alien big = ModAliens.type(next).create(l);
        big.moveTo(getX(), getY(), getZ(), getYRot(), 0);
        big.yBodyRot = big.yHeadRot = getYRot();
        if (!l.noCollision(big)) return false;
        big.finalizeSpawn(l, l.getCurrentDifficultyAt(blockPosition()), MobSpawnType.CONVERSION, null);
        if (big instanceof Ixel x) { x.young = false; x.setTarget(getTarget()); x.setState(CALL); }
        l.addFreshEntity(big);
        discard();
        return true;
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        float before = getHealth();
        boolean ok = super.hurt(s, amount);
        if (ok && level() instanceof ServerLevel l) {
            if (s.getEntity() instanceof LivingEntity e && !(e instanceof Ixel) && !(e instanceof Player p && !Steps.prey(p))) setTarget(e);
            // a cada quarto de vida perdido, um pedaco se solta
            float q = getMaxHealth() / 4;
            if (!is("swarm") && !isDeadOrDying() && (int) (before / q) > (int) (getHealth() / q) && shed++ < 4) toss(l, 1);
        }
        return ok;
    }

    private void toss(ServerLevel l, int n) {
        for (int i = 0; i < n; i++) {
            Ixel x = spit(l, new Vec3(0, getBbHeight() * 0.6, 0));
            if (x == null) continue;
            double a = random.nextDouble() * Math.PI * 2;
            x.setDeltaMovement(Math.cos(a) * 0.3, 0.3, Math.sin(a) * 0.3);
            x.thrown = 30;
            x.setTarget(getTarget());
        }
    }

    @Override public void die(DamageSource s) { super.die(s); if (level() instanceof ServerLevel l && !is("swarm")) toss(l, worth(kind().id()) / 2 - 1); }
    @Override public boolean isAlliedTo(net.minecraft.world.entity.Entity e) { return e instanceof Ixel || super.isAlliedTo(e); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putBoolean("Young", young); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); if (t.contains("Young") && !t.getBoolean("Young")) { young = false; if (is("swarm")) xpReward = 0; } }
}
