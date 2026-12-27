package dev.spacecraft.hangar;

import dev.spacecraft.life.Sfx;
import dev.spacecraft.ship.ShipEntity;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Vector3f;

/** Canhoes, misseis, torre, ariete e broca. O servidor decide o que acertou; o cliente so desenha. */
public final class ShipArms {
    /** Pedidos do piloto, em Trigger.act. */
    public static final byte GUN = 0, POD = 1, FLARES = 2, DODGE = 3;
    /** Desenhos de tiro que nao sao uma Arm, em Shot.weapon. */
    public static final byte TURRET = 20, CHARGE = 21, HOP = 22, FLARE = 23, ROLL = 24;
    private static final int TURRET_EVERY = 16, FLARES_EVERY = 160, DODGE_EVERY = 30, WINDUP = 14;
    /** Quanto o tiro pode sair torto da proa: a arma e fixa, com uma folga para ajudar a mira. */
    private static final double GIMBAL = Math.cos(Math.toRadians(32));

    private static final class Missile {
        private static int count;
        final int id = ++count & 0xFFFFF;
        final Arm arm;
        final Vec3 ahead;
        final Entity ship;
        @Nullable final Entity owner;
        Vec3 pos, vel;
        int life, age;
        @Nullable Entity target;
        Missile(Arm arm, Entity s, @Nullable Entity by, Vec3 at, Vec3 v, Vec3 dir, @Nullable Entity target) {
            this.arm = arm; ship = s; owner = by; pos = at; vel = v; ahead = dir; this.target = target;
            life = switch (arm) { case TORPEDO -> 150; case SWARM -> 60; default -> 110; };
        }
    }
    private static final Map<Level, List<Missile>> FLYING = new WeakHashMap<>();
    private static final Map<Level, Long> STEPPED = new WeakHashMap<>();
    /** Isca acesa: atrai missil que esteja perto. */
    private record Flare(Vec3 pos, long until) {}
    private static final Map<Level, List<Flare>> FLARING = new WeakHashMap<>();

    private static Vec3 world(ShipEntity s, double x, double y, double z) {
        Vector3f v = s.rot().transform(new Vector3f((float) x, (float) y, (float) z));
        return new Vec3(s.getX() + v.x, s.getY() + s.spec().pivot() + v.y, s.getZ() + v.z);
    }
    static Vec3 forward(ShipEntity s) { return new Vec3(s.rot().transform(new Vector3f(0, 0, -1))); }
    private static double length(ShipEntity s) { var j = s.spec().json(); return j.has("length") ? j.get("length").getAsDouble() : s.spec().width(); }
    private static boolean target(ShipEntity s, Entity e) { return e != s && e.isPickable() && !e.isSpectator() && !s.hasPassenger(e); }

    // ---------------------------------------------------------------- pedidos do piloto

    static void trigger(HangarNet.Trigger m, IPayloadContext c) {
        ServerPlayer p = (ServerPlayer) c.player();
        if (!(p.getVehicle() instanceof ShipEntity s) || s.getId() != m.ship() || s.pilot() != p || ShipDamage.disabled(s) || s.phase() == ShipEntity.Phase.PARKED) return;
        ServerLevel l = p.serverLevel();
        Hangar.State st = Hangar.state(s);
        long now = l.getGameTime();
        Vec3 dir = m.aim().lengthSqr() < 0.5 || !Double.isFinite(m.aim().lengthSqr()) ? forward(s) : m.aim().normalize();
        if (dir.dot(forward(s)) < GIMBAL) dir = forward(s);
        Entity target = m.target() < 0 ? null : l.getEntity(m.target());
        if (target != null && (!target(s, target) || target.distanceTo(s) > 560)) target = null;
        switch (m.act()) {
            case GUN, POD -> { Arm a = Arm.on(s.shipId(), s.parts(), m.act() == GUN ? "gun" : "pod"); if (a != null) fire(s, p, a, dir, target); }
            case FLARES -> {
                if (now - st.flares < FLARES_EVERY) return;
                st.flares = now;
                List<Flare> f = FLARING.computeIfAbsent(l, k -> new ArrayList<>());
                for (int i = 0; i < 3; i++) f.add(new Flare(world(s, (i - 1) * 7, -5, length(s) * 0.7 + 5), now + 50));
                show(s, FLARE, Vec3.ZERO, Vec3.ZERO, false);
                l.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 3, 1.3F);
            }
            case DODGE -> {
                if (now - st.dodged < DODGE_EVERY) return;
                st.dodged = now;
                show(s, ROLL, new Vec3(m.target(), 0, 0), Vec3.ZERO, false);
                l.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 3, 0.5F);
                // giro na hora certa: missil que ja estava em cima passa direto
                for (Missile q : FLYING.getOrDefault(l, List.of())) if (q.target == s && q.pos.distanceTo(s.position()) < 45) { q.target = null; q.life = Math.min(q.life, 30); }
            }
            default -> { }
        }
    }

    /**
     * Dispara a arma da nave, se ela ja puder. dir = direcao do tiro; target = alvo travado, para onde o tiro se inclina e o missil persegue.
     * Serve tambem para nave sem jogador: piratas chamam isto. Devolve se saiu tiro.
     */
    public static boolean fire(ShipEntity s, @Nullable Entity by, Arm a, Vec3 dir, @Nullable Entity target) {
        if (!(s.level() instanceof ServerLevel l) || ShipDamage.disabled(s)) return false;
        Hangar.State st = Hangar.state(s);
        long now = l.getGameTime();
        if (now - st.fired[a.ordinal()] < a.every || a.heat > 0 && now < st.hot || st.charging > now) return false;
        st.fired[a.ordinal()] = now;
        if (a.heat > 0 && (st.heat += a.heat) >= 1) { st.heat = 1; st.hot = now + 50; }
        // uma asa a menos, metade das armas
        float force = Limb.count(s.parts(), true) > 0 ? 0.6F : 1;
        Vec3 from = world(s, 0, -0.2, -length(s) * 0.3);
        if (target != null && !a.guided()) {
            Vec3 at = middle(target), to = at.subtract(from).normalize();
            // quanto mais longe e mais rapido o alvo, mais o tiro espalha
            double miss = a == Arm.LASER || a == Arm.RAIL ? 0.4 : 0.8 + from.distanceTo(at) * 0.012 + target.getDeltaMovement().length() * 0.35;
            if (to.dot(dir) > 0.985) dir = at.add(l.random.nextGaussian() * miss, l.random.nextGaussian() * miss, l.random.nextGaussian() * miss).subtract(from).normalize();
        }
        switch (a) {
            case CANNON -> { ray(s, by, l, from, dir, a, a.damage * force, 1); sound(s, l, SoundEvents.FIREWORK_ROCKET_BLAST, 2.5F, 0.55F + l.random.nextFloat() * 0.08F); }
            case LASER -> { ray(s, by, l, from, dir, a, a.damage * force, 1); if (now % 6 < 2) sound(s, l, SoundEvents.GUARDIAN_ATTACK, 1.6F, 1.9F); }
            case TESLA -> { bolt(s, by, l, from, dir, a.damage * force, target); sound(s, l, SoundEvents.TRIDENT_THUNDER.value(), 1.6F, 1.7F); }
            case RAIL -> {
                st.charging = now + WINDUP;
                st.aim = dir;
                st.target = target == null ? -1 : target.getId();
                show(s, CHARGE, Vec3.ZERO, Vec3.ZERO, false);
                sound(s, l, SoundEvents.WARDEN_SONIC_CHARGE, 3, 1.9F);
            }
            case MISSILE, TORPEDO -> launch(s, by, l, a, dir, target);
            case SWARM -> { st.salvo = 8; st.aim = dir; st.target = target == null ? -1 : target.getId(); }
        }
        return true;
    }

    private static Vec3 middle(Entity e) { return e instanceof ShipEntity s ? s.position().add(0, s.spec().pivot(), 0) : e.getBoundingBox().getCenter(); }
    private static void sound(ShipEntity s, ServerLevel l, net.minecraft.sounds.SoundEvent e, float loud, float pitch) { l.playSound(null, s.getX(), s.getY(), s.getZ(), e, SoundSource.PLAYERS, loud, pitch); }
    private static void show(ShipEntity s, byte what, Vec3 from, Vec3 to, boolean hit) { PacketDistributor.sendToPlayersTrackingEntity(s, new HangarNet.Shot(s.getId(), what, from, to, hit)); }

    private static void launch(ShipEntity s, @Nullable Entity by, ServerLevel l, Arm a, Vec3 dir, @Nullable Entity target) {
        double side = (l.random.nextBoolean() ? 1 : -1) * Hull.span(s) * 0.33;
        Vec3 v = s.getDeltaMovement().add(dir.scale(a == Arm.TORPEDO ? 0.5 : 1.3));
        if (a == Arm.SWARM) v = v.add(l.random.nextGaussian() * 0.35, l.random.nextGaussian() * 0.35, l.random.nextGaussian() * 0.35);
        FLYING.computeIfAbsent(l, k -> new ArrayList<>()).add(new Missile(a, s, by, world(s, side, -0.9, -1), v, dir, target));
        show(s, (byte) a.ordinal(), Vec3.ZERO, Vec3.ZERO, false);
        sound(s, l, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3, a == Arm.TORPEDO ? 0.5F : a == Arm.SWARM ? 1.3F : 0.8F);
        if (target instanceof ShipEntity t) for (Entity e : t.getPassengers()) if (e instanceof ServerPlayer q && a != Arm.SWARM) q.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 1, 1.8F);
    }

    // ---------------------------------------------------------------- acertos

    /** Machuca o que for: nave perde casco no ponto certo, bicho perde vida. Respeita o servidor sem luta entre jogadores. */
    static void strike(Entity e, Vec3 at, float damage, ShipDamage.Kind kind, @Nullable Entity by, ServerLevel l) {
        if (by instanceof Player && !l.getServer().isPvpAllowed() && (e instanceof Player || e.getPassengers().stream().anyMatch(q -> q instanceof Player))) return;
        if (e instanceof ShipEntity || e instanceof dev.spacecraft.life.ship.Vessel) { ShipDamage.hit(e, at, damage, kind, by); return; }
        // rajada: sem isso o jogo ignora os golpes seguidos
        e.invulnerableTime = 0;
        e.hurt(by instanceof Player p ? l.damageSources().playerAttack(p) : by instanceof LivingEntity v ? l.damageSources().mobAttack(v) : l.damageSources().generic(), damage);
        if (kind == ShipDamage.Kind.HEAT) e.igniteForSeconds(4);
    }

    /** Tiro reto e instantaneo. Atravessa ate "pierce" alvos. */
    private static void ray(ShipEntity s, @Nullable Entity by, ServerLevel l, Vec3 from, Vec3 dir, Arm a, float damage, int pierce) {
        Vec3 to = from.add(dir.scale(a.range));
        HitResult wall = l.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s));
        boolean block = wall.getType() != HitResult.Type.MISS, hit = false;
        if (block) to = wall.getLocation();
        for (Found f : along(s, l, from, to, 0.5)) {
            strike(f.e, f.at, damage, a.kind, by, l);
            hit = true;
            if (--pierce <= 0) { to = f.at; block = false; break; }
        }
        show(s, (byte) a.ordinal(), Vec3.ZERO, to, hit);
        if (block && l.getGameTime() % 4 < 3) {
            var b = l.getBlockState(((net.minecraft.world.phys.BlockHitResult) wall).getBlockPos());
            puff(l, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, b), to.x, to.y, to.z, 6, 0.2, 0.2, 0.2, 0.1);
            puff(l, ParticleTypes.SMOKE, to.x, to.y, to.z, 3, 0.1, 0.1, 0.1, 0.02);
        }
    }

    private record Found(Entity e, Vec3 at) {}
    private static List<Found> along(ShipEntity s, ServerLevel l, Vec3 from, Vec3 to, double grow) {
        List<Found> o = new ArrayList<>();
        for (Entity e : l.getEntities(s, new AABB(from, to).inflate(28), e -> target(s, e) && !e.isPassenger())) Hull.clip(e, from, to, grow + Math.min(2, e.getDeltaMovement().length() * 0.3)).ifPresent(p -> o.add(new Found(e, p)));
        o.sort(java.util.Comparator.comparingDouble(f -> f.at.distanceToSqr(from)));
        return o;
    }

    /** Raio: acha alguem num cone a frente e salta para mais tres por perto. Queima o computador e rouba o escudo. */
    private static void bolt(ShipEntity s, @Nullable Entity by, ServerLevel l, Vec3 from, Vec3 dir, float damage, @Nullable Entity target) {
        Entity first = target != null && target.distanceTo(s) < Arm.TESLA.range ? target : null;
        double best = 0.93;
        if (first == null) for (Entity e : l.getEntities(s, s.getBoundingBox().expandTowards(dir.scale(Arm.TESLA.range)).inflate(12), e -> target(s, e) && !e.isPassenger() && (e instanceof LivingEntity || e instanceof ShipEntity))) {
            double d = middle(e).subtract(from).normalize().dot(dir);
            if (d > best && middle(e).distanceTo(from) < Arm.TESLA.range && clear(l, from, middle(e), s)) { best = d; first = e; }
        }
        if (first == null) {
            Vec3 to = from.add(dir.scale(Arm.TESLA.range * 0.6));
            HitResult w = l.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s));
            show(s, (byte) Arm.TESLA.ordinal(), Vec3.ZERO, w.getLocation(), false);
            return;
        }
        java.util.Set<Entity> done = new java.util.HashSet<>();
        Entity at = first;
        Vec3 last = null;
        for (int i = 0; i < 4 && at != null; i++) {
            Vec3 p = middle(at);
            show(s, last == null ? (byte) Arm.TESLA.ordinal() : HOP, last == null ? Vec3.ZERO : last, p, true);
            float d = damage * (1 - i * 0.2F);
            if (at instanceof ShipEntity) { strike(at, p, d, ShipDamage.Kind.EMP, by, l); strike(at, p, d * 0.7F, ShipDamage.Kind.HEAT, by, l); } else strike(at, p, d, ShipDamage.Kind.EMP, by, l);
            done.add(at);
            last = p;
            Entity from2 = at, next = null;
            double near = 18 * 18;
            for (Entity e : l.getEntities(s, at.getBoundingBox().inflate(18), e -> e != from2 && !done.contains(e) && target(s, e) && !e.isPassenger() && (e instanceof Enemy || e instanceof ShipEntity)))
                if (e.distanceToSqr(at) < near) { near = e.distanceToSqr(at); next = e; }
            at = next;
        }
    }
    private static boolean clear(ServerLevel l, Vec3 a, Vec3 b, Entity s) { return l.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s)).getType() == HitResult.Type.MISS; }

    /** Calor cai, canhao eletrico solta a carga e o enxame sai um a um. */
    private static void arms(ShipEntity s, ServerLevel l, @Nullable Player pilot, Hangar.State st, long now) {
        if (now >= st.hot) st.heat = Math.max(0, st.heat - 0.011F);
        if (st.charging > 0 && now >= st.charging) {
            st.charging = -1;
            Vec3 dir = st.aim, from = world(s, 0, -0.2, -length(s) * 0.3);
            // a nave girou enquanto carregava: vale a proa de agora, a menos que haja alvo travado
            Entity t = st.target < 0 ? null : l.getEntity(st.target);
            Vec3 want = t == null ? forward(s) : middle(t).subtract(from).normalize();
            dir = want.dot(forward(s)) > 0.95 ? want : forward(s);
            ray(s, pilot, l, from, dir, Arm.RAIL, Arm.RAIL.damage * (Limb.count(s.parts(), true) > 0 ? 0.6F : 1), 3);
            sound(s, l, SoundEvents.WARDEN_SONIC_BOOM, 4, 1.6F);
            sound(s, l, SoundEvents.LIGHTNING_BOLT_IMPACT, 3, 1.4F);
        }
        if (st.salvo > 0 && now % 2 == 0) { st.salvo--; launch(s, pilot, l, Arm.SWARM, st.aim.dot(forward(s)) > 0.9 ? st.aim : forward(s), st.target < 0 ? null : l.getEntity(st.target)); }
    }

    private static void shoot(ShipEntity s, Player by, ServerLevel l, Vec3 from, Entity e, float damage) {
        Vec3 to = middle(e);
        strike(e, to, damage, ShipDamage.Kind.LASER, by, l);
        puff(l, ParticleTypes.CRIT, to.x, to.y, to.z, 5, 0.15, 0.15, 0.15, 0.1);
        // a boca vai relativa a nave: na tela do piloto ela ja esta alguns blocos adiante do servidor
        show(s, TURRET, new Vec3(new org.joml.Quaternionf(s.rot()).conjugate().transform(from.subtract(s.position()).toVector3f())), to, true);
        l.playSound(null, from.x, from.y, from.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2F, 1.7F);
    }

    static void tick(ShipEntity s, Hangar.State st) {
        ServerLevel l = (ServerLevel) s.level();
        long now = l.getGameTime();
        missiles(l, now);
        if (ShipDamage.disabled(s)) return;
        Player pilot = s.pilot();
        arms(s, l, pilot, st, now);
        if (pilot == null) return;
        String id = s.shipId();
        double speed = s.getDeltaMovement().length() * 20;
        if (speed > 14 && s.tickCount % 3 == 0) ram(s, l, pilot, speed, ShipStats.has(id, s.parts(), "ram"));
        if (now - st.turret >= TURRET_EVERY && ShipStats.has(id, s.parts(), "turret")) turret(s, l, pilot, st, now);
        if (s.phase() == ShipEntity.Phase.FLIGHT && s.engine().x > 0.05F && ShipStats.has(id, s.parts(), "drill")) drill(s, l, pilot, speed);
    }

    /** Atropelar machuca os dois; com ariete, so o outro. */
    private static void ram(ShipEntity s, ServerLevel l, Player pilot, double speed, boolean horn) {
        Vec3 nose = world(s, 0, 0, -length(s) / 2);
        for (Entity e : l.getEntities(s, new AABB(nose, s.getBoundingBox().getCenter()).inflate(s.spec().width() / 3), e -> target(s, e))) {
            if (e instanceof LivingEntity v && v.invulnerableTime > 10) continue;
            if (!e.hurt(l.damageSources().playerAttack(pilot), (float) Math.min(200, speed * (horn ? 1.6 : 0.5)))) continue;
            e.push(s.getDeltaMovement().x * 0.8, 0.5, s.getDeltaMovement().z * 0.8);
            if (!horn && e.getBbWidth() > 1.5F) ShipDamage.hit(s, nose, (float) (speed * 0.2 * e.getBbWidth()), ShipDamage.Kind.RAM, null);
        }
    }

    private static void turret(ShipEntity s, ServerLevel l, Player pilot, Hangar.State st, long now) {
        Vec3 from = world(s, 0, s.spec().height() * 0.45, 0);
        Entity best = null;
        double near = 56 * 56;
        for (Entity e : l.getEntities(s, s.getBoundingBox().inflate(56), e -> e instanceof Enemy && e.isAlive() && target(s, e))) {
            double d = e.distanceToSqr(from);
            if (d < near && l.clip(new ClipContext(from, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s)).getType() == HitResult.Type.MISS) { near = d; best = e; }
        }
        if (best == null) return;
        st.turret = now;
        shoot(s, pilot, l, from, best, 6);
        Voice.say(s, "turret");
    }

    /**
     * Tunel do tamanho da nave, aberto na frente conforme a velocidade. Nada mais duro que obsidiana.
     * Pedra e terra viram po; o que vale alguma coisa vai para a mochila do piloto.
     */
    private static void drill(ShipEntity s, ServerLevel l, Player pilot, double speed) {
        Vec3 f = forward(s), mid = world(s, 0, 0, -length(s) / 2);
        double r = s.spec().width() / 2 + 0.8, deep = 2.5 + Math.min(12, speed * 0.25);
        Vec3 end = mid.add(f.scale(deep));
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int done = 0;
        // o casco que o jogo usa para bater e uma caixa: os cantos dela tambem precisam passar
        AABB hull = s.getBoundingBox().expandTowards(f.scale(deep)).inflate(0.9), box = new AABB(mid, end).inflate(r).minmax(hull);
        for (int x = Mth.floor(box.minX); x <= box.maxX; x++) for (int y = Mth.floor(box.minY); y <= box.maxY; y++) for (int z = Mth.floor(box.minZ); z <= box.maxZ; z++) {
            Vec3 d = new Vec3(x + 0.5, y + 0.5, z + 0.5).subtract(mid);
            double along = d.dot(f);
            boolean bore = along >= -length(s) * 0.35 && along <= deep && d.subtract(f.scale(along)).lengthSqr() <= r * r;
            if (!bore && !hull.contains(x + 0.5, y + 0.5, z + 0.5)) continue;
            BlockState b = l.getBlockState(p.set(x, y, z));
            if (!drillable(l, p, b) || !pilot.mayInteract(l, p)) continue;
            if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(l, p.immutable(), b, pilot)).isCanceled()) continue;
            boolean dull = b.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || b.is(net.minecraft.tags.BlockTags.BASE_STONE_NETHER) || b.is(net.minecraft.tags.BlockTags.DIRT) || b.is(net.minecraft.tags.BlockTags.SAND);
            if (!dull) for (var drop : net.minecraft.world.level.block.Block.getDrops(b, l, p, l.getBlockEntity(p), pilot, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE)))
                if (!pilot.getInventory().add(drop)) net.minecraft.world.level.block.Block.popResource(l, pilot.blockPosition(), drop);
            if (done++ % 12 == 0) l.levelEvent(null, 2001, p, net.minecraft.world.level.block.Block.getId(b));
            l.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        if (done > 0 && s.tickCount % 6 == 0) l.playSound(null, BlockPos.containing(mid), Sfx.of("machine.crusher"), SoundSource.PLAYERS, 1.5F, 1.2F);
    }
    /** Bau, maquina e qualquer bloco com conteudo ficam de fora: a broca bate neles como em obsidiana. */
    static boolean drillable(Level l, BlockPos p, BlockState b) {
        float hard = b.getDestroySpeed(l, p);
        return !b.isAir() && hard >= 0 && hard <= 40 && b.getFluidState().isEmpty() && !b.hasBlockEntity();
    }

    /** O jogo so manda particulas a 32 blocos; tiro de nave acerta muito mais longe. */
    private static void puff(ServerLevel l, net.minecraft.core.particles.ParticleOptions t, double x, double y, double z, int n, double dx, double dy, double dz, double v) {
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(x, y, z) < 400 * 400) l.sendParticles(p, t, true, x, y, z, n, dx, dy, dz, v);
    }

    private static void missiles(ServerLevel l, long now) {
        List<Missile> all = FLYING.get(l);
        if (all == null || all.isEmpty() || STEPPED.getOrDefault(l, -1L) == now) return;
        STEPPED.put(l, now);
        List<Flare> lit = FLARING.getOrDefault(l, List.of());
        if (!lit.isEmpty()) lit.removeIf(f -> f.until < now);
        for (Iterator<Missile> it = all.iterator(); it.hasNext(); ) {
            Missile m = it.next();
            m.age++;
            double top = m.arm == Arm.TORPEDO ? 4.2 : m.arm == Arm.SWARM ? 5 : 6.5, turn = m.arm == Arm.TORPEDO ? 0.09 : m.arm == Arm.SWARM ? 0.2 : 0.17;
            // alvo veloz em ceu aberto: o motor do missil acompanha, senao nenhum caca seria alcancado
            if (m.target != null) top = Math.max(top, Math.min(14, m.target.getDeltaMovement().length() * 1.22 + 1.5));
            double v = Math.min(top, m.vel.length() + (m.arm == Arm.TORPEDO ? 0.09 : 0.3));
            Vec3 want = m.ahead;
            if (m.target != null && (!m.target.isAlive() || m.target.level() != l)) m.target = null;
            if (m.target != null) {
                for (Flare f : lit) if (f.pos.distanceTo(m.pos) < 34 && l.random.nextFloat() < 0.3F) { m.target = null; m.life = Math.min(m.life, 12); break; }
                if (m.target != null) {
                    // aponta para onde o alvo vai estar
                    double t = middle(m.target).distanceTo(m.pos) / Math.max(1, v);
                    want = middle(m.target).add(m.target.getDeltaMovement().scale(Math.min(14, t))).subtract(m.pos).normalize();
                }
            }
            if (m.arm == Arm.SWARM && m.age < 14) want = want.add(Math.sin(m.age * 0.9 + m.id) * 0.5, Math.cos(m.age * 0.8 + m.id * 2) * 0.5, Math.sin(m.age * 0.7 + m.id * 3) * 0.5);
            m.vel = m.vel.normalize().lerp(want.normalize(), turn + Math.min(0.2, m.age * 0.004)).normalize().scale(v);
            Vec3 to = m.pos.add(m.vel), boom = null;
            HitResult wall = l.clip(new ClipContext(m.pos, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m.ship));
            if (wall.getType() != HitResult.Type.MISS) boom = wall.getLocation();
            Entity struck = null;
            Vec3 end = boom == null ? to : boom;
            double near = Double.MAX_VALUE;
            for (Entity e : l.getEntities(m.ship, new AABB(m.pos, end).inflate(24), e -> e.isPickable() && !e.isSpectator() && !e.isPassengerOfSameVehicle(m.ship) && !e.isPassenger())) {
                Vec3 p = Hull.clip(e, m.pos, end, m.arm == Arm.TORPEDO ? 1.5 : 0.9).orElse(null);
                if (p != null && p.distanceToSqr(m.pos) < near) { near = p.distanceToSqr(m.pos); struck = e; boom = p; }
            }
            boolean gone = boom != null || --m.life <= 0;
            PacketDistributor.sendToPlayersNear(l, null, to.x, to.y, to.z, 512, new HangarNet.Rocket(m.id, (byte) m.arm.ordinal(), (byte) (boom != null || gone && m.arm != Arm.SWARM ? 1 : gone ? 2 : 0), m.target == null ? -1 : m.target.getId(), boom == null ? to : boom, m.vel));
            m.pos = to;
            if (!gone) continue;
            it.remove();
            if (boom == null) boom = m.pos;
            if (struck != null) strike(struck, boom, m.arm.damage, m.arm.kind, m.owner, l);
            // estilhacos: so machucam, para a luta nao abrir cratera na base de ninguem
            double reach = m.arm == Arm.TORPEDO ? 13 : m.arm == Arm.MISSILE ? 5 : 2.5;
            for (Entity e : l.getEntities(m.ship, new AABB(boom, boom).inflate(reach), e -> e.isPickable() && !e.isPassenger())) if (e != struck) {
                double d = Math.max(0, 1 - Math.sqrt(e.getBoundingBox().distanceToSqr(boom)) / reach);
                if (d > 0.05) strike(e, boom, (float) (m.arm.damage * 0.55 * d), m.arm.kind, m.owner, l);
            }
            l.playSound(null, boom.x, boom.y, boom.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, m.arm == Arm.TORPEDO ? 12 : m.arm == Arm.SWARM ? 3 : 6, m.arm == Arm.TORPEDO ? 0.45F : m.arm == Arm.SWARM ? 1.4F : 0.9F);
        }
    }
}
