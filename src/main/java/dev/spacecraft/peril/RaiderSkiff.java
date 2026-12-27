package dev.spacecraft.peril;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.hangar.ShipDamage;
import dev.spacecraft.ship.ShipEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Gralha: a nave dos saqueadores. Pede a carga pelo radio; quem nao paga leva rebite, e nave quebrada e abordada. */
public class RaiderSkiff extends VoidCreature implements Enemy {
    public static final int CRUISE = 0, APPROACH = 1, HAIL = 2, ATTACK = 3, BOARD = 4, AWAY = 5;
    public static final int HAIL_TIME = 300, TRIBUTE = 3;

    public final Ease thrust = new Ease(0.08F, 1), recoil = new Ease(0.25F, 0.5F), claw = new Ease(0.06F, 0.8F);
    private final SimpleContainer loot = new SimpleContainer(9);
    private int side = 1, burst, sincePass;
    private boolean paid, captain;
    private final List<java.util.UUID> crew = new ArrayList<>();
    private Vec3 goal;

    public RaiderSkiff(EntityType<? extends RaiderSkiff> t, Level l) { super(t, l); xpReward = 30; side = random.nextBoolean() ? 1 : -1; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 90).add(Attributes.ARMOR, 8).add(Attributes.FOLLOW_RANGE, 220).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    /** A nave do Capitao: mais casco e mais gente. */
    public void setCaptain() {
        captain = true;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
        setHealth(160);
    }

    @Override protected double topSpeed() { return 2.1; }
    @Override protected float rollTarget() { return state() == ATTACK ? net.minecraft.util.Mth.clamp(-turn.value() * 6, -50, 50) : super.rollTarget(); }

    @Override protected void customServerAiStep() {
        ShipEntity s = ship();
        switch (state()) {
            case APPROACH -> {
                if (s == null) { setState(CRUISE); return; }
                Vec3 at = post(s, 16);
                steer(at, 1.2, 0.05);
                aim(relV.lengthSqr() > 0.02 ? relV : rel.scale(-1), 5);
                if (stateTime % 60 == 10) voice("engine", "alarm.proximity", 2, 0.8F);
                if (rel.distanceTo(at) < 7) { setState(HAIL); hail(s); }
            }
            case HAIL -> {
                if (s == null) { setState(CRUISE); return; }
                steer(post(s, 14), 0.8, 0.05);
                aim(rel.scale(-1), 5);
                if (stateTime == HAIL_TIME / 2) say(s, "spacecraft.raider.hurry", ChatFormatting.GOLD);
                if (paid) { say(s, "spacecraft.raider.thanks", ChatFormatting.GOLD); setState(AWAY); }
                else if (stateTime > HAIL_TIME) { say(s, "spacecraft.raider.refused", ChatFormatting.RED); setState(ATTACK); }
            }
            case ATTACK -> attack(s);
            case BOARD -> board(s);
            case AWAY -> {
                if (stateTime == 1) {
                    release();
                    goal = position().add(Vec3.directionFromRotation(getXRot(), getYRot() + 180).scale(700));
                    leaveIn(500);
                }
                if (goal != null) steer(goal, 1.8, 0.03);
                aim(getDeltaMovement(), 4);
            }
            default -> {
                if (goal == null || goal.distanceTo(position()) < 10) goal = position().add((random.nextDouble() - 0.5) * 200, (random.nextDouble() - 0.5) * 30, (random.nextDouble() - 0.5) * 200);
                steer(goal, 0.6, 0.03);
                aim(getDeltaMovement(), 3);
                if (tickCount % 20 == 0) { ShipEntity n = nearestShip(230); if (n != null) {
                    // cada uma toma um lado
                    for (RaiderSkiff o : level().getEntitiesOfClass(RaiderSkiff.class, n.getBoundingBox().inflate(230))) if (o != this && o.ship() == n) side = -o.side;
                    follow(n);
                    setState(APPROACH);
                } }
            }
        }
    }

    /** Lugar ao lado do nariz, onde o piloto ve. */
    private Vec3 post(ShipEntity s, double d) {
        var f = s.rot().transform(new org.joml.Vector3f(side * 0.62F, 0.12F, -0.8F));
        return new Vec3(f.x, f.y, f.z).normalize().scale(d);
    }

    private void hail(ShipEntity s) {
        voice("radio", "suit.radio_click", 2, 0.8F);
        say(s, captain ? "spacecraft.raider.hail_captain" : "spacecraft.raider.hail_" + (1 + random.nextInt(3)), ChatFormatting.GOLD);
        if (s.pilot() instanceof ServerPlayer p) p.sendSystemMessage(Component.translatable("spacecraft.raider.pay", TRIBUTE)
                .setStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW).withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/gralha pagar"))));
    }

    void say(ShipEntity s, String key, ChatFormatting c) {
        if (s.pilot() instanceof ServerPlayer p) {
            p.sendSystemMessage(Component.translatable("spacecraft.raider.radio", Component.translatable(key)).withStyle(c));
            p.playNotifySound(Peril.sound("suit.radio_click"), net.minecraft.sounds.SoundSource.HOSTILE, 1, 0.8F);
        }
    }

    /** Eles escolhem o que levam: as pilhas mais raras primeiro. Devolve quantas levaram. */
    int takeTribute(Player p) {
        if (state() != HAIL || ship() == null || ship().pilot() != p) return 0;
        int n = rob(p, TRIBUTE);
        paid = n > 0;
        return n;
    }

    /** A companheira ja recebeu: esta tambem vai embora. */
    void settle() { if (state() == HAIL || state() == APPROACH) paid = true; }
    boolean first(Raider r) { return !crew.isEmpty() && crew.get(0).equals(r.getUUID()); }

    /** Uma vez por Gralha: quem corta primeiro enche os bracos de todos. */
    boolean looted;

    int rob(Player p, int stacks) {
        var inv = p.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inv.items.size(); i++) if (!inv.items.get(i).isEmpty()) slots.add(i);
        slots.sort((a, b) -> worth(inv.items.get(b)) - worth(inv.items.get(a)));
        int n = 0;
        for (int i : slots) {
            if (n >= stacks) break;
            ItemStack left = loot.addItem(inv.items.get(i).copy());
            if (left.getCount() == inv.items.get(i).getCount()) break;
            inv.items.set(i, left);
            n++;
        }
        return n;
    }

/** Coisa rara, encantada, pedra preciosa e metal valem; terra e pedregulho nao. */
    private static int worth(ItemStack s) {
        boolean shiny = s.is(net.neoforged.neoforge.common.Tags.Items.GEMS) || s.is(net.neoforged.neoforge.common.Tags.Items.INGOTS) || s.is(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS)
                || s.is(net.neoforged.neoforge.common.Tags.Items.STORAGE_BLOCKS) || s.isDamageableItem();
        return s.getRarity().ordinal() * 200 + (s.isEnchanted() ? 160 : 0) + (shiny ? 100 : 0) + (s.is(net.neoforged.neoforge.common.Tags.Items.GEMS) ? 60 : 0) + Math.min(64, s.getCount());
    }

    private void attack(ShipEntity s) {
        if (s == null) { setState(CRUISE); return; }
        if (getHealth() < getMaxHealth() * 0.2F && !captain) { say(s, "spacecraft.raider.flee", ChatFormatting.GOLD); setState(AWAY); return; }
        if (ShipDamage.disabled(s)) { say(s, "spacecraft.raider.board", ChatFormatting.RED); setState(BOARD); return; }
        // rasantes: mergulha, passa por perto e volta pelo outro lado
        sincePass++;
        double a = tickCount * 0.035 * side, r = 26 + Math.sin(tickCount * 0.09) * 12;
        steer(new Vec3(Math.cos(a) * r, 6 * Math.sin(a * 2.3), Math.sin(a) * r), 0.95, 0.06);
        aim(rel.scale(-1).add(relV.scale(6)), 7);
        if (sincePass > 200) { sincePass = 0; side = -side; }
        if (tickCount % 60 == 0) burst = 3;
        if (burst > 0 && tickCount % 5 == 0) {
            burst--;
            Vec3 nose = Vec3.directionFromRotation(getXRot(), getYRot()), from = position().add(0, 0.6, 0).add(nose.scale(2.6));
            Vec3 to = s.position().add(0, s.getBbHeight() / 2, 0).subtract(from).normalize();
            if (nose.dot(to) > 0.6) {
                Bolt.shoot(this, s, from, to.scale(1.7).add(random.nextGaussian() * 0.05, random.nextGaussian() * 0.05, random.nextGaussian() * 0.05), 2);
                voice("shoot", "ship.damage", 1.6F, 1.7F);
                level().broadcastEntityEvent(this, (byte) 70);
            } else burst = 0;
        }
    }

    private void board(ShipEntity s) {
        if (s == null) { setState(CRUISE); return; }
        steer(post(s, 9), 0.4, 0.05);
        aim(rel.scale(-1), 4);
        if (stateTime == 60) for (int i = 0, n = captain ? 3 : 2; i < n; i++) {
            Raider r = (captain && i == 0 ? Peril.RAIDER_CAPTAIN : Peril.RAIDER).get().create(level());
            if (r == null) continue;
            Vec3 at = position().add(random.nextGaussian(), 1.5 + i * 0.6, random.nextGaussian());
            r.moveTo(at.x, at.y, at.z, getYRot(), 0);
            level().addFreshEntity(r);
            r.board(this, s);
            crew.add(r.getUUID());
            playSound(Peril.sound("machine.airlock_open"), 1.5F, 0.9F);
        }
        if (stateTime > 80 && stateTime % 20 == 0 && crew.stream().noneMatch(u -> ((ServerLevel) level()).getEntity(u) instanceof Raider r && r.isAlive())) setState(AWAY);
        if (stateTime > 2400) setState(AWAY);
    }

    @Override public boolean hurt(DamageSource src, float amount) {
        boolean ok = super.hurt(src, amount);
        // atirar no meio da conversa encerra a conversa
        if (ok && !level().isClientSide && (state() == HAIL || state() == APPROACH) && src.getEntity() instanceof Player) setState(ATTACK);
        return ok;
    }

    @Override public void die(DamageSource s) { release(); super.die(s); }

    @Override protected void tickDeath() {
        if (level() instanceof ServerLevel l && deathTime % 5 == 0) l.sendParticles(ParticleTypes.EXPLOSION, getRandomX(0.8), getRandomY(), getRandomZ(0.8), 1, 0, 0, 0, 0);
        if (++deathTime < 50 || level().isClientSide) return;
        ServerLevel l = (ServerLevel) level();
        l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 2, 1, 1, 1, 0);
        l.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1, getZ(), 40, 1.5, 1, 1.5, 0.4);
        playSound(Peril.sound("meteor.impact"), 5, 0.9F);
        // o que roubaram volta para quem derrubou
        for (ItemStack i : loot.removeAllItems()) spawnAtLocation(i);
        remove(RemovalReason.KILLED);
    }

    @Override public void handleEntityEvent(byte id) { if (id == 70) recoil.kick(-0.5F); else super.handleEntityEvent(id); }

    @Override protected void animate() {
        int s = state();
        thrust.tick(s == HAIL || s == BOARD ? 0.25F : s == ATTACK || s == AWAY ? 1.15F : 0.8F);
        claw.tick(s == BOARD ? 1 : 0);
        recoil.tick(0);
        if (deathTime > 0 || getHealth() < getMaxHealth() * 0.4F) level().addParticle(ParticleTypes.LARGE_SMOKE, getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0, 0);
    }

    @Override public boolean removeWhenFarAway(double d) { return loot.isEmpty() && super.removeWhenFarAway(d); }
    @Override public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("Captain", captain);
        t.put("Loot", loot.createTag(registryAccess()));
    }
    @Override public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.getBoolean("Captain")) { float h = getHealth(); setCaptain(); setHealth(h); }
        loot.fromTag(t.getList("Loot", 10), registryAccess());
    }
}
