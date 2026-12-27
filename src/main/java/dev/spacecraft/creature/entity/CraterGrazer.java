package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.WorldSense;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lambe-Cratera: varre o po em circulos. O casco junta sol e aquece de noite; batido, ele se fecha e desliza como pedra de curling. */
public class CraterGrazer extends SpaceCreature {
    public static final int GRAZE = 0, SHELL = 1;

    /** tuck: recolhido. sweep: quanto a cabeca varre. warm: calor guardado no casco. */
    public final Ease tuck = new Ease(0.2F, 0.7F), sweep = new Ease(0.08F, 1), warm = new Ease(0.02F, 1);
    /** Giro do casco ao deslizar. */
    public float whirl, whirlO;
    private float whirlSpeed;

    @Nullable private Vec3 center;
    private double ring = 4;
    private int turnWay = 1, rest;

    public CraterGrazer(EntityType<? extends CraterGrazer> type, Level level) { super(type, level); xpReward = 3; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ARMOR, 8).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void customServerAiStep() {
        if (tickCount % 20 == 0 && WorldSense.sun(level(), getX(), getZ()) < 0.05)
            for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(1.6))) p.setTicksFrozen(Math.max(0, p.getTicksFrozen() - 60));
        if (state() == SHELL) {
            // bate e volta nas paredes, quase sem atrito
            if (horizontalCollision) { Vec3 v = getDeltaMovement(); setDeltaMovement(-v.x * 0.6, v.y, -v.z * 0.6); }
            if (stateTime > 70 && getDeltaMovement().horizontalDistance() < 0.03) { setDiscardFriction(false); setState(GRAZE); center = null; }
            else if (onGround()) {
                Vec3 v = getDeltaMovement();
                setDeltaMovement(v.x * 0.965, v.y, v.z * 0.965);
                if (v.horizontalDistance() > 0.12 && tickCount % 2 == 0) dust(4, 0.5, 0.05);
            }
            return;
        }
        if (rest > 0) { rest--; return; }
        if (center == null || random.nextInt(900) == 0) {
            center = spotNear(position(), 7, 4, 6);
            ring = 2.5 + random.nextDouble() * 3.5;
            turnWay = random.nextBoolean() ? 1 : -1;
            if (center == null) rest = 40;
            return;
        }
        double a = Math.atan2(getZ() - center.z, getX() - center.x) + 0.5 * turnWay;
        if (!go(new Vec3(center.x + Math.cos(a) * ring, 0, center.z + Math.sin(a) * ring), 0.045, 3)) center = null;
        else if (tickCount % 5 == 0) dust(2, 0.5, 0.02);
        if (random.nextInt(400) == 0) rest = 60;
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean closed = state() == SHELL;
        if (closed && s.getDirectEntity() != null) amount *= 0.3F;
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide && isAlive()) {
            setState(SHELL);
            setDiscardFriction(true);
            Entity e = s.getDirectEntity();
            if (e != null) {
                Vec3 d = position().subtract(e.position()).multiply(1, 0, 1);
                d = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.normalize();
                setDeltaMovement(d.x * 0.6, 0.1, d.z * 0.6);
                hasImpulse = true;
            }
            sound("shell", 1, 1);
        }
        return hit;
    }

    @Override public void knockback(double p, double x, double z) { if (state() != SHELL) super.knockback(p, x, z); }

    @Override
    protected void animate() {
        tuck.tick(state() == SHELL ? 1 : 0);
        sweep.tick(state() == GRAZE && moved.horizontalDistance() > 0.01 ? 1 : 0.2F);
        double sun = WorldSense.sun(level(), getX(), getZ());
        warm.tick(sun < 0.05 ? 1 : 0.15F);
        whirlO = whirl;
        whirlSpeed += ((state() == SHELL ? (float) moved.horizontalDistance() * 1.1F : 0) - whirlSpeed) * 0.3F;
        whirl += whirlSpeed;
        if (state() != SHELL) { float home = Math.round(whirl / Mth.TWO_PI) * Mth.TWO_PI; whirl += (home - whirl) * 0.15F; }
        if (sun < 0.05 && random.nextInt(12) == 0) level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.4), getY() + 1.0, getRandomZ(0.4), 0, 0.01, 0);
    }
}
