package dev.spacecraft.habitat;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.world.ModWorld;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Acoplagem. Duas naves habitaveis: a visitante passa a ter a posicao dada pela anfitria, escotilha com escotilha, e vai junto
 * para onde ela for. Nave pequena: fica guardada na escotilha, e o piloto entra a pe.
 */
public final class Docking {
    /** De centro a centro das duas escotilhas encostadas: meio bloco e quatro pixels de anel de cada lado. */
    private static final double TOUCH = 1.5;
    /** De onde a visitante comeca a encostar, em linha reta. */
    private static final double STANDOFF = 30;
    private static final int LEAVE = 20 * 20;
    /** Distancia maxima de uma nave pequena ate a escotilha. */
    public static final double REACH = 6;

    /** Escotilha no casco: posicao a partir do canto da nave e lado de fora. */
    public record Hatch(BlockPos at, Direction out) {}

    /** mine: escotilha da visitante; theirs: a da anfitria. leave: quando comecou a soltar, ou 0. */
    public record Link(UUID host, Hatch mine, Hatch theirs, long start, int length, long leave) {
        double done(double now) { return leave > 0 ? 1 - Math.clamp((now - leave) / LEAVE, 0, 1) : Math.clamp((now - start) / length, 0, 1); }
        public boolean closed(double now) { return leave == 0 && now >= start + length; }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putUUID("Host", host);
            t.put("Mine", hatch(mine)); t.put("Theirs", hatch(theirs));
            t.putLong("Start", start); t.putInt("Length", length); t.putLong("Leave", leave);
            return t;
        }
        static Link load(CompoundTag t) {
            return new Link(t.getUUID("Host"), hatch(t.getCompound("Mine")), hatch(t.getCompound("Theirs")), t.getLong("Start"), t.getInt("Length"), t.getLong("Leave"));
        }
    }

    private Docking() {}

    static CompoundTag hatch(Hatch h) {
        CompoundTag t = new CompoundTag();
        t.put("At", NbtUtils.writeBlockPos(h.at));
        t.putInt("Out", h.out.get3DDataValue());
        return t;
    }
    static Hatch hatch(CompoundTag t) { return new Hatch(NbtUtils.readBlockPos(t, "At").orElse(BlockPos.ZERO), Direction.from3DDataValue(t.getInt("Out"))); }

    // ---------------------------------------------------------------- geometria

    private static Vector3d local(Habitat h, BlockPos p) { return new Vector3d(p.getX() + 0.5 - h.size.getX() / 2.0, p.getY() + 0.5, p.getZ() + 0.5 - h.size.getZ() / 2.0); }
    private static Vector3d step(Direction d) { return new Vector3d(d.getStepX(), 0, d.getStepZ()); }

    /** Centro da escotilha no espaco. */
    public static Vector3d where(Habitat h, Course.Fix f, Hatch k) { return f.rot().transform(local(h, k.at)).add(f.pos()); }
    /** Lado de fora da escotilha no espaco. */
    public static Vector3d outward(Course.Fix f, Hatch k) { return f.rot().transform(step(k.out)); }

    /** Posicao da visitante: a dela mesma, a da escotilha da anfitria, ou no caminho entre as duas. */
    static Course.Fix fix(Habitat h, Course.Fix own, Course.Fix host, double now) {
        Link l = h.link;
        double t = l.done(now), far = Course.smooth(0, 0.6, t), gap = STANDOFF * (1 - Course.smooth(0.55, 1, t));
        Vector3d a = step(l.mine.out), b = step(l.theirs.out).negate();
        // gira so em torno do eixo em pe: os dois pisos ficam na mesma altura
        double turn = Math.atan2(a.z * b.x - a.x * b.z, a.x * b.x + a.z * b.z);
        Quaterniond rot = new Quaterniond(host.rot()).rotateY(turn);
        Vector3d pos = where(h.host, host, l.theirs).add(outward(host, l.theirs).mul(TOUCH + gap)).sub(rot.transform(local(h, l.mine.at)));
        if (far >= 1) return new Course.Fix(pos, rot, host.body(), host.altitude(), 0, 0, 0, 0);
        Body body = own.body();
        if (body != null) {
            // contorna o planeta em vez de cortar caminho por dentro dele
            Vector3d u = new Vector3d(own.pos()).sub(body.pos), v = new Vector3d(pos).sub(body.pos);
            double ru = u.length(), rv = v.length();
            Quaterniond arc = new Quaterniond().slerp(new Quaterniond().rotationTo(u, v), far);
            pos = arc.transform(u.div(ru)).mul(ru + (rv - ru) * far).add(body.pos);
        } else pos = new Vector3d(own.pos()).lerp(pos, far);
        Quaterniond from = new Quaterniond(own.rot());
        if (from.dot(rot) < 0) from.set(-from.x, -from.y, -from.z, -from.w);
        double push = 0.35 * Course.smooth(0, 0.08, t) * (1 - Course.smooth(0.2, 0.35, t));
        return new Course.Fix(pos, from.slerp(rot, Course.smooth(0, 0.5, t)), own.body(), own.altitude(), push, 0, 0, 0);
    }

    // ---------------------------------------------------------------- servidor

    private static void say(ServerPlayer p, String key, Object... a) { p.displayClientMessage(Component.translatable("spacecraft.dock." + key, a), true); }

    /** Clique na escotilha: em pe atravessa, agachado prende ou solta. */
    public static void use(ServerLevel l, BlockPos at, ServerPlayer p) {
        Habitats all = Habitats.of(l.getServer());
        Habitat h = all.at(l, at);
        if (h == null) { say(p, "no_ship"); return; }
        BlockPos k = at.subtract(h.min);
        long now = l.getGameTime();
        Hatch mine = h.hatches.stream().filter(x -> x.at.equals(k)).findFirst().orElse(null);
        if (mine == null) { say(p, "flat"); return; }
        if (h.guests.containsKey(k)) { if (p.isShiftKeyDown()) release(l, all, h, mine, p); else say(p, "board"); return; }
        Habitat guest = h.link != null && h.link.mine.at.equals(k) ? h : null;
        if (guest == null) for (Habitat o : all.all()) if (o.link != null && o.link.host().equals(h.id) && o.link.theirs.at.equals(k)) guest = o;
        if (guest != null) {
            Link link = guest.link;
            if (!link.closed(now)) { say(p, link.leave > 0 ? "leaving" : "coming"); return; }
            if (p.isShiftKeyDown()) { undock(all, l.getServer(), guest, now); say(p, "leaving"); return; }
            Habitat other = guest == h ? guest.host : guest;
            enter(l.getServer(), other, guest == h ? link.theirs : link.mine, p);
            return;
        }
        Habitat other = null;
        Hatch theirs = null;
        if (h.leg.kind() == Leg.Kind.ORBIT && h.link == null) for (Habitat o : all.all()) {
            if (o == h || o.link != null || o.leg.kind() != Leg.Kind.ORBIT || !o.leg.from().equals(h.leg.from())) continue;
            for (Hatch x : o.hatches) if (free(all, o, x)) { other = o; theirs = x; break; }
        }
        if (h.leg.kind() != Leg.Kind.ORBIT) { say(p, "orbit"); return; }
        if (other == null) { say(p, "nobody"); return; }
        if (!p.isShiftKeyDown()) { say(p, "ask"); return; }
        // quem ja tem visita nao pode virar visita
        boolean busy = false;
        for (Habitat o : all.all()) if (o.link != null && o.link.host().equals(h.id)) busy = true;
        if (busy) dock(all, l.getServer(), other, theirs, h, mine, now); else dock(all, l.getServer(), h, mine, other, theirs, now);
        say(p, "coming");
    }

    private static boolean free(Habitats all, Habitat h, Hatch k) {
        if (h.guests.containsKey(k.at)) return false;
        for (Habitat o : all.all()) if (o.link != null && o.link.host().equals(h.id) && o.link.theirs.at.equals(k.at)) return false;
        return true;
    }

    static void dock(Habitats all, MinecraftServer s, Habitat guest, Hatch mine, Habitat host, Hatch theirs, long now) {
        long day = s.overworld().getDayTime();
        Body b = Universe.SOL.body(host.leg.from());
        double angle = new Vector3d(guest.fix(now, day).pos()).sub(b.pos).angle(new Vector3d(host.fix(now, day).pos()).sub(b.pos));
        guest.host = host;
        guest.link = new Link(host.id, mine, theirs, now, (int) (20 * (30 + 25 * angle)), 0);
        all.changed(s, guest);
        towed(all, s, host);
    }

    static void undock(Habitats all, MinecraftServer s, Habitat guest, long now) {
        Link k = guest.link;
        follow(guest, now);
        guest.link = new Link(k.host, k.mine, k.theirs, k.start, k.length, now);
        all.changed(s, guest);
        towed(all, s, guest.host);
    }

    /** A orbita propria da visitante fica um pouco atras da anfitria, para quando ela se soltar. */
    static void follow(Habitat guest, long now) {
        Leg l = guest.host.leg;
        if (l.kind() == Leg.Kind.ORBIT) guest.leg = new Leg(Leg.Kind.ORBIT, l.start(), 0, l.from(), l.from(), l.planeA(), l.phaseA() - 0.35, l.planeA(), 0, l.altA(), l.altA(), 0);
    }

    static void towed(Habitats all, MinecraftServer s, Habitat host) {
        double t = 0;
        for (Habitat o : all.all()) if (o.link != null && o.link.leave == 0 && o.link.host.equals(host.id)) t += Works.heavy(o);
        host.towed = (int) t;
        all.changed(s, host);
    }

    /** Por que esta nave nao pode sair agora, por causa da acoplagem; null se pode. */
    static String refuse(Habitats all, Habitat h, boolean landing, long now) {
        if (h.link != null) return "docked";
        for (Habitat o : all.all()) if (o.link != null && o.link.host.equals(h.id) && (landing || !o.link.closed(now))) return "docked";
        return null;
    }

    static void step(Habitats all, MinecraftServer s, Habitat h, long now) {
        if (h.link == null) return;
        if (h.host == null) { h.link = null; all.changed(s, h); return; }
        if (h.link.leave > 0 && now >= h.link.leave + LEAVE) { h.link = null; h.host = null; all.changed(s, h); return; }
        if (h.link.leave == 0 && (h.hatches.stream().noneMatch(k -> k.equals(h.link.mine)) || h.host.hatches.stream().noneMatch(k -> k.equals(h.link.theirs)))) { undock(all, s, h, now); return; }
        // acompanha a anfitria de um mundo para o outro
        if (h.link.leave == 0 && h.host.leg.kind() == Leg.Kind.ORBIT && !h.host.leg.from().equals(h.leg.from())) { follow(h, now); all.changed(s, h); }
        if (now == h.link.start + h.link.length) for (Habitat o : new Habitat[] {h, h.host}) {
            ServerLevel l = s.getLevel(o.dim);
            BlockPos p = o.min.offset(o == h ? h.link.mine.at : h.link.theirs.at);
            l.playSound(null, p, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 2, 0.4F);
            for (ServerPlayer q : l.players()) if (o.near(q.position(), 2)) say(q, "done");
        }
    }

    /** Poe a pessoa do lado de dentro da escotilha, olhando para dentro. */
    private static void enter(MinecraftServer s, Habitat h, Hatch k, ServerPlayer p) {
        ServerLevel l = s.getLevel(h.dim);
        BlockPos in = h.min.offset(k.at).relative(k.out, -1);
        l.getChunk(in);
        // a escotilha pode estar na altura do rosto
        for (int i = 0; i < 3 && l.getBlockState(in.below()).getCollisionShape(l, in.below()).isEmpty(); i++) in = in.below();
        p.teleportTo(l, in.getX() + 0.5 - k.out.getStepX() * 0.2, in.getY(), in.getZ() + 0.5 - k.out.getStepZ() * 0.2, k.out.getOpposite().toYRot(), 0);
        l.playSound(null, in, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1, 0.6F);
    }

    // ---------------------------------------------------------------- naves pequenas

    /** Quem faz a nave pequena sair da escotilha e devolve o piloto a ela. O pacote das naves troca isto. */
    public interface Leaving { void leave(ServerLevel space, CompoundTag ship, Vec3 at, Vec3 out, ServerPlayer pilot); }
    public static Leaving leaving = (l, t, at, out, p) -> {
        Entity e = net.minecraft.world.entity.EntityType.loadEntityRecursive(t, l, x -> { x.moveTo(at.x + out.x * 5, at.y + out.y * 5, at.z + out.z * 5, x.getYRot(), x.getXRot()); return x; });
        if (e == null) return;
        l.addFreshEntityWithPassengers(e);
        p.teleportTo(l, e.getX(), e.getY(), e.getZ(), p.getYRot(), p.getXRot());
        p.startRiding(e, true);
    };

    /** Prende uma nave pequena na escotilha livre mais proxima, a no maximo REACH blocos. O piloto entra a pe. */
    static boolean dockSmall(Habitats all, MinecraftServer s, Entity ship, ServerPlayer pilot) {
        long now = s.overworld().getGameTime(), day = s.overworld().getDayTime();
        if (ship.level().dimension() != ModWorld.COSMOS) return false;
        Habitat best = null;
        Hatch hatch = null;
        double d = REACH;
        for (Habitat h : all.all()) {
            if (!h.leg.kind().aloft()) continue;
            Course.Fix f = h.fix(now, day);
            for (Hatch k : h.hatches) {
                double x = where(h, f, k).distance(ship.getX(), ship.getY() + ship.getBbHeight() / 2, ship.getZ());
                if (x < d && free(all, h, k)) { d = x; best = h; hatch = k; }
            }
        }
        if (best == null) return false;
        CompoundTag t = new CompoundTag();
        ship.ejectPassengers();
        if (!ship.saveAsPassenger(t)) return false;
        best.guests.put(hatch.at, t);
        ship.discard();
        all.changed(s, best);
        enter(s, best, hatch, pilot);
        return true;
    }

    private static void release(ServerLevel l, Habitats all, Habitat h, Hatch k, ServerPlayer p) {
        if (!h.leg.kind().aloft()) { say(p, "orbit"); return; }
        ServerLevel space = l.getServer().getLevel(ModWorld.COSMOS);
        Course.Fix f = h.fix(l.getGameTime(), l.getDayTime());
        Vector3d at = where(h, f, k), out = outward(f, k);
        CompoundTag t = h.guests.remove(k.at);
        all.changed(l.getServer(), h);
        leaving.leave(space, t, new Vec3(at.x, at.y, at.z), new Vec3(out.x, out.y, out.z), p);
    }
}
