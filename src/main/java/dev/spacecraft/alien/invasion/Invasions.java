package dev.spacecraft.alien.invasion;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.alien.ModAliens;
import dev.spacecraft.alien.entity.Alien;
import dev.spacecraft.alien.entity.Mothership;
import dev.spacecraft.alien.entity.Tarv;
import dev.spacecraft.alien.entity.TarvPod;
import dev.spacecraft.world.ModWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Barulho de radio vira atencao, atencao vira visita. Avisos em ordem: chiado, luzes no ceu, batedor, contagem.
 * Cada um pode ser respondido antes do seguinte.
 */
public final class Invasions extends SavedData {
    public static final float WHISPER = 400, LIGHTS = 700, SCOUT = 1000;
    private static final int SCOUT_TIME = 20 * 100, COUNTDOWN = 20 * 60, WAVE_MAX = 20 * 240, AWAY_MAX = 20 * 120, REACH = 140;
    private static final String LANDED = "spacecraft_landed";

    private final Map<UUID, Float> attention = new HashMap<>();
    private final Map<UUID, Invasion> active = new HashMap<>();
    /** So na memoria: barras e nave de cada jogador. */
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();
    private static final Map<UUID, Mothership> SHIPS = new HashMap<>();

    public static Invasions get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(new Factory<>(Invasions::new, Invasions::load), "spacecraft_invasions"); }

    @Nullable public Invasion byId(UUID id) { for (Invasion i : active.values()) if (i.id.equals(id)) return i; return null; }
    @Nullable public Invasion of(ServerPlayer p) { return active.get(p.getUUID()); }
    public float attention(ServerPlayer p) { return attention.getOrDefault(p.getUUID(), 0F); }
    public void attention(ServerPlayer p, float v) { attention.put(p.getUUID(), v); setDirty(); }

    /** Alguma invasao em pe neste mundo, da contagem ate a ultima onda. */
    public static boolean active(ServerLevel l) {
        for (Invasion i : get(l.getServer()).active.values()) if (i.dim == l.dimension() && (i.stage == Invasion.Stage.COUNTDOWN || i.stage == Invasion.Stage.WAVES)) return true;
        return false;
    }

    /** Uma catastrofe de cada vez: outro sistema registra aqui o que segura os Tarv (as incursoes usam isto). */
    public static final List<java.util.function.Predicate<ServerLevel>> HOLDS = new ArrayList<>();
    private static boolean held(ServerLevel l) { for (var h : HOLDS) if (h.test(l)) return true; return false; }

    // ------------------------------------------------------------------ relogio

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        Invasions all = get(s);
        if (s.getTickCount() % 20 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) all.listen(p);
        for (Invasion i : new ArrayList<>(all.active.values())) {
            ServerPlayer p = s.getPlayerList().getPlayer(i.player);
            ServerLevel l = s.getLevel(i.dim);
            if (p != null && l != null) all.run(i, p, l);
        }
    }

    @SubscribeEvent static void stopped(ServerStoppedEvent e) { BARS.clear(); SHIPS.clear(); }

    /** Uma vez por segundo: quanto a base grita e o quanto isso ja chamou. */
    private void listen(ServerPlayer p) {
        if (p.level().dimension() == ModWorld.COSMOS && !p.getPersistentData().getBoolean(LANDED) && p.onGround() && dev.spacecraft.creature.WorldSense.body(p.level(), p.getX(), p.getZ()) != null)
            p.getPersistentData().putBoolean(LANDED, true);
        if (active.containsKey(p.getUUID()) || held(p.serverLevel())) return;
        InvasionConfig.Strength force = InvasionConfig.strength();
        if (force == InvasionConfig.Strength.OFF || p.isSpectator() || p.serverLevel().getDifficulty() == Difficulty.PEACEFUL) { ship(p, false, Mothership.FAR); return; }
        // na Terra so depois de ter pisado em outro mundo
        if (p.level().dimension() != ModWorld.COSMOS && !(p.level().dimension() == Level.OVERWORLD && p.getPersistentData().getBoolean(LANDED))) return;
        float before = attention(p), s = signal(p), now = Math.max(-600, before + (s >= 3 ? s / 60 * force.attention : before > 0 ? -0.4F : 0.3F));
        if (p.level().dimension() == ModWorld.COSMOS && dev.spacecraft.creature.WorldSense.body(p.level(), p.getX(), p.getZ()) == null) now = Math.min(now, before);
        attention(p, now);
        if (before < WHISPER && now >= WHISPER) { say(p, "whisper"); play(p, "entity.tarv.static", 1, 1); }
        if (before < LIGHTS && now >= LIGHTS) { say(p, "lights"); play(p, "entity.tarv.hum", 1, 1); }
        if (before >= WHISPER && now < WHISPER && before - now < 5) say(p, "forgotten");
        ship(p, now >= LIGHTS, Mothership.FAR);
        if (now >= SCOUT) start(p);
    }

    /** Maquinas e antenas ligadas nos chunks em volta, mais o que os outros sistemas somarem. */
    public static float signal(ServerPlayer p) {
        float n = 0;
        int cx = p.chunkPosition().x, cz = p.chunkPosition().z;
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            LevelChunk c = p.serverLevel().getChunkSource().getChunkNow(cx + x, cz + z);
            if (c == null) continue;
            for (BlockEntity b : c.getBlockEntities().values()) {
                BlockState st = b.getBlockState();
                if (st.hasProperty(BlockStateProperties.LIT) && !st.getValue(BlockStateProperties.LIT)) continue;
                n += st.is(ModAliens.RADIO_HIGH) ? 6 : st.is(ModAliens.RADIO_LOW) ? 1 : 0;
            }
        }
        return NeoForge.EVENT_BUS.post(new SignalEvent(p, Math.min(n, 40))).signal();
    }

    // ------------------------------------------------------------------ andamento

    public Invasion start(ServerPlayer p) {
        Invasion i = new Invasion(UUID.randomUUID(), p.getUUID(), p.level().dimension(), p.blockPosition());
        active.put(p.getUUID(), i);
        attention(p, SCOUT);
        say(p, "scout");
        drop(p.serverLevel(), i, 34, 52, "tarv_scout");
        setDirty();
        return i;
    }

    private void run(Invasion i, ServerPlayer p, ServerLevel l) {
        i.timer++;
        if (InvasionConfig.strength() == InvasionConfig.Strength.OFF && i.stage != Invasion.Stage.MENDING) { end(i, p, l, "called_off", true); return; }
        switch (i.stage) {
            case SCOUT -> {
                ship(p, true, Mothership.FAR);
                if (i.falling == 0 && i.alive.isEmpty() && i.timer > 40) { attention(p, 200); say(p, "averted_scout"); active.remove(i.player); setDirty(); ship(p, false, Mothership.FAR); }
                else if (i.timer > SCOUT_TIME) countdown(i, p);
            }
            case COUNTDOWN -> {
                ship(p, true, Mothership.HOVER);
                bar(i, p, "countdown", 1 - i.timer / (float) COUNTDOWN);
                if (i.timer % 100 == 0 && i.timer > 200 && signal(p) < 3) { say(p, "averted_silence"); attention(p, 0); end(i, p, l, null, true); return; }
                if (i.timer >= COUNTDOWN) { i.stage = Invasion.Stage.WAVES; i.timer = 0; i.wave = 0; wave(i, p, l); }
            }
            case WAVES -> {
                ship(p, true, Mothership.HOVER);
                if (i.timer % 20 == 0) i.alive.removeIf(u -> l.getEntity(u) == null && l.isPositionEntityTicking(i.center));
                bar(i, p, "wave", i.waveSize == 0 ? 1 : (i.alive.size() + i.falling * 3F) / i.waveSize);
                boolean there = p.isAlive() && p.level() == l && p.blockPosition().closerThan(i.center, REACH);
                i.away = there ? 0 : i.away + 1;
                if (i.away > AWAY_MAX) { end(i, p, l, "lost", false); return; }
                int waves = InvasionConfig.strength().waves;
                boolean clear = i.falling == 0 && i.alive.isEmpty() && i.timer > 100;
                if (clear && i.wave >= waves) { end(i, p, l, "won", true); reward(i, l); return; }
                if (i.wave < waves && (clear || i.timer > WAVE_MAX)) wave(i, p, l);
            }
            case MENDING -> { if (!BlockWounds.mend(l, i.wounds, 3)) { active.remove(i.player); setDirty(); } }
        }
    }

    private void countdown(Invasion i, ServerPlayer p) {
        i.stage = Invasion.Stage.COUNTDOWN;
        i.timer = 0;
        say(p, "countdown");
        play(p, "entity.tarv.fleet_horn", 1, 1);
        setDirty();
    }

    private void wave(Invasion i, ServerPlayer p, ServerLevel l) {
        i.wave++;
        i.timer = 0;
        float f = InvasionConfig.strength().troops * (1 + 0.35F * (i.wave - 1));
        boolean last = i.wave >= InvasionConfig.strength().waves;
        List<String> troop = new ArrayList<>();
        for (int n = Math.round(3 * f); n > 0; n--) troop.add("tarv_soldier");
        for (int n = Math.round(2 * f); n > 0; n--) troop.add("tarv_scout");
        if (i.wave >= 2) for (int n = Math.max(1, Math.round(1.2F * f)); n > 0; n--) troop.add("tarv_shieldbearer");
        if (i.wave >= 2 || last) for (int n = Math.max(1, Math.round(0.6F * f)); n > 0; n--) troop.add("tarv_breaker");
        java.util.Collections.shuffle(troop, new java.util.Random(l.random.nextLong()));
        if (last) troop.add(0, "tarv_commander");
        for (int n = 0; n < troop.size(); n += 3) drop(l, i, 26, 46, troop.subList(n, Math.min(troop.size(), n + 3)).toArray(new String[0]));
        i.waveSize = troop.size() + i.alive.size();
        say(p, last ? "last_wave" : "wave");
        play(p, "entity.tarv.fleet_horn", 1, last ? 0.8F : 1);
        setDirty();
    }

    private void drop(ServerLevel l, Invasion i, int near, int far, String... troop) {
        double a = l.random.nextDouble() * Math.PI * 2, d = near + l.random.nextInt(far - near);
        int x = (int) (i.center.getX() + Math.cos(a) * d), z = (int) (i.center.getZ() + Math.sin(a) * d);
        l.getChunk(x >> 4, z >> 4);
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        TarvPod pod = new TarvPod(ModAliens.TARV_POD.get(), l);
        pod.load(i.id, i.center, troop);
        pod.setPos(x + 0.5, Math.min(y + 90 + l.random.nextInt(50), l.getMaxBuildHeight() + 60), z + 0.5);
        i.falling++;
        l.addFreshEntity(pod);
    }

    /** O batedor tocou a corneta ate o fim. */
    public static void scoutCalled(Tarv t) {
        if (t.invasion == null || t.getServer() == null) return;
        Invasions all = get(t.getServer());
        Invasion i = all.byId(t.invasion);
        ServerPlayer p = i == null ? null : t.getServer().getPlayerList().getPlayer(i.player);
        if (p != null && i.stage == Invasion.Stage.SCOUT) all.countdown(i, p);
    }

    public static void landed(TarvPod pod, UUID id, List<Alien> troop) {
        Invasions all = get(pod.getServer());
        Invasion i = all.byId(id);
        if (i == null) { troop.forEach(Entity::discard); return; }
        i.falling = Math.max(0, i.falling - 1);
        for (Alien a : troop) i.alive.add(a.getUUID());
        all.setDirty();
    }

    public static void fell(Tarv t) {
        Invasion i = get(t.getServer()).byId(t.invasion);
        if (i != null) { i.alive.remove(t.getUUID()); get(t.getServer()).setDirty(); }
    }

    /** Fim. Os que sobraram vao embora; a base se refaz se o jogador venceu ou evitou. */
    private void end(Invasion i, ServerPlayer p, ServerLevel l, @Nullable String message, boolean mend) {
        for (UUID u : i.alive) if (l.getEntity(u) instanceof Tarv t) { l.sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_ON, t.getX(), t.getY() + 1, t.getZ(), 20, 0.4, 1, 0.4, 1); t.discard(); }
        i.alive.clear();
        if (message != null) { say(p, message); if (!message.equals("called_off")) attention(p, -600); }
        ServerBossEvent b = BARS.remove(i.player);
        if (b != null) b.removeAllPlayers();
        ship(p, false, Mothership.HOVER);
        if (mend && !i.wounds.isEmpty()) { i.stage = Invasion.Stage.MENDING; i.timer = 0; } else active.remove(i.player);
        i.lost = !mend;
        setDirty();
    }

    private void reward(Invasion i, ServerLevel l) {
        BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, i.center);
        net.minecraft.world.entity.ExperienceOrb.award(l, at.getCenter(), 160 * i.wave);
        var item = BuiltInRegistries.ITEM.getOptional(SpaceCraft.id("resonant_copper"));
        item.ifPresent(x -> net.minecraft.world.level.block.Block.popResource(l, at, new net.minecraft.world.item.ItemStack(x, 4 + 4 * i.wave)));
    }

    /** Diapasao da Primeira Torre: manda todos embora sem luta. */
    @SubscribeEvent
    static void answer(PlayerInteractEvent.RightClickItem e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !BuiltInRegistries.ITEM.getKey(e.getItemStack().getItem()).equals(SpaceCraft.id("first_answer"))) return;
        Invasions all = get(p.server);
        Invasion i = all.of(p);
        if (i == null || i.stage == Invasion.Stage.MENDING) return;
        play(p, "entity.tarv.answer", 1, 1);
        all.end(i, p, p.server.getLevel(i.dim), "answered", true);
    }

    // ------------------------------------------------------------------ o que o jogador ve e ouve

    private static void say(ServerPlayer p, String key) { p.displayClientMessage(Component.translatable("invasion.spacecraft." + key).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), false); }

    private static void play(ServerPlayer p, String sound, float volume, float pitch) {
        BuiltInRegistries.SOUND_EVENT.getHolder(SpaceCraft.id(sound)).ifPresent(s ->
                p.connection.send(new ClientboundSoundPacket(s, SoundSource.HOSTILE, p.getX(), p.getY() + 8, p.getZ(), volume, pitch, p.getRandom().nextLong())));
    }

    private static void bar(Invasion i, ServerPlayer p, String key, float progress) {
        ServerBossEvent b = BARS.computeIfAbsent(i.player, k -> new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS));
        b.setName(Component.translatable("invasion.spacecraft.bar." + key, i.wave, InvasionConfig.strength().waves));
        b.setProgress(net.minecraft.util.Mth.clamp(progress, 0, 1));
        b.addPlayer(p);
    }

    /** Mantem a nave-mae no ceu do jogador, ou manda embora. */
    private void ship(ServerPlayer p, boolean want, int mode) {
        Mothership m = SHIPS.get(p.getUUID());
        if (m != null && (m.isRemoved() || m.level() != p.level())) { m.discard(); SHIPS.remove(p.getUUID()); m = null; }
        if (!want) { if (m != null) { m.leave(); SHIPS.remove(p.getUUID()); } return; }
        if (m == null) { m = Mothership.over(p, active.get(p.getUUID())); if (m == null) return; SHIPS.put(p.getUUID(), m); }
        m.mode(mode);
    }

    // ------------------------------------------------------------------ comandos: /invasion status|start|wave|stop|strength|damage

    @SubscribeEvent
    static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("invasion").requires(s -> s.hasPermission(2));
        root.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Invasion i = get(p.server).of(p);
            c.getSource().sendSuccess(() -> Component.translatable("invasion.spacecraft.status", Math.round(signal(p)), Math.round(get(p.server).attention(p)), (int) SCOUT, i == null ? "-" : i.stage.name()), false);
            return 1;
        }));
        root.then(Commands.literal("attention").then(Commands.argument("value", IntegerArgumentType.integer(-600, 1000)).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); get(p.server).attention(p, IntegerArgumentType.getInteger(c, "value")); return 1; })));
        root.then(Commands.literal("start").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); if (get(p.server).of(p) == null) get(p.server).start(p); return 1; }));
        root.then(Commands.literal("next").executes(c -> { Invasion i = get(c.getSource().getServer()).of(c.getSource().getPlayerOrException()); if (i != null) i.timer = 1_000_000; return 1; }));
        root.then(Commands.literal("stop").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); Invasions a = get(p.server); Invasion i = a.of(p); if (i != null) a.end(i, p, p.server.getLevel(i.dim), "called_off", true); return 1; }));
        for (var s : InvasionConfig.Strength.values()) root.then(Commands.literal("strength").then(Commands.literal(s.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> { InvasionConfig.set(s); return 1; })));
        for (var d : InvasionConfig.Damage.values()) root.then(Commands.literal("damage").then(Commands.literal(d.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> { InvasionConfig.set(d); return 1; })));
        e.getDispatcher().register(root);
    }

    // ------------------------------------------------------------------ guardar

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        CompoundTag a = new CompoundTag();
        attention.forEach((u, f) -> a.putFloat(u.toString(), f));
        t.put("Attention", a);
        ListTag l = new ListTag();
        active.values().forEach(i -> l.add(i.save()));
        t.put("Active", l);
        return t;
    }

    private static Invasions load(CompoundTag t, HolderLookup.Provider r) {
        Invasions s = new Invasions();
        CompoundTag a = t.getCompound("Attention");
        for (String k : a.getAllKeys()) s.attention.put(UUID.fromString(k), a.getFloat(k));
        for (Tag i : t.getList("Active", Tag.TAG_COMPOUND)) { Invasion v = Invasion.load((CompoundTag) i); s.active.put(v.player, v); }
        return s;
    }
}
