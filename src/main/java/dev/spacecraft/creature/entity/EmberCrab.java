package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.WorldSense;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Caranguejo-Brasa: anda de lado em grupo e come enxofre. Batido, fecha a casca e esquenta o chao; depois revida. */
public class EmberCrab extends SpaceCreature {
    public static final int WALK = 0, FEED = 1, SHELL = 2, PINCH = 3;
    public static final int SHELL_TICKS = 90, PINCH_TICKS = 14, PINCH_HIT = 6;
    private static final double HEAT = 3.2;

    /** shell: casca fechada. heat: brasa nas juntas. pinch: bote da garra. chew: garras levando comida a boca. */
    public final Ease shell = new Ease(0.22F, 0.6F), heat = new Ease(0.05F, 1), pinch = new Ease(0.35F, 0.55F), chew = new Ease(0.15F, 1);

    @Nullable private Vec3 goal;
    /** Lado para onde anda: o corpo aponta 90 graus para fora do caminho. */
    private int side = 1;
    private int rest, angry, stuck;
    @Nullable private LivingEntity foe;

    public EmberCrab(EntityType<? extends EmberCrab> type, Level level) { super(type, level); xpReward = 4; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 34).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.13).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void customServerAiStep() {
        if (angry > 0) angry--;
        if (foe != null && (angry == 0 || !foe.isAlive() || foe instanceof Player p && (p.isCreative() || p.isSpectator()) || distanceTo(foe) > 18)) foe = null;
        switch (state()) {
            case SHELL -> {
                if (stateTime > 12 && stateTime % 10 == 0) scorch();
                if (stateTime >= SHELL_TICKS) setState(WALK);
            }
            case PINCH -> {
                if (foe != null) face(foe.getX(), foe.getZ(), 14);
                if (stateTime == PINCH_HIT && foe != null && distanceTo(foe) < 2.6 && foe.hurt(damageSources().mobAttack(this), (float) attackDamage())) {
                    foe.igniteForSeconds(2);
                    foe.knockback(0.5, getX() - foe.getX(), getZ() - foe.getZ());
                }
                if (stateTime >= PINCH_TICKS) { setState(WALK); rest = 8; }
            }
            case FEED -> { if (stateTime >= 70) { setState(WALK); rest = 20; } }
            default -> walk();
        }
    }

    private void walk() {
        if (rest > 0) rest--;
        if (foe != null) {
            if (distanceTo(foe) < 2.2) {
                if (rest == 0) { setState(PINCH); sound("pinch", 1, 1); }
                else face(foe.getX(), foe.getZ(), 14);
                return;
            }
            go(foe.position(), 1.7);
            return;
        }
        if (goal == null) {
            if (rest == 0) choose();
            return;
        }
        if (position().subtract(goal).horizontalDistance() < 0.8 || stuck > 30) {
            boolean ate = false;
            for (ItemEntity it : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(1), i -> i.getItem().is(ModCreatures.CRAB_TREATS))) {
                it.getItem().shrink(1);
                if (it.getItem().isEmpty()) it.discard();
                heal(6);
                ate = true;
                break;
            }
            goal = null;
            stuck = 0;
            rest = 30 + random.nextInt(70);
            if (ate || random.nextInt(3) == 0) setState(FEED);
            return;
        }
        go(goal, 1);
    }

    private void choose() {
        for (ItemEntity it : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(10, 4, 10), i -> i.getItem().is(ModCreatures.CRAB_TREATS))) { goal = it.position(); return; }
        List<EmberCrab> herd = level().getEntitiesOfClass(EmberCrab.class, getBoundingBox().inflate(20, 8, 20), c -> c != this);
        Vec3 c = position();
        // longe do grupo, volta; perto, passeia
        if (!herd.isEmpty()) {
            Vec3 m = Vec3.ZERO;
            for (EmberCrab o : herd) m = m.add(o.position());
            m = m.scale(1.0 / herd.size());
            if (m.distanceTo(c) > 7) c = c.lerp(m, 0.7);
        }
        double x = c.x + (random.nextDouble() - 0.5) * 12, z = c.z + (random.nextDouble() - 0.5) * 12, y = WorldSense.ground(level(), x, getY(), z, 3, 5);
        if (!Double.isNaN(y)) { goal = new Vec3(x, y, z); side = random.nextBoolean() ? 1 : -1; }
        else rest = 10;
    }

    /** Anda de lado: o corpo fica atravessado no caminho e as patas puxam. */
    private void go(Vec3 to, double hurry) {
        double dx = to.x - getX(), dz = to.z - getZ(), d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.01) return;
        float way = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
        faceYaw(way + 90 * side, 8);
        float off = Math.abs(Mth.wrapDegrees(way + 90 * side - getYRot()));
        double speed = getAttributeValue(Attributes.MOVEMENT_SPEED) * hurry * (off < 25 ? 1 : 0.25);
        Vec3 v = getDeltaMovement();
        if (onGround()) setDeltaMovement(dx / d * speed, v.y, dz / d * speed);
        stuck = horizontalCollision ? stuck + 1 : 0;
        if (horizontalCollision && onGround() && stuck % 10 == 5) jumpFromGround();
    }

    /** Queima quem pisa perto, com aviso: as juntas acendem antes. */
    private void scorch() {
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(HEAT, 0.6, HEAT), e -> !(e instanceof EmberCrab) && e.onGround() && e.distanceTo(this) < HEAT + 0.7))
            if (e.hurt(damageSources().source(DamageTypes.HOT_FLOOR, this), 2)) e.igniteForSeconds(1);
        if (level() instanceof ServerLevel l) for (int i = 0; i < 10; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 0.8 + random.nextDouble() * (HEAT - 0.8), x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r, y = WorldSense.ground(level(), x, getY(), z, 1, 2);
            if (!Double.isNaN(y)) l.sendParticles(random.nextInt(3) == 0 ? ParticleTypes.FLAME : ParticleTypes.SMOKE, x, y + 0.05, z, 1, 0, 0, 0, 0.01);
        }
        if (stateTime % 30 == 0) sound("sizzle", 0.8F, 1);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean closed = state() == SHELL && stateTime > 6;
        if (closed && s.getDirectEntity() != null) amount *= 0.25F;
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide && isAlive()) {
            if (s.getEntity() instanceof LivingEntity e && e != this) {
                // o grupo todo se irrita, mas so o ferido se fecha
                for (EmberCrab c : level().getEntitiesOfClass(EmberCrab.class, getBoundingBox().inflate(12, 5, 12))) { c.foe = e; c.angry = 300; c.goal = null; }
            }
            if (!closed && state() != SHELL) { setState(SHELL); sound("shell", 1, 1); }
        }
        return hit;
    }

    @Override public boolean isPushable() { return state() != SHELL && super.isPushable(); }

    @Override
    protected void animate() {
        shell.tick(state() == SHELL ? 1 : 0);
        heat.tick(state() == SHELL ? 1 : state() == PINCH ? 0.6F : 0);
        pinch.tick(state() == PINCH ? (stateTime < PINCH_HIT - 2 ? -0.5F : stateTime < PINCH_HIT + 3 ? 1 : 0) : 0);
        chew.tick(state() == FEED ? 1 : 0);
        if (heat.value() > 0.3F && random.nextInt(3) == 0) level().addParticle(ParticleTypes.SMOKE, getRandomX(0.6), getY() + 0.7, getRandomZ(0.6), 0, 0.03, 0);
        if (heat.value() > 0.6F && random.nextInt(8) == 0) level().addParticle(ParticleTypes.LAVA, getX(), getY() + 0.6, getZ(), 0, 0, 0);
    }
}
