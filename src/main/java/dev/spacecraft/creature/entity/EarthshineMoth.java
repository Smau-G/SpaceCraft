package dev.spacecraft.creature.entity;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.WorldSense;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/** Mariposa do Clarao: pousa sempre virada para onde a Terra esta no ceu, entao um bando delas e uma bussola viva. Luz quente as atrai. */
public class EarthshineMoth extends SpaceCreature {
    public static final int PERCH = 0, FLY = 1;

    /** fly: batendo asas. lit: desenho azul, que so aparece virado para a Terra. */
    public final Ease fly = new Ease(0.12F, 0.8F), lit = new Ease(0.05F, 1), bank = new Ease(0.1F, 0.8F);
    @Nullable private Vec3 to, light;
    private int time = 60;

    public EarthshineMoth(EntityType<? extends EarthshineMoth> type, Level level) { super(type, level); xpReward = 1; }

    public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6); }

    /** Direcao da Terra no ceu deste lugar: x e z no chao, y acima do horizonte. Fora da Lua, nulo. */
    @Nullable
    public Vec3 earth() {
        Body here = WorldSense.body(level(), getX(), getZ()), home = Universe.SOL.body("earth");
        if (here == null || home == null || here == home) return null;
        Frames.Placed p = Frames.toSpace(here, getX() - here.originX(), getY(), getZ() - here.originZ(), level().getDayTime());
        Vector3d d = p.rot().transformInverse(new Vector3d(home.pos).sub(p.pos())).normalize();
        return new Vec3(d.x, d.y, d.z);
    }

    @Override
    protected void customServerAiStep() {
        if (tickCount % 20 == getId() % 20) light = findLight();
        time--;
        if (state() == PERCH) {
            setNoGravity(false);
            Vec3 e = earth();
            if (e != null && onGround()) faceYaw((float) (Mth.atan2(e.z, e.x) * Mth.RAD_TO_DEG) - 90, 4);
            boolean scared = nearestPrey(2.5) instanceof Player p && !p.isShiftKeyDown();
            if (scared || time <= 0 || light != null && light.distanceTo(position()) > 5 && random.nextInt(40) == 0) {
                takeOff();
                for (EarthshineMoth m : level().getEntitiesOfClass(EarthshineMoth.class, getBoundingBox().inflate(8), m -> m != this && m.state() == PERCH)) m.time = Math.min(m.time, 2 + random.nextInt(12));
            }
            return;
        }
        // rodeia a luz em voo torto; sem luz, procura outro lugar para pousar
        if (light != null && time > 0) {
            double a = tickCount * 0.12 + getId();
            to = light.add(Math.cos(a) * 1.8, 0.7 + Math.sin(tickCount * 0.21 + getId()) * 0.7, Math.sin(a) * 1.8);
        } else if (to == null || time <= 0 && to.y > getY() + 2) {
            to = spotNear(light != null ? light : position(), 9, 6, 14);
            if (to == null) to = position().add(0, -3, 0);
        }
        Vec3 d = to.subtract(position());
        if (light == null || time <= 0) {
            if (onGround() && stateTime > 20 || d.length() < 0.35) { setState(PERCH); setDeltaMovement(Vec3.ZERO); time = 400 + random.nextInt(900); to = null; return; }
            if (stateTime > 500) to = position().add(0, -4, 0);
            // chega por cima e desce
            if (d.horizontalDistance() > 2) d = d.add(0, 2.2, 0);
        }
        double wob = tickCount * 0.35 + getId() * 2.3;
        Vec3 v = d.normalize().scale(Math.min(0.2, d.length() * 0.15)).add(Math.sin(wob) * 0.03, Math.sin(wob * 1.7) * 0.05, Math.cos(wob * 1.3) * 0.03);
        setDeltaMovement(getDeltaMovement().lerp(v, 0.25));
        Vec3 m = getDeltaMovement();
        if (m.horizontalDistance() > 0.02) faceYaw((float) (Mth.atan2(m.z, m.x) * Mth.RAD_TO_DEG) - 90, 14);
    }

    private void takeOff() {
        setNoGravity(true);
        setState(FLY);
        setDeltaMovement(getDeltaMovement().add(0, 0.18, 0));
        time = 160 + random.nextInt(200);
        to = null;
        sound("flutter", 0.4F, 1);
    }

    /** Luz quente mais perto: na mao de alguem ou num bloco. */
    @Nullable
    private Vec3 findLight() {
        List<Player> held = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(14), p -> p.isHolding(s -> s.is(ModCreatures.WARM_LIGHT_ITEMS)));
        if (!held.isEmpty()) return held.getFirst().getEyePosition();
        return BlockPos.findClosestMatch(blockPosition(), 9, 5, p -> level().getBlockState(p).is(ModCreatures.WARM_LIGHTS)).map(Vec3::atCenterOf).orElse(null);
    }

    @Override
    public void travel(Vec3 input) {
        if (state() != FLY) { super.travel(input); return; }
        if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(true);
    }

    @Override public boolean hurt(DamageSource s, float a) { boolean h = super.hurt(s, a); if (h && !level().isClientSide && state() == PERCH) takeOff(); return h; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public void die(DamageSource s) { setNoGravity(false); super.die(s); }

    @Override
    protected void animate() {
        fly.tick(state() == FLY ? 1 : 0);
        bank.tick(Mth.clamp(-turn.value() * 0.05F, -0.6F, 0.6F));
        if (tickCount % 5 != 0 && tickCount > 1) { lit.tick(facing); return; }
        Vec3 e = earth();
        facing = e == null || e.y < -0.1 ? 0 : Mth.clamp((float) Vec3.directionFromRotation(0, yBodyRot).dot(e.multiply(1, 0, 1).normalize()) * 3 - 2, 0, 1);
        lit.tick(facing);
    }
    private float facing;
}
