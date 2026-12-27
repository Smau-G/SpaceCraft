package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.WorldSense;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Arraia do Canion: sobe em circulos na corrente quente, plana ate a proxima e dorme grudada no paredao. */
public class CanyonRay extends SpaceCreature {
    public static final int FLY = 0, APPROACH = 1, PERCHED = 2;
    private static final EntityDataAccessor<Direction> WALL = SynchedEntityData.defineId(CanyonRay.class, EntityDataSerializers.DIRECTION);
    private static final double CRUISE = 0.30;

    public final Ease roll = new Ease(0.06F, 0.8F), pitch = new Ease(0.10F, 0.9F), effort = new Ease(0.05F, 1), perch = new Ease(0.07F, 0.85F);
    /** Fase da onda das asas. */
    public float beat, beatO;

    /** Rumo atual, em radianos, e subida, de -1 a 1. */
    /** Espaco entre duas no bando: uma envergadura e meia. */
    private static final double ROOM = 3.6;
    private double heading = Double.NaN, slope, pace = 1;
    private Vec3 apart = Vec3.ZERO;
    @Nullable private Vec3 thermal, wall;
    private boolean rising = true;
    private int circle = 1, restless;

    public CanyonRay(EntityType<? extends CanyonRay> type, Level level) { super(type, level); setNoGravity(true); xpReward = 2; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.FLYING_SPEED, 0.3).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(WALL, Direction.NORTH); }

    /** Lado em que esta a parede onde ela dorme. */
    public Direction wall() { return entityData.get(WALL); }

    @Override
    protected void customServerAiStep() {
        if (Double.isNaN(heading)) heading = Math.toRadians(getYRot() + 90);
        if (restless > 0) restless--;
        boolean night = WorldSense.sun(level(), getX(), getZ()) < -0.05;
        if (state() == PERCHED) {
            Direction w = wall();
            Vec3 c = getBoundingBox().getCenter();
            boolean held = level().clip(new ClipContext(c, c.add(w.getStepX() * 2.0, 0, w.getStepZ() * 2.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.BLOCK;
            setDeltaMovement(Vec3.ZERO);
            faceYaw(w.toYRot(), 30);
            if (!held || !night && random.nextInt(80) == 0 || nearestPrey(4) != null) takeOff();
            return;
        }
        if (night && restless == 0 && state() == FLY && tickCount % 20 == 0) findWall();
        if (!night && state() == APPROACH) setState(FLY);
        Vec3 to = state() == APPROACH && wall != null ? wall : route();
        fly(to);
        if (state() == APPROACH && wall != null && (position().distanceTo(wall) < 1.6 || horizontalCollision && position().distanceTo(wall) < 4)) land();
        else if (state() == APPROACH && stateTime > 400) { setState(FLY); restless = 200; }
    }

    /** Lider = menor id do grupo; os outros voam atras dele, em V. */
    private Vec3 route() {
        List<CanyonRay> group = level().getEntitiesOfClass(CanyonRay.class, getBoundingBox().inflate(40, 24, 40), r -> r.state() != PERCHED);
        CanyonRay lead = this;
        int rank = 0;
        pace = 1;
        apart = Vec3.ZERO;
        for (CanyonRay r : group) {
            Vec3 away = position().subtract(r.position());
            double d = away.length();
            if (r == this || d >= ROOM) continue;
            // no mesmo ponto nao ha para onde fugir: o id decide o lado
            Vec3 n = d < 0.2 ? new Vec3(Math.cos(getId() * 2.4), 0.3, Math.sin(getId() * 2.4)) : away.scale(1 / d);
            apart = apart.add(n.scale((ROOM - d) / ROOM * 0.35));
        }
        for (CanyonRay r : group) { if (r.getId() < lead.getId()) lead = r; if (r.getId() < getId()) rank++; }
        if (lead != this && !Double.isNaN(lead.heading)) {
            double side = (rank & 1) == 0 ? 1 : -1, row = (rank + 1) / 2 * 3.2;
            Vec3 f = new Vec3(Math.cos(lead.heading), 0, Math.sin(lead.heading));
            Vec3 slot = lead.position().add(f.scale(-row)).add(-f.z * side * row, 0.4 * rank, f.x * side * row);
            // adiantada no lugar dela, segura; atrasada, aperta
            pace = 1 + Mth.clamp(slot.subtract(position()).dot(f) * 0.06, -0.3, 0.3);
            return slot.add(f.scale(6));
        }
        double ground = WorldSense.ground(level(), getX(), getY(), getZ(), 2, 60);
        double above = Double.isNaN(ground) ? 60 : getY() - ground;
        if (thermal == null || !rising && position().subtract(thermal).horizontalDistance() < 10) {
            if (thermal != null) { rising = true; circle = random.nextBoolean() ? 1 : -1; }
            else thermal = position();
        }
        if (rising && above > 26 || rising && random.nextInt(900) == 0) {
            rising = false;
            double a = random.nextDouble() * Math.PI * 2;
            thermal = new Vec3(getX() + Math.cos(a) * 55, 0, getZ() + Math.sin(a) * 55);
        }
        double want = above < 7 ? getY() + 6 : rising ? getY() + 3 : getY() - 1.2;
        if (!rising) return new Vec3(thermal.x, want, thermal.z);
        // circulo de raio 11 em volta da corrente
        double a = Math.atan2(getZ() - thermal.z, getX() - thermal.x) + 0.7 * circle;
        return new Vec3(thermal.x + Math.cos(a) * 11, want, thermal.z + Math.sin(a) * 11);
    }

    private void fly(Vec3 to) {
        Vec3 d = to.subtract(position());
        double yaw = Math.atan2(d.z, d.x), up = Mth.clamp(d.y / Math.max(4, d.horizontalDistance()), -0.7, 0.7), agility = state() == APPROACH ? 0.09 : 0.055;
        // olha para a frente e desvia pelo lado mais livre
        if (state() != APPROACH) {
            double f = free(heading, 9);
            if (f < 9) {
                double l = free(heading - 0.8, 9), r = free(heading + 0.8, 9);
                yaw = heading + (l > r ? -1.2 : 1.2);
                up = 0.7;
                agility = 0.06 + 0.10 * (1 - f / 9);
            }
        }
        double turn = Mth.wrapDegrees(Math.toDegrees(yaw - heading)) * Mth.DEG_TO_RAD;
        heading += Mth.clamp(turn * 0.12, -agility, agility);
        slope += (up - slope) * 0.06;
        double speed = CRUISE * (1 - slope * 0.35) * (state() == APPROACH ? Mth.clamp(d.length() / 8, 0.35, 1) : 1);
        if (state() == APPROACH) apart = Vec3.ZERO; else speed *= pace;
        Vec3 v = new Vec3(Math.cos(heading) * speed, slope * speed, Math.sin(heading) * speed).add(apart);
        setDeltaMovement(getDeltaMovement().lerp(v, 0.25));
        faceYaw((float) Math.toDegrees(heading) - 90, 40);
    }

    private double free(double a, double range) {
        Vec3 c = position().add(0, 0.2, 0);
        HitResult h = level().clip(new ClipContext(c, c.add(Math.cos(a) * range, slope * range * 0.5, Math.sin(a) * range), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return h.getType() == HitResult.Type.MISS ? range : h.getLocation().distanceTo(c);
    }

    private void findWall() {
        double best = 30;
        Vec3 c = position().add(0, 0.2, 0);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + random.nextDouble() * 0.7;
            BlockHitResult h = level().clip(new ClipContext(c, c.add(Math.cos(a) * 30, -4 + random.nextInt(6), Math.sin(a) * 30), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (h.getType() == HitResult.Type.MISS || h.getDirection().getAxis().isVertical()) continue;
            Direction w = h.getDirection().getOpposite();
            // precisa de um paredao, nao de um degrau, e de lugar que nao tenha outra dormindo
            if (!level().getBlockState(h.getBlockPos().above()).isFaceSturdy(level(), h.getBlockPos().above(), w.getOpposite())
                    || !level().getBlockState(h.getBlockPos().below()).isFaceSturdy(level(), h.getBlockPos().below(), w.getOpposite())) continue;
            Vec3 at = h.getLocation().subtract(w.getStepX() * 1.15, 0.2, w.getStepZ() * 1.15);
            double d = h.getLocation().distanceTo(c);
            if (d < best && level().getEntitiesOfClass(CanyonRay.class, getBoundingBox().inflate(40), r -> r != this
                    && (r.state() == APPROACH && r.wall != null ? r.wall : r.position()).distanceTo(at) < 2.8).isEmpty()) {
                best = d;
                wall = at;
                entityData.set(WALL, w);
            }
        }
        if (best < 30) setState(APPROACH);
    }

    private void land() {
        setPos(wall.x, getY(), wall.z);
        setDeltaMovement(Vec3.ZERO);
        setState(PERCHED);
    }

    private void takeOff() {
        Direction w = wall();
        heading = Math.atan2(-w.getStepZ(), -w.getStepX());
        slope = 0.4;
        setDeltaMovement(-w.getStepX() * 0.35, 0.12, -w.getStepZ() * 0.35);
        thermal = null;
        rising = true;
        restless = 300;
        setState(FLY);
        sound("flap", 0.8F, 1);
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(true);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide && isAlive()) { if (state() == PERCHED) takeOff(); restless = 600; slope = 0.7; rising = true; }
        return hit;
    }

    @Override public void die(DamageSource s) { setNoGravity(false); super.die(s); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean isPushable() { return false; }

    @Override
    protected void animate() {
        boolean on = state() == PERCHED;
        perch.tick(on ? 1 : 0);
        if (on && tickCount <= 2) perch.set(1);
        roll.tick(on ? 0 : Mth.clamp(turn.value() * 0.16F, -0.9F, 0.9F));
        pitch.tick(on ? 0 : (float) Mth.clamp(moved.y * 2.6, -0.7, 0.7));
        // bate asas para subir, quase para quando plana
        effort.tick(on ? 0.08F : Mth.clamp(0.35F + (float) moved.y * 5, 0.22F, 1));
        beatO = beat;
        float before = beat;
        beat += on ? 0.03F : 0.07F + 0.11F * effort.value();
        if (!on && effort.value() > 0.5F && (int) (beat / Mth.TWO_PI) != (int) (before / Mth.TWO_PI))
            level().playLocalSound(this, dev.spacecraft.creature.ModCreatures.sound("canyon_ray.flap"), net.minecraft.sounds.SoundSource.NEUTRAL, 0.4F, 1);
    }
}
