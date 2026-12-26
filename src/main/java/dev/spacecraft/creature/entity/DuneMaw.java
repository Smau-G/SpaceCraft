package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.Steps;
import dev.spacecraft.creature.WorldSense;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Boca da Duna: nada sob a areia atras de passos ritmados. Andar de jeito irregular, parar, agachar ou pisar em rocha
 * a despista. Depois do bote ela tomba e fica exposta por 3 segundos: e a hora de bater.
 */
public class DuneMaw extends SpaceCreature implements Enemy {
    public static final int BURIED = 0, HUNT = 1, RUMBLE = 2, STRIKE = 3, EXPOSED = 4, DIVE = 5;
    public static final int RUMBLE_TICKS = 16, BITE_TICK = 4, STRIKE_TICKS = 16, EXPOSED_TICKS = 60, DIVE_TICKS = 20;
    private static final double HEAR = 40;
    private static final float ALERT = 45;

    /** Monte de areia do rastro; so no cliente. */
    public static final class Mound {
        public final Vec3 pos;
        public final BlockState sand;
        public final float yaw, size;
        public int age;
        Mound(Vec3 pos, BlockState sand, float yaw, float size) { this.pos = pos; this.sand = sand; this.yaw = yaw; this.size = size; }
    }

    public static final int MOUND_LIFE = 44;
    public final List<Mound> trail = new ArrayList<>();
    private Vec3 lastMound = Vec3.ZERO;

    /** rise: 0 enterrada, 1 de pe. gape: petalas abertas. slump: tombada de lado. */
    public final Ease rise = new Ease(0.22F, 0.55F), gape = new Ease(0.28F, 0.5F), slump = new Ease(0.045F, 0.5F);

    /** Onde a vitima vai pisar se mantiver o passo: e la que a boca abre. Mudar de rumo salva. */
    @Nullable private Vec3 prey;
    @Nullable private Player target;
    private int trace, cooldown;

    public DuneMaw(EntityType<? extends DuneMaw> type, Level level) { super(type, level); setNoGravity(true); xpReward = 20; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, HEAR);
    }

    public boolean isUnder() { return state() <= RUMBLE; }

    @Override
    protected void customServerAiStep() {
        if (cooldown > 0) cooldown--;
        switch (state()) {
            case BURIED -> {
                setDeltaMovement(Vec3.ZERO);
                if (WorldSense.sun(level(), getX(), getZ()) > 0.05 && !isPersistenceRequired() && !hasCustomName() && nearestPrey(20) == null) { discard(); return; }
                if (cooldown == 0 && listen()) setState(HUNT);
                else if (random.nextInt(200) == 0) { yBodyRot = random.nextFloat() * 360; setYRot(yBodyRot); }
                settle();
            }
            case HUNT -> hunt();
            case RUMBLE -> {
                setDeltaMovement(Vec3.ZERO);
                dust(10, 0.9, 0.15);
                if (stateTime >= RUMBLE_TICKS) { setState(STRIKE); sound("emerge", 1.6F, 1); dust(90, 1.0, 0.45); }
            }
            case STRIKE -> {
                if (stateTime == BITE_TICK) bite();
                if (stateTime >= STRIKE_TICKS) { setState(EXPOSED); sound("slump", 1.2F, 1); }
            }
            case EXPOSED -> {
                if (stateTime == 14) dust(40, 1.2, 0.1);
                if (stateTime >= EXPOSED_TICKS) setState(DIVE);
            }
            case DIVE -> {
                if (stateTime % 2 == 0) dust(12, 0.9, 0.2);
                if (stateTime >= DIVE_TICKS) { cooldown = 60; prey = null; target = null; setState(BURIED); }
            }
            default -> setState(BURIED);
        }
    }

    /** Procura o passo mais ritmado ao alcance. */
    private boolean listen() {
        float best = ALERT;
        boolean found = false;
        for (Player p : level().players()) {
            if (!Steps.prey(p) || distanceTo(p) > HEAR) continue;
            float r = Steps.of(p).rhythm;
            if (r > best) { best = r; prey = Steps.of(p).ahead(p, RUMBLE_TICKS + BITE_TICK); target = p; trace = 70; found = true; }
        }
        return found;
    }

    private void hunt() {
        boolean fresh = listen();
        if (!fresh && --trace <= 0 || prey == null) { setState(BURIED); cooldown = 20; return; }
        double dx = prey.x - getX(), dz = prey.z - getZ(), d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.9) {
            setDeltaMovement(Vec3.ZERO);
            // so sobe se ainda ha alguem ali; senao espera embaixo
            if (target != null && target.isAlive() && !target.isShiftKeyDown() && distanceTo(target) < 9 && Steps.of(target).rhythm > 0) setState(RUMBLE);
            return;
        }
        // chega em curva, como quem nada
        face(prey.x, prey.z, 9);
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        double speed = Math.min(0.34, d * 0.25);
        if (!swim(f.x * speed, f.z * speed)) {
            // rocha na frente: tenta contornar pelos lados
            Vec3 l = f.yRot(0.9F), r = f.yRot(-0.9F);
            if (!swim(l.x * speed * 0.6, l.z * speed * 0.6) && !swim(r.x * speed * 0.6, r.z * speed * 0.6)) setDeltaMovement(Vec3.ZERO);
        }
    }

    private boolean swim(double vx, double vz) {
        Vec3 dir = new Vec3(vx, 0, vz).normalize();
        double x = getX() + vx, z = getZ() + vz, y = WorldSense.ground(level(), x, getY(), z, 3, 4);
        if (Double.isNaN(y) || !sandAt(x + dir.x * 0.7, z + dir.z * 0.7) || !level().getBlockState(BlockPos.containing(x, y - 0.1, z)).is(ModCreatures.MAW_SWIM)) return false;
        setDeltaMovement(vx, Mth.clamp(y - getY(), -0.45, 0.45), vz);
        return true;
    }

    private boolean sandAt(double x, double z) {
        double y = WorldSense.ground(level(), x, getY(), z, 3, 4);
        return !Double.isNaN(y) && level().getBlockState(BlockPos.containing(x, y - 0.1, z)).is(ModCreatures.MAW_SWIM);
    }

    private void settle() {
        double y = WorldSense.ground(level(), getX(), getY(), getZ(), 3, 8);
        if (!Double.isNaN(y)) setDeltaMovement(0, Mth.clamp(y - getY(), -0.4, 0.4), 0);
    }

    private void bite() {
        sound("bite", 1.4F, 1);
        AABB mouth = new AABB(getX() - 1.7, getY() - 0.5, getZ() - 1.7, getX() + 1.7, getY() + 3, getZ() + 1.7);
        double toss = Math.sqrt(2 * Math.max(0.01, getGravity()) * 3);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, mouth, e -> e != this && !(e instanceof DuneMaw))) {
            if (!e.hurt(damageSources().mobAttack(this), (float) attackDamage())) continue;
            Vec3 out = e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.18);
            e.setDeltaMovement(out.x, toss, out.z);
            e.hurtMarked = true;
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (!isUnder()) { super.travel(Vec3.ZERO); return; }
        if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(false);
    }

    @Override
    public void tick() {
        noPhysics = isUnder();
        setNoGravity(isUnder());
        super.tick();
    }

    @Override public boolean isInvulnerableTo(DamageSource s) {
        return isUnder() && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(s);
    }
    @Override public boolean isPickable() { return !isUnder() && super.isPickable(); }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity e) {}
    @Override public boolean isInWall() { return false; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override public EntityDimensions getDefaultDimensions(Pose p) {
        return isUnder() ? EntityDimensions.scalable(1.2F, 0.2F) : super.getDefaultDimensions(p);
    }
    /** O rastro fica para tras do bicho; sem isto ele some quando a boca sai da tela. */
    @Override public AABB getBoundingBoxForCulling() { return trail.isEmpty() ? super.getBoundingBoxForCulling().inflate(1.5) : getBoundingBox().inflate(18, 4, 18); }

    @Override
    protected void animate() {
        int s = state();
        rise.tick(s == STRIKE || s == EXPOSED ? 1 : 0);
        gape.tick(s == STRIKE ? (stateTime < BITE_TICK + 1 ? 1 : 0) : s == EXPOSED ? 0.35F + 0.1F * Mth.sin(stateTime * 0.35F) : 0);
        slump.tick(s == EXPOSED ? 1 : 0);
        trail.removeIf(m -> ++m.age > MOUND_LIFE);
        BlockState sand = footing();
        if (sand.getRenderShape() != RenderShape.MODEL) return;
        if (s == HUNT && position().distanceTo(lastMound) > 0.5) {
            lastMound = position();
            // um torrao grande no meio e um pequeno que rola para cada lado
            for (int i = -1; i <= 1; i++) {
                Vec3 across = Vec3.directionFromRotation(0, yBodyRot + 90).scale(i * 0.6 + (random.nextFloat() - 0.5F) * 0.3F);
                trail.add(new Mound(position().add(across), sand, random.nextFloat() * 360, i == 0 ? 0.7F + random.nextFloat() * 0.2F : 0.35F + random.nextFloat() * 0.2F));
            }
        }
        if (s == RUMBLE && stateTime % 3 == 0) {
            float a = random.nextFloat() * Mth.TWO_PI;
            trail.add(new Mound(position().add(Mth.cos(a) * 1.1, 0, Mth.sin(a) * 1.1), sand, random.nextFloat() * 360, 0.9F));
        }
        if (s == HUNT) for (int i = 0; i < 3; i++)
            level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, sand), getX() + random.nextGaussian() * 0.4, getY() + 0.3, getZ() + random.nextGaussian() * 0.4,
                    random.nextGaussian() * 0.1, 0.15, random.nextGaussian() * 0.1);
    }
}
