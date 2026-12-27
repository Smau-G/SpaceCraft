package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.WorldSense;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Prensado: rocha comprimida e lenta. O soco solta uma onda que corre pelo chao; quem pula na hora certa escapa. O frio o racha. */
public class PressureGolem extends SpaceCreature implements Enemy {
    public static final int WALK = 0, WINDUP = 1, SLAM = 2;
    public static final int WINDUP_TICKS = 16, SLAM_TICKS = 30, WAVE = 7;
    private static final EntityDataAccessor<Boolean> SOFT = SynchedEntityData.defineId(PressureGolem.class, EntityDataSerializers.BOOLEAN);

    /** arms: 1 erguidos, -1 no chao. crush: corpo achatado no impacto. crack: rachado pelo frio. */
    public final Ease arms = new Ease(0.20F, 0.75F), crush = new Ease(0.30F, 0.4F), crack = new Ease(0.12F, 0.7F), step = new Ease(0.25F, 0.5F);
    private final Set<Integer> struck = new HashSet<>();
    private int softTicks, cooldown, footfall;
    private float walked;

    public PressureGolem(EntityType<? extends PressureGolem> type, Level level) { super(type, level); xpReward = 15; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.ARMOR, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.20).add(Attributes.FOLLOW_RANGE, 18).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(SOFT, false); }

    public boolean isSoft() { return entityData.get(SOFT); }

    @Override
    protected void customServerAiStep() {
        if (cooldown > 0) cooldown--;
        if (tickCount % 10 == 0 && BlockPos.findClosestMatch(blockPosition(), 3, 2, p -> level().getBlockState(p).is(ModCreatures.COLD_BLOCKS)).isPresent()) chill(60);
        if (softTicks > 0 && --softTicks == 0) entityData.set(SOFT, false);
        Player p = nearestPrey(getAttributeValue(Attributes.FOLLOW_RANGE));
        switch (state()) {
            case WINDUP -> {
                getNavigation().stop();
                if (p != null && stateTime < WINDUP_TICKS - 6) face(p.getX(), p.getZ(), 6);
                if (stateTime >= WINDUP_TICKS) { setState(SLAM); struck.clear(); sound("slam", 1.6F, 1); dust(60, 0.9, 0.35); }
            }
            case SLAM -> {
                if (stateTime <= WAVE) wave(stateTime);
                if (stateTime >= SLAM_TICKS) { setState(WALK); cooldown = 24; }
            }
            default -> {
                if (p == null) {
                    if (random.nextInt(200) == 0) {
                        Vec3 to = position().add((random.nextDouble() - 0.5) * 14, 0, (random.nextDouble() - 0.5) * 14);
                        getNavigation().moveTo(to.x, to.y, to.z, 0.6);
                    }
                } else if (distanceTo(p) < 4 && cooldown == 0 && Math.abs(p.getY() - getY()) < 3) { setState(WINDUP); sound("charge", 1.2F, 1); }
                else if (distanceTo(p) > 2.6 && tickCount % 8 == 0) getNavigation().moveTo(p, isSoft() ? 0.5 : 1);
            }
        }
    }

    /** Frente da onda no raio r: bate uma vez em cada um que esteja com o pe no chao. */
    private void wave(int r) {
        ServerLevel l = (ServerLevel) level();
        int n = 8 + r * 5;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r, y = WorldSense.ground(l, x, getY(), z, 2, 3);
            if (Double.isNaN(y)) continue;
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(BlockPos.containing(x, y - 0.3, z))), x, y + 0.1, z, 3, 0.15, 0.05, 0.15, 0.25);
            if (i % 3 == 0) l.sendParticles(ParticleTypes.POOF, x, y + 0.1, z, 0, Math.cos(a), 0.2, Math.sin(a), 0.12);
        }
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WAVE, 2, WAVE), e -> e != this && !(e instanceof PressureGolem))) {
            double dx = e.getX() - getX(), dz = e.getZ() - getZ(), d = Math.sqrt(dx * dx + dz * dz);
            if (d > r + 0.6 || !struck.add(e.getId())) continue;
            double ground = WorldSense.ground(l, e.getX(), e.getY(), e.getZ(), 0, 4);
            // a onda corre rente ao chao: no ar ela passa por baixo, menos colado no punho
            if (d > 2 && !Double.isNaN(ground) && e.getY() - ground > 0.35) continue;
            float far = (float) Math.max(0, 1 - Math.max(0, d - 2) / WAVE);
            if (!e.hurt(damageSources().mobAttack(this), (float) attackDamage() * (d < 2.4 ? 1 : 0.4F * far + 0.1F) * (isSoft() ? 0.5F : 1))) continue;
            double push = (isSoft() ? 0.7 : 1.5) * (0.4 + 0.6 * far) / Math.max(0.1, d);
            e.setDeltaMovement(dx * push, 0.42, dz * push);
            e.hurtMarked = true;
        }
    }

    private void chill(int ticks) {
        if (!isSoft()) { entityData.set(SOFT, true); sound("crack", 1.2F, 1); dust(20, 0.6, 0.1); }
        softTicks = Math.max(softTicks, ticks);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (!level().isClientSide) {
            if (s.getDirectEntity() instanceof Snowball) { chill(160); return super.hurt(s, 1); }
            if (s.getEntity() instanceof LivingEntity e) { ItemStack w = e.getMainHandItem(); if (w.is(ModCreatures.COLD_ITEMS)) chill(160); }
        }
        return super.hurt(s, isSoft() ? amount * 2 : amount);
    }

    /** Rachado, a casca nao protege. */
    @Override public int getArmorValue() { return isSoft() ? 0 : super.getArmorValue(); }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override public boolean isPushable() { return false; }

    @Override
    protected void animate() {
        arms.tick(state() == WINDUP ? 1 : state() == SLAM && stateTime < 20 ? -1 : 0);
        if (state() == SLAM && stateTime == 1) crush.kick(0.75F);
        crush.tick(state() == WINDUP ? -0.35F : 0);
        crack.tick(isSoft() ? 1 : 0);
        walked += (float) moved.horizontalDistance();
        // cada passo pesa: o corpo afunda e o chao treme um pouco
        if ((int) (walked / 0.75F) != footfall) { footfall = (int) (walked / 0.75F); step.kick(0.35F); }
        step.tick(0);
        if (isSoft() && random.nextInt(4) == 0) level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.01, 0);
        else if (random.nextInt(20) == 0) level().addParticle(ParticleTypes.SMOKE, getRandomX(0.5), getY() + 1.4, getRandomZ(0.5), 0, 0.02, 0);
    }
}
