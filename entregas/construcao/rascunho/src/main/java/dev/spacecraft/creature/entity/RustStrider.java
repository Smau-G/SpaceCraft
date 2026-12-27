package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.Wind;
import dev.spacecraft.creature.WorldSense;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Andarilho de Ferrugem: a manada atravessa as dunas a favor do vento. Domado com sal, corre e plana com a vela. */
public class RustStrider extends SpaceCreature implements PlayerRideableJumping, Saddleable {
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(RustStrider.class, EntityDataSerializers.BYTE);
    private static final int TAME = 1, SADDLE = 2, SAIL = 4;

    /** sail: 0 fechada, 1 aberta. billow: barriga da vela. bite: golpe com a cabeca. */
    public final Ease sail = new Ease(0.10F, 0.6F), billow = new Ease(0.14F, 0.35F), bite = new Ease(0.3F, 0.6F), air = new Ease(0.15F, 0.9F);
    private float lastGust;
    private float pendingJump;
    private double seenY;
    private double sinking;

    public RustStrider(EntityType<? extends RustStrider> type, Level level) { super(type, level); xpReward = 3; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.6);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(FLAGS, (byte) 0); }

    private boolean flag(int f) { return (entityData.get(FLAGS) & f) != 0; }
    private void flag(int f, boolean on) { byte v = entityData.get(FLAGS); entityData.set(FLAGS, (byte) (on ? v | f : v & ~f)); }

    public boolean isTame() { return flag(TAME); }
    public void setTame(boolean t) { flag(TAME, t); if (t) setPersistenceRequired(); }
    @Override public boolean isSaddled() { return flag(SADDLE); }
    @Override public boolean isSaddleable() { return isAlive() && isTame(); }
    @Override public void equipSaddle(ItemStack stack, @Nullable SoundSource source) {
        flag(SADDLE, true);
        if (source != null) level().playSound(null, this, getSaddleSoundEvent(), source, 0.5F, 0.9F);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5, true));
        goalSelector.addGoal(3, new WindTravel());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override public boolean canUse() { return !isTame() && super.canUse(); }
            @Override protected void alertOther(Mob m, LivingEntity t) { if (!(m instanceof RustStrider r && r.isTame())) super.alertOther(m, t); }
        }.setAlertOthers());
    }

    /** Todos decidem pelo mesmo relogio e pelo mesmo vento, entao a manada parte e para junta sem precisar de lider. */
    private final class WindTravel extends Goal {
        WindTravel() { setFlags(EnumSet.of(Flag.MOVE)); }

        private boolean marching() { return (level().getGameTime() / 20 + (long) (getX() / 128) * 7) % 45 < 26; }

        @Override public boolean canUse() { return !isTame() && !isVehicle() && marching() && random.nextInt(10) == 0; }
        @Override public boolean canContinueToUse() { return !isVehicle() && !getNavigation().isDone(); }
        @Override public void stop() { getNavigation().stop(); }

        @Override public void start() {
            List<RustStrider> herd = level().getEntitiesOfClass(RustStrider.class, getBoundingBox().inflate(32, 16, 32));
            Vec3 c = Vec3.ZERO;
            for (RustStrider r : herd) c = c.add(r.position());
            c = c.scale(1.0 / herd.size());
            Vec3 w = Wind.direction(level());
            // lugar proprio na manada, para nao andarem em fila nem empilhados
            double a = getId() * 2.399, r = 2.5 + getId() % 4;
            double x = c.x + w.x * 16 + Math.cos(a) * r, z = c.z + w.z * 16 + Math.sin(a) * r;
            double y = WorldSense.ground(level(), x, getY(), z, 10, 14);
            if (!Double.isNaN(y)) getNavigation().moveTo(x, y, z, 0.55 + 0.1 * (getId() % 3));
        }
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        boolean server = !level().isClientSide;
        if (s.is(ModCreatures.STRIDER_TREATS)) {
            if (isTame() && getHealth() >= getMaxHealth()) return InteractionResult.PASS;
            if (server) {
                s.consume(1, p);
                setTarget(null);
                heal(4);
                boolean won = isTame() || random.nextInt(3) == 0;
                if (won && !isTame()) { setTame(true); getNavigation().stop(); }
                ((ServerLevel) level()).sendParticles(won ? ParticleTypes.HEART : ParticleTypes.SMOKE, getX(), getY() + 2.2, getZ(), 7, 0.5, 0.4, 0.5, 0.02);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!isTame()) return super.mobInteract(p, hand);
        if (s.is(Items.SADDLE) && !isSaddled()) {
            if (server) { equipSaddle(s, SoundSource.NEUTRAL); s.consume(1, p); }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (s.isEmpty() && isSaddled() && !isVehicle()) {
            if (server) {
                if (p.isSecondaryUseActive()) { flag(SADDLE, false); spawnAtLocation(Items.SADDLE); }
                else { getNavigation().stop(); p.setYRot(getYRot()); p.setXRot(0); p.startRiding(this); }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(p, hand);
    }

    // ---------------------------------------------------------------- montaria

    @Nullable @Override
    public LivingEntity getControllingPassenger() {
        return isSaddled() && getFirstPassenger() instanceof Player p ? p : super.getControllingPassenger();
    }

    @Override protected Vec3 getRiddenInput(Player p, Vec3 in) {
        float f = p.zza;
        return new Vec3(p.xxa * 0.4F, 0, f <= 0 ? f * 0.3F : f);
    }

    @Override protected float getRiddenSpeed(Player p) { return (float) getAttributeValue(Attributes.MOVEMENT_SPEED); }

    @Override protected float getFlyingSpeed() { return sailing() ? 0.052F : isVehicle() ? 0.035F : 0.02F; }

    @Override
    protected void tickRidden(Player p, Vec3 in) {
        super.tickRidden(p, in);
        // vira com um pouco de atraso: o bicho e alto e tem inercia
        float to = p.getYRot(), step = Mth.wrapDegrees(to - getYRot()) * (onGround() ? 0.35F : 0.14F);
        setRot(getYRot() + step, p.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (!isControlledByLocalInstance()) return;
        if (onGround() && pendingJump > 0) {
            double high = 1.4 + 1.6 * pendingJump;
            Vec3 v = getDeltaMovement(), f = Vec3.directionFromRotation(0, getYRot()).scale(in.z > 0 ? 0.35 * pendingJump : 0);
            setDeltaMovement(v.x + f.x, Math.sqrt(2 * getGravity() * high) + 0.06, v.z + f.z);
            hasImpulse = true;
        }
        pendingJump = 0;
    }

    @Override public void onPlayerJump(int power) { if (isSaddled() && power >= 0) pendingJump = power >= 90 ? 1 : 0.4F + 0.6F * power / 90F; }
    @Override public boolean canJump() { return isSaddled() && onGround(); }
    @Override public void handleStartJump(int power) {}
    @Override public void handleStopJump() {}

    /** Vela aberta no ar. Olhar bem para baixo fecha a vela e mergulha. */
    public boolean sailing() { return flag(SAIL); }

    private boolean wantsSail() {
        if (onGround() || isInWater() || sinking > -0.03 || WorldSense.pressure(level(), getX(), getZ()) <= 0) return false;
        return !(getControllingPassenger() instanceof Player p) || p.getXRot() < 50;
    }

    @Override
    public void travel(Vec3 in) {
        super.travel(in);
        if (!isControlledByLocalInstance() || onGround()) return;
        sinking = getDeltaMovement().y;
        if (wantsSail()) {
            Vec3 v = getDeltaMovement();
            LivingEntity rider = getControllingPassenger();
            double limit = rider == null ? -0.12 : -0.05 - 0.10 * Mth.clamp(rider.getXRot() / 50F, 0, 1);
            Vec3 w = Wind.direction(level()).scale(0.012 * Wind.gust(level(), getX(), getZ(), 0));
            setDeltaMovement(v.x + w.x, Math.max(v.y, Mth.lerp(0.25, v.y, limit)), v.z + w.z);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (!isControlledByLocalInstance()) sinking = getY() - seenY;
            seenY = getY();
            boolean open = wantsSail();
            if (open != sailing()) {
                // evita piscar em degraus pequenos
                if (!open || stateTime > 3) { flag(SAIL, open); if (open) sound("sail_open", 0.9F, 1); }
            }
            if (onGround()) stateTime = 0;
            if (sailing()) resetFallDistance();
        }
    }

    @Override protected int calculateFallDamage(float d, float m) { return sailing() ? 0 : super.calculateFallDamage(d, m); }
    @Override public boolean removeWhenFarAway(double d) { return !isTame(); }
    @Override protected void playStepSound(BlockPos p, BlockState s) { sound("step", 0.35F, 1); }
    @Override protected void dropEquipment() { super.dropEquipment(); if (isSaddled()) spawnAtLocation(Items.SADDLE); }

    @Override public boolean doHurtTarget(net.minecraft.world.entity.Entity e) {
        level().broadcastEntityEvent(this, (byte) 4);
        return super.doHurtTarget(e);
    }

    @Override public void handleEntityEvent(byte id) { if (id == 4) bite.kick(0.55F); else super.handleEntityEvent(id); }

    @Override public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("Tame", isTame());
        t.putBoolean("Saddle", isSaddled());
    }
    @Override public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        setTame(t.getBoolean("Tame"));
        flag(SADDLE, t.getBoolean("Saddle"));
    }

    @Override
    protected void animate() {
        boolean wind = WorldSense.pressure(level(), getX(), getZ()) > 0;
        float g = wind ? Wind.gust(level(), getX(), getZ(), 0) : 0;
        sail.tick(sailing() ? 1 : 0.18F + 0.55F * g + Math.min(0.2F, pace.value() * 0.5F));
        // a rajada que chega de repente estala o pano
        if (g - lastGust > 0.012F && g > 0.35F && g < 0.5F) { billow.kick(0.25F); if (random.nextInt(3) == 0) level().playLocalSound(this, ModCreatures.sound("rust_strider.sail_snap"), SoundSource.NEUTRAL, 0.6F, 1); }
        lastGust = g;
        billow.tick(sailing() ? 1 : g);
        bite.tick(0);
        air.tick(onGround() ? 0 : 1);
    }
}
