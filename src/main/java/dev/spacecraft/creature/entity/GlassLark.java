package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.Omens;
import dev.spacecraft.creature.WorldSense;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Cotovia de Vidro: sem ar nao ha voo, entao ela se atira em linha reta ate a proxima pedra. O bando no ceu anuncia meteoros. */
public class GlassLark extends SpaceCreature {
    public static final int PERCH = 0, COIL = 1, DART = 2, FLOCK = 3;
    public static final int COIL_TICKS = 9;
    private static final double SPEED = 1.0;

    /** blades: laminas abertas. dip: pernas dobradas; passa do ponto ao pousar. */
    public final Ease blades = new Ease(0.25F, 0.6F), dip = new Ease(0.25F, 0.35F), tilt = new Ease(0.2F, 1);
    public float spin, spinO;

    @Nullable private Vec3 to;
    private int wait = 40, called = -1, missed;

    public GlassLark(EntityType<? extends GlassLark> type, Level level) { super(type, level); xpReward = 1; }

    public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4); }

    @Override
    protected void customServerAiStep() {
        boolean omen = tickCount % 10 == 0 ? Omens.coming(level(), Omens.Kind.METEORS, position()) : state() == FLOCK;
        switch (state()) {
            case COIL -> {
                if (to != null) face(to.x, to.z, 30);
                if (stateTime >= COIL_TICKS && to != null) {
                    setNoGravity(true);
                    setDeltaMovement(to.subtract(position()).normalize().scale(SPEED));
                    hasImpulse = true;
                    sound("dart", 0.7F, 1);
                    setState(DART);
                    missed = 0;
                }
            }
            case DART -> {
                Vec3 d = to == null ? Vec3.ZERO : to.subtract(position());
                if (d.length() < SPEED * 1.1) { move(MoverType.SELF, d); perch(); }
                else if (horizontalCollision || verticalCollision || stateTime > 60) perch();
                else setDeltaMovement(d.normalize().scale(SPEED));
            }
            case FLOCK -> {
                if (!omen) { setNoGravity(false); setState(DART); to = spotNear(position().add(0, -10, 0), 12, 6, 60); if (to == null) perch(); return; }
                circle();
            }
            default -> {
                setNoGravity(false);
                if (omen) { setNoGravity(true); setState(FLOCK); sound("dart", 1, 1.2F); return; }
                if (called >= 0 && --called < 0) { leap(); return; }
                if (--wait > 0) return;
                boolean scared = nearestPrey(6) != null;
                if (scared || random.nextInt(90) == 0) {
                    leap();
                    // o resto do bando vai atras, um de cada vez
                    if (to != null) for (GlassLark o : flock()) if (o.state() == PERCH && o.called < 0) { o.called = 2 + o.random.nextInt(14); o.to = to; }
                }
            }
        }
    }

    private List<GlassLark> flock() { return level().getEntitiesOfClass(GlassLark.class, getBoundingBox().inflate(16, 8, 16), l -> l != this); }

    /** Sobe em espiral e roda alto, todos no mesmo sentido. */
    private void circle() {
        double base = level().getHeight(Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ()) + 22 + getId() % 5 * 1.5, t = level().getGameTime() * 0.045 + getId() * 0.9;
        Vec3 c = to == null ? to = position() : to, at = new Vec3(c.x + Math.cos(t) * 13, base, c.z + Math.sin(t) * 13);
        Vec3 d = at.subtract(position());
        setDeltaMovement(getDeltaMovement().lerp(d.normalize().scale(Math.min(0.75, d.length() * 0.2)), 0.2));
        Vec3 v = getDeltaMovement();
        faceYaw((float) Math.toDegrees(Math.atan2(v.z, v.x)) - 90, 20);
    }

    /** Escolhe uma pedra a ate 30 blocos, com o caminho livre, e se arma. */
    private void leap() {
        Vec3 near = called < 0 && to != null && to.distanceTo(position()) > 6 && to.distanceTo(position()) < 36 ? to : null;
        Vec3 from = position().add(0, 0.4, 0);
        for (int i = 0; i < 10; i++) {
            Vec3 s = near != null ? spotNear(near, 3, 3, 4) : spotNear(position(), 28, 12, 14);
            if (s == null || s.distanceTo(position()) < 7) continue;
            Vec3 end = s.add(0, 0.35, 0);
            if (level().clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
            to = s.add(0, 0.02, 0);
            setState(COIL);
            return;
        }
        to = null;
        wait = 20;
    }

    private void perch() {
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        setState(PERCH);
        dust(4, 0.1, 0.05);
        sound("land", 0.5F, 1);
        to = null;
        wait = 30 + random.nextInt(120);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide) for (GlassLark o : flock()) if (o.state() == PERCH) o.called = 1 + o.random.nextInt(8);
        return hit;
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean isPushable() { return false; }

    @Override
    protected void stateChanged(int from, int now) { if (level().isClientSide && now == PERCH) dip.kick(0.6F); }

    @Override
    protected void animate() {
        boolean flying = state() == DART || state() == FLOCK;
        blades.tick(state() == COIL ? -0.35F : state() == DART ? 0.15F : state() == FLOCK ? 1 : 0);
        dip.tick(state() == COIL ? 1 : 0);
        tilt.tick(flying ? (float) Mth.clamp(moved.y, -1, 1) : 0);
        spinO = spin;
        if (state() == DART) spin += 0.9F;
        else { spin *= 0.7F; if (spin < 0.02F) spin = 0; }
        if (state() != DART && spinO > Mth.TWO_PI) { spin %= Mth.TWO_PI; spinO = spin; }
        // rastro de luz no vidro
        if (flying && moved.lengthSqr() > 0.05) level().addParticle(ParticleTypes.END_ROD, getX(), getY() + 0.25, getZ(), 0, 0, 0);
    }
}
