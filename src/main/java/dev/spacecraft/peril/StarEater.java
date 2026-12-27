package dev.spacecraft.peril;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.hangar.ShipDamage;
import dev.spacecraft.ship.ShipEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** Apaga-Estrelas: enorme, preto, raro. Persegue motor aceso. Com tudo apagado, passa do lado sem ver. */
public class StarEater extends VoidCreature implements Enemy {
    public static final int CRUISE = 0, SHADOW = 1, CHARGE = 2, PASS = 3, SEARCH = 4, LEAVE = 5;

    public static final class Part extends PartEntity<StarEater> {
        private final net.minecraft.world.entity.EntityDimensions size;
        Part(StarEater p, float w, float h) { super(p); size = net.minecraft.world.entity.EntityDimensions.scalable(w, h); refreshDimensions(); }
        @Override public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose p) { return size; }
        @Override public boolean isPickable() { return true; }
        @Override public boolean hurt(DamageSource s, float a) { return getParent().hurtPart(this, s, a); }
        @Override public boolean is(Entity e) { return this == e || getParent() == e; }
        @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {}
        @Override protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {}
        @Override protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {}
        @Override public boolean shouldBeSaved() { return false; }
    }

    private final Part head = new Part(this, 3.2F, 2.6F), rear = new Part(this, 2.4F, 2F), tail = new Part(this, 1.6F, 1.2F);
    private final Part[] parts = {head, rear, tail};
    public final Ease jaw = new Ease(0.03F, 0.8F), beat = new Ease(0.05F, 0.9F);
    public float stroke, strokeO;
    private int quiet, passes;
    private Vec3 through = Vec3.ZERO, goal;

    public StarEater(EntityType<? extends StarEater> t, Level l) { super(t, l); xpReward = 200; noCulling = true; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.ARMOR, 16).add(Attributes.ATTACK_DAMAGE, 18).add(Attributes.FOLLOW_RANGE, 240)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override public boolean isMultipartEntity() { return true; }
    @Override public PartEntity<?>[] getParts() { return parts; }
    @Override public void setId(int id) { super.setId(id); for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1); }
    @Override protected double topSpeed() { return 3; }
    @Override protected float rollTarget() { return net.minecraft.util.Mth.clamp(-turn.value() * 9, -40, 40); }

    @Override public void tick() {
        super.tick();
        Vec3 f = Vec3.directionFromRotation(getXRot(), getYRot()), c = position().add(0, 1.6, 0);
        put(head, c.add(f.scale(3)));
        put(rear, c.subtract(f.scale(3)));
        put(tail, c.subtract(f.scale(6)));
    }

    private static void put(Part p, Vec3 at) {
        p.xo = p.xOld = p.getX(); p.yo = p.yOld = p.getY(); p.zo = p.zOld = p.getZ();
        p.setPos(at.x, at.y - p.getBbHeight() / 2, at.z);
    }

    public boolean open() { return state() == CHARGE && stateTime > 15; }

    boolean hurtPart(Part p, DamageSource s, float a) { return super.hurt(s, a * (p == head && open() ? 1.5F : 0.15F)); }
    @Override public boolean hurt(DamageSource s, float a) { return s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? super.hurt(s, a) : super.hurt(s, a * 0.15F); }

    private static boolean dark(ShipEntity s) { return s.engine().x < 0.05F && s.engine().y < 0.05F; }

    @Override protected void customServerAiStep() {
        ShipEntity s = ship();
        if (s != null) quiet = dark(s) ? quiet + 1 : Math.max(0, quiet - 4);
        switch (state()) {
            case SHADOW -> {
                if (s == null) { setState(CRUISE); return; }
                // sombra comprida em volta da nave, sempre do lado de onde o piloto nao olha bem
                double a = stateTime * 0.011 + getId();
                steer(new Vec3(Math.cos(a) * 62, 14 * Math.sin(a * 0.7), Math.sin(a) * 62), 0.75, 0.03);
                aim(relV, 2.2F);
                if (stateTime % 110 == 20) voice("ambient", "nav.map_fail", 5, 0.45F);
                if (quiet > 80) setState(SEARCH);
                else if (stateTime > 300) { through = rel.scale(-0.9); setState(CHARGE); voice("roar", "entity.dune_maw.emerge", 6, 0.4F); }
            }
            case CHARGE -> {
                if (s == null) { setState(CRUISE); return; }
                Vec3 to = rel.scale(-1);
                if (stateTime < 50) { steer(rel.normalize().scale(58), 0.5, 0.05); aim(to, 5); through = to; }
                else {
                    relV = relV.add(to.normalize().scale(1.25).subtract(relV).scale(quiet > 60 ? 0 : 0.10));
                    aim(relV, 4);
                }
                if (stateTime >= 50 && rel.length() < 5.5) {
                    ShipDamage.hit(s, s.position().add(rel.normalize().scale(1.5)), 22, ShipDamage.Kind.RAM, this);
                    voice("bite", "meteor.impact", 6, 0.6F);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.EXPLOSION, s.getX(), s.getY() + 1.6, s.getZ(), 6, 1.5, 1, 1.5, 0);
                    through = relV; passes++; setState(PASS);
                } else if (stateTime > 200 || stateTime > 60 && rel.dot(relV) > 0) { through = relV; passes++; setState(PASS); }
            }
            case PASS -> {
                if (s == null) { setState(CRUISE); return; }
                relV = relV.add(through.normalize().scale(1.0).subtract(relV).scale(0.05));
                aim(relV, 3);
                if (stateTime > 70) setState(passes >= 5 || ShipDamage.disabled(s) ? LEAVE : quiet > 60 ? SEARCH : SHADOW);
            }
            case SEARCH -> {
                if (s == null) { setState(CRUISE); return; }
                // passa bem perto, devagar, de olho cego
                double a = stateTime * 0.017;
                double r = Math.max(9, 60 - stateTime * 0.16);
                steer(new Vec3(Math.cos(a) * r, 3.5, Math.sin(a) * r), 0.5, 0.04);
                aim(relV, 2);
                if (stateTime % 90 == 45) voice("ambient", "nav.map_fail", 4, 0.4F);
                if (quiet == 0) { passes = Math.min(passes, 3); setState(CHARGE); }
                else if (stateTime > 620) setState(LEAVE);
            }
            case LEAVE -> {
                if (stateTime == 1) { release(); leaveIn(500); goal = position().add(Vec3.directionFromRotation(getXRot(), getYRot()).add(0, 0.35, 0).normalize().scale(600)); }
                if (goal != null) steer(goal, 1.1, 0.02);
                aim(getDeltaMovement(), 2);
            }
            default -> {
                if (goal == null || goal.distanceTo(position()) < 12) goal = position().add((random.nextDouble() - 0.5) * 260, (random.nextDouble() - 0.5) * 50, (random.nextDouble() - 0.5) * 260);
                steer(goal, 0.35, 0.02);
                aim(getDeltaMovement(), 1.5F);
                if (tickCount % 20 == 0) {
                    ShipEntity n = nearestShip(220);
                    if (n != null && !dark(n)) { follow(n); passes = 0; setState(SHADOW); }
                }
            }
        }
        // quem estiver flutuando na boca aberta
        if (open() || state() == CHARGE) for (Player p : level().getEntitiesOfClass(Player.class, new AABB(head.position(), head.position()).inflate(3.4)))
            if (!(p.getVehicle() instanceof ShipEntity) && tickCount % 20 == 0) doHurtTarget(p);
    }

    @Override public void die(DamageSource s) { release(); super.die(s); }

    @Override protected void tickDeath() {
        if (!level().isClientSide && deathTime % 6 == 0) {
            Vec3 at = position().add(random.nextGaussian() * 3, random.nextGaussian(), random.nextGaussian() * 3);
            ((ServerLevel) level()).sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1, at.z, 2, 0.6, 0.6, 0.6, 0);
        }
        if (++deathTime >= 100 && !level().isClientSide) { level().broadcastEntityEvent(this, (byte) 60); remove(RemovalReason.KILLED); }
    }

    @Override protected void animate() {
        int s = state();
        jaw.tick(open() ? 1 : s == SEARCH ? 0.25F : 0);
        beat.tick(s == CHARGE ? 1.5F : s == PASS ? 0.5F : s == SEARCH ? 0.45F : 0.8F);
        strokeO = stroke;
        stroke += 0.075F * beat.value();
        if (deathTime > 0) return;
        if (open() && random.nextInt(2) == 0) level().addParticle(ParticleTypes.LAVA, head.getX(), head.getY() + 0.5, head.getZ(), 0, 0, 0);
    }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return true; }
}
