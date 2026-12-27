package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.WorldSense;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Saltapo: so anda pulando, em parabola perfeita calculada para a gravidade do mundo. Foge em bando e se enterra. */
public class DustHopper extends SpaceCreature {
    public static final int IDLE = 0, CROUCH = 1, AIR = 2, LAND = 3, DIG = 4, HIDDEN = 5, EMERGE = 6;
    public static final int CROUCH_TICKS = 6, LAND_TICKS = 6, DIG_TICKS = 18, EMERGE_TICKS = 10;
    private static final double LEAP_ANGLE = Math.toRadians(52);

    // animacao
    public final Ease squash = new Ease(0.35F, 0.45F), legs = new Ease(0.30F, 0.7F), sink = new Ease(0.10F, 1), tilt = new Ease(0.2F, 0.8F);

    private int wait = 20, panic, hops, hidden;
    @Nullable private Vec3 target;
    @Nullable private Vec3 dangerFrom;

    public DustHopper(EntityType<? extends DustHopper> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void customServerAiStep() {
        if (panic > 0) panic--;
        if (wait > 0) wait--;
        switch (state()) {
            case IDLE -> idle();
            case CROUCH -> {
                if (target != null) face(target.x, target.z, 30);
                if (stateTime >= CROUCH_TICKS) leap();
            }
            case AIR -> {
                if (onGround() && stateTime > 2 || isInWater() || stateTime > 400) {
                    setDiscardFriction(false);
                    setDeltaMovement(getDeltaMovement().multiply(0.15, 1, 0.15));
                    setState(LAND);
                    dust(14, 0.25, 0.06);
                    sound("land", 0.5F, 1);
                }
            }
            case LAND -> { if (stateTime >= LAND_TICKS) setState(IDLE); }
            case DIG -> {
                if (stateTime % 3 == 0) dust(8, 0.2, 0.1);
                if (stateTime >= DIG_TICKS) { setState(HIDDEN); hidden = 200 + random.nextInt(200); }
            }
            case HIDDEN -> {
                boolean near = nearestPrey(9) != null;
                // tirar o bloco de baixo, ou ficar tempo demais, traz de volta
                if (!onGround() || --hidden <= 0 && !near) emerge();
            }
            case EMERGE -> { if (stateTime >= EMERGE_TICKS) setState(IDLE); }
            default -> setState(IDLE);
        }
    }

    private void idle() {
        if (!onGround()) return;
        Player close = nearestPrey(9);
        if (close != null && !luring(close) && distanceTo(close) < (close.isShiftKeyDown() ? 3.5 : 8)) alarm(close.position(), true);
        if (panic > 0 && dangerFrom != null) {
            if (hops >= 3 && footing().is(ModCreatures.HOPPER_BURROW) && random.nextFloat() < 0.4F) {
                setState(DIG);
                sound("burrow", 0.7F, 1);
                hops = 0;
                return;
            }
            Vec3 away = position().subtract(dangerFrom).multiply(1, 0, 1);
            jumpTo(away.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, random.nextFloat() * 360) : away.normalize(), 9, 0.5);
            return;
        }
        hops = 0;
        Player lure = lure();
        if (lure != null) {
            double d = distanceTo(lure);
            face(lure.getX(), lure.getZ(), 15);
            if (d > 3 && wait <= 0) { jumpTo(lure.position().subtract(position()).normalize(), Math.min(9, d - 1.5), 0.15); wait = 4; }
            return;
        }
        if (wait > 0) return;
        wait = 50 + random.nextInt(110);
        List<DustHopper> herd = level().getEntitiesOfClass(DustHopper.class, getBoundingBox().inflate(24, 12, 24), h -> h != this);
        Vec3 dir = Vec3.directionFromRotation(0, random.nextFloat() * 360);
        if (!herd.isEmpty()) {
            Vec3 c = Vec3.ZERO;
            for (DustHopper h : herd) c = c.add(h.position());
            c = c.scale(1.0 / herd.size()).subtract(position());
            if (c.horizontalDistance() > 6) dir = c.normalize();
        }
        jumpTo(dir, 2.5 + random.nextDouble() * 4, 0.8);
    }

    private boolean luring(Player p) { return p.isHolding(s -> s.is(ModCreatures.HOPPER_LURES)); }

    @Nullable
    private Player lure() {
        for (Player p : level().players()) if (!p.isSpectator() && p.distanceToSqr(this) < 16 * 16 && luring(p)) return p;
        return null;
    }

    private void alarm(Vec3 from, boolean spread) {
        dangerFrom = from;
        if (panic < 100) panic = 160;
        if (spread) for (DustHopper h : level().getEntitiesOfClass(DustHopper.class, getBoundingBox().inflate(12, 8, 12), h -> h != this && h.panic < 40)) h.alarm(from, false);
    }

    private void emerge() {
        if (state() != HIDDEN && state() != DIG) return;
        dust(16, 0.25, 0.12);
        sound("burrow", 0.6F, 1.2F);
        setState(EMERGE);
    }

    /** Escolhe onde cair perto da direcao pedida e se agacha para pular. Pulo longo so em gravidade baixa. */
    private void jumpTo(Vec3 dir, double dist, double spread) {
        double reach = Mth.clamp(9 * 0.17 / Math.max(0.03, worldGravity()), 2.5, 9);
        dist = Math.min(dist, reach);
        for (int i = 0; i < 7; i++) {
            double a = Math.atan2(dir.z, dir.x) + (random.nextDouble() - 0.5) * 2 * (spread + i * 0.35), d = dist * (1 - i * 0.08);
            double x = getX() + Math.cos(a) * d, z = getZ() + Math.sin(a) * d;
            double y = WorldSense.ground(level(), x, getY(), z, 4, 12);
            if (Double.isNaN(y)) continue;
            Vec3 to = new Vec3(x, y, z), top = position().add(to).scale(0.5).add(0, d * Math.tan(LEAP_ANGLE) / 4 + 0.6 + Math.max(0, y - getY()) / 2, 0);
            if (launch(to) == null || blocked(position().add(0, 0.5, 0), top) || blocked(top, to.add(0, 0.5, 0))) continue;
            target = to;
            setState(CROUCH);
            return;
        }
        wait = 10;
    }

    private boolean blocked(Vec3 a, Vec3 b) {
        return level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
    }

    /** Velocidade inicial que cai exatamente em to; sem atrito no ar a conta fecha. */
    @Nullable
    private Vec3 launch(Vec3 to) {
        double g = Math.max(1e-4, getGravity()), dx = to.x - getX(), dz = to.z - getZ(), dy = to.y - getY(), d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.5) return null;
        double ang = Math.max(LEAP_ANGLE, Math.atan2(dy + d * 0.5, d));
        double rise = d * Math.tan(ang) - dy;
        double v = Math.sqrt(g * d * d / (2 * rise)) / Math.cos(ang);
        if (!(v < 1.4)) return null;
        double h = v * Math.cos(ang);
        return new Vec3(dx / d * h, v * Math.sin(ang) + g / 2, dz / d * h);
    }

    private void leap() {
        Vec3 v = target == null ? null : launch(target);
        if (v == null || !onGround()) { setState(IDLE); return; }
        dust(8, 0.15, 0.05);
        sound("jump", 0.5F, 1);
        setDiscardFriction(true);
        setDeltaMovement(v);
        hasImpulse = true;
        hops++;
        setState(AIR);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide) {
            emerge();
            alarm(s.getSourcePosition() != null ? s.getSourcePosition() : position().add(random.nextGaussian(), 0, random.nextGaussian()), true);
        }
        return hit;
    }

    public boolean isHidden() { return state() == HIDDEN; }

    @Override public boolean isPushable() { return !isHidden() && super.isPushable(); }
    @Override protected void doPush(net.minecraft.world.entity.Entity e) { if (!isHidden()) super.doPush(e); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public EntityDimensions getDefaultDimensions(Pose pose) {
        return state() == HIDDEN ? EntityDimensions.scalable(0.5F, 0.15F).withEyeHeight(0.1F) : super.getDefaultDimensions(pose);
    }
    @Override protected int stateToSave() { return isHidden() ? HIDDEN : IDLE; }

    @Override
    protected void animate() {
        int s = state();
        // agacha forte antes, estica no ar, amassa ao cair e volta balancando
        squash.tick(s == CROUCH ? 1 : s == AIR ? -0.35F : s == LAND && stateTime < 3 ? 0.9F : 0);
        legs.tick(s == AIR ? (moved.y > 0 ? 1 : 0.45F) : s == CROUCH ? -1 : 0);
        sink.tick(s == HIDDEN || s == DIG ? 1 : 0);
        tilt.tick(s == AIR ? (float) Mth.clamp(moved.y * 2.2, -0.6, 0.6) : 0);
        if (s == HIDDEN && stateTime == 0) sink.set(1);
    }
}
