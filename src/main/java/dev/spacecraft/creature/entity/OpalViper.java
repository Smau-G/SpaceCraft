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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.monster.Enemy;

/** Vibora-Opala: enrolada parece veio de opala. As cores correm da cauda a cabeca antes do bote, e o veneno embaca o visor. Bater o pe a espanta. */
public class OpalViper extends SpaceCreature implements Enemy {
    public static final int COIL = 0, SLITHER = 1, WARN = 2, STRIKE = 3, FLEE = 4;
    public static final int WARN_TICKS = 24, STRIKE_TICKS = 12;

    /** coil: enrolada. rear: cabeca erguida. lash: bote. colours: brilho correndo pelo corpo. */
    public final Ease coil = new Ease(0.12F, 0.9F), rear = new Ease(0.15F, 0.7F), lash = new Ease(0.4F, 0.5F), colours = new Ease(0.1F, 1);
    public final Trail body = new Trail(9, 0.3125F);
    @Nullable private Vec3 to;
    private int calm, scare;
    private boolean bit;

    public OpalViper(EntityType<? extends OpalViper> type, Level level) { super(type, level); xpReward = 5; }

    public static AttributeSupplier.Builder attributes() { return net.minecraft.world.entity.monster.Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.STEP_HEIGHT, 1.1); }

    @Override
    protected void customServerAiStep() {
        Player p = nearestPrey(state() == COIL ? 5 : 12);
        if (p != null && scare == 0 && !p.isShiftKeyDown() && distanceTo(p) < 5.5 && Steps.of(p).stomp > 0 && state() != STRIKE) { scare = 160; setState(FLEE); to = null; }
        if (scare > 0) scare--;
        switch (state()) {
            case COIL -> { if (p != null && hasLineOfSight(p)) setState(WARN); else if (random.nextInt(900) == 0) { to = spotNear(position(), 8, 3, 3); setState(SLITHER); } }
            case WARN -> {
                if (p == null) { setState(COIL); return; }
                face(p.getX(), p.getZ(), 14);
                if (stateTime == 2) sound("warn", 1, 1);
                if (stateTime >= WARN_TICKS) { if (distanceTo(p) < 3.6) strike(p); else { to = null; setState(SLITHER); } }
            }
            case STRIKE -> {
                if (p != null && !bit && stateTime >= 3 && getBoundingBox().inflate(1.1, 0.8, 1.1).intersects(p.getBoundingBox())) {
                    bit = true;
                    if (p.hurt(damageSources().mobAttack(this), (float) attackDamage() * 0.35F)) p.addEffect(new MobEffectInstance(ModCreatures.FOGGED_VISOR, 300), this);
                    sound("spit", 1, 1);
                }
                if (stateTime >= STRIKE_TICKS + 10) setState(SLITHER);
            }
            case FLEE -> {
                if (scare == 0) { setState(COIL); return; }
                if (to == null) to = p == null ? spotNear(position(), 8, 3, 3) : spotNear(position().add(position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(8)), 3, 4, 5);
                if (to != null && !go(to, 0.24, 14)) to = null;
            }
            default -> {
                if (p != null) {
                    calm = 0;
                    if (distanceTo(p) < 3 && onGround()) { setState(WARN); stateTime = WARN_TICKS - 14; return; }
                    // chega em curva, nunca em linha reta
                    Vec3 d = p.position().subtract(position()), side = new Vec3(-d.z, 0, d.x).scale(0.45 * Math.sin(tickCount * 0.06));
                    go(p.position().add(side), 0.17, 9);
                } else if (to != null) { if (!go(to, 0.08, 8)) to = null; }
                else if (++calm > 60) { calm = 0; setState(COIL); }
            }
        }
    }

    private void strike(Player p) {
        bit = false;
        Vec3 d = p.position().subtract(position()).multiply(1, 0, 1);
        double n = Math.max(0.01, d.length());
        setDeltaMovement(d.x / n * Math.min(0.75, n * 0.24), 0.1, d.z / n * Math.min(0.75, n * 0.24));
        hasImpulse = true;
        setState(STRIKE);
    }

    @Override public boolean hurt(DamageSource s, float a) { boolean h = super.hurt(s, a); if (h && !level().isClientSide && state() == COIL) setState(SLITHER); return h; }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    protected void animate() {
        coil.tick(state() == COIL || state() == WARN ? 1 : state() == STRIKE ? 0.35F : 0);
        if (tickCount <= 2 && state() == COIL) coil.set(1);
        rear.tick(state() == WARN ? 1 : state() == STRIKE ? 0.4F : state() == SLITHER ? 0.2F : -0.3F);
        if (state() == STRIKE && stateTime == 1) lash.kick(0.9F);
        lash.tick(0);
        colours.tick(state() == WARN || state() == STRIKE ? 1 : 0.15F);
        body.tick(yBodyRot, moved.horizontalDistance());
    }
}
