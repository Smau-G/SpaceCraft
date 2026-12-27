package dev.spacecraft.alien.entity;

import dev.spacecraft.alien.ModAliens;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** O que os alienigenas atiram. Sem bloco e a nota solida dos Tarv, reta; com bloco e um pedaco dele, que voa em arco. */
public class ToneBolt extends Projectile {
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> BLOCK = SynchedEntityData.defineId(ToneBolt.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(ToneBolt.class, net.minecraft.network.syncher.EntityDataSerializers.FLOAT);
    private float damage = 6, fall;
    private int fire;

    public ToneBolt(EntityType<? extends ToneBolt> type, Level level) { super(type, level); setNoGravity(true); }

    public ToneBolt(Level level, LivingEntity owner, Vec3 at, Vec3 speed, float damage) {
        this(ModAliens.TONE_BOLT.get(), level);
        setOwner(owner);
        setPos(at.x, at.y - getBbHeight() / 2, at.z);
        setDeltaMovement(speed);
        ProjectileUtil.rotateTowardsMovement(this, 1);
        this.damage = damage;
    }

    /** Pedra atirada em arco ate um ponto. */
    public static ToneBolt rock(Level level, LivingEntity owner, Vec3 at, Vec3 to, double speed, float damage, float size, net.minecraft.world.level.block.state.BlockState block) {
        Vec3 d = to.subtract(at);
        double t = Math.max(4, d.horizontalDistance() / speed), g = 0.045;
        ToneBolt b = new ToneBolt(level, owner, at, new Vec3(d.x / t, d.y / t + g * t / 2, d.z / t), damage);
        b.fall = (float) g;
        b.entityData.set(BLOCK, net.minecraft.world.level.block.Block.getId(block));
        b.entityData.set(SIZE, size);
        return b;
    }

    /** Haste com ponta: arpao dos Drenn (puxa) e flecha dos Sarn. Quase reta. */
    public static final float HARPOON = -1, ARROW = -2;
    public static ToneBolt shaft(Level level, LivingEntity owner, Vec3 at, Vec3 to, double speed, float damage, float kind) {
        Vec3 d = to.subtract(at);
        double t = Math.max(1, d.length() / speed), g = 0.012;
        ToneBolt b = new ToneBolt(level, owner, at, d.scale(1 / t).add(0, g * t / 2, 0), damage);
        b.fall = (float) g;
        b.entityData.set(SIZE, kind);
        return b;
    }

    public ToneBolt burning(int seconds) { fire = seconds; return this; }
    @javax.annotation.Nullable public net.minecraft.world.level.block.state.BlockState block() { int i = entityData.get(BLOCK); return i == 0 ? null : net.minecraft.world.level.block.Block.stateById(i); }
    public float size() { return entityData.get(SIZE); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(BLOCK, 0); b.define(SIZE, 0.5F); }

    @Override public void tick() {
        super.tick();
        HitResult h = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (h.getType() != HitResult.Type.MISS && !level().isClientSide) hitTargetOrDeflectSelf(h);
        Vec3 v = getDeltaMovement();
        if (fall > 0) setDeltaMovement(v.x, v.y - fall, v.z);
        setPos(position().add(v));
        ProjectileUtil.rotateTowardsMovement(this, 1);
        if (level().isClientSide && tickCount % 2 == 0) level().addParticle(size() < 0 ? ParticleTypes.CRIT : block() == null ? ParticleTypes.WAX_ON : ParticleTypes.SMOKE, getX(), getY() + 0.25, getZ(), 0, 0, 0);
        if (!level().isClientSide && tickCount > (size() < 0 ? 60 : fall > 0 ? 160 : 50)) discard();
    }

    @Override protected boolean canHitEntity(Entity e) { return super.canHitEntity(e) && !(getOwner() instanceof Alien o && e instanceof Alien a && a.kind().people().equals(o.kind().people())) && !(e instanceof ToneBolt); }

    @Override protected void onHitEntity(EntityHitResult r) {
        super.onHitEntity(r);
        if (r.getEntity().hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity l ? l : null), damage) && r.getEntity() instanceof LivingEntity l) l.knockback(0.5, -getDeltaMovement().x, -getDeltaMovement().z);
        if (fire > 0) r.getEntity().igniteForSeconds(fire);
        if (size() == HARPOON && r.getEntity() instanceof LivingEntity l) Drenn.reel(this, l);
        if (size() == ARROW && r.getEntity() instanceof LivingEntity l) l.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200));
        burst();
    }

    @Override protected void onHitBlock(BlockHitResult r) { super.onHitBlock(r); burst(); }

    private void burst() {
        if (block() != null && level() instanceof ServerLevel l) {
            l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, block()), getX(), getY() + 0.3, getZ(), (int) (30 * size() + 12), size() * 0.4, size() * 0.3, size() * 0.4, 0.1);
            if (fire > 0) l.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.3, getZ(), 5, size() * 0.3, 0.1, size() * 0.3, 0);
            if (size() > 1) for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(size() * 1.4), this::canHitEntity)) if (e.hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity o ? o : null), damage * 0.6F)) { e.push(0, 0.35, 0); e.hurtMarked = true; }
        } else if (size() < 0) { if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.25, getZ(), 8, 0.1, 0.1, 0.1, 0.2); }
        else if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 0.25, getZ(), 14, 0.25, 0.25, 0.25, 2);
        discard();
    }
}
