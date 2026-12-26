package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.Steps;
import dev.spacecraft.creature.WorldSense;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Espreitador do Tubo: anda no teto, e cego e ouve passos. Agachar engana. Acende e cai em cima. */
public class TubeStalker extends SpaceCreature implements Enemy {
    public static final int GROUND = 0, CEILING = 1, CHARGE = 2, DROP = 3, LAND = 4, LEAP = 5;
    public static final int CHARGE_TICKS = 15, LAND_TICKS = 10;
    /** Altura maxima do teto que ele alcanca com um salto. */
    public static final int REACH = 24;

    /** flip: 0 no chao, 1 de cabeca para baixo. glow: linhas laranja. */
    public final Ease flip = new Ease(0.16F, 0.8F), glow = new Ease(0.12F, 1), crouch = new Ease(0.3F, 0.6F), spread = new Ease(0.25F, 0.6F);

    @Nullable private Vec3 heard;
    private int heardTicks, quiet, calm, stuck;
    private float wanderYaw;
    private boolean harmless;

    public TubeStalker(EntityType<? extends TubeStalker> type, Level level) { super(type, level); xpReward = 8; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 28).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override public boolean canUse() { return state() == GROUND && super.canUse(); }
            @Override public boolean canContinueToUse() { return state() == GROUND && super.canContinueToUse(); }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6) {
            @Override public boolean canUse() { return state() == GROUND && super.canUse(); }
            @Override public boolean canContinueToUse() { return state() == GROUND && super.canContinueToUse(); }
        });
    }

    public boolean onCeiling() { return state() == CEILING || state() == CHARGE; }

    @Nullable @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType t, @Nullable SpawnGroupData g) {
        double c = roof(getX(), getZ(), getY() + 1, REACH);
        if (t == MobSpawnType.NATURAL && !Double.isNaN(c)) {
            setPos(getX(), c - getBbHeight(), getZ());
            cling();
        }
        return super.finalizeSpawn(l, d, t, g);
    }

    private void cling() {
        setNoGravity(true);
        setDiscardFriction(false);
        setDeltaMovement(Vec3.ZERO);
        wanderYaw = getYRot();
        setState(CEILING);
    }

    private void letGo(boolean harmless) {
        this.harmless = harmless;
        setNoGravity(false);
        setDiscardFriction(true);
        // a queda na Lua seria lenta demais: ele se empurra do teto
        setDeltaMovement(getDeltaMovement().x * 0.3, harmless ? -0.05 : -0.55, getDeltaMovement().z * 0.3);
        hasImpulse = true;
        setState(DROP);
        sound("drop", 1, 1);
    }

    @Override
    protected void customServerAiStep() {
        listen();
        switch (state()) {
            case GROUND -> ground();
            case CEILING -> crawl();
            case CHARGE -> {
                setDeltaMovement(Vec3.ZERO);
                if (heard != null) face(heard.x, heard.z, 12);
                if (Double.isNaN(roof(getX(), getZ(), getY() + getBbHeight() - 0.2, 2)) || stateTime >= CHARGE_TICKS) letGo(false);
            }
            case DROP -> {
                if (!harmless) for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.25), e -> e != this && !(e instanceof TubeStalker))) {
                    if (e.hurt(damageSources().mobAttack(this), (float) attackDamage())) {
                        harmless = true;
                        if (e instanceof Player p && Steps.prey(p)) setTarget(p);
                    }
                }
                if (onGround() && stateTime > 1 || isInWater() || stateTime > 300) touchDown();
            }
            case LAND -> { if (stateTime >= LAND_TICKS) setState(GROUND); }
            case LEAP -> {
                if (verticalCollision && !onGround()) cling();
                else if (onGround() && stateTime > 3 || stateTime > 300) touchDown();
            }
            default -> setState(GROUND);
        }
    }

    private void touchDown() {
        setDiscardFriction(false);
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        dust(20, 0.6, 0.1);
        setState(LAND);
        calm = 0;
    }

    /** O barulho mais forte ao alcance vira o lugar a investigar. */
    private void listen() {
        if (heardTicks > 0 && --heardTicks == 0) heard = null;
        quiet++;
        for (Player p : level().players()) {
            if (!Steps.prey(p)) continue;
            double d = distanceTo(p);
            if (d < Steps.of(p).noise) {
                heard = p.position();
                heardTicks = 120;
                quiet = 0;
                if (state() == GROUND) setTarget(p);
            }
        }
    }

    private void ground() {
        LivingEntity t = getTarget();
        // no chao ele so segue quem faz barulho ou quem ele quase encosta
        if (t != null && (!t.isAlive() || quiet > 60 && distanceTo(t) > 1.6)) { setTarget(null); t = null; }
        calm = t == null ? calm + 1 : 0;
        if (calm < 60 || !onGround()) return;
        calm = 30;
        double top = roof(getX(), getZ(), getY() + 1, REACH), h = top - getBbHeight() - getY();
        if (Double.isNaN(top) || h < 1.2) return;
        getNavigation().stop();
        setDiscardFriction(true);
        setDeltaMovement(0, Math.min(3, Math.sqrt(2 * getGravity() * h) + 0.12), 0);
        hasImpulse = true;
        dust(12, 0.5, 0.1);
        setState(LEAP);
    }

    private void crawl() {
        boolean hunting = heard != null;
        double dx = 0, dz = 0, speed;
        if (hunting) {
            dx = heard.x - getX(); dz = heard.z - getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < 1.3) {
                for (Player p : level().players())
                    if (Steps.prey(p) && p.getY() < getY() && p.position().subtract(position()).horizontalDistance() < 1.8 && hasLineOfSight(p)) {
                        setState(CHARGE);
                        sound("charge", 1, 1);
                        return;
                    }
                // chegou e nao ha ninguem: fica parado, escutando
                setDeltaMovement(getDeltaMovement().scale(0.6));
                return;
            }
            wanderYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
            speed = 0.26;
        } else {
            // anda um pouco, para um pouco
            speed = (tickCount + getId() * 37) % 160 < 90 ? 0.09 : 0;
            if (random.nextInt(60) == 0) wanderYaw += (random.nextFloat() - 0.5F) * 120;
        }
        faceYaw(wanderYaw, hunting ? 18 : 6);
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        double nx = getX() + f.x * (speed + 0.2), nz = getZ() + f.z * (speed + 0.2);
        double here = roof(getX(), getZ(), getY() + getBbHeight() - 0.2, 5), next = roof(nx, nz, getY() + getBbHeight() - 0.2, 4);
        if (Double.isNaN(here)) { letGo(true); return; }
        if (Double.isNaN(next)) {
            if (hunting && ++stuck > 30) { stuck = 0; letGo(false); return; }
            wanderYaw += 70 + random.nextInt(80);
            next = here;
            speed = 0;
        } else stuck = 0;
        double wantY = Math.min(here, next) - getBbHeight(), vy = Mth.clamp(wantY - getY(), -0.25, 0.25);
        // espera ganhar altura antes de avancar contra um degrau do teto
        double k = Math.abs(wantY - getY()) > 0.4 ? 0.25 : 1;
        setDeltaMovement(f.x * speed * k, vy, f.z * speed * k);
        if (speed > 0 && tickCount % (hunting ? 5 : 12) == 0) sound("step", 0.35F, 1);
    }

    /** Teto mais baixo sobre a area do corpo. Se from cair dentro de pedra, desce ate achar espaco. */
    private double roof(double x, double z, double from, int up) {
        double low = Double.NaN;
        double r = getBbWidth() / 2 - 0.05;
        for (int i = 0; i < 5; i++) {
            double px = x + (i == 0 ? 0 : (i & 1) == 0 ? r : -r), pz = z + (i == 0 ? 0 : i < 3 ? r : -r), y = from;
            for (int k = 0; k < 3 && solid(px, y, pz); k++) y -= 1;
            double c = WorldSense.ceiling(level(), px, y, pz, up);
            if (Double.isNaN(c)) return Double.NaN;
            if (Double.isNaN(low) || c < low) low = c;
        }
        return low;
    }

    private boolean solid(double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y, z);
        return level().getBlockState(p).isCollisionShapeFullBlock(level(), p);
    }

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
            if (s.getEntity() instanceof Player p && Steps.prey(p)) { heard = p.position(); heardTicks = 160; quiet = 0; setTarget(p); }
            if (onCeiling() && random.nextFloat() < 0.4F) letGo(true);
        }
        return hit;
    }

    @Override public void knockback(double strength, double x, double z) { if (!onCeiling()) super.knockback(strength, x, z); }
    @Override public void die(DamageSource s) { setNoGravity(false); setDiscardFriction(false); super.die(s); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override protected void playStepSound(BlockPos p, BlockState s) { sound("step", 0.35F, 1); }
    @Override protected int stateToSave() { return onCeiling() ? CEILING : GROUND; }

    @Override
    protected void animate() {
        int s = state();
        flip.tick(s == CEILING || s == CHARGE || s == LEAP && stateTime > 4 ? 1 : 0);
        if (tickCount <= 2 && onCeiling()) flip.set(1);
        glow.tick(s == CHARGE ? 1 : s == DROP ? 1 : s == GROUND && isAggressive() ? 0.55F : 0.12F);
        crouch.tick(s == CHARGE ? 1 : s == LAND && stateTime < 5 ? 1 : 0);
        spread.tick(s == DROP || s == LEAP ? 1 : 0);
    }
}
