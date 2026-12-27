package dev.spacecraft.alien.entity;

import dev.spacecraft.creature.Steps;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Cacadores que so querem um bom duelo. Observam camuflados, aparecem, saudam e esperam a resposta: bater ou ficar aceita, ir embora recusa.
 * Param quando o jogador esta quase caindo, e se ajoelham quando perdem.
 */
public class Sarn extends Folk {
    private static final String WINS = "spacecraft_sarn_wins";
    private enum Mind { WATCH, SALUTE, DUEL, YIELD, LEAVE }

    private Mind mind = Mind.WATCH;
    @Nullable private UUID rival;
    private int clock, cool, side = 1;
    private boolean struck;

    public Sarn(EntityType<? extends Alien> type, Level level) { super(type, level); }

    public static int wins(Player p) { return p.getPersistentData().getInt(WINS); }

    /** Manto fechado, quase invisivel. Vale nos dois lados porque sai do estado. */
    public boolean cloaked() { return state() == ALERT; }
    /** 1 com o manto aberto. */
    @Override protected float openness() { return state() == ALERT ? 0 : state() == IDLE ? 0.5F : 1; }

    /** Quem merece: bem armado, ou ja venceu um deles. */
    private boolean worthy(Player p) { return worthy(kind().id(), p); }
    public static boolean worthy(String id, Player p) {
        int need = id.endsWith("apprentice") ? 7 : id.endsWith("hunter") ? 14 : id.endsWith("tracker") ? 11 : 0;
        return Steps.prey(p) && (id.endsWith("elder") ? wins(p) >= 3 : p.getArmorValue() >= need || wins(p) > 0);
    }

    @Nullable private Player rival() { return rival == null ? null : level().getPlayerByUUID(rival); }

    @Override
    protected void customServerAiStep() {
        clocks();
        clock++;
        if (cool > 0) cool--;
        Player r = rival();
        if (r != null && (!r.isAlive() || r.level() != level() || !Steps.prey(r))) { r = null; rival = null; if (mind != Mind.YIELD) go(Mind.LEAVE); }
        switch (mind) {
            case WATCH -> watch(r);
            case SALUTE -> salute(r);
            case DUEL -> duel(r);
            case YIELD -> { getNavigation().stop(); if (state() != REST) setState(REST); if (clock > 260) go(Mind.LEAVE); }
            case LEAVE -> {
                if (state() != ALERT && clock > 20) setState(ALERT);
                Player n = level().getNearestPlayer(this, 40);
                if (n != null) fleeFrom(n, 1.3);
                if (clock > 400 || n == null) discard();
            }
        }
    }

    private void go(Mind m) { mind = m; clock = 0; setTarget(null); }

    private void watch(@Nullable Player r) {
        if (is("elder")) {   // a Ancia nao se esconde nem procura ninguem
            if (r == null && !attend(8, 60) && getNavigation().isDone() && random.nextInt(200) == 0) wander(6, 0.6);
            return;
        }
        if (r == null) {
            if (state() != IDLE) setState(IDLE);
            if (tickCount % 20 == 0) for (Player p : level().players()) if (distanceTo(p) < 48 && worthy(p) && !angryAt(p)) { rival = p.getUUID(); clock = 0; setPersistenceRequired(); setState(ALERT); return; }
            if (attend(6, 50)) return;
            if (getNavigation().isDone() && random.nextInt(100) == 0) wander(14, 0.8);
            return;
        }
        if (state() != ALERT) setState(ALERT);
        double d = distanceTo(r);
        getLookControl().setLookAt(r, 30, 30);
        if (clock < 500) {   // ronda de longe
            if (getNavigation().isDone()) { Vec3 v = position().subtract(r.position()).multiply(1, 0, 1).normalize().yRot(0.5F * side).scale(19); if (!walkTo(r.position().add(v), 0.9)) side = -side; }
            if (d < 7) clock = 500;   // foi achado
        } else if (d > 7) { if (tickCount % 10 == 0) getNavigation().moveTo(r, 0.9); if (clock > 1200) go(Mind.LEAVE); }
        else { getNavigation().stop(); go(Mind.SALUTE); setState(GREET); sound("salute", 1.5F, 1); say(r, "challenge"); }
    }

    private void salute(@Nullable Player r) {
        if (r == null) { go(Mind.LEAVE); return; }
        getNavigation().stop();
        face(r.getX(), r.getZ(), 10);
        double d = distanceTo(r);
        if (clock > 60 && state() == GREET) setState(IDLE);
        if (d > 16) { say(r, "refused"); go(Mind.LEAVE); }
        else if (clock > 160) begin(r);
    }

    private void begin(Player r) { go(Mind.DUEL); setState(IDLE); setTarget(r); say(r, "begin"); sound("begin", 1.5F, 1); cool = 14; }

    private void duel(@Nullable Player r) {
        if (r == null) { go(Mind.LEAVE); return; }
        setTarget(r);
        if (r.getHealth() <= Math.min(6, r.getMaxHealth() * 0.3F)) {   // ja provou o que queria: poupa
            setState(GREET);
            say(r, "spared");
            r.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100));
            go(Mind.LEAVE);
            return;
        }
        double d = distanceTo(r);
        if (d > 45) { say(r, "refused"); go(Mind.LEAVE); return; }
        getLookControl().setLookAt(r, 40, 40);
        switch (state()) {
            case STRIKE -> { swing(r); return; }
            case HURL -> { leap(r); return; }
            case SHOOT -> { shoot(r); return; }
            default -> {}
        }
        if (is("tracker")) {
            if (cool <= 0 && d > 3 && hasLineOfSight(r)) { getNavigation().stop(); setState(SHOOT); sound("draw", 1, 1); return; }
            if (d < 7) fleeFrom(r, 1.4); else circle(r, 13, 1.1);
            return;
        }
        if (cool <= 0) {
            struck = false;
            if (d < 3.4) { getNavigation().stop(); setState(STRIKE); sound("strike", 1, 1); return; }
            if (d > 5 && d < 11 && onGround()) { getNavigation().stop(); setState(HURL); sound("leap", 1, 1); return; }
            if (tickCount % 5 == 0) getNavigation().moveTo(r, 1.3);
        } else circle(r, 5.5, 1);   // entre um golpe e outro, roda em volta medindo
        if (getNavigation().isDone()) face(r.getX(), r.getZ(), 16);
    }

    private void circle(LivingEntity r, double far, double speed) {
        if (random.nextInt(50) == 0) side = -side;
        if (getNavigation().isDone() || tickCount % 12 == 0) { Vec3 v = position().subtract(r.position()).multiply(1, 0, 1).normalize().yRot(0.7F * side).scale(far); if (!walkTo(r.position().add(v), speed)) side = -side; }
    }

    /** Aprendiz bate duas vezes; os outros, uma so e larga. */
    private void swing(Player r) {
        boolean twin = is("apprentice");
        if (stateTime < 8) face(r.getX(), r.getZ(), 14);
        if (stateTime == 8) setDeltaMovement(getDeltaMovement().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.3)));
        if ((stateTime == 10 || twin && stateTime == 16) && inFront(r, 3.2, 75) && r.hurt(damageSources().mobAttack(this), (float) attackDamage())) { Vec3 f = Vec3.directionFromRotation(0, yBodyRot); fling(r, f.x * 0.35, 0.1, f.z * 0.35); }
        if (stateTime > (twin ? 24 : 22)) { setState(IDLE); cool = is("elder") ? 16 : 24 + random.nextInt(16); }
    }

    private void leap(Player r) {
        if (stateTime < 9) face(r.getX(), r.getZ(), 20);
        if (stateTime == 9) { Vec3 v = r.position().subtract(position()); double g = Mth.clamp(worldGravity(), 0.3, 1.2); setDeltaMovement(v.x * 0.105, 0.52 * Math.sqrt(g), v.z * 0.105); }
        if (stateTime > 13 && !struck && (onGround() || distanceTo(r) < 2.6)) {
            struck = true;
            if (distanceTo(r) < 3.6 && r.hurt(damageSources().mobAttack(this), (float) attackDamage() * 1.25F)) fling(r, 0, 0.15, 0);
            dust(24, 0.8, 0.12);
        }
        if (struck && stateTime > 28 || stateTime > 60) { setState(IDLE); cool = 40; }
    }

    private void shoot(Player r) {
        face(r.getX(), r.getZ(), 14);
        if (stateTime == 20) {
            Vec3 from = getEyePosition().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.8)).add(0, -0.3, 0);
            level().addFreshEntity(ToneBolt.shaft(level(), this, from, r.getBoundingBox().getCenter().add(r.getDeltaMovement().multiply(4, 0, 4)), 1.9, (float) attackDamage(), ToneBolt.ARROW));
            sound("shoot", 1, 1);
        }
        if (stateTime > 30) { setState(IDLE); cool = 26 + random.nextInt(20); }
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (level().isClientSide || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(s, amount);
        Player by = s.getEntity() instanceof Player p && Steps.prey(p) ? p : null;
        if (mind == Mind.YIELD && by != null) { say(by, "dishonor"); by.getPersistentData().putInt(WINS, Math.max(0, wins(by) - 1)); return super.hurt(s, amount); }
        if (by != null && mind != Mind.DUEL && (rival == null || by.getUUID().equals(rival))) { rival = by.getUUID(); begin(by); }
        // rebate o que vem voando pela frente, menos no meio do proprio golpe
        if (s.is(DamageTypeTags.IS_PROJECTILE) && s.getSourcePosition() != null && (state() == IDLE || state() == ALERT) && random.nextInt(3) != 0) {
            particles(ParticleTypes.CRIT, 8, getBbHeight() * 0.7);
            sound("parry", 1, 1);
            return false;
        }
        float left = getHealth() + getAbsorptionAmount() - amount;
        if (mind == Mind.DUEL && by != null && left <= getMaxHealth() * 0.2F) {   // vencido: ajoelha em vez de morrer
            setHealth(Math.max(1, getMaxHealth() * 0.2F));
            win(by);
            return false;
        }
        return super.hurt(s, amount);
    }

    private void win(Player p) {
        int n = wins(p) + 1;
        p.getPersistentData().putInt(WINS, n);
        go(Mind.YIELD);
        setState(REST);
        say(p, n == 3 ? "third" : "won");
        sound("yield", 1.5F, 1);
        p.giveExperiencePoints(kind().xp() * 3);
        var id = net.minecraft.core.registries.Registries.LOOT_TABLE;
        var key = net.minecraft.resources.ResourceKey.create(id, dev.spacecraft.SpaceCraft.id("duels/" + kind().id()));
        var table = level().getServer().reloadableRegistries().getLootTable(key);
        table.getRandomItems(new net.minecraft.world.level.storage.loot.LootParams.Builder((net.minecraft.server.level.ServerLevel) level()).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY), this::spawnAtLocation);
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (is("elder") && hand == InteractionHand.MAIN_HAND && !level().isClientSide && p.isShiftKeyDown() && worthy(p) && mind == Mind.WATCH) {   // desafiar a Ancia: agachado, mao no cabo
            rival = p.getUUID(); go(Mind.SALUTE); setState(GREET); say(p, "elder"); return InteractionResult.CONSUME;
        }
        return is("elder") && mind == Mind.WATCH ? super.mobInteract(p, hand) : InteractionResult.PASS;
    }

    @Override protected void wronged(LivingEntity by) {}
    @Override protected boolean angryAt(Player p) { return false; }
    private static void say(Player p, String k) { p.displayClientMessage(Component.translatable("alien.spacecraft.sarn." + k), true); }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putString("Mind", mind.name()); if (rival != null) t.putUUID("Rival", rival); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); try { mind = Mind.valueOf(t.getString("Mind")); } catch (IllegalArgumentException e) { mind = Mind.WATCH; } if (t.hasUUID("Rival")) rival = t.getUUID("Rival"); if (mind == Mind.DUEL || mind == Mind.SALUTE) mind = Mind.LEAVE; }
}
