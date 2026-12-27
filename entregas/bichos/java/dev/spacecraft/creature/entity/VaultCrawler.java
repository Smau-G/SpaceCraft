package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.Trail;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/** Rasteja-Teto: lacraia de luz que passeia pelo teto dos tubos. Apaga e congela quando o Espreitador chega perto: e o seu aviso. */
public class VaultCrawler extends SpaceCreature {
    public static final int GROUND = 0, CRAWL = 1, DARK = 2, FALL = 3;
    public static final int PARTS = 14;

    /** flip: 1 no teto. lights: quantos gomos acesos, da cabeca para a cauda. */
    public final Ease flip = new Ease(0.2F, 0.8F), lights = new Ease(0.03F, 1), bite = new Ease(0.3F, 0.4F);
    public final Trail body = new Trail(PARTS, 0.1875F);
    private float wander;
    private int panic, rest;

    public VaultCrawler(EntityType<? extends VaultCrawler> type, Level level) { super(type, level); xpReward = 3; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.STEP_HEIGHT, 1.1);
    }

    public boolean onCeiling() { return state() == CRAWL || state() == DARK; }

    @Nullable @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType t, @Nullable SpawnGroupData g) {
        climb();
        return super.finalizeSpawn(l, d, t, g);
    }

    private boolean climb() {
        double c = roof(getX(), getZ(), getY() + 1, TubeStalker.REACH);
        if (Double.isNaN(c)) return false;
        setPos(getX(), c - getBbHeight(), getZ());
        setNoGravity(true);
        wander = getYRot();
        setState(CRAWL);
        return true;
    }

    @Override
    protected void customServerAiStep() {
        if (panic > 0) panic--;
        if (tickCount % 10 == 0 && onCeiling()) {
            boolean danger = !level().getEntitiesOfClass(TubeStalker.class, getBoundingBox().inflate(13, 8, 13)).isEmpty() && panic == 0;
            if (danger != (state() == DARK)) { setState(danger ? DARK : CRAWL); if (danger) sound("dim", 0.6F, 1); }
        }
        switch (state()) {
            case CRAWL -> crawl();
            case DARK -> setDeltaMovement(Vec3.ZERO);
            case FALL -> { if (onGround()) { dust(8, 0.5, 0.05); setState(GROUND); } }
            default -> {
                // no chao procura parede ou volta: em gravidade baixa um pulo basta
                setNoGravity(false);
                if (rest-- > 0) return;
                double c = roof(getX(), getZ(), getY() + 0.8, TubeStalker.REACH);
                if (onGround() && !Double.isNaN(c) && stateTime > 40) {
                    setDiscardFriction(true);
                    setDeltaMovement(0, Math.min(3, Math.sqrt(2 * getGravity() * Math.max(0.2, c - getBbHeight() - getY())) * 1.15 + 0.12), 0);
                    hasImpulse = true;
                    rest = 200;
                } else if (random.nextInt(50) == 0) wander = random.nextFloat() * 360;
                else if (onGround()) { faceYaw(wander, 6); Vec3 f = Vec3.directionFromRotation(0, getYRot()); setDeltaMovement(f.x * 0.06, getDeltaMovement().y, f.z * 0.06); }
            }
        }
        if (state() == GROUND && verticalCollision && !onGround()) { setDiscardFriction(false); if (!climb()) rest = 0; }
    }

    private void crawl() {
        double speed = panic > 0 ? 0.22 : (tickCount + getId() * 31) % 260 < 200 ? 0.07 : 0;
        if (random.nextInt(panic > 0 ? 12 : 45) == 0) wander += (random.nextFloat() - 0.5F) * 110;
        faceYaw(wander, panic > 0 ? 14 : 4);
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        double top = getY() + getBbHeight() - 0.2, here = roof(getX(), getZ(), top, 5), next = roof(getX() + f.x * 0.8, getZ() + f.z * 0.8, top, 3);
        if (Double.isNaN(here)) { fall(); return; }
        if (Double.isNaN(next) || horizontalCollision) { wander += 60 + random.nextInt(90); speed *= 0.3; next = here; }
        double want = Math.min(here, next) - getBbHeight() - getY(), k = Math.abs(want) > 0.3 ? 0.25 : 1;
        setDeltaMovement(f.x * speed * k, Mth.clamp(want, -0.2, 0.2), f.z * speed * k);
    }

    private void fall() { setNoGravity(false); setState(FALL); }

    @Override
    public void travel(Vec3 input) {
        if (!onCeiling()) { super.travel(input); return; }
        if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(false);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide && isAlive()) {
            panic = 120;
            wander += 120 + random.nextInt(120);
            if (state() == DARK) setState(CRAWL);
            if (s.getDirectEntity() instanceof LivingEntity e && distanceTo(e) < 2.5 && !(e instanceof TubeStalker) && e.hurt(damageSources().mobAttack(this), (float) attackDamage())) level().broadcastEntityEvent(this, (byte) 71);
        }
        return hit;
    }

    @Override public void handleEntityEvent(byte id) { if (id == 71) bite.kick(0.6F); else super.handleEntityEvent(id); }
    @Override public void knockback(double p, double x, double z) { if (!onCeiling()) super.knockback(p, x, z); }
    @Override public void die(DamageSource s) { setNoGravity(false); super.die(s); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected int stateToSave() { return onCeiling() ? CRAWL : GROUND; }

    @Override
    protected void animate() {
        flip.tick(onCeiling() ? 1 : 0);
        if (tickCount <= 2 && onCeiling()) { flip.set(1); lights.set(PARTS); }
        lights.tick(state() == DARK || isDeadOrDying() ? 0 : PARTS + 0.5F);
        bite.tick(0);
        body.tick(yBodyRot, moved.horizontalDistance());
    }
}
