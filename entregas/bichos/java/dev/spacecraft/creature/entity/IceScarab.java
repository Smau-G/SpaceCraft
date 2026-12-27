package dev.spacecraft.creature.entity;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.Steps;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Escaravelho de Gelo: empurra de costas uma bola de gelo ate o ninho, onde o gelo da cratera e mais grosso. Roubar a bola irrita todos. */
public class IceScarab extends SpaceCreature {
    public static final int SEEK = 0, ROLL = 1, WARN = 2, ANGRY = 3;
    private static final EntityDataAccessor<Float> BALL = SynchedEntityData.defineId(IceScarab.class, EntityDataSerializers.FLOAT);
    public static final float BIG = 1.1F;

    /** push: apoiado na bola. shell: casco vibrando aberto. ball: tamanho desenhado, em blocos. */
    public final Ease push = new Ease(0.15F, 0.7F), shell = new Ease(0.3F, 0.5F), ball = new Ease(0.1F, 0.8F), lunge = new Ease(0.3F, 0.5F);
    @Nullable private BlockPos nest;
    @Nullable private Vec3 to;
    @Nullable private LivingEntity foe;
    private int anger, bite, rest;

    public IceScarab(EntityType<? extends IceScarab> type, Level level) { super(type, level); xpReward = 3; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.ARMOR, 4).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(BALL, 0F); }
    public float ballSize() { return entityData.get(BALL); }

    @Override
    protected void customServerAiStep() {
        if (nest == null) nest = findNest();
        if (bite > 0) bite--;
        if (anger > 0 && --anger == 0) foe = null;
        if (foe != null && (!foe.isAlive() || foe instanceof Player p && !Steps.prey(p) || distanceTo(foe) > 24)) { foe = null; anger = 0; }
        switch (state()) {
            case ANGRY -> {
                if (foe == null) { setState(SEEK); return; }
                go(foe.position(), 0.2, 18);
                if (distanceTo(foe) < 1.3 && bite == 0) {
                    bite = 22;
                    foe.hurt(damageSources().mobAttack(this), (float) attackDamage());
                    level().broadcastEntityEvent(this, (byte) 71);
                }
            }
            case WARN -> {
                Player p = nearestPrey(4);
                if (p == null) { setState(ballSize() > 0 ? ROLL : SEEK); return; }
                face(p.getX(), p.getZ(), 10);
                if (stateTime % 20 == 1) sound("warn", 0.7F, 1);
            }
            case ROLL -> {
                if (foe != null) { anger(foe); return; }
                if (ballSize() > 0.3F && nearestPrey(2.2) != null) { setState(WARN); return; }
                Vec3 home = Vec3.atBottomCenterOf(nest);
                if (position().subtract(home).horizontalDistance() < 1.6 || stateTime > 2400) {
                    entityData.set(BALL, 0F);
                    dust(12, 0.4, 0.08);
                    rest = 100;
                    to = null;
                    setState(SEEK);
                    return;
                }
                back(home, 0.055);
                if (tickCount % 10 == 0 && moved.horizontalDistance() > 0.02) entityData.set(BALL, Math.min(BIG, ballSize() + 0.015F));
                if (tickCount % 12 == 0) sound("push", 0.25F, 1);
            }
            default -> {
                if (foe != null) { anger(foe); return; }
                if (ballSize() > 0) { setState(ROLL); return; }
                if (rest-- > 0) return;
                // busca gelo longe do ninho; cada viagem deixa um rastro que aponta para la
                if (to == null) to = spotNear(Vec3.atBottomCenterOf(nest), 16, 5, 6);
                else if (!go(to, 0.09, 8)) {
                    if (to.distanceTo(position()) < 1.5) { entityData.set(BALL, 0.45F); setState(ROLL); }
                    to = null;
                    rest = 20;
                }
            }
        }
    }

    /** Anda de costas: o rosto fica virado para longe do destino. */
    private void back(Vec3 home, double speed) {
        double dx = home.x - getX(), dz = home.z - getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) + 90 + 14 * Mth.sin(tickCount * 0.03F + getId());
        // travou numa pedra: contorna
        if (horizontalCollision) yaw += (tickCount / 60 % 2 == 0 ? 70 : -70);
        faceYaw(yaw, 5);
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        if (onGround()) setDeltaMovement(-f.x * speed, getDeltaMovement().y, -f.z * speed);
    }

    /** O ponto com mais gelo por perto; sem gelo, o lugar onde nasceu. */
    private BlockPos findNest() {
        BlockPos best = blockPosition();
        int most = 0;
        for (int i = 0; i < 14; i++) {
            Vec3 s = spotNear(position(), 22, 6, 8);
            if (s == null) continue;
            BlockPos c = BlockPos.containing(s);
            int n = 0;
            for (BlockPos p : BlockPos.betweenClosed(c.offset(-2, -3, -2), c.offset(2, 0, 2))) if (level().getBlockState(p).is(ModCreatures.COLD_BLOCKS)) n++;
            if (n > most) { most = n; best = c; }
        }
        return best;
    }

    private void anger(LivingEntity e) {
        foe = e;
        anger = 300;
        setState(ANGRY);
    }

    private void angerAll(LivingEntity e) {
        for (IceScarab o : level().getEntitiesOfClass(IceScarab.class, getBoundingBox().inflate(16, 8, 16))) o.anger(e);
        sound("warn", 1, 0.8F);
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        float size = ballSize();
        if (size < 0.2F) return super.mobInteract(p, hand);
        if (!level().isClientSide) {
            var ice = BuiltInRegistries.ITEM.get(SpaceCraft.id("lunar_ice"));
            ItemStack s = new ItemStack(ice, 1 + (int) (size * 3));
            if (!p.addItem(s)) p.drop(s, false);
            entityData.set(BALL, 0F);
            if (Steps.prey(p)) angerAll(p);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide && s.getEntity() instanceof LivingEntity e && !(e instanceof IceScarab)) angerAll(e);
        return hit;
    }

    @Override public void handleEntityEvent(byte id) { if (id == 71) lunge.kick(0.5F); else super.handleEntityEvent(id); }
    @Override protected int stateToSave() { return ballSize() > 0 ? ROLL : SEEK; }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putFloat("Ball", ballSize()); if (nest != null) t.putLong("Nest", nest.asLong()); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); entityData.set(BALL, t.getFloat("Ball")); if (t.contains("Nest")) nest = BlockPos.of(t.getLong("Nest")); }

    @Override
    protected void animate() {
        push.tick(state() == ROLL && ballSize() > 0 ? 1 : 0);
        shell.tick(state() == WARN ? 1 : state() == ANGRY ? 0.6F : 0);
        ball.tick(ballSize());
        lunge.tick(0);
    }
}
