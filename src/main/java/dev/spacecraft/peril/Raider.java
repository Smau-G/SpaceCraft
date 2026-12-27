package dev.spacecraft.peril;

import dev.spacecraft.core.Universe;
import dev.spacecraft.creature.Ease;
import dev.spacecraft.ship.ShipEntity;
import dev.spacecraft.world.ModWorld;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Saqueador e Capitao: flutuam com jatos no traje, atiram rebites de longe e recuam quando apanham. */
public class Raider extends VoidCreature implements Enemy {
    public static final int IDLE = 0, FIGHT = 1, AIM = 2, SWING = 3, RETREAT = 4, BOARDING = 5;
    /** Tempo de macarico ate abrir a nave. */
    private static final int CUT = 140;
    public final Ease aiming = new Ease(0.15F, 0.8F), swing = new Ease(0.3F, 0.5F), lean = new Ease(0.08F, 0.9F);
    @Nullable RaiderSkiff skiff;
    private int cool = 30, side = 1, cut;
    private boolean robbed;
    private int blocked;
    private Vec3 home;

    public Raider(EntityType<? extends Raider> t, Level l) { super(t, l); xpReward = captain() ? 40 : 10; }
    public final boolean captain() { return getType() == Peril.RAIDER_CAPTAIN.get(); }

    public static AttributeSupplier.Builder attributes(boolean captain) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, captain ? 80 : 26).add(Attributes.ARMOR, captain ? 10 : 5)
                .add(Attributes.ATTACK_DAMAGE, captain ? 8 : 4).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, captain ? 0.6 : 0);
    }

    @Override protected boolean staysInSpace() { return false; }

    @Override protected void customServerAiStep() {
        if (home == null) home = position();
        if (cool > 0) cool--;
        if (ship() != null) { board(ship()); return; }
        Player p = nearestPrey(state() == IDLE ? 26 : 48);
        if (p == null) {
            if (state() != IDLE) setState(IDLE);
            steer(home.add(Math.sin(tickCount * 0.02 + getId()) * 1.2, Math.sin(tickCount * 0.031) * 0.4, 0), 0.08, 0.05);
            if (tickCount % 90 == 0) faceYaw(getYRot() + random.nextInt(120) - 60, 60);
            return;
        }
        Vec3 d = p.getEyePosition().subtract(getEyePosition());
        double r = d.length();
        aim(d, 14);
        if (state() == IDLE) { setState(FIGHT); voice("alert", "suit.radio_click", 1.4F, 0.7F); }
        if (hasLineOfSight(p)) blocked = 0;
        else if (++blocked > 60 && r < 24 && blocked % 12 == 0) breach(d);
        if (tickCount % 80 == 0) side = random.nextBoolean() ? 1 : -1;
        Vec3 out = d.normalize().scale(-1), across = new Vec3(-out.z, 0.15 * side, out.x).scale(side);
        double keep = captain() ? 2.2 : 8.5;
        // preso numa parede que nao se corta: contorna um pouco e tenta de outro lado
        if (blocked > 60) { steer(blocked % 240 < 150 ? p.position() : position().add(across.scale(6)).add(0, 2, 0), 0.2, 0.08); return; }
        switch (state()) {
            case AIM -> {
                steer(position(), 0, 0.1);
                if (stateTime == 14) {
                    Vec3 lead = d.add(p.getDeltaMovement().scale(r / 1.6));
                    if (captain()) for (int i = -1; i <= 1; i++) shoot(lead.yRot(i * 0.12F), 4);
                    else shoot(lead, 3);
                    voice("shoot", "ship.damage", 1.2F, 1.8F);
                    setDeltaMovement(getDeltaMovement().add(out.scale(0.10)));
                }
                if (stateTime > 24) { cool = captain() ? 70 : 34 + random.nextInt(20); setState(FIGHT); }
            }
            case SWING -> {
                steer(p.position(), 0.35, 0.15);
                if (stateTime == 7 && r < 3.2 && doHurtTarget(p) && captain()) {
                    // a garra puxa para perto
                    p.push(out.x * 0.5, out.y * 0.3, out.z * 0.5);
                    p.hurtMarked = true;
                }
                if (stateTime > 16) { cool = 20; setState(FIGHT); }
            }
            case RETREAT -> {
                steer(p.position().add(out.scale(20)).add(across.scale(6)), 0.34, 0.08);
                if (stateTime > 60) setState(FIGHT);
            }
            default -> {
                steer(p.position().add(out.scale(keep)).add(across.scale(captain() ? 1 : 4)), captain() ? 0.3 : 0.26, 0.07);
                if (cool == 0) {
                    if (r < 2.8) { setState(SWING); voice("swing", "suit.jet", 1, 1.4F); }
                    else if (r < 34 && hasLineOfSight(p)) setState(AIM);
                }
                if (!captain() && getHealth() < 9 && random.nextInt(50) == 0) setState(RETREAT);
            }
        }
    }

    /** Parede de nave perdida no caminho: abre a macarico. So corta casco morto, nunca o que o jogador construiu com outros blocos. */
    private void breach(Vec3 d) {
        if (!net.neoforged.neoforge.event.EventHooks.canEntityGrief(level(), this)) return;
        var hit = level().clip(new net.minecraft.world.level.ClipContext(getEyePosition(), getEyePosition().add(d.normalize().scale(3)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || !WreckBlocks.hull(level().getBlockState(hit.getBlockPos()))) return;
        level().destroyBlock(hit.getBlockPos(), false, this);
        // um homem precisa de dois blocos de altura
        var low = hit.getBlockPos().below();
        if (WreckBlocks.hull(level().getBlockState(low))) level().destroyBlock(low, false, this);
        ((net.minecraft.server.level.ServerLevel) level()).sendParticles(ParticleTypes.LAVA, hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, 4, 0.2, 0.2, 0.2, 0.1);
        voice("cut", "machine.crusher", 0.9F, 1.6F);
    }

    /** Sai da Gralha preso ao referencial da nave quebrada, que ainda pode estar a deriva. */
    final void board(RaiderSkiff from, ShipEntity s) { skiff = from; follow(s); relV = Vec3.ZERO; setState(BOARDING); }

    /** Vai ate o casco, corta a porta, leva a carga e volta. Se o piloto sair para brigar, briga. */
    private void board(ShipEntity s) {
        if (!(s.pilot() instanceof net.minecraft.server.level.ServerPlayer p) || skiff == null || !skiff.isAlive()) { release(); setState(FIGHT); home = position(); return; }
        if (robbed) {
            Vec3 to = skiff.position().subtract(s.position()).add(0, 0.6, 0);
            steer(to, 0.35, 0.1);
            aim(to.subtract(rel), 12);
            if (rel.distanceTo(to) < 2.5 || stateTime > 900) discard();
            return;
        }
        double a = getId() * 2.4;
        Vec3 hatch = new Vec3(Math.cos(a) * (s.getBbWidth() * 0.32), s.getBbHeight() * 0.75, Math.sin(a) * (s.getBbWidth() * 0.32));
        steer(hatch, 0.35, 0.1);
        Vec3 in = new Vec3(0, s.getBbHeight() * 0.4, 0).subtract(rel);
        aim(in, 14);
        if (rel.distanceTo(hatch) > 1) return;
        if (cut++ == 0 && captainOrFirst()) skiff.say(s, "spacecraft.raider.cutting", net.minecraft.ChatFormatting.RED);
        if (cut % 3 == 0) {
            Vec3 at = getEyePosition().add(in.normalize().scale(0.9));
            ((net.minecraft.server.level.ServerLevel) level()).sendParticles(ParticleTypes.LAVA, at.x, at.y - 0.4, at.z, 1, 0.05, 0.05, 0.05, 0.05);
            ((net.minecraft.server.level.ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y - 0.4, at.z, 3, 0.05, 0.05, 0.05, 0.3);
        }
        if (cut % 24 == 1) voice("cut", "machine.crusher", 0.9F, 1.6F);
        if (cut < CUT && !skiff.looted) return;
        robbed = true;
        if (skiff.looted) return;
        skiff.looted = true;
        int n = skiff.rob(p, RaiderSkiff.TRIBUTE + 1);
        skiff.say(s, n > 0 ? "spacecraft.raider.robbed" : "spacecraft.raider.empty", net.minecraft.ChatFormatting.GOLD);
    }
    private boolean captainOrFirst() { return skiff.first(this); }
    @Override protected boolean slips() { return false; }

    /** Saida do cano na pose de mira. */
    private void shoot(Vec3 dir, float dmg) {
        Vec3 f = dir.normalize(), right = new Vec3(-f.z, 0, f.x).normalize();
        Bolt.shoot(this, null, getEyePosition().add(right.scale(0.32)).add(f.scale(0.9)).add(0, -0.25, 0), f.scale(1.5).add(random.nextGaussian() * 0.03, random.nextGaussian() * 0.03, random.nextGaussian() * 0.03), dmg);
    }

    @Override public void die(DamageSource s) { super.die(s); }

    public boolean floating() { return level().dimension() == ModWorld.COSMOS && Universe.isSpace(getZ()); }

    @Override protected void animate() {
        aiming.tick(state() == AIM || state() == BOARDING ? 1 : state() == FIGHT ? 0.55F : 0);
        swing.tick(state() == SWING && stateTime < 8 ? 1 : 0);
        double yaw = Math.toRadians(yBodyRot), ahead = -Math.sin(yaw) * moved.x + Math.cos(yaw) * moved.z;
        lean.tick((float) (ahead * 1.6));
        if (moved.lengthSqr() > 0.004 && tickCount % 2 == 0) {
            Vec3 b = Vec3.directionFromRotation(0, yBodyRot).scale(-0.35);
            level().addParticle(ParticleTypes.SNOWFLAKE, getX() + b.x, getY() + 1, getZ() + b.z, -moved.x * 0.5, -moved.y * 0.5 - 0.02, -moved.z * 0.5);
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); }
}
