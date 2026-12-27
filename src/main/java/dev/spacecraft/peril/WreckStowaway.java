package dev.spacecraft.peril;

import dev.spacecraft.creature.Ease;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Clandestino: mora em nave perdida, dobrado num canto. Ronda no escuro e so corre quando nao ha luz nele.
 * Luz forte o prende onde esta; se durar, ele foge. Por isso lampada vale mais que espada.
 */
public class WreckStowaway extends VoidCreature implements Enemy {
    public static final int FOLDED = 0, PROWL = 1, FROZEN = 2, RUSH = 3, STRIKE = 4, FLEE = 5;
    public static final int BRIGHT = 9;
    public final Ease unfold = new Ease(0.05F, 0.75F), bloom = new Ease(0.10F, 0.6F), strike = new Ease(0.35F, 0.5F), crawl = new Ease(0.1F, 1);
    private Vec3 home, spot;
    private Path path;
    private int calm, lit;

    public WreckStowaway(EntityType<? extends WreckStowaway> t, Level l) { super(t, l); xpReward = 25; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 44).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.FLYING_SPEED, 0.6);
    }

    @Override protected PathNavigation createNavigation(Level l) {
        FlyingPathNavigation n = new FlyingPathNavigation(this, l);
        n.setCanPassDoors(true);
        return n;
    }

    private boolean lit() {
        BlockPos at = BlockPos.containing(getEyePosition());
        return Math.max(level().getBrightness(LightLayer.BLOCK, at), level().getBrightness(LightLayer.BLOCK, blockPosition())) >= BRIGHT;
    }

    @Override protected void customServerAiStep() {
        if (home == null) home = position();
        if (calm > 0) calm--;
        boolean bright = lit();
        Player p = nearestPrey(state() == FOLDED ? 9 : 34);
        lit = bright ? lit + 1 : 0;
        switch (state()) {
            case FOLDED -> {
                setDeltaMovement(Vec3.ZERO);
                if (p != null && calm == 0) { setState(PROWL); voice("tap", "ship.hull_creak", 1.5F, 1.5F); }
            }
            case PROWL -> {
                if (p == null) { if (stateTime > 400) toBed(); else go(home, 0.10); return; }
                if (bright) { freeze(); return; }
                double r = distanceTo(p);
                boolean seen = watched(p);
                // nao olhado chega perto; olhado para num canto a uns 9 blocos
                if (r > 9 || !seen) go(p.position(), seen ? 0.08 : 0.15); else setDeltaMovement(getDeltaMovement().scale(0.7));
                if (stateTime % 70 == 35) voice("tap", "ship.hull_creak", 1.2F, 1.6F);
                if (r < 11 && hasLineOfSight(p) && stateTime > 60 && (!seen || stateTime > 200)) { setState(RUSH); voice("scream", "entity.tube_stalker.charge", 2.2F, 1.5F); }
            }
            case FROZEN -> {
                setDeltaMovement(getDeltaMovement().scale(0.5));
                if (p != null) aim(p.getEyePosition().subtract(getEyePosition()), 4);
                if (!bright && stateTime > 15) setState(p == null ? PROWL : RUSH);
                else if (lit > 70) { setState(FLEE); voice("hurt", "entity.shade_wisp.hurt", 1.6F, 0.8F); spot = null; }
            }
            case RUSH -> {
                if (p == null || stateTime > 160) { setState(PROWL); return; }
                if (bright && distanceTo(p) > 2.4) { freeze(); return; }
                go(p.position(), 0.42);
                aim(p.getEyePosition().subtract(getEyePosition()), 20);
                if (distanceTo(p) < 2.3) setState(STRIKE);
            }
            case STRIKE -> {
                setDeltaMovement(getDeltaMovement().scale(0.6));
                if (p == null) { setState(PROWL); return; }
                aim(p.getEyePosition().subtract(getEyePosition()), 20);
                if (stateTime == 8 && distanceTo(p) < 3 && doHurtTarget(p)) voice("bite", "entity.dune_maw.bite", 1.2F, 1.7F);
                if (stateTime > 18) { if (random.nextInt(3) == 0) { setState(FLEE); spot = null; } else setState(RUSH); }
            }
            default -> {
                if (spot == null) spot = darkCorner(p);
                go(spot, 0.34);
                if (stateTime > 120 || position().distanceTo(spot) < 1.5) toBed();
            }
        }
    }

    private void freeze() { setState(FROZEN); voice("tap", "entity.shade_wisp.hurt", 1, 1.3F); }
    private void toBed() { calm = 160 + random.nextInt(200); setState(FOLDED); }

    private static boolean watched(Player p, Vec3 at) { return p.getViewVector(1).dot(at.subtract(p.getEyePosition()).normalize()) > 0.55; }
    private boolean watched(Player p) { return watched(p, getEyePosition()) && hasLineOfSight(p); }

    /** O canto mais escuro por perto, longe de quem acendeu a luz. */
    private Vec3 darkCorner(Player from) {
        Vec3 best = home;
        double bs = -1e9;
        for (int i = 0; i < 40; i++) {
            BlockPos b = blockPosition().offset(random.nextInt(25) - 12, random.nextInt(9) - 4, random.nextInt(25) - 12);
            if (!level().getBlockState(b).isAir() || !level().getBlockState(b.above()).isAir()) continue;
            double s = -level().getBrightness(LightLayer.BLOCK, b) * 2 + (from == null ? 0 : Math.min(16, from.position().distanceTo(b.getCenter())))
                    + (level().getBlockState(b.below()).isAir() ? -3 : 0) - (level().canSeeSky(b) ? 12 : 0);
            if (s > bs) { bs = s; best = b.getBottomCenter(); }
        }
        return best;
    }

    /** Segue um caminho por dentro da nave; nao atravessa parede. */
    private void go(Vec3 to, double speed) {
        if (path == null || path.isDone() || tickCount % 15 == 0) path = getNavigation().createPath(to.x, to.y, to.z, 0);
        Vec3 next = to;
        if (path != null && !path.isDone()) {
            next = path.getNextEntityPos(this);
            if (next.distanceTo(position()) < 0.7) { path.advance(); if (!path.isDone()) next = path.getNextEntityPos(this); }
        }
        Vec3 d = next.subtract(position());
        if (d.length() < 0.1) { setDeltaMovement(getDeltaMovement().scale(0.6)); return; }
        setDeltaMovement(getDeltaMovement().lerp(d.normalize().scale(speed), 0.25));
        aim(getDeltaMovement(), 14);
    }

    @Override public boolean hurt(DamageSource s, float a) {
        boolean ok = super.hurt(s, a);
        if (ok && !level().isClientSide && state() == FOLDED) setState(RUSH);
        return ok;
    }

    @Override protected boolean staysInSpace() { return false; }
    @Override protected float rollTarget() { return 0; }
    /** Mora aqui: nao some por distancia. */
    @Override public boolean removeWhenFarAway(double d) { return false; }

    @Override protected void animate() {
        int s = state();
        unfold.tick(s == FOLDED ? 0 : 1);
        bloom.tick(s == RUSH || s == STRIKE ? 1 : s == FROZEN ? 0.45F : 0);
        strike.tick(s == STRIKE && stateTime > 3 && stateTime < 11 ? 1 : 0);
        crawl.tick((float) moved.length());
    }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); if (home != null) { t.putDouble("HomeX", home.x); t.putDouble("HomeY", home.y); t.putDouble("HomeZ", home.z); } }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); if (t.contains("HomeX")) home = new Vec3(t.getDouble("HomeX"), t.getDouble("HomeY"), t.getDouble("HomeZ")); }
}
