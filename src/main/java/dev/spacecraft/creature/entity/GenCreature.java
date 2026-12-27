package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.Steps;
import dev.spacecraft.creature.Trail;
import dev.spacecraft.creature.WorldSense;
import dev.spacecraft.creature.gen.GenKind;
import dev.spacecraft.creature.gen.GenKinds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Um bicho montado por pecas. A especie ({@link GenKind}) decide o corpo, o jeito e o ataque; esta classe faz viver. */
public class GenCreature extends SpaceCreature {
    public static final int IDLE = 0, MOVE = 1, WATCH = 2, WINDUP = 3, STRIKE = 4, REST = 5, FLEE = 6, HIDE = 7, SHOW = 8, CHASE = 9;
    private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(GenCreature.class, EntityDataSerializers.STRING);

    private enum Mode { WALK, HOP, AIR, WATER, DIG, ROOT, HOVER }

    @Nullable private GenKind kind;
    @Nullable private Habit habit;
    private Mode mode = Mode.WALK;

    // cabeca do servidor
    @Nullable private LivingEntity target;
    @Nullable private Vec3 goal;
    private Vec3 aim = Vec3.ZERO, hop = Vec3.ZERO;
    private int wait = 20, cool, calm, alarm, angry, patience, warned, hopWait, stuck;
    private boolean hit;
    private int shorn;

    // so no cliente
    public final Ease act = new Ease(0.16F, 0.8F), snap = new Ease(0.32F, 0.55F), hide = new Ease(0.12F, 0.9F), alert = new Ease(0.12F, 0.8F), run = new Ease(0.10F, 1),
            roll = new Ease(0.08F, 0.8F), pitch = new Ease(0.10F, 0.9F), air = new Ease(0.2F, 0.9F), land = new Ease(0.35F, 0.45F), show = new Ease(0.10F, 0.8F), over = new Ease(0.08F, 0.8F);
    public final Trail body = new Trail(9, 0.5F);
    /** Batida das asas ou do nado, que acelera com o esforco. */
    public float beat, beatO;
    private boolean roof;

    public GenCreature(EntityType<? extends GenCreature> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(KIND, "");
    }

    @Nullable public GenKind kind() { return kind; }
    @Nullable Habit habit() { return habit; }

    public void become(GenKind k) {
        entityData.set(KIND, k.id());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(k.hp());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(k.damage());
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(Mth.clamp((k.width() * k.height() - 1) * 0.18, 0, 1));
        setHealth(k.hp());
        xpReward = 1 + k.hp() / 12;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!KIND.equals(key)) return;
        kind = GenKinds.get(entityData.get(KIND));
        habit = kind == null ? null : Habit.of(this);
        if (kind == null) return;
        mode = switch (kind.body()) {
            case "sessile" -> Mode.ROOT;
            case "wisp" -> Mode.HOVER;
            case "hopper" -> Mode.HOP;
            case "burrower" -> Mode.DIG;
            default -> kind.medium().equals("air") ? Mode.AIR : kind.medium().equals("water") ? Mode.WATER : kind.medium().equals("hover") ? Mode.HOVER : Mode.WALK;
        };
        setNoGravity(mode == Mode.AIR || mode == Mode.HOVER);
        refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        if (kind == null) return super.getDefaultDimensions(pose);
        float w = (float) Math.min(6, kind.width()), h = (float) kind.height();
        return EntityDimensions.scalable(w, h).withEyeHeight(h * 0.75F);
    }

    // ---------------------------------------------------------------- cabeca

    @Override
    protected void customServerAiStep() {
        if (kind == null) {
            // ovo ou comando sem especie: uma qualquer deste corpo, de preferencia daqui
            String shape = EntityType.getKey(getType()).getPath().substring(4);
            var here = WorldSense.body(level(), getX(), getZ());
            List<GenKind> all = here == null ? List.of() : GenKinds.of(here.id).stream().filter(k -> k.body().equals(shape)).toList();
            if (all.isEmpty()) {
                all = new java.util.ArrayList<>();
                for (GenKind k : GenKinds.fixed()) if (k.body().equals(shape)) all.add(k);
            }
            if (all.isEmpty()) discard();
            else become(all.get(random.nextInt(all.size())));
            return;
        }
        if (habit != null && habit.tick()) return;
        cool--;
        // encostar numa medusa da choque
        if (kind.id().equals("void_jelly") && tickCount % 10 == 0)
            for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.3), Steps::prey)) { wound(p, 1); sound("attack", 0.8F, 1.3F); }
        calm--;
        angry--;
        if (alarm > 0 && --alarm == 0 && !busy()) flee();
        if (target != null && (!target.isAlive() || target.distanceToSqr(this) > 40 * 40 || target instanceof Player p && !Steps.prey(p) || kind.niche().equals("giant") && angry < 0)) target = null;

        switch (state()) {
            case WINDUP -> {
                still();
                if (target != null) { aim = target.position(); face(aim.x, aim.z, 14); }
                if (stateTime >= windup()) { hit = false; setState(STRIKE); strike(); }
            }
            case STRIKE -> striking();
            case REST -> {
                still();
                if (stateTime > patience) setState(target != null && kind.armed() ? CHASE : IDLE);
            }
            case CHASE -> chase();
            case FLEE -> {
                if (goal == null || stateTime > 100 || !advance(goal, kind.speed() * 1.7)) { goal = null; wait = 30; setState(kind.is("steal_run") || !getMainHandItem().isEmpty() ? IDLE : IDLE); }
            }
            case WATCH -> watch();
            case HIDE -> hidden();
            case SHOW -> { still(); if (stateTime > 44) setState(IDLE); }
            default -> live();
        }
        if (mode == Mode.HOP) airborne();
    }

    private boolean busy() { return state() >= WINDUP && state() <= REST || state() == FLEE; }

    /** Vida comum: pasta, anda, segue o bando, e repara em quem chega. */
    private void live() {
        if (tickCount % 5 == 0 && notice()) return;
        if (state() == MOVE) {
            if (goal == null || stateTime > 200 || !advance(goal, kind.speed() * (kind.niche().equals("swarm") ? 0.9 : 0.6))) {
                goal = null;
                wait = kind.niche().equals("swarm") || mode == Mode.AIR && !kind.body().equals("bird") ? random.nextInt(12) : 30 + random.nextInt(110);
                setState(IDLE);
            }
            return;
        }
        still();
        if (--wait > 0) return;
        if (random.nextInt(5) == 0) { sound("ambient", 0.8F, 1); wait = 20; setState(SHOW); return; }
        goal = wander();
        if (goal != null) setState(MOVE);
        else wait = 20;
    }

    /** Verdadeiro se mudou de estado. */
    private boolean notice() {
        if (dusk() && mode != Mode.ROOT && kind.guards() && random.nextInt(400) == 0) return false;
        Player near = level().getNearestPlayer(this, 30);
        if (kind.is("follow_light") && near != null && glowing(near) && near.distanceTo(this) > 3 + kind.width()) {
            goal = near.position().add(0, mode == Mode.AIR ? 2.5 : 0, 0);
            if (state() != MOVE) setState(MOVE);
            return true;
        }
        if ((kind.is("steal_run") || kind.is("trade_shiny")) && getMainHandItem().isEmpty() && calm <= 0) {
            List<ItemEntity> found = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(10, 3, 10), i -> i.onGround() && !i.hasPickUpDelay());
            if (!found.isEmpty()) {
                ItemEntity i = found.get(0);
                if (i.distanceTo(this) < 1 + kind.width() * 0.6) return take(i);
                goal = i.position();
                if (state() != MOVE) setState(MOVE);
                return true;
            }
        }
        if (target != null && kind.armed()) { setState(CHASE); return true; }
        Player p = nearestPrey(kind.hunts() ? 22 : 7 + kind.width() * 1.5);
        if (p == null || calm > 0) {
            if (kind.hunts() && (kind.is("wait_still") || mode == Mode.DIG) && random.nextInt(6) == 0) { setState(HIDE); return true; }
            return false;
        }
        double d = p.distanceTo(this), noise = Steps.of(p).noise;
        if (kind.hunts()) {
            if (kind.is("sound_hunt") && noise < d * 0.8) return false;
            if (kind.is("wait_still") && d > 5 + kind.width()) { setState(HIDE); return true; }
            if (kind.is("false_calm") && d > 5 + kind.width()) return false;
            if (!hasLineOfSight(p) || level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return false;
            target = p;
            patience = kind.is("circle_hunt") ? 70 + random.nextInt(50) : 0;
            sound("warn", 1, 1);
            setState(CHASE);
            return true;
        }
        if (kind.guards()) {
            if (d > 4.5 + kind.width() * 1.6) return false;
            target = null;
            sound("warn", 1, 1);
            setState(WATCH);
            return true;
        }
        // manso: correr perto assusta, e o susto passa de um para o outro
        if (!kind.giant() && noise > 13 && d < 7) { startle(); return true; }
        return false;
    }

    private void watch() {
        still();
        Player p = nearestPrey(12 + kind.width() * 2);
        if (p == null) { warned = 0; setState(IDLE); return; }
        face(p.getX(), p.getZ(), 8);
        double d = p.distanceTo(this);
        if (d > 7 + kind.width() * 2) { warned = 0; setState(IDLE); return; }
        if (kind.is("test_guest") && p.isShiftKeyDown()) {
            if (stateTime > 100) { calm = 1200; warned = 0; setState(SHOW); level().broadcastEntityEvent(this, (byte) 18); }
            return;
        }
        if (stateTime < 45) return;
        if (++warned < 2) { sound("warn", 1.2F, 0.9F); setState(WATCH); return; }
        warned = 0;
        if (kind.armed() && d < 5 + kind.width() * 1.6 && level().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) { target = p; setState(CHASE); }
        else calm = 60;
    }

    /** Enterrado, fechado ou fingindo de pedra. */
    private void hidden() {
        still();
        Player p = nearestPrey(kind.hunts() ? 16 : 6);
        if (mode == Mode.DIG && p != null && kind.armed()) {
            // o montinho corre pelo chao atras dos passos
            double noise = Steps.of(p).noise, d = p.distanceTo(this);
            if (noise > d * 0.7 || d < 6) {
                advance(p.position(), kind.speed() * 1.2);
                dust(3, kind.width() * 0.3, 0.08);
                if (d < 1.6 + kind.width() * 0.4 && cool <= 0) { target = p; setState(WINDUP); }
            }
            return;
        }
        double wake = kind.hunts() ? 3.5 + kind.width() : 0;
        if (p != null && kind.hunts() && p.distanceTo(this) < wake && level().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) { target = p; setState(WINDUP); return; }
        if (!kind.hunts() && stateTime > 80 && p == null || kind.hunts() && stateTime > 1200) setState(IDLE);
    }

    private void chase() {
        if (target == null || !kind.armed() || stateTime > 400) { target = null; setState(IDLE); return; }
        double d = Math.max(0, distanceTo(target) - (kind.width() + target.getBbWidth()) / 2), reach = reach();
        if (mode == Mode.ROOT) { still(); face(target.getX(), target.getZ(), 10); if (d < reach && cool <= 0) setState(WINDUP); else if (d > reach * 2) { target = null; setState(IDLE); } return; }
        if (stateTime < patience) {
            // da voltas, fechando o cerco
            double a = Math.atan2(getZ() - target.getZ(), getX() - target.getX()) + (getId() % 2 == 0 ? 0.5 : -0.5), r = 9 - 5.0 * stateTime / patience;
            advance(target.position().add(Math.cos(a) * r, mode == Mode.AIR ? 3.5 : 0, Math.sin(a) * r), kind.speed() * 1.2);
            return;
        }
        if (d < reach && cool <= 0 && hasLineOfSight(target)) { setState(WINDUP); sound("windup", 1, 1); return; }
        if (d < reach * 0.6 && cool > 0) { still(); face(target.getX(), target.getZ(), 10); return; }
        advance(target.position().add(0, mode == Mode.AIR ? 1.5 : 0, 0), kind.speed() * 1.45);
    }

    // ---------------------------------------------------------------- ataques

    private int windup() {
        return switch (kind.attack()) {
            case "swarm_nip" -> 5;
            case "claw" -> 8;
            case "bite" -> 9;
            case "snare" -> 11;
            case "tail_sweep" -> 13;
            case "drop", "slam", "shard_shot", "dive" -> 15;
            case "burst_up" -> 20;
            default -> 17;
        };
    }

    private double reach() {
        return switch (kind.attack()) {
            case "ram" -> 9;
            case "tail_sweep" -> 2 + kind.width() * 0.4;
            case "slam" -> 2 + kind.width() * 0.5;
            case "drop" -> 7;
            case "snare" -> 6;
            case "burst_up", "echo_cry" -> 7;
            case "shard_shot" -> 14;
            case "flash" -> 9;
            case "dive" -> 15;
            default -> 1.5;
        };
    }

    /** O instante do golpe. Os que se arrastam por varios ticks continuam em striking(). */
    private void strike() {
        sound("attack", 1, 1);
        Vec3 to = aim.subtract(position()), flat = to.multiply(1, 0, 1), dir = flat.lengthSqr() < 1e-4 ? getLookAngle().multiply(1, 0, 1).normalize() : flat.normalize();
        double g = Math.max(0.05, worldGravity()) * 0.08;
        switch (kind.attack()) {
            case "tail_sweep" -> around(2.2 + kind.width() * 0.6, 1, 0.9);
            case "slam" -> {
                dust(40, 1.2 + kind.width() * 0.5, 0.25);
                around(2.6 + kind.width() * 0.7, 1.2F, 0.6);
            }
            case "drop" -> {
                // salto que cai onde a presa estava: sair do lugar basta
                double up = Math.sqrt(2 * g * 1.8), time = 2 * up / g;
                hop = flat.scale(1 / Math.max(6, time));
                setDeltaMovement(hop.x, up, hop.z);
            }
            case "burst_up" -> {
                double up = Math.sqrt(2 * g * (1.2 + kind.height() * 0.6));
                hop = Vec3.ZERO;
                setDeltaMovement(0, up, 0);
                dust(50, kind.width() * 0.5, 0.3);
                around(0.8 + kind.width() * 0.6, 1.3F, 0.8);
            }
            case "snare" -> {
                if (target != null && target.distanceTo(this) < 7 + kind.width() && hasLineOfSight(target)) {
                    Vec3 pull = position().subtract(target.position()).normalize().scale(0.75);
                    target.push(pull.x, 0.18 * lift(), pull.z);
                    target.hurtMarked = true;
                    wound(target, 0.7F);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                }
            }
            case "shard_shot" -> {
                Vec3 from = position().add(0, kind.height() * 0.6, 0), end = aim.add(0, 1, 0), way = end.subtract(from).normalize();
                double len = Math.min(18, from.distanceTo(end) + 3);
                if (level() instanceof ServerLevel l) for (double t = 0.5; t < len; t += 0.5) l.sendParticles(ParticleTypes.END_ROD, from.x + way.x * t, from.y + way.y * t, from.z + way.z * t, 1, 0, 0, 0, 0.005);
                if (target != null) {
                    Vec3 c = target.position().add(0, target.getBbHeight() / 2, 0).subtract(from);
                    double along = c.dot(way);
                    if (along > 0 && along < len && c.subtract(way.scale(along)).length() < 0.9) wound(target, 0.9F);
                }
            }
            case "flash" -> {
                if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.FLASH, getX(), getY() + kind.height() * 0.6, getZ(), 1, 0, 0, 0, 0);
                for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(9)))
                    if (Steps.prey(p) && p.getLookAngle().dot(getEyePosition().subtract(p.getEyePosition()).normalize()) > 0.35 && hasLineOfSight(p)) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
            }
            case "echo_cry" -> {
                Vec3 look = dir;
                if (level() instanceof ServerLevel l) for (int i = 1; i < 8; i++) l.sendParticles(ParticleTypes.CLOUD, getX() + look.x * i, getY() + kind.height() * 0.6, getZ() + look.z * i, 3, 0.12 * i, 0.12 * i, 0.12 * i, 0.02);
                for (LivingEntity v : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), this::enemy)) {
                    Vec3 d = v.position().subtract(position());
                    if (d.normalize().dot(look) < 0.6) continue;
                    wound(v, 0.8F);
                    v.push(look.x * 0.9, 0.25 * lift(), look.z * 0.9);
                    v.hurtMarked = true;
                }
            }
            case "ram" -> aim = position().add(dir.scale(Math.max(7, flat.length() + 4)));
            case "dive" -> {}
            default -> {
                // mordida, garra, beliscao: um passo rapido para a frente
                double push = Math.min(0.55, 0.12 + flat.length() * 0.12);
                if (mode != Mode.ROOT) setDeltaMovement(dir.x * push, getDeltaMovement().y + (mode == Mode.WALK ? 0.06 : 0), dir.z * push);
            }
        }
    }

    private void striking() {
        int t = stateTime;
        switch (kind.attack()) {
            case "ram" -> {
                double speed = Math.min(0.6, kind.speed() * 3.4);
                if (mode == Mode.WALK || mode == Mode.HOP) go(aim, speed, 3); else advance(aim, speed);
                if (t % 3 == 0) dust(3, 0.3, 0.05);
                touch(1.2F, 0.9);
                if (horizontalCollision && t > 4) { sound("hurt", 1.2F, 0.7F); dust(20, 0.6, 0.15); rest(60); }
                else if (hit || t > 34 || aim.subtract(position()).horizontalDistanceSqr() < 1.2) rest(26);
            }
            case "dive" -> {
                if (target != null && !hit && t < 26) aim = target.getEyePosition().subtract(0, 0.5, 0);
                advance(hit || t >= 26 ? position().add(getLookAngle().multiply(8, 0, 8)).add(0, 6, 0) : aim, kind.speed() * 2.1);
                touch(1, 0.4);
                if (t > 55 || horizontalCollision) rest(30);
            }
            case "drop", "burst_up" -> {
                if (!onGround()) setDeltaMovement(hop.x, getDeltaMovement().y, hop.z);
                touch(1.1F, 0.5);
                if (t > 4 && onGround() || t > 160) { dust(14, kind.width() * 0.4, 0.12); rest(kind.attack().equals("burst_up") ? 50 : 24); }
            }
            case "tail_sweep", "slam", "snare", "shard_shot", "flash", "echo_cry" -> { still(); if (t > 12) rest(kind.attack().equals("slam") ? 40 : 28); }
            default -> { if (t < 5) touch(1, 0.35); if (t > 7) rest(12 + random.nextInt(12)); }
        }
    }

    private void rest(int ticks) { patience = ticks; cool = ticks + 10 + random.nextInt(16); hop = Vec3.ZERO; setState(REST); }

    private boolean enemy(LivingEntity v) { return v == target || v instanceof Player p && Steps.prey(p); }

    private void touch(float force, double push) {
        if (hit) return;
        for (LivingEntity v : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.45), this::enemy)) {
            hit = true;
            wound(v, force);
            Vec3 d = v.position().subtract(position()).multiply(1, 0, 1).normalize();
            // bicho de mundo pesado e pequeno, mas bate como grande
            double k = push * (0.7 + 0.5 * Math.min(2, kind.gravity()));
            v.push(d.x * k, (0.12 + 0.12 * k) * lift(), d.z * k);
            v.hurtMarked = true;
        }
    }

    /** Golpe em volta do corpo: quem esta no ar na hora escapa. */
    private void around(double r, float force, double push) {
        for (LivingEntity v : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 0.6, r), this::enemy)) {
            if (v.distanceTo(this) > r + kind.width() / 2 || !v.onGround() && v.getY() > getY() + 0.4) continue;
            wound(v, force);
            Vec3 d = v.position().subtract(position()).multiply(1, 0, 1).normalize();
            v.push(d.x * push, 0.3 * lift(), d.z * push);
            v.hurtMarked = true;
        }
    }

    /** Em gravidade fraca o mesmo empurrao mandaria a vitima para o ceu. */
    private float lift() { return (float) Math.sqrt(Mth.clamp(worldGravity(), 0.05, 1.5)); }

    private void wound(LivingEntity v, float force) { if (kind.damage() > 0) v.hurt(damageSources().mobAttack(this), kind.damage() * force); }

    /** O iaque da la de chumbo na tesoura; ela cresce de novo em alguns minutos. */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player p, net.minecraft.world.InteractionHand hand) {
        if (habit != null && habit.use(p, hand)) return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        ItemStack s = p.getItemInHand(hand);
        if (kind == null || !kind.id().equals("galena_yak") || !s.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHEARS_HARVEST)) return super.mobInteract(p, hand);
        if (!level().isClientSide && shorn < tickCount) {
            shorn = tickCount + 6000;
            spawn(kind.drops().get(0));
            s.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
            playSound(net.minecraft.sounds.SoundEvents.SHEEP_SHEAR, 1, 0.8F);
            setState(SHOW);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (habit != null && !level().isClientSide && habit.shrug(s)) return false;
        if (kind != null && state() == HIDE && !s.is(DamageTypes.FELL_OUT_OF_WORLD) && kind.body().matches("snail|roller|plated_crawler")) amount *= 0.25F;
        boolean done = super.hurt(s, amount);
        if (!done || kind == null || level().isClientSide || !isAlive()) return done;
        if (s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.CRAMMING)) return true;
        if (!(s.getEntity() instanceof LivingEntity who) || who == this) { if (!busy()) flee(); return true; }
        if (kind.armed()) {
            rally(who);
            if (!busy()) { patience = 0; setState(CHASE); }
        } else if (kind.body().matches("snail|roller|plated_crawler")) setState(HIDE);
        else startle();
        return true;
    }

    private void rally(LivingEntity who) {
        target = who;
        angry = 400;
        if (kind.is("cloud_defend") || kind.is("herd_graze") && kind.armed() || kind.niche().equals("swarm"))
            for (GenCreature g : kin(16)) if (g.target == null) { g.target = who; g.angry = 400; if (!g.busy()) g.setState(CHASE); }
    }

    // ---------------------------------------------------------------- ajuda

    private List<GenCreature> kin(double r) { return level().getEntitiesOfClass(GenCreature.class, getBoundingBox().inflate(r, 8, r), g -> g != this && g.kind == kind); }

    private void startle() {
        sound("warn", 0.8F, 1.2F);
        if (!getMainHandItem().isEmpty()) { spawnAtLocation(getMainHandItem()); setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); calm = 400; }
        for (GenCreature g : kin(12)) if (g.alarm <= 0 && !g.busy()) g.alarm = 3 + (int) (g.distanceTo(this) * 1.6);
        flee();
    }

    private void flee() {
        Player p = level().getNearestPlayer(this, 24);
        Vec3 away = p == null ? new Vec3(random.nextGaussian(), 0, random.nextGaussian()) : position().subtract(p.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
        if (mode == Mode.ROOT || kind.body().equals("snail")) { setState(HIDE); return; }
        double a = (random.nextDouble() - 0.5) * 1.2;
        away = away.yRot((float) a).scale(12 + random.nextInt(8));
        goal = mode == Mode.AIR ? new Vec3(getX() + away.x, sky(getX() + away.x, getZ() + away.z, 6, 6), getZ() + away.z) : position().add(away);
        setState(FLEE);
    }

    private boolean take(ItemEntity i) {
        ItemStack s = i.getItem().split(1);
        if (i.getItem().isEmpty()) i.discard();
        sound("ambient", 1, 1.2F);
        calm = 600;
        if (kind.is("trade_shiny")) {
            for (GenKind.Loot d : kind.drops()) if (spawn(d)) break;
            setState(SHOW);
        } else {
            setItemSlot(EquipmentSlot.MAINHAND, s);
            setGuaranteedDrop(EquipmentSlot.MAINHAND);
            setPersistenceRequired();
            flee();
        }
        return true;
    }

    private static boolean glowing(Player p) {
        for (ItemStack s : p.getHandSlots()) if (s.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() > 6) return true;
        return false;
    }

    private boolean dusk() { return WorldSense.sun(level(), getX(), getZ()) < 0; }

    private double sky(double x, double z, int low, int spread) {
        int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        return top <= level().getMinBuildHeight() + 1 ? getY() : top + low + random.nextInt(spread);
    }

    @Nullable
    private Vec3 wander() {
        if (mode == Mode.ROOT) return null;
        Vec3 c = position();
        double r = mode == Mode.AIR ? 26 : 9 + kind.width() * 2;
        List<GenCreature> kin = kind.max() > 1 ? kin(24) : List.of();
        GenCreature lead = null;
        for (GenCreature g : kin) if (g.getId() < getId() && (lead == null || (kind.is("file_march") ? g.getId() > lead.getId() : g.getId() < lead.getId()))) lead = g;
        if (lead != null) {
            // o bando segue quem chegou primeiro; em fila, cada um segue o da frente
            c = lead.goal != null ? lead.goal : lead.position();
            r = kind.is("file_march") ? 0.6 : mode == Mode.AIR || mode == Mode.WATER ? 3 + kind.width() * 1.5 : 3 + kind.width() * 2;
        }
        double x = c.x + (random.nextDouble() * 2 - 1) * r, z = c.z + (random.nextDouble() * 2 - 1) * r;
        switch (mode) {
            case AIR -> {
                if (kind.body().equals("bird") && random.nextInt(5) < 2) {
                    Vec3 g = spotNear(c, r * 0.6, 6, 24);
                    if (g != null) return g;
                }
                double y = lead != null && lead.goal != null ? lead.goal.y + random.nextGaussian() * 1.5 : sky(x, z, (kind.height() > 2.5 ? 9 : 5) + (kind.body().equals("floater") ? (int) kind.height() : 0), kind.height() > 2.5 ? 12 : 9);
                return new Vec3(x, y, z);
            }
            case WATER -> {
                if (kind.is("sound_hunt")) {
                    // ronda colado no teto de gelo
                    double top = WorldSense.ceiling(level(), x, getY(), z, 24);
                    if (!Double.isNaN(top)) return new Vec3(x, top - kind.height() - 0.2, z);
                }
                for (int i = 0; i < 6; i++) {
                    Vec3 v = new Vec3(c.x + (random.nextDouble() * 2 - 1) * r, c.y + (random.nextDouble() * 2 - 1) * 4, c.z + (random.nextDouble() * 2 - 1) * r);
                    if (!level().getFluidState(BlockPos.containing(v)).isEmpty() && !level().getFluidState(BlockPos.containing(v.add(0, kind.height(), 0))).isEmpty()) return v;
                }
                return null;
            }
            case HOVER -> { Vec3 g = spotNear(c, r, 4, 8); return g == null ? null : g.add(0, 0.9, 0); }
            default -> { return spotNear(c, r, 3, 6); }
        }
    }

    // ---------------------------------------------------------------- movimento

    void still() {
        Vec3 v = getDeltaMovement();
        if (mode == Mode.AIR && kind.body().equals("bird") && (state() == IDLE || state() == SHOW) && !Double.isNaN(WorldSense.ground(level(), getX(), getY(), getZ(), 0, 1))) {
            setDeltaMovement(v.x * 0.5, onGround() ? 0 : -0.12, v.z * 0.5);
        } else if (mode == Mode.AIR || mode == Mode.HOVER || mode == Mode.WATER && isInWater()) {
            // nunca para de vez: boia na respiracao
            double bob = Math.sin((tickCount + getId() * 7) * 0.06) * 0.012;
            setDeltaMovement(v.x * 0.92, v.y * 0.85 + bob, v.z * 0.92);
        } else if (onGround()) setDeltaMovement(v.x * 0.4, v.y, v.z * 0.4);
    }

    /** Vai ate um ponto do jeito deste corpo. Falso quando chegou ou nao da mais. */
    boolean advance(Vec3 to, double speed) {
        double dx = to.x - getX(), dz = to.z - getZ(), flat = Math.sqrt(dx * dx + dz * dz);
        switch (mode) {
            case ROOT -> { return false; }
            case AIR, HOVER, WATER -> {
                if (mode == Mode.WATER && !isInWater()) return false;
                Vec3 d = to.subtract(position());
                double len = d.length();
                if (len < 0.8 + kind.width() * 0.4) return false;
                stuck = horizontalCollision || verticalCollision ? stuck + 1 : 0;
                if (stuck > 25) { stuck = 0; return false; }
                if (horizontalCollision) d = d.add(0, 4, 0);
                boolean heavy = kind.body().equals("leviathan") || kind.body().equals("floater");
                setDeltaMovement(getDeltaMovement().lerp(d.normalize().scale(speed * Math.min(1, 0.3 + len * 0.25)), heavy ? 0.03 : 0.09));
                Vec3 v = getDeltaMovement();
                if (v.horizontalDistanceSqr() > 1e-4) faceYaw((float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90, heavy ? 2.5F : 9);
                return true;
            }
            case HOP -> {
                if (flat < 0.7) return false;
                face(to.x, to.z, 14);
                if (onGround() && --hopWait <= 0) {
                    double g = Math.max(0.05, worldGravity()) * 0.08, up = Math.sqrt(2 * g * (0.35 + kind.height() * 0.35)), time = 2 * up / g, step = Math.min(flat, 1.2 + kind.height() * (speed > kind.speed() ? 2.4 : 1.4));
                    hop = new Vec3(dx / flat, 0, dz / flat).scale(Math.min(0.55, step / time));
                    setDeltaMovement(hop.x, up, hop.z);
                    hasImpulse = true;
                    hopWait = speed > kind.speed() ? 3 : 8 + random.nextInt(8);
                }
                return true;
            }
            default -> {
                if (kind.body().equals("crab")) {
                    // de lado: o corpo fica atravessado em relacao ao caminho
                    if (flat < 0.6 || horizontalCollision && random.nextInt(15) == 0) return false;
                    float way = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG);
                    faceYaw(Math.abs(Mth.wrapDegrees(way - getYRot())) < 90 ? way : way + 180, 8);
                    if (onGround()) setDeltaMovement(dx / flat * speed, getDeltaMovement().y, dz / flat * speed);
                    return true;
                }
                return go(to, speed, kind.width() > 2.5 ? 3 : 9);
            }
        }
    }

    private void airborne() { if (!onGround() && hop != Vec3.ZERO && state() != STRIKE) setDeltaMovement(hop.x, getDeltaMovement().y, hop.z); }

    @Override
    public void travel(Vec3 in) {
        if (isControlledByLocalInstance() && (mode == Mode.AIR || mode == Mode.HOVER || mode == Mode.WATER && isInWater()) && !isDeadOrDying()) {
            move(MoverType.SELF, getDeltaMovement());
            calculateEntityAnimation(true);
        } else super.travel(in);
    }

    @Override public void die(DamageSource s) { setNoGravity(false); super.die(s); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return kind != null && kind.hunts(); }
    @Override public boolean isPushable() { return kind == null || !kind.giant() && mode != Mode.ROOT; }
    /** Da para subir nos gigantes mansos que andam no chao. */
    @Override public boolean canBeCollidedWith() { return kind != null && kind.giant() && (mode == Mode.WALK || habit instanceof LodeBack) && isAlive() && kind.width() > 1.6; }
    @Override public boolean isInvulnerableTo(DamageSource s) { return super.isInvulnerableTo(s) || s.is(DamageTypes.CACTUS) || s.is(DamageTypes.DROWN); }
    @Override protected void playStepSound(BlockPos p, BlockState b) { if (kind != null && kind.width() * kind.height() > 1.5) super.playStepSound(p, b); }

    @Override
    protected Component getTypeName() { return kind == null ? super.getTypeName() : nameOf(kind); }

    public static Component nameOf(GenKind k) { return k.name() == null ? Component.translatable("creature.spacecraft." + k.id()) : Component.literal(k.name()); }

    @Override
    protected String voiceOf() {
        // quem ja tem voz propria usa a dele
        if (kind != null && BuiltInRegistries.SOUND_EVENT.containsKey(ResourceLocation.fromNamespaceAndPath("spacecraft", "entity." + kind.id().replace('/', '_') + ".ambient"))) return kind.id();
        return kind == null ? super.voiceOf() : switch (kind.body()) {
            case "hopper" -> "dust_hopper";
            case "strider" -> "rust_strider";
            case "plated_crawler", "snail" -> "crater_grazer";
            case "serpent" -> "opal_viper";
            case "floater" -> "earthshine_moth";
            case "glider" -> "canyon_ray";
            case "shoal_fish", "long_fish" -> "lake_ghost";
            case "leviathan" -> "cloud_whale";
            case "golem" -> "pressure_golem";
            case "stalker" -> "tube_stalker";
            case "tripod" -> "vault_crawler";
            case "burrower" -> kind.width() > 1.6 ? "dune_maw" : "regolith_mole";
            case "roller" -> "ice_scarab";
            case "wisp", "sessile" -> "shade_wisp";
            case "swarm_mite" -> "frost_shrimp";
            case "bird" -> kind.hunts() ? "storm_crow" : "glass_lark";
            case "crab" -> kind.width() > 1.2 ? "ember_crab" : "sail_crab";
            case "squat" -> "regolith_mole";
            default -> kind.width() > 1.7 ? "olympus_tusker" : kind.head().equals("horn_crown") ? "cliff_goat" : "dust_fox";
        };
    }

    /** Pequeno fala fino, grande fala grosso, e cada especie tem o seu tom. */
    @Override
    public float getVoicePitch() {
        if (kind == null) return super.getVoicePitch();
        return Mth.clamp((float) (1.25 - Math.log(kind.width() * kind.height() + 0.4) * 0.16) + (kind.seed() & 15) / 60F, 0.55F, 1.8F) * (0.94F + random.nextFloat() * 0.12F);
    }

    private boolean spawn(GenKind.Loot d) { return spawn(d, position()); }

    boolean spawn(GenKind.Loot d, Vec3 at) {
        ResourceLocation id = ResourceLocation.parse(d.item().contains(":") ? d.item() : "spacecraft:" + d.item());
        return BuiltInRegistries.ITEM.getOptional(id).map(i -> { level().addFreshEntity(new ItemEntity(level(), at.x, at.y, at.z, new ItemStack(i, d.min() + random.nextInt(d.max() - d.min() + 1)))); return true; }).orElse(false);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel l, DamageSource s, boolean player) {
        super.dropCustomDeathLoot(l, s, player);
        if (kind != null) for (GenKind.Loot d : kind.drops()) if (random.nextFloat() < d.chance()) spawn(d);
    }

    @Override protected int stateToSave() { return state() == HIDE ? HIDE : IDLE; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", entityData.get(KIND));
        if (habit != null) habit.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        GenKind k = GenKinds.get(tag.getString("Kind"));
        float hp = tag.contains("Health") ? tag.getFloat("Health") : 0;
        if (k != null) become(k);
        super.readAdditionalSaveData(tag);
        if (k != null && hp > 0) setHealth(hp);
        if (habit != null) habit.load(tag);
    }

    // ---------------------------------------------------------------- cliente

    @Override
    protected void stateChanged(int from, int to) { if (level().isClientSide && to == STRIKE) snap.kick(0.75F); }

    @Override public void handleEntityEvent(byte id) { if (id == 18) for (int i = 0; i < 6; i++) level().addParticle(ParticleTypes.HEART, getRandomX(0.8), getRandomY() + 0.4, getRandomZ(0.8), 0, 0.03, 0); else super.handleEntityEvent(id); }

    @Override
    protected void animate() {
        if (kind == null) return;
        if (habit != null) habit.show();
        int s = state();
        boolean grounded = onGround() || !Double.isNaN(WorldSense.ground(level(), getX(), getY(), getZ(), 0, 1)) && Math.abs(moved.y) < 0.02;
        act.tick(s == WINDUP ? 1 : 0);
        snap.tick(s == STRIKE && (kind.attack().equals("ram") || kind.attack().equals("dive")) ? 0.6F : 0);
        hide.tick(s == HIDE ? 1 : 0);
        alert.tick(s == WATCH ? 1 : s == CHASE ? 0.5F : 0);
        show.tick(s == SHOW ? 1 : 0);
        if (tickCount % 5 == 0 && kind.is("sound_hunt") && mode == Mode.WATER) roof = !Double.isNaN(WorldSense.ceiling(level(), getX(), getY() + kind.height(), getZ(), 3));
        over.tick(roof ? 1 : 0);
        run.tick(s == FLEE || s == CHASE || s == STRIKE ? 1 : 0);
        float was = air.value();
        air.tick(grounded ? 0 : 1);
        if (grounded && was > 0.5F && air.value() < was) land.kick((float) Math.min(0.5, 0.1 + Math.abs(moved.y)) * 0.4F);
        land.tick(0);
        roll.tick(Mth.clamp(-turn.value() * 0.07F, -0.7F, 0.7F));
        pitch.tick((float) Mth.clamp(-moved.y * 2.2, -0.7, 0.8));
        body.tick(yBodyRot, moved.length() * 1.6 / Math.max(0.3, kind.height()));
        beatO = beat;
        beat += 0.05F + Math.min(0.5F, (float) moved.length() * 1.4F) + (moved.y > 0.01 ? 0.12F : 0) + (s == FLEE ? 0.1F : 0);
        if (kind.back().equals("heat_vents") && run.value() > 0.4F && tickCount % 4 == 0) level().addParticle(ParticleTypes.SMOKE, getX(), getY() + getBbHeight() * 1.2, getZ(), 0, 0.05, 0);
    }

    public final boolean attack(String id) { return kind != null && kind.attack().equals(id); }
    public final float beat(float partial) { return Mth.lerp(partial, beatO, beat); }
}
