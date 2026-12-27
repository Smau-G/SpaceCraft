package dev.spacecraft.rift;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/** A incursao em andamento, salva com o mundo. Um tick por vez no servidor. */
public final class Incursion extends SavedData {
    public enum Phase { NONE, APPROACH, CONTACT, COLLAPSE, OVER, REPEL }

    private static final int DAY = 24_000, SUNSET = 12_800;
    /** Do toque ate a luz tomar tudo, e do clarao ate sobrar so o buraco negro. */
    public static final int CONTACT_TICKS = 700, COLLAPSE_TICKS = 1_500, REPEL_TICKS = 900;
    /** Quantos teleportadores empurram um mundo, e a que distancia um do outro, em blocos. */
    public static final int GATES = 4, GATE_DISTANCE = 1_000_000;

    Phase phase = Phase.NONE;
    double elapsed, total = 1;
    int inPhase;
    Approach.Fate fate = Approach.Fate.FROZEN;
    long seed;
    /** Teleportadores carregados, esperando os outros. */
    private final java.util.List<net.minecraft.core.BlockPos> gates = new java.util.ArrayList<>();
    private double repelFrom;
    private long lastDay = -1;
    private int nextPulse = 200;

    public static Incursion get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Incursion::new, Incursion::load), "spacecraft_incursion");
    }

    /** Ha dois mundos se aproximando ou se chocando agora. */
    public static boolean active(ServerLevel level) {
        Phase p = get(level.getServer()).phase;
        return p != Phase.NONE && p != Phase.OVER;
    }

    /** O Overworld ja virou buraco negro. */
    public static boolean lost(MinecraftServer server) {
        Phase p = get(server).phase;
        return p == Phase.COLLAPSE || p == Phase.OVER;
    }

    public Phase phase() { return phase; }
    public double progress() { return phase == Phase.NONE ? 0 : phase == Phase.APPROACH || phase == Phase.REPEL ? Math.min(1, elapsed / total) : 1; }

    /** Comeca com um prazo sorteado entre 15 e 20 dias, que acaba num poente. Ninguem e avisado do prazo. */
    public boolean start(ServerLevel overworld) {
        if (phase != Phase.NONE) return false;
        RandomSource r = overworld.random;
        long now = overworld.getDayTime(), end = Math.floorDiv(now, DAY) * DAY + SUNSET + (15 + r.nextInt(5)) * (long) DAY;
        while (end - now < 15L * DAY) end += DAY;
        total = end - now;
        elapsed = 0;
        inPhase = 0;
        seed = r.nextLong();
        fate = Approach.Fate.values()[r.nextInt(Approach.Fate.values().length)];
        lastDay = now;
        gates.clear();
        phase = Phase.APPROACH;
        changed(overworld.getServer());
        return true;
    }

    /** Um teleportador ficou pronto. Devolve null se entrou na conta, ou o texto do que esta errado. */
    public String arm(ServerLevel l, net.minecraft.core.BlockPos at) {
        if (l.dimension() != Level.OVERWORLD) return "gui.spacecraft.rift.only_earth";
        if (phase != Phase.APPROACH) return "gui.spacecraft.rift.nothing_coming";
        for (var g : gates) {
            double dx = g.getX() - at.getX(), dz = g.getZ() - at.getZ();
            if (dx * dx + dz * dz < (double) GATE_DISTANCE * GATE_DISTANCE) return "gui.spacecraft.rift.too_close";
        }
        gates.add(at.immutable());
        var players = l.getServer().getPlayerList();
        players.broadcastSystemMessage(net.minecraft.network.chat.Component.translatable("gui.spacecraft.rift.armed", gates.size(), GATES).withStyle(net.minecraft.ChatFormatting.GOLD), false);
        if (gates.size() >= GATES) {
            repelFrom = elapsed;
            next(l.getServer(), Phase.REPEL);
        }
        setDirty();
        return null;
    }

    /** Os teleportadores jogaram o outro mundo de volta, ou um dos dois deixou de existir. */
    public void stop(MinecraftServer server) {
        if (phase != Phase.APPROACH) return;
        phase = Phase.NONE;
        elapsed = 0;
        changed(server);
    }

    /** Volta tudo ao que era. So para quem administra: o Overworld antigo nunca e apagado do disco. */
    void reset(MinecraftServer server) {
        phase = Phase.NONE;
        elapsed = 0;
        inPhase = 0;
        changed(server);
    }

    /** So para teste e para quem administra. */
    void jump(MinecraftServer server, double progress) {
        if (phase == Phase.NONE) start(server.overworld());
        elapsed = total * progress;
        nextPulse = 40;
        changed(server);
    }

    void tick(MinecraftServer server) {
        if (phase == Phase.NONE || phase == Phase.OVER) return;
        ServerLevel over = server.overworld();
        if (phase == Phase.APPROACH) {
            // dormir adianta a incursao junto com o relogio; relogio parado ou voltado nao a segura
            long day = over.getDayTime(), step = lastDay < 0 ? 1 : day - lastDay;
            lastDay = day;
            elapsed += over.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT) && step > 0 && step <= DAY ? step : 1;
            if (elapsed >= total) next(server, Phase.CONTACT);
            else {
                IncursionEffects.approach(over, progress());
                if (--nextPulse <= 0) {
                    double p = progress();
                    nextPulse = p < 0.35 ? 4_800 : (int) (120 + 4_200 * Math.pow(1 - p, 1.6)) + over.random.nextInt(80);
                    if (p > 0.2) pulse(server, (float) Math.min(1, 0.25 + p * 0.85));
                }
            }
        } else if (phase == Phase.REPEL) {
            // o outro mundo volta pelo caminho em que veio, cada vez mais rapido
            inPhase++;
            double t = Math.min(1, inPhase / (double) REPEL_TICKS);
            elapsed = repelFrom * (1 - t * t * (3 - 2 * t));
            if (inPhase % 60 == 1) pulse(server, (float) (1 - t));
            if (server.getTickCount() % 2 == 0) sync(server);
            if (t >= 1) { phase = Phase.NONE; elapsed = 0; gates.clear(); changed(server); }
        } else {
            inPhase++;
            if (phase == Phase.CONTACT) {
                IncursionEffects.contact(over, inPhase);
                if (inPhase >= CONTACT_TICKS) {
                    next(server, Phase.COLLAPSE);
                    IncursionEffects.end(over);
                }
            } else if (inPhase >= COLLAPSE_TICKS) next(server, Phase.OVER);
        }
        if (server.getTickCount() % 40 == 0) sync(server);
        setDirty();
    }

    private void next(MinecraftServer server, Phase p) {
        phase = p;
        inPhase = 0;
        changed(server);
    }

    void pulse(MinecraftServer server, float force) { PacketDistributor.sendToAllPlayers(new RiftNet.Pulse(force)); IncursionEffects.pulse(server.overworld(), force); }

    private void changed(MinecraftServer server) { setDirty(); sync(server); }

    void sync(MinecraftServer server) { PacketDistributor.sendToAllPlayers(state()); }

    RiftNet.State state() { return new RiftNet.State(phase, elapsed, total, inPhase, fate, seed); }

    private static Incursion load(CompoundTag t, HolderLookup.Provider p) {
        Incursion i = new Incursion();
        i.phase = Phase.values()[Math.floorMod(t.getInt("phase"), Phase.values().length)];
        i.fate = Approach.Fate.values()[Math.floorMod(t.getInt("fate"), Approach.Fate.values().length)];
        i.elapsed = t.getDouble("elapsed");
        i.total = Math.max(1, t.getDouble("total"));
        i.inPhase = t.getInt("in_phase");
        i.seed = t.getLong("seed");
        i.repelFrom = t.getDouble("repel_from");
        for (long g : t.getLongArray("gates")) i.gates.add(net.minecraft.core.BlockPos.of(g));
        i.lastDay = t.contains("last_day") ? t.getLong("last_day") : -1;
        return i;
    }

    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.putInt("phase", phase.ordinal());
        t.putInt("fate", fate.ordinal());
        t.putDouble("elapsed", elapsed);
        t.putDouble("total", total);
        t.putInt("in_phase", inPhase);
        t.putLong("seed", seed);
        t.putLong("last_day", lastDay);
        t.putDouble("repel_from", repelFrom);
        t.putLongArray("gates", gates.stream().map(net.minecraft.core.BlockPos::asLong).toList());
        return t;
    }
}
