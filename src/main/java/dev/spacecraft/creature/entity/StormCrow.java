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
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.event.EventHooks;

/** Corvo da Tempestade: so existe dentro da tempestade. Paira contra o vento, mergulha de lado e arranca luzes soltas. Lampada forte o afasta. */
public class StormCrow extends SpaceCreature implements Enemy {
    public static final int HOVER = 0, DIVE = 1, STEAL = 2, LEAVE = 3;

    /** tuck: asas fechadas no mergulho. roll: de lado. pitch: bico para baixo. caw: bico aberto. */
    public final Ease tuck = new Ease(0.15F, 0.8F), roll = new Ease(0.12F, 0.7F), pitch = new Ease(0.12F, 0.9F), caw = new Ease(0.3F, 0.5F);
    @Nullable private Vec3 ward;
    @Nullable private BlockPos loot;
    private int next = 60 + getId() % 60, alone;
    private boolean hit;

    public StormCrow(EntityType<? extends StormCrow> type, Level level) { super(type, level); setNoGravity(true); xpReward = 5; }

    public static AttributeSupplier.Builder attributes() { return net.minecraft.world.entity.monster.Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.ATTACK_DAMAGE, 4); }

    @Override
    protected void customServerAiStep() {
        Player p = nearestPrey(40);
        if (tickCount % 20 == getId() % 20) {
            ward = BlockPos.findClosestMatch(blockPosition(), 9, 9, b -> level().getBlockState(b).is(ModCreatures.CROW_WARDS)).map(Vec3::atCenterOf).orElse(null);
            alone = Omens.now(level(), Omens.Kind.STORM, position()) ? 0 : alone + 1;
            if (alone > 3 && state() != LEAVE) setState(LEAVE);
        }
        next--;
        switch (state()) {
            case LEAVE -> { steer(position().add(Wind.direction(level()).scale(20)).add(0, 14, 0), 0.45, 0.05); if (stateTime > 200) discard(); }
            case DIVE -> {
                if (p == null || ward != null || stateTime > 60 || horizontalCollision) { next = 60 + random.nextInt(60); setState(HOVER); return; }
                steer(p.getEyePosition().subtract(0, 0.4, 0), 0.62, 0.16);
                if (!hit && getBoundingBox().inflate(0.4).intersects(p.getBoundingBox())) {
                    hit = true;
                    p.hurt(damageSources().mobAttack(this), (float) attackDamage());
                    next = 80 + random.nextInt(80);
                    setState(HOVER);
                }
            }
            case STEAL -> {
                if (loot == null || !level().getBlockState(loot).is(ModCreatures.CROW_LOOT) || stateTime > 160 || ward != null) { loot = null; next = 60; setState(HOVER); return; }
                Vec3 c = Vec3.atCenterOf(loot);
                steer(c, 0.4, 0.12);
                if (position().distanceTo(c) < 1.3) { level().destroyBlock(loot, true, this); sound("zap", 1, 1); loot = null; next = 100; setState(HOVER); }
            }
            default -> {
                // parado no ar, de frente para o vento, em alturas diferentes
                Vec3 w = Wind.direction(level()), base = p != null ? p.position() : position();
                double a = getId() * 2.4 + tickCount * 0.004;
                Vec3 at = new Vec3(base.x + Math.cos(a) * 8, base.y + 6 + getId() % 4 + Math.sin(tickCount * 0.07 + getId()) * 0.8, base.z + Math.sin(a) * 8);
                if (ward != null) at = position().add(position().subtract(ward).normalize().scale(8));
                Vec3 d = at.subtract(position());
                setDeltaMovement(getDeltaMovement().lerp(d.normalize().scale(Math.min(0.35, d.length() * 0.06)), 0.12));
                faceYaw((float) (Mth.atan2(-w.z, -w.x) * Mth.RAD_TO_DEG) - 90, 6);
                if (next > 0 || ward != null) return;
                if (random.nextInt(3) == 0 && EventHooks.canEntityGrief(level(), this)) loot = BlockPos.findClosestMatch(blockPosition(), 12, 10, b -> level().getBlockState(b).is(ModCreatures.CROW_LOOT)).orElse(null);
                if (loot != null) setState(STEAL);
                else if (p != null && hasLineOfSight(p)) { hit = false; sound("zap", 1.2F, 1); level().broadcastEntityEvent(this, (byte) 74); setState(DIVE); }
                else next = 30;
            }
        }
    }

    private void steer(Vec3 to, double speed, double grip) {
        setDeltaMovement(getDeltaMovement().lerp(to.subtract(position()).normalize().scale(speed), grip));
        Vec3 v = getDeltaMovement();
        faceYaw((float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90, 18);
    }

    @Override public void handleEntityEvent(byte id) { if (id == 74) caw.kick(0.6F); else super.handleEntityEvent(id); }
    @Override public void travel(Vec3 in) { if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement()); calculateEntityAnimation(true); }
    @Override public void die(DamageSource s) { setNoGravity(false); super.die(s); }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    protected void animate() {
        boolean fast = state() == DIVE || state() == STEAL;
        tuck.tick(fast && moved.y < -0.05 ? 1 : 0);
        roll.tick(state() == DIVE ? (getId() % 2 == 0 ? 1.1F : -1.1F) : Mth.clamp(-turn.value() * 0.06F, -0.5F, 0.5F));
        pitch.tick((float) Mth.clamp(-moved.y * 1.8, -0.7, 1.1));
        caw.tick(0);
    }
}
