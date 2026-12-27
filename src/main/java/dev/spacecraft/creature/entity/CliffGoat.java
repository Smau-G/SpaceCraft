package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.*;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.level.ServerLevelAccessor;

/** Cabrito do Paredao: sobe parede a prumo aos saltos e sempre acha o caminho de cima. Da cabecada em quem chega perto do filhote. */
public class CliffGoat extends SpaceCreature {
    public static final int GRAZE = 0, CLIMB = 1, PAW = 2, RAM = 3;
    public static final int HOP = 14, PAW_TICKS = 26;
    private static final EntityDataAccessor<Boolean> KID = SynchedEntityData.defineId(CliffGoat.class, EntityDataSerializers.BOOLEAN);

    /** wall: corpo de pe na parede. low: cabeca baixa para a cabecada. paw: pata raspando. */
    public final Ease wall = new Ease(0.2F, 0.7F), low = new Ease(0.18F, 0.7F), hop = new Ease(0.3F, 0.5F);
    @Nullable private Vec3 to;
    @Nullable private LivingEntity foe;
    private int wait = 40, upward = 200, cooldown;
    private Vec3 aim = Vec3.ZERO;
    private boolean hit;

    public CliffGoat(EntityType<? extends CliffGoat> type, Level level) { super(type, level); xpReward = 3; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(KID, false); }
    @Override public boolean isBaby() { return entityData.get(KID); }
    @Override public void setBaby(boolean b) { entityData.set(KID, b); refreshDimensions(); }

    @Nullable @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType t, @Nullable SpawnGroupData g) {
        if (t != MobSpawnType.SPAWN_EGG && random.nextInt(4) == 0) setBaby(true);
        return super.finalizeSpawn(l, d, t, g);
    }

    @Override
    protected void customServerAiStep() {
        if (cooldown > 0) cooldown--;
        upward--;
        if (foe != null && (!foe.isAlive() || distanceTo(foe) > 14 || foe instanceof Player p && !Steps.prey(p))) foe = null;
        switch (state()) {
            case CLIMB -> climbWall();
            case PAW -> {
                if (foe == null) { setState(GRAZE); return; }
                face(foe.getX(), foe.getZ(), 12);
                if (stateTime % 8 == 2) dust(5, 0.3, 0.08);
                if (stateTime >= PAW_TICKS) { aim = foe.position().subtract(position()).multiply(1, 0, 1).normalize(); hit = false; sound("charge", 0.8F, 1); setState(RAM); }
            }
            case RAM -> {
                setDeltaMovement(aim.x * 0.42, getDeltaMovement().y, aim.z * 0.42);
                if (tickCount % 2 == 0) dust(2, 0.2, 0.05);
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35), e -> e != this && !(e instanceof CliffGoat))) if (!hit) {
                    hit = true;
                    e.hurt(damageSources().mobAttack(this), (float) attackDamage());
                    e.knockback(1.4, -aim.x, -aim.z);
                    sound("ram", 1, 1);
                }
                if (hit || stateTime > 26 || horizontalCollision) { cooldown = 80; foe = null; setState(GRAZE); }
            }
            default -> {
                // a mae olha por qualquer filhote do bando
                if (!isBaby() && cooldown == 0 && tickCount % 10 == 0 && foe == null) {
                    for (CliffGoat k : level().getEntitiesOfClass(CliffGoat.class, getBoundingBox().inflate(10), LivingEntity::isBaby)) { Player p = k.nearestPrey(3.5); if (p != null && !p.isShiftKeyDown()) foe = p; }
                }
                if (foe != null && cooldown == 0) { if (isBaby()) { foe = null; to = null; } else if (distanceTo(foe) < 8) { setState(PAW); return; } else { go(foe.position(), 0.2, 14); return; } }
                if (to == null) {
                    if (--wait > 0) return;
                    wait = 30 + random.nextInt(90);
                    to = upward < 0 ? higher() : spotNear(position(), 7, 6, 6);
                    if (upward < 0) upward = 400 + random.nextInt(400);
                    if (isBaby()) { CliffGoat m = level().getNearestEntity(CliffGoat.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().selector(g -> !g.isBaby()), this, getX(), getY(), getZ(), getBoundingBox().inflate(16)); if (m != null) to = m.position(); }
                    return;
                }
                if (horizontalCollision && onGround() && to.y > getY() + 1.1) { setState(CLIMB); return; }
                if (!go(to, isBaby() ? 0.13 : 0.1, 10) && !horizontalCollision || random.nextInt(400) == 0) to = null;
            }
        }
    }

    /** Pulos curtos parede acima; as pedrinhas caem depois. */
    private void climbWall() {
        setNoGravity(true);
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        int beat = stateTime % HOP;
        double up = beat < 6 ? 0.24 * (1 - beat / 7.0) : 0;
        setDeltaMovement(f.x * 0.08, up, f.z * 0.08);
        if (beat == 6 && level() instanceof ServerLevel l) l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(BlockPos.containing(position().add(f)))), getX() + f.x * 0.6, getY(), getZ() + f.z * 0.6, 5, 0.2, 0, 0.2, 0.02);
        boolean face = !level().noCollision(this, getBoundingBox().move(f.x * 0.35, 0.1, f.z * 0.35));
        if (!face || stateTime > 500 || verticalCollision && !onGround()) {
            setNoGravity(false);
            setDeltaMovement(f.x * 0.22, verticalCollision ? 0 : 0.2, f.z * 0.22);
            setState(GRAZE);
        }
    }

    @Nullable
    private Vec3 higher() {
        Vec3 best = null;
        for (int i = 0; i < 10; i++) { Vec3 s = spotNear(position(), 14, 24, 2); if (s != null && (best == null || s.y > best.y)) best = s; }
        return best;
    }

    @Override
    public boolean hurt(DamageSource s, float a) {
        boolean h = super.hurt(s, a);
        if (h && !level().isClientSide && s.getEntity() instanceof LivingEntity e) for (CliffGoat g : level().getEntitiesOfClass(CliffGoat.class, getBoundingBox().inflate(10), g -> !g.isBaby())) { g.foe = e; g.cooldown = Math.min(g.cooldown, 10); }
        return h;
    }

    @Override public void travel(Vec3 in) { if (state() == CLIMB && isControlledByLocalInstance()) { move(MoverType.SELF, getDeltaMovement()); calculateEntityAnimation(false); } else super.travel(in); }
    @Override public void die(DamageSource s) { setNoGravity(false); super.die(s); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putBoolean("Kid", isBaby()); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); setBaby(t.getBoolean("Kid")); setNoGravity(false); }

    @Override
    protected void animate() {
        wall.tick(state() == CLIMB ? 1 : 0);
        low.tick(state() == RAM ? 1 : state() == PAW ? 0.8F : state() == GRAZE && moved.horizontalDistance() < 0.01 && (tickCount + getId() * 17) % 240 < 90 ? 1.25F : 0);
        hop.tick(state() == CLIMB && stateTime % HOP < 6 ? 1 : 0);
    }
}
