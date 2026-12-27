package dev.spacecraft.alien.entity;

import dev.spacecraft.creature.Steps;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Construtores do mar escuro. Andam no fundo com o peso do traje; em terra levam a agua junto. Salvam quem esta se afogando. */
public class Bolm extends Folk {
    private int cool;
    @Nullable private Player drowning;

    public Bolm(EntityType<? extends Alien> type, Level level) { super(type, level); setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0); }

    @Override
    protected void customServerAiStep() {
        clocks();
        if (cool > 0) cool--;
        LivingEntity foe = getTarget();
        if (state() == STRIKE) { blow(foe, 14, 28, 3, 0.9, 0.5); return; }
        if (state() == CALL) { work(); return; }
        if (foe != null) {
            if (!foe.isAlive() || distanceTo(foe) > 24 || foe instanceof Player p && !Steps.prey(p)) setTarget(null);
            else if (is("engineer")) { if (distanceTo(foe) < 3.8 && cool <= 0) { cool = 30; getNavigation().stop(); setState(STRIKE); sound("strike", 1.3F, 1); } else if (tickCount % 8 == 0) getNavigation().moveTo(foe, 1.3); return; }
            else { fleeFrom(foe, 1.6); return; }
        }
        if (!is("fry") && cool <= 0 && tickCount % 10 == 0) {   // alguem sem ar por perto?
            drowning = null;
            for (Player p : level().players()) if (p.isAlive() && !p.isSpectator() && !angryAt(p) && distanceTo(p) < 18 && p.getAirSupply() < p.getMaxAirSupply() / 2 && p.isUnderWater()) drowning = p;
            if (drowning != null) { if (distanceTo(drowning) > 4) { getNavigation().moveTo(drowning, 1.7); return; } getNavigation().stop(); setState(CALL); return; }
        }
        if (attend(6, 46)) return;
        if (is("fry")) {
            Player p = level().getNearestPlayer(this, 14);
            if (p != null && !p.isSpectator() && !angryAt(p) && distanceTo(p) > 3.5 && getNavigation().isDone()) { getNavigation().moveTo(p, 1.1); return; }
            if (onGround() && random.nextInt(50) == 0) { setDeltaMovement(getDeltaMovement().add(random.nextGaussian() * 0.12, 0.3, random.nextGaussian() * 0.12)); sound("boing", 0.7F, 1.2F); }
        }
        if ((is("glassmaker") || is("engineer")) && cool <= 0 && getNavigation().isDone() && random.nextInt(240) == 0) { setState(CALL); return; }
        if (getNavigation().isDone() && random.nextInt(100) == 0) wander(10, 0.7);
    }

    /** O oficio de cada um; com alguem se afogando, o oficio e dar ar. */
    private void work() {
        if (drowning != null) {
            face(drowning.getX(), drowning.getZ(), 15);
            if (stateTime % 4 == 0) { Vec3 v = drowning.getEyePosition(); ((net.minecraft.server.level.ServerLevel) level()).sendParticles(ParticleTypes.BUBBLE, v.x, v.y, v.z, 12, 0.3, 0.3, 0.3, 0.05); }
            if (stateTime == 16) { drowning.setAirSupply(drowning.getMaxAirSupply()); drowning.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200)); drowning.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200)); sound("air", 1.5F, 1); }
        } else if (is("glassmaker") && stateTime == 40) { particles(ParticleTypes.ELECTRIC_SPARK, 6, 1); sound("glass", 1, 1); }
        else if (is("engineer") && (stateTime == 24 || stateTime == 44)) sound("crane", 1, 1);
        if (stateTime > (drowning != null ? 34 : 64)) { setState(IDLE); cool = drowning != null ? 100 : 300; drowning = null; }
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (is("fry") && hand == InteractionHand.MAIN_HAND && !angryAt(p)) {   // empurra a bolha: ele adora
            if (level().isClientSide) return InteractionResult.SUCCESS;
            Vec3 v = position().subtract(p.position()).multiply(1, 0, 1).normalize();
            setDeltaMovement(v.x * 0.7, 0.35 * net.minecraft.util.Mth.clamp(worldGravity(), 0.4, 1), v.z * 0.7);
            particles(ParticleTypes.HEART, 2, 0.8);
            sound("giggle", 1, 1.3F);
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(p, hand);
    }

    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public void travel(Vec3 in) {   // pesados: andam no fundo em vez de boiar
        if (isInWater() && !is("fry")) { setDeltaMovement(getDeltaMovement().add(0, -0.025, 0)); super.travel(in.scale(2.2)); } else super.travel(in);
    }
}
