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

/** Camarao-Geada: corpo de gelo seco. Anda aos trancos soltando fumaca e, longe da calota, some em vapor num minuto. */
public class FrostShrimp extends SpaceCreature {
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> LEFT = net.minecraft.network.syncher.SynchedEntityData.defineId(FrostShrimp.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    public static final int LIFE = 1200;

    /** flick: cauda estalando a cada tranco. size: encolhe ao evaporar. */
    public final Ease flick = new Ease(0.35F, 0.45F), size = new Ease(0.1F, 1);
    private int beat = getId() % 14, warm;
    private float heading;

    public FrostShrimp(EntityType<? extends FrostShrimp> type, Level level) { super(type, level); xpReward = 0; size.set(1); }

    public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.STEP_HEIGHT, 1.1); }

    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(LEFT, LIFE); }

    @Override
    protected void customServerAiStep() {
        if (tickCount % 20 == getId() % 20) {
            boolean cold = WorldSense.inBiome(level(), blockPosition(), "mars_polar") && level().getBiome(blockPosition()).unwrapKey().isPresent() || footing().is(ModCreatures.COLD_BLOCKS);
            int left = entityData.get(LEFT);
            if (cold) left = Math.min(LIFE, left + 40); else left -= 20;
            entityData.set(LEFT, left);
            if (left <= 0) { if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 14, 0.2, 0.1, 0.2, 0.03); sound("pop", 0.6F, 1); discard(); return; }
        }
        if (++beat < 14 || !onGround()) return;
        beat = random.nextInt(8);
        Player p = nearestPrey(4);
        Vec3 mid = Vec3.ZERO;
        int n = 0;
        for (FrostShrimp o : level().getEntitiesOfClass(FrostShrimp.class, getBoundingBox().inflate(7))) { mid = mid.add(o.position()); n++; }
        mid = mid.scale(1.0 / Math.max(1, n)).subtract(position());
        if (p != null) { Vec3 d = position().subtract(p.position()); heading = (float) Mth.atan2(d.z, d.x) + random.nextFloat() - 0.5F; beat = 9; }
        else heading += (random.nextFloat() - 0.5F) * 1.4F + (mid.horizontalDistance() > 2.5 ? Mth.clamp(Mth.wrapDegrees((float) Math.toDegrees(Mth.atan2(mid.z, mid.x) - heading)) * 0.01F, -0.9F, 0.9F) : 0);
        faceYaw((float) Math.toDegrees(heading) - 90, 180);
        double sp = p != null ? 0.34 : 0.2;
        setDeltaMovement(Math.cos(heading) * sp, 0.06, Math.sin(heading) * sp);
        hasImpulse = true;
        level().broadcastEntityEvent(this, (byte) 72);
    }

    @Override public void handleEntityEvent(byte id) { if (id == 72) flick.kick(0.7F); else super.handleEntityEvent(id); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    protected void animate() {
        flick.tick(0);
        size.tick(0.35F + 0.65F * entityData.get(LEFT) / LIFE);
        // a fumaca do gelo seco desenha o caminho: pesada, fica rente ao chao
        if (random.nextInt(moved.horizontalDistance() > 0.05 ? 2 : 9) == 0) level().addParticle(ParticleTypes.WHITE_SMOKE, getRandomX(0.4), getY() + 0.15, getRandomZ(0.4), 0, -0.01, 0);
    }
}
