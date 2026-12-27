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
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Raposa do Redemoinho: corre em roda ate levantar um redemoinho, cava de bico na areia e rouba comida da mao de quem se distrai. */
public class DustFox extends SpaceCreature {
    public static final int TROT = 0, AIM = 1, POUNCE = 2, DIG = 3, WHIRL = 4, STEAL = 5, ESCAPE = 6;
    public static final int AIM_TICKS = 18, DIG_TICKS = 50, WHIRL_TICKS = 160;

    /** crouch: mirando. dive: bico para baixo. dig: patas cavando. run: galope. */
    public final Ease crouch = new Ease(0.2F, 0.7F), dive = new Ease(0.25F, 0.7F), dig = new Ease(0.2F, 0.8F), run = new Ease(0.12F, 1), earR = new Ease(0.25F, 0.6F), earL = new Ease(0.25F, 0.6F);
    @Nullable private Vec3 to, eye;
    @Nullable private LivingEntity foe;
    private int wait = 60, bored = 200 + getId() % 400, full, bite;
    private double turn;
    private float earGoalR, earGoalL;

    public DustFox(EntityType<? extends DustFox> type, Level level) { super(type, level); xpReward = 2; }

    public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.STEP_HEIGHT, 1.1); }

    private static boolean food(ItemStack s) { return s.has(DataComponents.FOOD); }

    @Override
    protected void customServerAiStep() {
        if (full > 0) full--;
        if (bite > 0) bite--;
        bored--;
        if (foe != null && (!foe.isAlive() || distanceTo(foe) > 16 || foe instanceof Player p && !Steps.prey(p))) foe = null;
        switch (state()) {
            case AIM -> { if (to != null) face(to.x, to.z, 15); if (stateTime >= AIM_TICKS) leap(); }
            case POUNCE -> {
                if (onGround() && stateTime > 2) { setDiscardFriction(false); setDeltaMovement(Vec3.ZERO); setState(DIG); dust(20, 0.3, 0.15); }
                else if (stateTime > 200) setState(TROT);
            }
            case DIG -> {
                if (stateTime % 3 == 0) dust(5, 0.25, 0.14);
                if (stateTime >= DIG_TICKS) { found(); setState(TROT); wait = 80; to = null; }
            }
            case WHIRL -> whirl();
            case STEAL -> steal();
            case ESCAPE -> {
                if (to == null || !go(to, 0.34, 20)) to = away();
                if (stateTime > 140) { setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); full = 6000; setState(DIG); sound("yip", 0.6F, 1); }
            }
            default -> {
                if (foe != null) {
                    go(foe.position(), 0.27, 20);
                    if (distanceTo(foe) < 1.4 && bite == 0) { foe.hurt(damageSources().mobAttack(this), (float) attackDamage()); bite = 24; Vec3 b = position().subtract(foe.position()).multiply(1, 0, 1).normalize(); setDeltaMovement(b.x * 0.3, 0.2, b.z * 0.3); }
                    return;
                }
                if (full == 0 && tickCount % 10 == 0) { Player p = mark(); if (p != null) { setState(STEAL); return; } }
                if (bored <= 0 && onGround()) { bored = 900 + random.nextInt(900); eye = position(); turn = random.nextDouble() * 6; setState(WHIRL); return; }
                if (nearestPrey(3) != null && to == null) to = away();
                if (to != null) { if (!go(to, 0.14, 12)) { to = null; wait = 20 + random.nextInt(60); } return; }
                if (--wait > 0) return;
                to = spotNear(position(), 9, 4, 5);
                if (random.nextInt(4) == 0 && to != null) {
                    Vec3 d = to.subtract(position()).multiply(1, 0, 1).normalize().scale(3);
                    to = position().add(d);
                    setState(AIM);
                }
            }
        }
    }

    private void leap() {
        double up = Math.sqrt(2 * getGravity() * 1.5), air = 2 * up / Math.max(0.005, getGravity());
        Vec3 d = to == null ? Vec3.directionFromRotation(0, getYRot()).scale(3) : to.subtract(position()).multiply(1, 0, 1);
        setDiscardFriction(true);
        setDeltaMovement(d.x / air, up, d.z / air);
        hasImpulse = true;
        sound("pounce", 0.6F, 1);
        setState(POUNCE);
    }

    /** Roda cada vez mais depressa; a areia sobe em coluna no meio. */
    private void whirl() {
        if (eye == null || stateTime > WHIRL_TICKS || nearestPrey(2.5) != null || horizontalCollision && stateTime > 20) { setState(TROT); return; }
        double k = Math.min(1, stateTime / 60.0), r = 2.2, sp = 0.16 + 0.16 * k;
        turn += sp / r;
        Vec3 at = new Vec3(eye.x + Math.cos(turn) * r, 0, eye.z + Math.sin(turn) * r);
        faceYaw((float) Math.toDegrees(turn + Math.PI / 2) - 90, 30);
        if (onGround()) setDeltaMovement((at.x - getX()) * 0.8, getDeltaMovement().y, (at.z - getZ()) * 0.8);
        if (level() instanceof ServerLevel l && k > 0.3) for (int i = 0; i < 4; i++) {
            double h = random.nextDouble() * 5 * k, a = tickCount * 0.5 + h * 1.6 + i * 1.57, w = 0.5 + h * 0.28;
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, footing()), eye.x + Math.cos(a) * w, eye.y + h, eye.z + Math.sin(a) * w, 1, 0.05, 0.1, 0.05, 0.02);
        }
    }

    @Nullable
    private Player mark() { Player p = nearestPrey(10); return p != null && food(p.getMainHandItem()) && !p.isShiftKeyDown() ? p : null; }

    private void steal() {
        Player p = mark();
        if (p == null || stateTime > 300) { setState(TROT); return; }
        // chega por tras, devagar enquanto a pessoa olha para ela
        boolean seen = p.getLookAngle().dot(position().subtract(p.position()).normalize()) > 0.6;
        if (seen && distanceTo(p) > 3) { face(p.getX(), p.getZ(), 10); if (stateTime % 60 < 40) return; }
        go(p.position(), seen ? 0.1 : 0.2, 16);
        if (distanceTo(p) < 1.5) {
            setItemSlot(EquipmentSlot.MAINHAND, p.getMainHandItem().split(1));
            sound("yip", 0.8F, 1.1F);
            to = away();
            setState(ESCAPE);
        }
    }

    private Vec3 away() {
        Player p = nearestPrey(24);
        Vec3 d = p == null ? new Vec3(random.nextGaussian(), 0, random.nextGaussian()) : position().subtract(p.position()).multiply(1, 0, 1);
        Vec3 s = spotNear(position().add(d.normalize().scale(10)), 4, 5, 6);
        return s == null ? position().add(d.normalize().scale(6)) : s;
    }

    /** As vezes ha coisa velha enterrada: resto de sonda. */
    private void found() {
        if (random.nextInt(12) != 0) return;
        Item[] old = {Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.COPPER_INGOT, Items.REDSTONE, Items.QUARTZ};
        spawnAtLocation(new ItemStack(old[random.nextInt(old.length)], 1 + random.nextInt(2)), 0.3F);
        sound("yip", 0.8F, 1);
    }

    @Override
    public boolean hurt(DamageSource s, float a) {
        boolean h = super.hurt(s, a);
        if (h && !level().isClientSide && s.getEntity() instanceof LivingEntity e) {
            foe = e;
            if (!getMainHandItem().isEmpty()) { spawnAtLocation(getMainHandItem().copy()); setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); }
            setDiscardFriction(false);
            setState(TROT);
        }
        return h;
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    protected void animate() {
        crouch.tick(state() == AIM ? 1 : 0);
        dive.tick(state() == POUNCE ? Mth.clamp((float) -moved.y * 4, -0.7F, 1) : state() == DIG ? 0.75F : 0);
        dig.tick(state() == DIG ? 1 : 0);
        run.tick(Mth.clamp((float) moved.horizontalDistance() * 5 - 0.6F, 0, 1));
        // cada orelha procura som por conta propria, antes da cabeca
        if (random.nextInt(35) == 0) earGoalR = random.nextFloat() * 1.4F - 0.7F;
        if (random.nextInt(35) == 0) earGoalL = random.nextFloat() * 1.4F - 0.7F;
        earR.tick(state() == AIM ? -0.5F : earGoalR);
        earL.tick(state() == AIM ? 0.5F : earGoalL);
    }
}
