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

/** Peixe de Lembranca: ao entardecer nada no ar, na altura em que o lago ja teve agua, em volta das opalas. Desmancha com barulho. */
public class LakeGhost extends SpaceCreature {
    public static final int SWIM = 0, FADE = 1;
    public static final int FADE_TICKS = 24;

    /** seen: quanto dele existe. bank: inclinacao na curva. */
    public final Ease seen = new Ease(0.06F, 1), bank = new Ease(0.08F, 1);
    @Nullable private Vec3 home;
    private double heading = Double.NaN;

    public LakeGhost(EntityType<? extends LakeGhost> type, Level level) { super(type, level); setNoGravity(true); noPhysics = false; }

    public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10); }

    @Override
    protected void customServerAiStep() {
        if (state() == FADE) { setDeltaMovement(getDeltaMovement().scale(0.9)); if (stateTime >= FADE_TICKS) discard(); return; }
        if (home == null) { home = position(); heading = random.nextDouble() * Math.PI * 2; }
        if (tickCount % 5 == 0) {
            for (Player p : level().players()) if (Steps.prey(p) && Steps.of(p).noise > 9 && distanceTo(p) < Steps.of(p).noise) { fade(); return; }
            if (tickCount > 200 && Math.abs(WorldSense.sun(level(), getX(), getZ())) > 0.45 && random.nextInt(60) == 0) { fade(); return; }
        }
        // nado de carpa: volta larga em torno do lago, desviando dos outros
        Vec3 out = position().subtract(home).multiply(1, 0, 1);
        double want = out.length() < 1 ? heading : Math.atan2(out.z, out.x) + (out.length() > 9 ? 2.2 : 1.45) * (getId() % 5 == 0 ? -1 : 1);
        for (LakeGhost o : level().getEntitiesOfClass(LakeGhost.class, getBoundingBox().inflate(1.6), o -> o != this)) { Vec3 d = position().subtract(o.position()); want = Math.atan2(d.z, d.x); }
        if (horizontalCollision) want = Math.atan2(-out.z, -out.x);
        heading += Mth.clamp(Mth.wrapDegrees((float) Math.toDegrees(want - heading)) * Mth.DEG_TO_RAD * 0.05F, -0.05F, 0.05F);
        double y = home.y + 1.2 + getId() % 4 * 0.5 + Math.sin(tickCount * 0.02 + getId()) * 0.25, sp = 0.055 + 0.03 * Math.max(0, Math.sin(tickCount * 0.09 + getId()));
        setDeltaMovement(Math.cos(heading) * sp, Mth.clamp(y - getY(), -0.05, 0.05), Math.sin(heading) * sp);
        faceYaw((float) Math.toDegrees(heading) - 90, 8);
    }

    private void fade() { setState(FADE); sound("vanish", 0.7F, 1); }

    @Override public boolean hurt(DamageSource s, float a) { if (!level().isClientSide && state() == SWIM && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) { fade(); return false; } return super.hurt(s, a); }
    @Override public void travel(Vec3 in) { if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement()); calculateEntityAnimation(true); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }

    @Override
    protected void animate() {
        seen.tick(state() == FADE ? 0 : 1);
        bank.tick(Mth.clamp(-turn.value() * 0.08F, -0.4F, 0.4F));
        int n = state() == FADE ? 4 : random.nextInt(6) == 0 ? 1 : 0;
        for (int i = 0; i < n; i++) {
            // o po sai de onde ele esta se desfazendo, da cauda para a cabeca
            Vec3 back = Vec3.directionFromRotation(0, yBodyRot).scale(state() == FADE ? -1.1 + 1.8 * stateTime / FADE_TICKS : -0.8);
            level().addParticle(ParticleTypes.END_ROD, getX() + back.x + random.nextGaussian() * 0.12, getY() + 0.35 + random.nextGaussian() * 0.15, getZ() + back.z + random.nextGaussian() * 0.12, random.nextGaussian() * 0.01, 0.01, random.nextGaussian() * 0.01);
        }
    }
}
