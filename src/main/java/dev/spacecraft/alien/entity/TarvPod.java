package dev.spacecraft.alien.entity;

import dev.spacecraft.alien.ModAliens;
import dev.spacecraft.alien.invasion.Invasions;
import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Capsula em botao: cai acesa, crava no chao, abre as petalas e solta a tropa. */
public class TarvPod extends Entity {
    public static final int FALLING = 0, LANDED = 1, LIFTING = 2;
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(TarvPod.class, EntityDataSerializers.BYTE);

    public final Ease petals = new Ease(0.10F, 0.45F), shake = new Ease(0.3F, 0.18F);
    public int since;
    private String[] troop = {};
    @Nullable private UUID invasion;
    private BlockPos goal = BlockPos.ZERO;

    public TarvPod(EntityType<? extends TarvPod> type, Level level) { super(type, level); }

    public void load(@Nullable UUID invasion, BlockPos goal, String... troop) { this.invasion = invasion; this.goal = goal; this.troop = troop.clone(); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(STATE, (byte) 0); }
    public int state() { return entityData.get(STATE); }
    private void set(int s) { entityData.set(STATE, (byte) s); since = 0; }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> k) {
        super.onSyncedDataUpdated(k);
        if (STATE.equals(k) && level().isClientSide) { since = 0; if (state() == LANDED) shake.kick(0.5F); }
    }

    @Override public void tick() {
        super.tick();
        since++;
        switch (state()) {
            case FALLING -> {
                // cai a 1,6 bloco por tick e freia no fim, igual em qualquer gravidade
                double h = height();
                setDeltaMovement(0, h < 14 ? -0.55 - h * 0.075 : -1.6, 0);
                move(MoverType.SELF, getDeltaMovement());
                if (level().isClientSide) for (int i = 0; i < 3; i++) level().addParticle(i == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, getX() + random.nextGaussian() * 0.6, getY() + 3.2 + random.nextDouble() * 2, getZ() + random.nextGaussian() * 0.6, 0, 0.15, 0);
                else if (onGround() || since > 400) crash();
            }
            case LANDED -> {
                if (!level().isClientSide) {
                    if (since == 16) sound("open", 2);
                    if (since == 30) release();
                    if (since > 20 * 25) { set(LIFTING); sound("lift", 2); }
                }
            }
            default -> {
                setDeltaMovement(0, Math.min(1.8, since * 0.03), 0);
                move(MoverType.SELF, getDeltaMovement());
                if (level().isClientSide) level().addParticle(ParticleTypes.FLAME, getX() + random.nextGaussian() * 0.3, getY(), getZ() + random.nextGaussian() * 0.3, 0, -0.3, 0);
                else if (since > 120) discard();
            }
        }
        if (level().isClientSide) { petals.tick(state() == LANDED && since > 14 ? 1 : 0); shake.tick(0); }
    }

    private double height() {
        BlockPos.MutableBlockPos p = blockPosition().mutable();
        for (int i = 0; i < 16; i++, p.move(0, -1, 0)) if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty()) return getY() - p.getY() - 1;
        return 16;
    }

    private void crash() {
        set(LANDED);
        setDeltaMovement(Vec3.ZERO);
        ServerLevel l = (ServerLevel) level();
        BlockState s = l.getBlockState(BlockPos.containing(getX(), getY() - 0.4, getZ()));
        if (!s.isAir()) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), getX(), getY() + 0.2, getZ(), 120, 2.2, 0.3, 2.2, 0.3);
        l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.3, getZ(), 30, 1.6, 0.2, 1.6, 0.02);
        l.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1, getZ(), 2, 0.6, 0.3, 0.6, 0);
        sound("land", 4);
        for (Entity e : l.getEntities(this, getBoundingBox().inflate(2.5, 1, 2.5), e -> e instanceof net.minecraft.world.entity.LivingEntity && !(e instanceof Tarv))) {
            e.hurt(damageSources().fallingBlock(this), 8);
            Vec3 d = e.position().subtract(position()).normalize();
            e.push(d.x * 0.9, 0.4, d.z * 0.9);
            e.hurtMarked = true;
        }
    }

    private void release() {
        ServerLevel l = (ServerLevel) level();
        List<Alien> out = new ArrayList<>();
        for (int i = 0; i < troop.length; i++) {
            Alien a = ModAliens.type(troop[i]).create(l);
            if (a == null) continue;
            double an = Math.PI * 2 * i / troop.length + getId();
            float yaw = (float) Math.toDegrees(an) - 90;
            a.moveTo(getX() + Math.cos(an) * 0.6, getY() + 0.4, getZ() + Math.sin(an) * 0.6, yaw, 0);
            a.yBodyRot = a.yHeadRot = yaw;
            a.finalizeSpawn(l, l.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null);
            if (a instanceof Tarv t && invasion != null) t.march(invasion, goal);
            a.setDeltaMovement(Math.cos(an) * 0.45, 0.35, Math.sin(an) * 0.45);
            l.addFreshEntity(a);
            out.add(a);
        }
        if (invasion != null) Invasions.landed(this, invasion, out);
        troop = new String[0];
    }

    private void sound(String n, float v) { level().playSound(null, blockPosition(), ModCreatures.sound("tarv_pod." + n), net.minecraft.sounds.SoundSource.HOSTILE, v, 0.95F + random.nextFloat() * 0.1F); }

    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 256 * 256; }
    @Override public boolean isPickable() { return true; }
    @Override public boolean canBeCollidedWith() { return state() == LANDED; }

    @Override protected void addAdditionalSaveData(CompoundTag t) {
        t.putByte("State", (byte) state()); t.putInt("Since", since); t.putString("Troop", String.join(",", troop)); t.putLong("Goal", goal.asLong());
        if (invasion != null) t.putUUID("Invasion", invasion);
    }
    @Override protected void readAdditionalSaveData(CompoundTag t) {
        set(t.getByte("State")); since = t.getInt("Since"); goal = BlockPos.of(t.getLong("Goal"));
        troop = t.getString("Troop").isEmpty() ? new String[0] : t.getString("Troop").split(",");
        invasion = t.hasUUID("Invasion") ? t.getUUID("Invasion") : null;
    }
}
