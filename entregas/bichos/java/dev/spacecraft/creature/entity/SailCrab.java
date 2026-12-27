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

/** Caranguejo-Vela: o vento de Marte o empurra duna afora. Antes da tempestade, o bando inteiro para e se enterra: e o seu aviso. */
public class SailCrab extends SpaceCreature {
    public static final int RUN = 0, HIDE = 1;

    /** fill: vela cheia. sink: enterrado. trim: vela girada contra o corpo, em radianos. */
    public final Ease fill = new Ease(0.08F, 0.45F), sink = new Ease(0.06F, 1), trim = new Ease(0.1F, 0.7F);
    private int rest;

    public SailCrab(EntityType<? extends SailCrab> type, Level level) { super(type, level); xpReward = 1; }

    public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 9).add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.STEP_HEIGHT, 1.1); }

    @Override
    protected void customServerAiStep() {
        if (tickCount % 20 == getId() % 20) {
            boolean storm = Omens.coming(level(), Omens.Kind.STORM, position());
            if (storm && state() == RUN && random.nextInt(4) == 0) { setState(HIDE); sound("bury", 0.6F, 1); }
            else if (!storm && state() == HIDE && stateTime > 200 && nearestPrey(4) == null && random.nextInt(5) == 0) { setState(RUN); dust(10, 0.3, 0.1); }
        }
        if (state() == HIDE) { if (stateTime < 40 && stateTime % 3 == 0) dust(4, 0.3, 0.06); return; }
        if (!onGround()) return;
        if (nearestPrey(1.6) != null && random.nextInt(6) == 0) { setState(HIDE); sound("bury", 0.6F, 1); return; }
        // para um instante entre as rajadas, para comer na areia
        float gust = Wind.gust(level(), getX(), getZ(), 0);
        if (rest > 0) { rest--; if (gust < 0.4F) return; rest = 0; }
        else if (gust < 0.05F && random.nextInt(120) == 0) { rest = 60 + random.nextInt(80); return; }
        Vec3 w = Wind.direction(level());
        double sway = Math.sin(tickCount * 0.03 + getId()) * 0.35, sp = 0.05 + 0.2 * gust;
        Vec3 d = new Vec3(w.x - w.z * sway, 0, w.z + w.x * sway).normalize();
        if (horizontalCollision) { d = new Vec3(-w.z, 0, w.x).scale((tickCount / 80 + getId()) % 2 == 0 ? 1 : -1); sp = 0.08; }
        // anda de lado: o corpo aponta atravessado ao vento
        faceYaw((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90 + (getId() % 2 == 0 ? 62 : -62), 8);
        setDeltaMovement(d.x * sp, gust > 0.75F && random.nextInt(12) == 0 ? 0.16 : getDeltaMovement().y, d.z * sp);
        if (gust > 0.4F && tickCount % 4 == 0) dust(1, 0.15, 0.03);
    }

    @Override public boolean hurt(DamageSource s, float a) { if (state() == HIDE) a *= 0.4F; boolean h = super.hurt(s, a); if (h && !level().isClientSide && isAlive()) setState(HIDE); return h; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean isPushable() { return state() == RUN; }

    @Override
    protected void animate() {
        float gust = state() == RUN ? Wind.gust(level(), getX(), getZ(), 0) : 0;
        fill.tick(0.25F + gust);
        sink.tick(state() == HIDE ? 1 : 0);
        Vec3 w = Wind.direction(level());
        float yaw = (float) (Mth.atan2(w.z, w.x) * Mth.RAD_TO_DEG) - 90;
        trim.tick(Mth.wrapDegrees(yaw - yBodyRot) * Mth.DEG_TO_RAD);
    }
}
