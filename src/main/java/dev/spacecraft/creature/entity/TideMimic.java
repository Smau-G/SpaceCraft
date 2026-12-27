package dev.spacecraft.creature.entity;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.Steps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Falso Modulo: parece um pousador antigo, sem bandeira nem pegadas em volta. Quando a visita chega perto, trava as pernas e pisa. */
public class TideMimic extends SpaceCreature implements Enemy {
    public static final int LURK = 0, WAKE = 1, STALK = 2, STOMP = 3, SETTLE = 4;
    public static final int WAKE_TICKS = 32, RISE = 12, STOMP_TICKS = 34, SETTLE_TICKS = 24;

    /** awake: 0 modulo, 1 bicho. fold: dobrado para o salto. hatch: escotilha aberta. eye: olho aceso. */
    public final Ease awake = new Ease(0.10F, 0.7F), fold = new Ease(0.25F, 0.5F), hatch = new Ease(0.2F, 0.6F), eye = new Ease(0.12F, 1);
    private int cooldown;
    private boolean landed;

    public TideMimic(EntityType<? extends TideMimic> type, Level level) { super(type, level); xpReward = 12; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 46).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.ARMOR, 6)
                .add(Attributes.STEP_HEIGHT, 1.2).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void customServerAiStep() {
        if (cooldown > 0) cooldown--;
        Player p = nearestPrey(state() == LURK ? 5 : 20);
        switch (state()) {
            case LURK -> { if (p != null && hasLineOfSight(p)) wake(); }
            case WAKE -> {
                if (stateTime % 7 == 1 && stateTime < 29) { sound("lock", 0.9F, 0.9F + stateTime * 0.01F); dust(5, 0.9, 0.05); }
                if (stateTime >= WAKE_TICKS) setState(STALK);
            }
            case STALK -> {
                if (p == null) { if (stateTime > 100) setState(SETTLE); return; }
                double d = distanceTo(p);
                if (d < 7 && cooldown == 0 && onGround()) { setState(STOMP); landed = false; return; }
                go(p.position(), 0.13, 8);
            }
            case STOMP -> {
                if (p != null && stateTime < RISE) face(p.getX(), p.getZ(), 12);
                if (stateTime == RISE) {
                    // cai onde a visita vai estar; quem muda de rumo escapa
                    double up = Math.sqrt(2 * getGravity() * 2.2), air = 2 * up / Math.max(0.005, getGravity());
                    Vec3 d = p == null ? Vec3.ZERO : Steps.of(p).ahead(p, (int) Math.min(20, air)).subtract(position()).multiply(1, 0, 1);
                    if (d.length() > 8) d = d.normalize().scale(8);
                    setDiscardFriction(true);
                    setDeltaMovement(d.x / air, up, d.z / air);
                    hasImpulse = true;
                    sound("jump", 1, 1);
                }
                if (stateTime > RISE + 2 && onGround() && !landed) {
                    landed = true;
                    setDiscardFriction(false);
                    setDeltaMovement(Vec3.ZERO);
                    dust(50, 1.2, 0.25);
                    sound("stomp", 1.4F, 1);
                    for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.8, 0.3, 0.8), e -> e != this && !(e instanceof TideMimic)))
                        if (e.hurt(damageSources().mobAttack(this), (float) attackDamage())) e.knockback(0.7, getX() - e.getX(), getZ() - e.getZ());
                    stateTime = 200;
                }
                if (landed && stateTime > 214 || stateTime > 500) { setDiscardFriction(false); setState(STALK); cooldown = 40; }
            }
            case SETTLE -> { if (stateTime >= SETTLE_TICKS) setState(LURK); }
            default -> setState(LURK);
        }
    }

    private void wake() { setState(WAKE); sound("wake", 1.2F, 1); }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide && (state() == LURK || state() == SETTLE)) wake();
        return hit;
    }

    /** O circuito e de outra parte do mod; sem ela, cai so o ouro da tabela. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel l, DamageSource s, boolean player) {
        super.dropCustomDeathLoot(l, s, player);
        Item i = BuiltInRegistries.ITEM.get(SpaceCraft.id("basic_circuit"));
        if (i != Items.AIR && random.nextFloat() < 0.25F) spawnAtLocation(i);
    }

    /** Parado e modulo: nem nome, nem empurrao, nem som. */
    @Override public boolean isPushable() { return false; }
    @Override public void playAmbientSound() { if (state() == STALK) super.playAmbientSound(); }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    protected void animate() {
        boolean on = state() != LURK && state() != SETTLE;
        awake.tick(on ? 1 : 0);
        fold.tick(state() == STOMP && stateTime < RISE ? 1 : state() == STOMP && !onGround() ? -0.7F : 0);
        if (state() == STOMP && stateTime > RISE + 4 && onGround() && fold.value() < -0.2F) fold.kick(0.7F);
        hatch.tick(state() == STOMP ? 1 : on ? 0.35F + 0.15F * (float) Math.sin(tickCount * 0.12) : 0);
        eye.tick(on && (state() != WAKE || stateTime > 18) ? 1 : 0);
        if (tickCount <= 2 && !on) awake.set(0);
    }
}
