package dev.spacecraft.peril;

import dev.spacecraft.core.Universe;
import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.Steps;
import dev.spacecraft.creature.entity.SpaceCreature;
import dev.spacecraft.ship.ShipEntity;
import dev.spacecraft.world.ModWorld;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Quem vive no espaco aberto: voa em qualquer direcao e, quando persegue uma nave, passa a andar no referencial dela.
 * Sem isso, a 8 blocos por tick, o atraso da rede deixaria o perseguidor dezenas de blocos atras de onde ele esta.
 */
public abstract class VoidCreature extends SpaceCreature {
    private static final EntityDataAccessor<Integer> ANCHOR = SynchedEntityData.defineId(VoidCreature.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> REL = SynchedEntityData.defineId(VoidCreature.class, EntityDataSerializers.VECTOR3);

    /** Servidor: posicao e velocidade vistas da nave perseguida. */
    protected Vec3 rel = Vec3.ZERO, relV = Vec3.ZERO;
    protected Vec3 anchorV = Vec3.ZERO;
    private Vec3 anchorAt, shown;
    public final Ease roll = new Ease(0.08F, 0.8F);
    private int leaving;

    protected VoidCreature(EntityType<? extends VoidCreature> type, Level level) { super(type, level); setNoGravity(true); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ANCHOR, -1);
        b.define(REL, new Vector3f());
    }

    // ---------------------------------------------------------------- referencial da nave

    @Nullable public final ShipEntity ship() {
        int id = entityData.get(ANCHOR);
        return id >= 0 && level().getEntity(id) instanceof ShipEntity s && s.isAlive() ? s : null;
    }

    protected final void follow(ShipEntity s) {
        anchorAt = s.position();
        rel = position().subtract(anchorAt);
        relV = getDeltaMovement().subtract(s.getDeltaMovement());
        entityData.set(REL, rel.toVector3f());
        entityData.set(ANCHOR, s.getId());
    }

    protected final void release() {
        if (entityData.get(ANCHOR) < 0) return;
        setDeltaMovement(relV.add(anchorV.lengthSqr() > 4 ? anchorV.normalize().scale(2) : anchorV));
        entityData.set(ANCHOR, -1);
        anchorAt = null;
    }

    /** Mais rapido que isto em blocos por tick, a nave escapa. */
    protected double topSpeed() { return 2.4; }

    @Override public void tick() {
        super.tick();
        ShipEntity s = ship();
        if (level().isClientSide) {
            roll.tick(rollTarget());
            if (s == null) { shown = null; return; }
            Vec3 to = new Vec3(entityData.get(REL));
            shown = shown == null || shown.distanceToSqr(to) > 900 ? to : shown.lerp(to, 0.4);
            place(s, shown);
            return;
        }
        if (entityData.get(ANCHOR) >= 0) {
            // trocou de dimensao, pousou ou sumiu: acabou a cacada
            if (s == null || !s.inSpace()) { release(); lostShip(); }
            else {
                anchorV = s.position().subtract(anchorAt);
                if (anchorV.lengthSqr() > 400) anchorV = Vec3.ZERO;
                anchorAt = s.position();
                double fast = anchorV.length();
                if (fast > topSpeed() && slips()) rel = rel.subtract(anchorV.scale(1 - topSpeed() / fast));
                rel = rel.add(relV);
                if (rel.lengthSqr() > 260 * 260) { release(); lostShip(); }
                else { entityData.set(REL, rel.toVector3f()); place(s, rel); }
            }
        }
        if (leaving > 0 && --leaving == 0 || level().dimension() == ModWorld.COSMOS && !Universe.isSpace(getZ()) && staysInSpace()) discard();
    }

    /** Falso para quem esta agarrado: a velocidade da nave nao o deixa para tras. */
    protected boolean slips() { return true; }
    protected boolean staysInSpace() { return true; }
    protected void lostShip() { setState(0); }
    protected void place(ShipEntity s, Vec3 r) { setPos(s.getX() + r.x, s.getY() + r.y, s.getZ() + r.z); setDeltaMovement(Vec3.ZERO); }

    /** Some depois de tantos ticks, ja longe da vista. */
    protected final void leaveIn(int ticks) { leaving = ticks; }

    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps) {
        if (entityData.get(ANCHOR) >= 0) super.lerpTo(getX(), getY(), getZ(), yr, xr, steps);
        else super.lerpTo(x, y, z, yr, xr, steps);
    }

    @Override public boolean isAlwaysTicking() { return entityData.get(ANCHOR) >= 0 || leaving > 0; }

    // ---------------------------------------------------------------- voo

    /** Acelera ate goal, no referencial em que estiver. */
    protected final void steer(Vec3 goal, double speed, double accel) {
        boolean a = ship() != null;
        Vec3 to = goal.subtract(a ? rel : position());
        double d = to.length();
        Vec3 want = d < 0.05 ? Vec3.ZERO : to.scale(Math.min(speed, d * 0.12) / d), v = a ? relV : getDeltaMovement();
        v = v.add(want.subtract(v).scale(accel));
        if (a) relV = v; else setDeltaMovement(v);
    }

    /** Aponta o nariz para uma direcao, no maximo max graus por tick. */
    protected final void aim(Vec3 dir, float max) {
        if (dir.lengthSqr() < 1e-6) return;
        faceYaw((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90, max);
        setXRot(Mth.approachDegrees(getXRot(), (float) -(Mth.atan2(dir.y, dir.horizontalDistance()) * Mth.RAD_TO_DEG), max));
    }

    protected float rollTarget() { return Mth.clamp(-turn.value() * 5, -60, 60); }
    /** Graus de nariz para baixo, para desenhar. */
    public final float pitch(float pt) { return Mth.lerp(pt, xRotO, getXRot()); }

    @Override public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && ship() == null) { move(MoverType.SELF, getDeltaMovement()); setDeltaMovement(getDeltaMovement().scale(0.985)); }
        calculateEntityAnimation(true);
    }

    /** Quem perseguir: nave com piloto primeiro, depois quem flutua sozinho. */
    @Nullable protected final ShipEntity nearestShip(double range) {
        ShipEntity best = null;
        double bd = range * range;
        for (Player p : level().players()) if (p.getVehicle() instanceof ShipEntity s && s.inSpace() && huntable(p) && s.distanceToSqr(this) < bd) { best = s; bd = s.distanceToSqr(this); }
        return best;
    }

    /** Montar numa nave no criativo conta como presa so nas cenas de teste. */
    protected boolean huntable(Player p) { return Steps.prey(p) || Peril.TESTING; }

    protected final double shipSpeed() { return anchorV.length(); }

    // ---------------------------------------------------------------- som

    /** Som proprio se ja existir; senao um som do mod que combina. */
    protected final void voice(String name, String fallback, float volume, float pitch) {
        SoundEvent e = ModCreatures.sound(EntityType.getKey(getType()).getPath() + "." + name);
        if (e == SoundEvents.EMPTY) e = Peril.sound(fallback);
        playSound(e, volume, pitch * (0.94F + random.nextFloat() * 0.12F));
    }

    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canFreeze() { return false; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected void onBelowWorld() { if (level().dimension() != ModWorld.COSMOS) super.onBelowWorld(); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 300 * 300; }
    @Override public boolean removeWhenFarAway(double d) { return d > 320 * 320; }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); }
}
