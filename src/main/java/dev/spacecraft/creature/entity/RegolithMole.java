package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.SpaceCraft;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Toupeira de Regolito: nada sob o po, poe o focinho para fora e joga para cima o que nao come. Morde quem tapa a saida. */
public class RegolithMole extends SpaceCreature {
    public static final int UNDER = 0, SNIFF = 1, OUT = 2, DIVE = 3;
    public static final int SNIFF_TICKS = 34, DIVE_TICKS = 12;

    /** up: 0 enterrada, 0.35 so o focinho, 1 inteira. star: focinho aberto. */
    public final Ease up = new Ease(0.18F, 0.65F), star = new Ease(0.22F, 0.5F), dig = new Ease(0.2F, 1);

    @Nullable private Vec3 to;
    private int time = 60, gift, bite;
    @Nullable private LivingEntity foe;

    public RegolithMole(EntityType<? extends RegolithMole> type, Level level) { super(type, level); xpReward = 2; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.STEP_HEIGHT, 1.1);
    }

    public boolean isUnder() { return state() == UNDER; }

    @Override
    protected void customServerAiStep() {
        if (gift > 0) gift--;
        if (bite > 0) bite--;
        boolean soft = footing().is(ModCreatures.HOPPER_BURROW);
        switch (state()) {
            case UNDER -> {
                if (!soft && onGround()) { surface(); return; }
                if (to != null) {
                    if (!go(to, 0.11, 12) || !level().getBlockState(blockPosition().below()).is(ModCreatures.HOPPER_BURROW)) to = null;
                    else if (tickCount % 2 == 0) dust(3, 0.25, 0.04);
                } else if (random.nextInt(30) == 0) to = spotNear(position(), 9, 2, 3);
                // alguem parado em cima da saida leva uma mordida
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox(), e -> e != this && !(e instanceof RegolithMole) && !(e instanceof net.minecraft.world.entity.player.Player p && !dev.spacecraft.creature.Steps.prey(p))))
                    if (bite == 0 && e.onGround()) { e.hurt(damageSources().mobAttack(this), (float) attackDamage()); e.push(0, 0.25, 0); e.hurtMarked = true; bite = 40; sound("bite", 0.8F, 1); }
                if (--time <= 0 && nearestPrey(5) == null) surface();
            }
            case SNIFF -> {
                if (stateTime == 1) dust(10, 0.3, 0.1);
                if (nearestPrey(3.5) != null && foe == null) { dive(); return; }
                if (stateTime >= SNIFF_TICKS) {
                    setState(OUT);
                    dust(18, 0.35, 0.15);
                    time = 120 + random.nextInt(160);
                    // de vez em quando vem minerio junto
                    if (gift == 0 && random.nextInt(4) == 0) {
                        Item i = BuiltInRegistries.ITEM.get(SpaceCraft.id("ilmenite"));
                        if (i != net.minecraft.world.item.Items.AIR) { var it = spawnAtLocation(i, 1); if (it != null) it.setDeltaMovement((random.nextDouble() - 0.5) * 0.1, 0.25, (random.nextDouble() - 0.5) * 0.1); }
                        gift = 6000;
                    }
                }
            }
            case OUT -> {
                if (foe != null && foe.isAlive() && distanceTo(foe) < 10 && time > 0) {
                    go(foe.position(), 0.16, 20);
                    if (distanceTo(foe) < 1.3 && bite == 0) { foe.hurt(damageSources().mobAttack(this), (float) attackDamage()); bite = 25; star.kick(0.5F); sound("bite", 0.8F, 1); }
                } else {
                    foe = null;
                    if (nearestPrey(5) != null) time = 0;
                    if (to == null) { if (random.nextInt(40) == 0) to = spotNear(position(), 6, 2, 3); }
                    else if (!go(to, 0.07, 10)) to = null;
                }
                if (--time <= 0 && soft) dive();
            }
            case DIVE -> { dust(5, 0.3, 0.12); if (stateTime >= DIVE_TICKS) { setState(UNDER); time = 160 + random.nextInt(300); to = null; } }
            default -> setState(UNDER);
        }
    }

    private void surface() { setState(SNIFF); setDeltaMovement(0, getDeltaMovement().y, 0); to = null; }
    private void dive() { setState(DIVE); foe = null; sound("dig", 0.8F, 1); }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (isUnder() && s.getDirectEntity() != null) return false;
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide && s.getEntity() instanceof LivingEntity e) { foe = e; time = 100; if (state() == SNIFF) setState(OUT); }
        return hit;
    }

    @Override public boolean isPushable() { return state() == OUT; }
    @Override public boolean isPickable() { return !isUnder() && super.isPickable(); }

    @Override
    protected void animate() {
        up.tick(state() == OUT ? 1 : state() == SNIFF ? 0.38F : -0.05F);
        star.tick(state() == SNIFF ? 0.6F + 0.4F * (float) Math.sin(tickCount * 0.7) : state() == OUT ? 0.35F : 0);
        dig.tick(state() == UNDER || state() == DIVE ? 1 : 0);
        if (tickCount <= 2 && state() == UNDER) up.set(0);
    }
}
