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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;

/** Presudo do Olimpo: sobe o vulcao devagar e raspa cobalto da rocha. Atacado, desce em carga e nao consegue parar nem virar. */
public class OlympusTusker extends SpaceCreature {
    public static final int WALK = 0, SCRAPE = 1, WARN = 2, CHARGE = 3, STUN = 4;
    public static final int WARN_TICKS = 42, SCRAPE_TICKS = 110, STUN_TICKS = 70;

    /** clash: presas batendo. lean: corpo jogado na carga. daze: tonto. scrape: raspando. */
    public final Ease clash = new Ease(0.35F, 0.45F), lean = new Ease(0.08F, 0.8F), daze = new Ease(0.06F, 0.9F), scrape = new Ease(0.08F, 1);
    @Nullable private LivingEntity foe;
    @Nullable private Vec3 to;
    private int wait, ore = 600, cooldown;
    private double speed;
    private float stepped;
    private final java.util.Set<Integer> struck = new java.util.HashSet<>();

    public OlympusTusker(EntityType<? extends OlympusTusker> type, Level level) { super(type, level); xpReward = 20; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 140).add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.6);
    }

    @Override
    protected void customServerAiStep() {
        if (cooldown > 0) cooldown--;
        ore--;
        if (foe != null && (!foe.isAlive() || distanceTo(foe) > 48 || foe instanceof Player p && !Steps.prey(p))) foe = null;
        switch (state()) {
            case WARN -> {
                if (foe != null) face(foe.getX(), foe.getZ(), 5);
                if (stateTime % 13 == 6 && stateTime < 34) { sound("charge", 1.6F, 0.9F); level().broadcastEntityEvent(this, (byte) 73); }
                if (stateTime >= WARN_TICKS) { speed = 0.1; struck.clear(); setState(CHARGE); }
            }
            case CHARGE -> charge();
            case STUN -> { if (stateTime >= STUN_TICKS) { setState(WALK); cooldown = 40; } }
            case SCRAPE -> {
                if (stateTime % 12 == 0) { dust(12, 1, 0.1); sound("stomp", 0.6F, 1.4F); }
                if (stateTime >= SCRAPE_TICKS) {
                    if (ore <= 0) {
                        ore = 24000;
                        Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(3);
                        level().addFreshEntity(new ItemEntity(level(), getX() + f.x, getY() + 0.5, getZ() + f.z, new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(dev.spacecraft.SpaceCraft.id("raw_cobalt")), 1 + random.nextInt(3))));
                    }
                    setState(WALK);
                }
            }
            default -> {
                if (foe != null && cooldown == 0) { setState(WARN); return; }
                if (to == null) {
                    if (--wait > 0) return;
                    if (random.nextInt(5) == 0) { setState(SCRAPE); wait = 60; return; }
                    // sempre um pouco mais alto do que esta
                    for (int i = 0; i < 6; i++) { Vec3 s = spotNear(position(), 16, 10, 6); if (s != null && (to == null || s.y > to.y)) to = s; }
                    wait = 80;
                } else if (!go(to, 0.055, 1.6F) || random.nextInt(900) == 0) to = null;
                step(2.6F, 0.5F);
            }
        }
    }

    /** So acelera; o corpo pesado vira um grau por vez. Quem sai de lado escapa, e a parede o para. */
    private void charge() {
        speed = Math.min(0.62, speed + 0.022);
        if (foe != null && stateTime < 45) face(foe.getX(), foe.getZ(), 1.3F);
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        double before = moved.horizontalDistance();
        if (stateTime > 12 && horizontalCollision && before < speed * 0.4) {
            boolean hard = speed > 0.35;
            speed = 0;
            dust(80, 1.8, 0.3);
            sound("crash", 2, 1);
            setDeltaMovement(-f.x * 0.2, 0.15, -f.z * 0.2);
            setState(hard ? STUN : WALK);
            return;
        }
        setDeltaMovement(f.x * speed, getDeltaMovement().y, f.z * speed);
        step(3.4F, 1.2F);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3).move(f.scale(0.6)), e -> e != this && !(e instanceof OlympusTusker)))
            if (struck.add(e.getId()) && e.hurt(damageSources().mobAttack(this), (float) attackDamage())) {
                Vec3 side = new Vec3(-f.z, 0, f.x).scale(e.position().subtract(position()).dot(new Vec3(-f.z, 0, f.x)) > 0 ? 1 : -1);
                e.push(f.x * 0.7 + side.x * 0.6, 0.5 * Math.sqrt(Math.min(1, Math.max(0.05, worldGravity()))), f.z * 0.7 + side.z * 0.6);
                e.hurtMarked = true;
            }
        // passou do alvo: escorrega ate perder a forca
        if (stateTime > 90 || stateTime > 45 && foe != null && foe.position().subtract(position()).dot(f) < -4) { speed = 0; cooldown = 60; setState(WALK); dust(30, 1.5, 0.15); if (random.nextInt(3) == 0) foe = null; }
    }

    /** Uma passada a cada tantos blocos: poeira e tranco no chao. */
    private void step(float every, float loud) {
        stepped += (float) moved.horizontalDistance();
        if (stepped < every / 2 || !onGround()) return;
        stepped = 0;
        dust(10, 1.2, 0.08);
        sound("stomp", loud, 1);
    }

    @Override
    public boolean hurt(DamageSource s, float a) {
        if (state() == STUN) a *= 1.6F;
        boolean h = super.hurt(s, a);
        if (h && !level().isClientSide && s.getEntity() instanceof LivingEntity e) foe = e;
        return h;
    }

    @Override public void handleEntityEvent(byte id) { if (id == 73) clash.kick(0.6F); else super.handleEntityEvent(id); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    protected void animate() {
        clash.tick(0);
        lean.tick(state() == CHARGE ? 1 : 0);
        daze.tick(state() == STUN ? 1 : 0);
        scrape.tick(state() == SCRAPE ? 1 : 0);
    }
}
