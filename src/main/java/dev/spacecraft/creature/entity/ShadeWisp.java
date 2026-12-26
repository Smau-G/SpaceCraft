package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.HeatStealEvent;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.WorldSense;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

/** Vulto Frio: guarda um pedaco de sombra e rouba o calor de quem entra. Foge de luz quente e do Sol. */
public class ShadeWisp extends SpaceCreature implements Enemy {
    public static final int DRIFT = 0, DRAIN = 1, FLEE = 2;
    private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(ShadeWisp.class, EntityDataSerializers.INT);
    private static final double TERRITORY = 11, HOME = 14;

    /** Velocidade suavizada (para o veu atrasar) e giro acumulado dos cristais. */
    public final Ease lagX = new Ease(0.05F, 0.55F), lagY = new Ease(0.05F, 0.55F), lagZ = new Ease(0.05F, 0.55F), fury = new Ease(0.06F, 1);
    public float spin, spinO;

    @Nullable private Vec3 home, goal, scare;
    private int scareTicks, orbit = 1;

    public ShadeWisp(EntityType<? extends ShadeWisp> type, Level level) { super(type, level); setNoGravity(true); xpReward = 6; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(VICTIM, 0); }

    @Nullable public Entity victim() { int i = entityData.get(VICTIM); return i == 0 ? null : level().getEntity(i); }

    @Override
    protected void customServerAiStep() {
        if (home == null) home = position();
        if (tickCount % 10 == 0) lookForDanger();
        Player p = scareTicks > 0 ? null : nearestPrey(state() == DRAIN ? TERRITORY + 5 : TERRITORY);
        if (p != null && (p.position().distanceTo(home) > HOME + TERRITORY || !hasLineOfSight(p) && state() != DRAIN)) p = null;

        if (scareTicks > 0) {
            scareTicks--;
            if (state() != FLEE) { setState(FLEE); entityData.set(VICTIM, 0); }
            if (scare != null) goal = position().add(position().subtract(scare).multiply(1, 0.2, 1).normalize().scale(6));
            steer(0.30, 0.10);
        } else if (p != null) {
            if (state() != DRAIN) { setState(DRAIN); orbit = random.nextBoolean() ? 1 : -1; sound("drain", 1, 1); }
            entityData.set(VICTIM, p.getId());
            // roda em volta da vitima, a uns 2,5 blocos
            Vec3 out = position().subtract(p.position()).multiply(1, 0, 1);
            out = out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
            goal = p.position().add(out.yRot(0.6F * orbit).scale(2.5)).add(0, 0.5, 0);
            steer(0.20, 0.07);
            face(p.getX(), p.getZ(), 12);
            if (distanceTo(p) < 4.2) drain(p);
        } else {
            if (state() != DRIFT) { setState(DRIFT); entityData.set(VICTIM, 0); goal = null; }
            if (goal == null || goal.distanceTo(position()) < 1 || random.nextInt(140) == 0)
                goal = home.add((random.nextDouble() - 0.5) * HOME, 0, (random.nextDouble() - 0.5) * HOME);
            steer(0.06, 0.03);
            Vec3 v = getDeltaMovement();
            if (v.horizontalDistanceSqr() > 4e-4) faceYaw((float) Math.toDegrees(Math.atan2(v.z, v.x)) - 90, 5);
        }
    }

    private void drain(Player p) {
        if (stateTime % 20 == 0) {
            HeatStealEvent e = new HeatStealEvent(p, this, 12);
            if (!NeoForge.EVENT_BUS.post(e).isCanceled()) p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 60, p.getTicksFrozen() + 80));
            heal(1);
        }
        if (stateTime % 60 == 40) p.hurt(damageSources().source(net.minecraft.world.damagesource.DamageTypes.FREEZE, this), (float) attackDamage());
        if (stateTime % 60 == 50) sound("drain", 1, 1);
    }

    private void lookForDanger() {
        BlockPos at = blockPosition();
        if (level().canSeeSky(at) && WorldSense.sun(level(), getX(), getZ()) > 0.02 && !eternalShadow()) {
            // o Sol desfaz o vulto: ele procura teto, senao evapora
            scare = position().add(1, 0, 0.3);
            scareTicks = 20;
            hurt(damageSources().onFire(), 1);
            return;
        }
        for (Player p : level().players())
            if (!p.isSpectator() && p.distanceToSqr(this) < 49 && p.isHolding(s -> s.is(ModCreatures.WARM_LIGHT_ITEMS))) { flee(p.position()); return; }
        BlockPos.findClosestMatch(at, 6, 4, q -> level().getBlockState(q).is(ModCreatures.WARM_LIGHTS)).ifPresent(q -> flee(q.getCenter()));
    }

    private boolean eternalShadow() {
        return level().getBiome(blockPosition()).unwrapKey().map(k -> k.location().getPath().equals("lunar_shadow_crater")).orElse(false);
    }

    private void flee(Vec3 from) { scare = from; scareTicks = 30; }

    /** Acelera devagar rumo ao objetivo, sempre a uma altura do chao que sobe e desce. */
    private void steer(double speed, double accel) {
        if (goal == null) return;
        double g = WorldSense.ground(level(), getX(), getY(), getZ(), 1, 10);
        double hover = (Double.isNaN(g) ? getY() - 0.3 : g) + 0.55 + Math.sin(tickCount * 0.05 + getId()) * 0.25;
        Vec3 to = goal.subtract(position()).multiply(1, 0, 1);
        double d = to.length();
        Vec3 want = d < 0.05 ? Vec3.ZERO : to.scale(Math.min(speed, d * 0.15) / d);
        if (horizontalCollision) hover += 1.5;
        want = want.add(0, Math.max(-0.12, Math.min(0.16, (hover - getY()) * 0.12)), 0);
        setDeltaMovement(getDeltaMovement().add(want.subtract(getDeltaMovement()).scale(accel * 1.6)));
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(true);
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean canFreeze() { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override public boolean isPushable() { return false; }

    @Override public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        if (home != null) { t.putDouble("HomeX", home.x); t.putDouble("HomeY", home.y); t.putDouble("HomeZ", home.z); }
    }
    @Override public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("HomeX")) home = new Vec3(t.getDouble("HomeX"), t.getDouble("HomeY"), t.getDouble("HomeZ"));
    }

    @Override
    protected void animate() {
        lagX.tick((float) moved.x); lagY.tick((float) moved.y); lagZ.tick((float) moved.z);
        fury.tick(state() == DRAIN ? 1 : 0);
        spinO = spin;
        spin += 0.05F + 0.32F * fury.value();
        if (random.nextInt(6) == 0) level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, -0.01, 0);
        Entity v = state() == DRAIN ? victim() : null;
        if (v != null && distanceTo(v) < 5) {
            // o calor sai do peito da vitima e e sugado para o centro do vulto
            Vec3 a = v.position().add(0, v.getBbHeight() * 0.6, 0), b = position().add(0, 0.9, 0).subtract(a);
            for (int i = 0; i < 2; i++) {
                double k = random.nextDouble();
                level().addParticle(i == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SNOWFLAKE, a.x + b.x * k + random.nextGaussian() * 0.05, a.y + b.y * k + Math.sin(k * Math.PI) * 0.25,
                        a.z + b.z * k + random.nextGaussian() * 0.05, b.x * 0.03, b.y * 0.03, b.z * 0.03);
            }
        }
    }
}
