package dev.spacecraft.peril;

import dev.spacecraft.hangar.ShipDamage;
import dev.spacecraft.ship.ShipEntity;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Rebite em brasa que os saqueadores atiram. Mirado numa nave, voa no referencial dela, como quem atirou. */
public class Bolt extends Entity {
    private static final EntityDataAccessor<Integer> ANCHOR = SynchedEntityData.defineId(Bolt.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> START = SynchedEntityData.defineId(Bolt.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> VEL = SynchedEntityData.defineId(Bolt.class, EntityDataSerializers.VECTOR3);
    private float damage = 3;
    @Nullable private LivingEntity owner;

    public Bolt(EntityType<? extends Bolt> t, Level l) { super(t, l); noPhysics = true; }

    static void shoot(LivingEntity by, @Nullable ShipEntity frame, Vec3 from, Vec3 vel, float damage) {
        Bolt b = Peril.BOLT.get().create(by.level());
        if (b == null) return;
        b.owner = by; b.damage = damage;
        b.setPos(from);
        b.entityData.set(VEL, vel.toVector3f());
        if (frame != null) { b.entityData.set(ANCHOR, frame.getId()); b.entityData.set(START, from.subtract(frame.position()).toVector3f()); }
        by.level().addFreshEntity(b);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(ANCHOR, -1); b.define(START, new Vector3f()); b.define(VEL, new Vector3f(0, 0, 1)); }
    public Vec3 velocity() { return new Vec3(entityData.get(VEL)); }

    @Override public void tick() {
        super.tick();
        Vec3 v = velocity(), a = position();
        Entity f = entityData.get(ANCHOR) >= 0 ? level().getEntity(entityData.get(ANCHOR)) : null;
        if (tickCount > 70 || entityData.get(ANCHOR) >= 0 && f == null) { if (!level().isClientSide) discard(); return; }
        if (f instanceof ShipEntity s) {
            Vec3 r0 = new Vec3(entityData.get(START)).add(v.scale(tickCount - 1)), r1 = r0.add(v);
            setPos(s.position().add(r1));
            if (!level().isClientSide) {
                var hit = s.getBoundingBox().move(s.position().scale(-1)).inflate(0.3).clip(r0, r1);
                if (hit.isPresent()) {
                    ShipDamage.hit(s, s.position().add(hit.get()), damage, ShipDamage.Kind.LASER, owner);
                    burst(s.position().add(hit.get()));
                    return;
                }
            }
            a = s.position().add(r0);
        } else setPos(a.add(v));
        if (level().isClientSide) return;
        Vec3 b = position();
        var wall = level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) b = wall.getLocation();
        var e = ProjectileUtil.getEntityHitResult(level(), this, a, b, getBoundingBox().expandTowards(b.subtract(a)).inflate(1), x -> x != owner && x.isPickable() && !(x instanceof Raider) && !(x instanceof RaiderSkiff) && !(x instanceof ShipEntity));
        if (e != null) {
            e.getEntity().hurt(damageSources().mobProjectile(this, owner), damage + 1);
            burst(e.getLocation());
        } else if (wall.getType() != HitResult.Type.MISS) burst(b);
    }

    private void burst(Vec3 at) {
        ((ServerLevel) level()).sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0.1);
        ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.1, 0.1, 0.1, 0.4);
        playSound(Peril.sound("block.hull.hit"), 1.2F, 1.3F + random.nextFloat() * 0.3F);
        discard();
    }

    public float yaw() { Vec3 v = velocity(); return (float) (Mth.atan2(v.x, v.z)); }
    public float pitch() { Vec3 v = velocity(); return (float) (-Mth.atan2(v.y, v.horizontalDistance())); }
    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps) {}
    @Override public boolean isAlwaysTicking() { return true; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 160 * 160; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
}
