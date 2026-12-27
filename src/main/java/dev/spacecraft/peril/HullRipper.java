package dev.spacecraft.peril;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.hangar.ShipDamage;
import dev.spacecraft.ship.ShipEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Rasga-Casco: plana na luz do Sol, crava os ganchos na nave e moi o casco. Girar com forca ou bater nele solta. */
public class HullRipper extends VoidCreature implements Enemy {
    public static final int DRIFT = 0, STALK = 1, LEAP = 2, CLING = 3, FLUNG = 4, HUNT = 5;
    /** Ponto agarrado e a direcao "para fora do casco" nele, no referencial da nave. */
    private static final EntityDataAccessor<Vector3f> GRIP = SynchedEntityData.defineId(HullRipper.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> OUT = SynchedEntityData.defineId(HullRipper.class, EntityDataSerializers.VECTOR3);

    public final Ease sails = new Ease(0.06F, 0.7F), grip = new Ease(0.2F, 0.6F), grind = new Ease(0.05F, 1);
    public float spin, spinO;
    private final Quaternionf shipRot = new Quaternionf();
    private float shaken, hurtHere;
    private int throwsLeft = 2, calm, bite;
    private Vec3 goal;

    public HullRipper(EntityType<? extends HullRipper> t, Level l) { super(t, l); xpReward = 20; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 70).add(Attributes.ARMOR, 10).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.FOLLOW_RANGE, 160)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(GRIP, new Vector3f());
        b.define(OUT, new Vector3f(0, 1, 0));
    }

    public Vector3f out() { return entityData.get(OUT); }

    /** Nariz, dorso de tras ou uma das asas. O nariz e o favorito: e la que tem alguem olhando. */
    private void pickGrip(ShipEntity s) {
        float w = s.getBbWidth(), h = s.getBbHeight();
        Vector3f p, n;
        float r = random.nextFloat();
        if (r < 0.5F) { p = new Vector3f(0, h * 0.02F, -w * 0.46F); n = new Vector3f(0, 1, -0.35F); }
        else if (r < 0.75F) { p = new Vector3f(0, h * 0.34F, w * 0.22F); n = new Vector3f(0, 1, 0); }
        else { float side = random.nextBoolean() ? 1 : -1; p = new Vector3f(side * w * 0.42F, h * 0.08F, 0); n = new Vector3f(side * 0.5F, 1, 0); }
        entityData.set(GRIP, p);
        entityData.set(OUT, n.normalize());
    }

    private Vec3 gripRel(ShipEntity s) {
        Vector3f g = s.rot().transform(new Vector3f(entityData.get(GRIP)));
        return new Vec3(g.x, g.y + s.spec().pivot(), g.z);
    }

    @Override protected void place(ShipEntity s, Vec3 r) { super.place(s, state() == CLING ? gripRel(s) : r); }
    @Override protected boolean slips() { return state() != CLING; }
    @Override protected double topSpeed() { return 2.0; }

    @Override protected void customServerAiStep() {
        ShipEntity s = ship();
        if (calm > 0) calm--;
        if (bite > 0) bite--;
        switch (state()) {
            case STALK -> {
                if (s == null) { setState(DRIFT); return; }
                double a = tickCount * 0.018 + getId();
                Vec3 at = new Vec3(Math.cos(a) * 24, 5 + Math.sin(a * 1.7) * 7, Math.sin(a) * 24);
                steer(at, 0.55, 0.05);
                aim(stateTime > 90 ? rel.scale(-1) : relV, 5);
                if (stateTime == 30 || stateTime == 80) voice("ambient", "ship.hull_creak", 3, 0.6F);
                if (stateTime > 130 && rel.length() < 45) { pickGrip(s); setState(LEAP); voice("leap", "entity.dune_maw.emerge", 3, 1.3F); }
            }
            case LEAP -> {
                if (s == null) { setState(DRIFT); return; }
                Vec3 to = gripRel(s), d = to.subtract(rel);
                relV = relV.add(d.normalize().scale(Math.min(1.5, 0.25 + stateTime * 0.05)).subtract(relV).scale(0.25));
                aim(d, 12);
                if (d.length() < 1.8) {
                    ShipDamage.hit(s, position(), 4, ShipDamage.Kind.RAM, this);
                    voice("land", "ship.damage", 2.5F, 0.8F);
                    shipRot.set(s.rot());
                    relV = Vec3.ZERO; shaken = 0; hurtHere = 0;
                    setState(CLING);
                }
            }
            case CLING -> {
                if (s == null) { setState(DRIFT); return; }
                rel = gripRel(s);
                relV = Vec3.ZERO;
                float turned = 2 * (float) Math.acos(Math.min(1, Math.abs(shipRot.dot(s.rot()))));
                shipRot.set(s.rot());
                shaken = shaken * 0.985F + (turned > 0.03F ? turned : 0);
                if (stateTime > 25 && stateTime % 30 == 0) {
                    ShipDamage.hit(s, position(), 3, ShipDamage.Kind.BITE, this);
                    voice("grind", "machine.crusher", 1.6F, 0.7F);
                }
                if (stateTime > 25 && stateTime % 3 == 0) ((ServerLevel) level()).sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.3, getZ(), 1, 0.3, 0.2, 0.3, 0.1);
                if (shaken > 3 || hurtHere > 16) fling(s);
                else if (s.pilot() == null || ShipDamage.disabled(s)) { hunt(14); if (stateTime > 1200) fling(s); }
            }
            case FLUNG -> {
                if (s != null) relV = relV.scale(0.97);
                if (stateTime > 70) {
                    if (throwsLeft-- > 0 && s != null) setState(STALK);
                    else { release(); calm = 6000; setState(DRIFT); leaveIn(1200); }
                }
            }
            case HUNT -> hunt(48);
            default -> {
                if (goal == null || goal.distanceTo(position()) < 3 || random.nextInt(300) == 0) goal = position().add((random.nextDouble() - 0.5) * 60, (random.nextDouble() - 0.5) * 24, (random.nextDouble() - 0.5) * 60);
                steer(goal, 0.16, 0.02);
                aim(getDeltaMovement(), 2);
                if (calm == 0 && tickCount % 20 == 0) {
                    ShipEntity near = nearestShip(160);
                    if (near != null) { follow(near); setState(STALK); }
                    else hunt(48);
                }
            }
        }
    }

    /** Alguem do lado de fora: larga o casco e vai atras da pessoa. */
    private void hunt(double range) {
        Player p = nearestPrey(range);
        if (p == null || p.getVehicle() instanceof ShipEntity) { if (state() == HUNT) setState(DRIFT); return; }
        if (state() != HUNT) { release(); setState(HUNT); voice("leap", "entity.dune_maw.emerge", 2, 1.3F); }
        Vec3 d = p.getEyePosition().subtract(position());
        steer(p.position().add(0, 0.3, 0), bite > 20 ? 0.12 : 0.5, 0.06);
        aim(d, 9);
        if (bite == 0 && d.length() < 2.6 && doHurtTarget(p)) {
            bite = 45;
            voice("grind", "entity.dune_maw.bite", 1.4F, 1.2F);
            p.push(d.x * 0.15, d.y * 0.1, d.z * 0.15);
            p.hurtMarked = true;
        }
    }

    private void fling(ShipEntity s) {
        Vector3f o = s.rot().transform(new Vector3f(out()));
        rel = gripRel(s);
        relV = new Vec3(o.x, o.y, o.z).scale(0.9).add(random.nextGaussian() * 0.2, 0.1, random.nextGaussian() * 0.2);
        voice("hurt", "entity.tube_stalker.hurt", 2, 0.6F);
        setState(FLUNG);
    }

    @Override public boolean hurt(DamageSource src, float amount) {
        boolean ok = super.hurt(src, amount);
        if (ok && !level().isClientSide && state() == CLING) hurtHere += amount;
        return ok;
    }

    @Override public void die(DamageSource s) { release(); super.die(s); }

    @Override protected void animate() {
        int s = state();
        sails.tick(s == CLING || s == LEAP ? 0 : s == HUNT ? 0.5F : 1);
        grip.tick(s == CLING ? 1 : s == LEAP ? -0.8F : s == FLUNG ? -0.5F : 0);
        grind.tick(s == CLING && stateTime > 20 ? 1 : s == HUNT || s == LEAP ? 0.55F : 0.06F);
        spinO = spin;
        spin += 0.05F + grind.value() * 0.8F;
    }

    @Override protected float rollTarget() { return state() == FLUNG ? stateTime * 22 : super.rollTarget(); }
}
