package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.Steps;
import dev.spacecraft.creature.WorldSense;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Base dos bichos (a gravidade do mundo ja vem pronta em getGravity): estado sincronizado com relogio proprio e passada sem escorregar. */
public abstract class SpaceCreature extends PathfinderMob {
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(SpaceCreature.class, EntityDataSerializers.BYTE);

    /** Ticks desde a ultima troca de estado, nos dois lados. */
    public int stateTime;
    private int seenState;
    /** Distancia andada no chao, em blocos: as pernas giram por ela, nao pelo relogio. */
    private float gait, gaitO;
    public final Ease pace = new Ease(0.12F, 1), turn = new Ease(0.10F, 0.9F), climb = new Ease(0.15F, 1);
    private float lastYaw;
    private double lastX, lastY, lastZ;
    /** Deslocamento do ultimo tick, valido nos dois lados mesmo quando a posicao vem da rede. */
    protected Vec3 moved = Vec3.ZERO;

    protected SpaceCreature(EntityType<? extends SpaceCreature> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STATE, (byte) 0);
    }

    public final int state() { return entityData.get(STATE); }

    protected void setState(int s) {
        if (s == state()) { stateTime = 0; return; }
        entityData.set(STATE, (byte) s);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key) && state() != seenState) {
            int from = seenState;
            seenState = state();
            stateTime = 0;
            refreshDimensions();
            stateChanged(from, seenState);
        }
    }

    /** Chamado nos dois lados. */
    protected void stateChanged(int from, int to) {}

    /** Segundos no estado atual, para animar entre ticks. */
    public final float stateAge(float partial) { return stateTime + partial; }

    public final double worldGravity() { return WorldSense.gravity(level(), getX(), getZ()); }

    @Override
    public void tick() {
        super.tick();
        stateTime++;
        Vec3 now = position();
        moved = tickCount <= 1 ? Vec3.ZERO : new Vec3(now.x - lastX, now.y - lastY, now.z - lastZ);
        if (moved.lengthSqr() > 9) moved = Vec3.ZERO;
        lastX = now.x; lastY = now.y; lastZ = now.z;
        if (level().isClientSide) {
            float d = (float) moved.horizontalDistance();
            gaitO = gait;
            gait += d;
            pace.tick(d);
            climb.tick((float) moved.y);
            turn.tick(tickCount <= 1 ? 0 : Mth.wrapDegrees(yBodyRot - lastYaw));
            lastYaw = yBodyRot;
            animate();
        }
    }

    /** Um tick de animacao no cliente. */
    protected void animate() {}

    public final float gait(float partial) { return Mth.lerp(partial, gaitO, gait); }

    // ---------------------------------------------------------------- ajuda para a inteligencia

    /** Gira o corpo inteiro para um ponto, no maximo max graus por tick. */
    protected void face(double x, double z, float max) {
        faceYaw((float) (Mth.atan2(z - getZ(), x - getX()) * Mth.RAD_TO_DEG) - 90, max);
    }

    protected void faceYaw(float yaw, float max) {
        setYRot(Mth.approachDegrees(getYRot(), yaw, max));
        yBodyRot = yHeadRot = getYRot();
    }

    /** Anda em linha reta para um ponto, virando no maximo turn graus por tick. Falso quando ja chegou ou travou na parede. */
    protected boolean go(Vec3 to, double speed, float turn) {
        double dx = to.x - getX(), dz = to.z - getZ(), d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.5 || horizontalCollision && onGround() && random.nextInt(12) == 0) return false;
        face(to.x, to.z, turn);
        Vec3 f = Vec3.directionFromRotation(0, getYRot()), v = getDeltaMovement();
        double toward = (f.x * dx + f.z * dz) / d;
        if (onGround()) setDeltaMovement(f.x * speed * Math.max(0.15, toward), v.y, f.z * speed * Math.max(0.15, toward));
        return true;
    }

    /** Um lugar firme e livre em volta de c, ou nulo. */
    @Nullable
    protected Vec3 spotNear(Vec3 c, double radius, int up, int down) {
        for (int i = 0; i < 4; i++) {
            double x = c.x + (random.nextDouble() * 2 - 1) * radius, z = c.z + (random.nextDouble() * 2 - 1) * radius, y = WorldSense.ground(level(), x, c.y, z, up, down);
            if (!Double.isNaN(y)) return new Vec3(x, y, z);
        }
        return null;
    }

    /** Teto mais baixo sobre a area do corpo. Se from cair dentro de pedra, desce ate achar espaco. */
    protected final double roof(double x, double z, double from, int up) {
        double low = Double.NaN;
        double r = getBbWidth() / 2 - 0.05;
        for (int i = 0; i < 5; i++) {
            double px = x + (i == 0 ? 0 : (i & 1) == 0 ? r : -r), pz = z + (i == 0 ? 0 : i < 3 ? r : -r), y = from;
            for (int k = 0; k < 3 && solid(px, y, pz); k++) y -= 1;
            double c = WorldSense.ceiling(level(), px, y, pz, up);
            if (Double.isNaN(c)) return Double.NaN;
            if (Double.isNaN(low) || c < low) low = c;
        }
        return low;
    }

    protected final boolean solid(double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y, z);
        return level().getBlockState(p).isCollisionShapeFullBlock(level(), p);
    }

    @Nullable
    protected Player nearestPrey(double range) {
        Player best = null;
        double bd = range * range;
        for (Player p : level().players()) {
            double d = p.distanceToSqr(this);
            if (d < bd && Steps.prey(p)) { bd = d; best = p; }
        }
        return best;
    }

    protected void sound(String name, float volume, float pitch) {
        playSound(voice(name), volume, pitch * (0.92F + random.nextFloat() * 0.16F));
    }

    /** De qual bicho sao os sons deste. */
    protected String voiceOf() { return EntityType.getKey(getType()).getPath(); }

    private SoundEvent voice(String name) {
        return ModCreatures.sound(voiceOf() + "." + name);
    }

    @Override protected SoundEvent getAmbientSound() { return voice("ambient"); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return voice("hurt"); }
    @Override protected SoundEvent getDeathSound() { return voice("death"); }

    /** Bloco em que pisa, para a cor da poeira. */
    public BlockState footing() { return level().getBlockState(BlockPos.containing(getX(), getY() - 0.3, getZ())); }

    /** Poeira do chao, vista por todos. */
    protected void dust(int count, double spread, double speed) {
        BlockState s = footing();
        if (level() instanceof ServerLevel l && s.getRenderShape() != RenderShape.INVISIBLE)
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), getX(), getY() + 0.1, getZ(), count, spread, 0.05, spread, speed);
    }

    protected double attackDamage() { return getAttributeValue(Attributes.ATTACK_DAMAGE); }

    /** Estado que faz sentido guardar; os de passagem voltam ao repouso. */
    protected int stateToSave() { return 0; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("State", (byte) stateToSave());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setState(tag.getByte("State"));
    }
}
