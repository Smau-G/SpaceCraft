package dev.spacecraft.habitat;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.logging.LogUtils;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import dev.spacecraft.ship.EarthPainter;
import dev.spacecraft.world.ModWorld;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.slf4j.Logger;

/** Todas as naves habitaveis do mundo: guarda, faz passar de um trecho ao outro e leva os blocos quando e hora. */
@EventBusSubscriber(modid = SpaceCraft.ID)
public final class Habitats extends SavedData {
    private static final Logger LOG = LogUtils.getLogger();
    private static final TicketType<ChunkPos> HOLD = TicketType.create("spacecraft_habitat", Comparator.comparingLong(ChunkPos::toLong), 60);

    private final Map<UUID, Habitat> ships = new LinkedHashMap<>();
    private int nextCell;

    public static void init(IEventBus bus) {
        HabitatContent.register(bus);
        bus.addListener(HabitatNet::register);
    }

    public static Habitats of(MinecraftServer s) {
        return s.getLevel(ModWorld.COSMOS).getDataStorage().computeIfAbsent(new Factory<>(Habitats::new, Habitats::read), "spacecraft_habitats");
    }

    private static Habitats read(CompoundTag t, HolderLookup.Provider p) {
        Habitats h = new Habitats();
        h.nextCell = t.getInt("NextCell");
        for (var e : t.getList("Ships", 10)) { Habitat s = Habitat.load((CompoundTag) e); h.ships.put(s.id, s); }
        Habitat.relink(h.ships);
        return h;
    }

    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.putInt("NextCell", nextCell);
        ListTag l = new ListTag();
        for (Habitat h : ships.values()) l.add(h.save());
        t.put("Ships", l);
        return t;
    }

    public Iterable<Habitat> all() { return ships.values(); }

    /** Nave em cujos blocos este ponto esta, ou null. */
    public Habitat at(Level l, BlockPos p) {
        for (Habitat h : ships.values()) if (h.dim == l.dimension() && h.near(p.getCenter(), 0.5)) return h;
        return null;
    }

    void changed(MinecraftServer s, Habitat h) {
        setDirty();
        PacketDistributor.sendToAllPlayers(new HabitatNet.Sheet(h));
    }

    // ---------------------------------------------------------------- painel

    static void use(ServerLevel l, BlockPos helm, Direction front, ServerPlayer p) {
        Habitat h = of(l.getServer()).refresh(l, helm, front, p);
if (h != null) PacketDistributor.sendToPlayer(p, new HabitatNet.Gauges(h.id, h.gauges(new CompoundTag()), true));
    }

    static void order(HabitatNet.Order o, ServerPlayer p) {
        Habitats all = of(p.server);
        Habitat h = all.ships.get(o.ship());
        if (h == null || h.dim != p.level().dimension() || p.distanceToSqr(h.min.offset(h.helm).getCenter()) > 100) return;
        Body to = o.body().isEmpty() ? null : Universe.SOL.body(o.body());
        if (to == null && !o.body().isEmpty()) return;
        String err = o.land() ? all.land(p.server, h) : all.launch(p.server, h, o.body().isEmpty() ? null : o.body());
        if (err != null) p.displayClientMessage(Component.translatable(err.equals("docked") ? "spacecraft.helm.docked" : "spacecraft.helm.refused"), true);
    }

    /** Confere o casco e atualiza a ficha; cria a nave na primeira vez. null se o casco nao serve, ja avisando o jogador. */
    public Habitat refresh(ServerLevel l, BlockPos helm, Direction front, ServerPlayer p) {
        HullScan.Result r = HullScan.run(l, helm);
        Habitat old = at(l, helm);
        if (r.problem() == HullScan.Problem.OPEN && old != null && old.leg != null) old.leak = r.leak().subtract(old.min);
        if (!r.ok()) {
            if (p != null) p.displayClientMessage(Component.translatable("spacecraft.habitat.problem." + r.problem().name().toLowerCase(java.util.Locale.ROOT),
                    r.leak().getX(), r.leak().getY(), r.leak().getZ()), false);
            return null;
        }
        Habitat h = at(l, helm);
        if (h == null) {
            h = new Habitat(UUID.randomUUID(), nextCell++);
            h.dim = l.dimension();
            ships.put(h.id, h);
        }
        h.min = r.min(); h.size = r.size(); h.cells = r.cells(); h.inner = r.inner(); h.helm = helm.subtract(r.min()); h.front = front; h.leak = null;
        if (h.leg == null) {
            Body b = bodyAt(l, h.min);
            if (b == null) { ships.remove(h.id); return null; }
            if (b.isEarth()) h.anchor = new BlockPos(helm.getX(), 0, helm.getZ());
            h.leg = Leg.landed(l.getGameTime(), b.id, siteOf(h, b), h.min.getY(), false);
        }
        Works.survey(l, h);
        changed(l.getServer(), h);
        return h;
    }

    private static Body bodyAt(Level l, BlockPos p) {
        return l.dimension() == Level.OVERWORLD ? Universe.SOL.body("earth") : l.dimension() == ModWorld.COSMOS ? Universe.surfaceAt(p.getX(), p.getZ()) : null;
    }

    private static double originX(Habitat h, Body b) { return b.isEarth() ? h.anchor.getX() : b.originX(); }
    private static double originZ(Habitat h, Body b) { return b.isEarth() ? h.anchor.getZ() : b.originZ(); }

    private static Quaterniond siteOf(Habitat h, Body b) {
        return Course.site(b, h.pivot().x - originX(h, b), h.pivot().z - originZ(h, b));
    }

    public static void charge(Habitat h, int fe) { Works.charge(h, fe); }
    public static int energyMax(Habitat h) { return Works.energyMax(h); }

    /** Um bloco mudou na nave: confere o casco dali a pouco. */
    private static void touched(net.minecraft.world.level.LevelAccessor w, BlockPos p) {
        if (!(w instanceof ServerLevel l) || l.getServer().getLevel(ModWorld.COSMOS) == null) return;
        for (Habitat h : of(l.getServer()).ships.values()) if (h.dim == l.dimension() && h.near(p.getCenter(), 2)) h.checkAt = Math.min(h.checkAt, l.getGameTime() + 30);
    }
    @SubscribeEvent static void placed(net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent e) { touched(e.getLevel(), e.getPos()); }
    @SubscribeEvent static void broken(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e) { touched(e.getLevel(), e.getPos()); }
    @SubscribeEvent static void blown(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate e) { for (BlockPos p : e.getAffectedBlocks()) touched(e.getLevel(), p); }

    // ---------------------------------------------------------------- comandos de voo

    /** Decola; bound = para onde seguir depois, ou null para ficar em orbita. */
    public String launch(MinecraftServer s, Habitat h, String bound) {
        String held = Docking.refuse(this, h, false, s.overworld().getGameTime());
        if (held != null) return held;
        if (h.leg.kind() == Leg.Kind.LANDED) {
            ServerLevel l = s.getLevel(h.dim);
            Habitat fresh = refresh(l, h.min.offset(h.helm), h.front, null);
            if (fresh == null) return "open";
            Body b = bodyAt(l, h.min);
            if (Works.liftersMissing(h, b) > 0) return "weak";
            double need = Works.liftCost(h, b);
            if (h.fuelLift < need || bound != null && h.fuelCruise * (1 - need / h.fuelLift) < Works.tripCost(h, b, Universe.SOL.body(bound))) return "fuel";
            closeRamps(l, h);
            if (b.isEarth()) {
                h.anchor = new BlockPos(h.min.offset(h.helm).getX(), 0, h.min.offset(h.helm).getZ());
                for (ServerPlayer p : l.players()) if (h.near(p.position(), 64)) EarthPainter.send(p);
            }
            Quaterniond site = siteOf(h, b);
            h.bound = bound;
            h.leg = new Leg(Leg.Kind.IGNITION, l.getGameTime(), Course.IGNITION_TICKS, b.id, b.id, site, 0, site, 0, h.min.getY(), h.min.getY(), 0);
            changed(s, h);
            return null;
        }
        if (h.leg.kind() != Leg.Kind.ORBIT || bound == null || bound.equals(h.leg.from())) return "busy";
        Works.measure(s.getLevel(h.dim), h);
        if (Works.pushersMissing(h) > 0) return "slow";
        if (h.fuelCruise < Works.tripCost(h, Works.here(h), Universe.SOL.body(bound))) return "fuel";
        depart(s, h, bound);
        return null;
    }

    private void depart(MinecraftServer s, Habitat h, String bound) {
        ServerLevel l = s.getLevel(ModWorld.COSMOS);
        long now = l.getGameTime();
        Body a = Universe.SOL.body(h.leg.from()), b = Universe.SOL.body(bound);
        // o plano de chegada ja passa por cima do local de pouso
        if (b.landable() && !b.isEarth()) h.site = flat(b, h);
        Quaterniond plane = b.landable() && !b.isEarth() ? sitePlane(h, b) : Course.site(b, 0, 0);
        h.leg = Course.plan(a, b, h.leg.planeA(), h.leg.phaseA() + (now - h.leg.start()) * Course.RATE, plane, h.frontVector(), now, l.getDayTime(), Course.tripTicks(a, b));
        h.owed = Works.tripCost(h, a, b);
        h.bound = null;
        changed(s, h);
    }

    private static Quaterniond sitePlane(Habitat h, Body b) {
        return Course.site(b, h.site.getX() + h.size.getX() / 2.0 - originX(h, b), h.site.getZ() + h.size.getZ() / 2.0 - originZ(h, b));
    }

    /** Desce no local escolhido, ou no melhor lugar plano perto da origem do mundo. */
    public String land(MinecraftServer s, Habitat h) {
        String held = Docking.refuse(this, h, true, s.overworld().getGameTime());
        if (held != null) return held;
        if (h.leg.kind() != Leg.Kind.ORBIT) return "busy";
        Body b = Universe.SOL.body(h.leg.from());
        if (!b.landable()) return "no_ground";
        Works.measure(s.getLevel(h.dim), h);
        if (h.fuelLift < Works.landCost(h, b)) return "fuel";
        if (h.site == null) h.site = b.isEarth() ? new BlockPos(h.anchor.getX(), 0, h.anchor.getZ()) : flat(b, h);
        long now = s.overworld().getGameTime();
        Quaterniond site = sitePlane(h, b);
        double phase = h.leg.phaseA() + (now - h.leg.start()) * Course.RATE;
        // quanto falta para passar sobre o local, andando no plano dele
        Vector3d f = h.frontVector(), axis = new Vector3d(0, 1, 0).cross(f);
        Quaterniond rel = new Quaterniond(site).conjugate().mul(new Quaterniond(h.leg.planeA()).rotateAxis(phase, axis));
        double at = 2 * Math.atan2(axis.dot(rel.x, rel.y, rel.z), rel.w), left = -at;
        left -= 2 * Math.PI * Math.floor((left - 0.9) / (2 * Math.PI));
        double ground = b.isEarth() ? 320 : h.site.getY();
        h.leg = new Leg(Leg.Kind.DESCENT, now, Course.descentTicks(left), b.id, b.id, h.leg.planeA(), phase, site, left, h.leg.altA(), ground, 0);
        h.owed = Works.landCost(h, b);
        changed(s, h);
        return null;
    }

    /** Lugar mais plano perto da origem do mundo onde a nave cabe. So usa a conta do relevo, sem gerar chunk nenhum. */
    static BlockPos flat(Body b, Habitat h) {
        Surface f = Surface.of(b);
        int w = h.size.getX(), d = h.size.getZ(), best = Integer.MAX_VALUE;
        BlockPos at = null;
        for (int ring = 0; ring < 14 && best > 1; ring++) for (int k = 0; k < Math.max(1, ring * 8); k++) {
            double a = k * Math.PI / Math.max(1, ring * 4);
            int x = (int) (Math.cos(a) * ring * 40) - w / 2, z = (int) (Math.sin(a) * ring * 40) - d / 2, lo = 999, hi = -999;
            for (int i = 0; i <= w; i += 4) for (int j = 0; j <= d; j += 4) { int y = f.height(x + i, z + j); lo = Math.min(lo, y); hi = Math.max(hi, y); }
            if (hi - lo < best) { best = hi - lo; at = new BlockPos((int) b.originX() + x, hi + 1, (int) b.originZ() + z); }
        }
        return at;
    }

    /** Direcao da estrela, nos eixos em que os blocos da nave estao. */
    public static Vector3d sunward(Course.Fix f) {
        return new Quaterniond(f.rot()).conjugate().transform(new Vector3d(Universe.SOL.star().pos).sub(f.pos()).normalize());
    }

    /** Luz da estrela onde a nave esta: 1 = a da orbita da Terra; 0 na sombra de um corpo. */
    public static double sun(Level l, Habitat h) {
        Vector3d p = h.fix(l.getGameTime(), l.getDayTime()).pos();
        Body star = Universe.SOL.star(), b = Universe.nearest(p);
        Vector3d to = new Vector3d(star.pos).sub(p);
        double d = to.length();
        if (b != null && b != star) {
            Vector3d c = new Vector3d(b.pos).sub(p);
            double along = c.dot(to) / d;
            if (along > 0 && Math.sqrt(Math.max(0, c.lengthSquared() - along * along)) < b.radius) return 0;
        }
        return Math.pow(8500 / Math.max(star.radius, d), 2);
    }

    /** Uma nave pequena encostou: fica presa na escotilha livre mais proxima e o piloto entra. false se nenhuma esta ao alcance. */
    public static boolean dock(MinecraftServer s, net.minecraft.world.entity.Entity ship, ServerPlayer pilot) { return Docking.dockSmall(of(s), s, ship, pilot); }

    /** Os blocos de uma nave para quem nunca a viu de perto. */
    static void look(HabitatNet.Ask a, ServerPlayer p) {
        Habitat h = of(p.server).ships.get(a.ship());
        if (h == null) return;
        ServerLevel l = p.server.getLevel(h.dim);
        if (!l.hasChunkAt(h.min) || !l.hasChunkAt(h.min.offset(h.size))) return;
        PacketDistributor.sendToPlayer(p, new HabitatNet.Look(h.id, Replica.pack(l, h)));
    }

    // ---------------------------------------------------------------- relogio

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (s.getLevel(ModWorld.COSMOS) == null) return;
        Habitats all = of(s);
        for (Habitat h : all.ships.values()) all.step(s, h);
    }

    private void step(MinecraftServer s, Habitat h) {
        ServerLevel cosmos = s.getLevel(ModWorld.COSMOS), here = s.getLevel(h.dim);
        long now = cosmos.getGameTime();
        Docking.step(this, s, h, now);
        Leg l = h.leg;
        if (now % 5 == 0) engines(here, h, now);
        if (here.hasChunkAt(h.min)) {
            if (now >= h.checkAt) {
                h.checkAt = now + (h.cells.size() > 400_000 ? 2400 : 600);
                refresh(here, h.min.offset(h.helm), h.front, null);
            }
            if (now % 10 == 0) Works.air(here, h, now);
            if (now % 20 == 0 && l.kind() == Leg.Kind.DESCENT) Works.scorch(here, h, h.fix(now, cosmos.getDayTime()).heat());
            if (now % 20 == 0) { Works.burn(here, h, now); Works.measure(here, h); }
            if (now % 20 == 0) for (ServerPlayer p : here.players()) if (h.near(p.position(), 4)) PacketDistributor.sendToPlayer(p, new HabitatNet.Gauges(h.id, h.gauges(new CompoundTag()), false));
        }
        Body b = Universe.SOL.body(l.from());
        if (now % 20 == 0 && l.kind() != Leg.Kind.LANDED) {
            hold(here, h.min, h);
            if (l.kind() == Leg.Kind.IGNITION) hold(cosmos, Cells.corner(h.cell, h.min, h.size.getY()), h);
            if (l.kind() == Leg.Kind.DESCENT && l.progress(now) > 0.4) {
                ServerLevel to = b.isEarth() ? s.overworld() : cosmos;
                hold(to, h.site, h);
                if (l.progress(now) > 0.6) settle(s, h, to);
            }
        }
        if (!l.over(now)) return;
        Works.burn(here, h, Long.MAX_VALUE / 2);
        switch (l.kind()) {
            case IGNITION -> {
                shift(s, h, cosmos, Cells.corner(h.cell, h.min, h.size.getY()));
                // cada nave chega a um ponto da orbita, para duas do mesmo lugar nao ficarem uma dentro da outra
                double arc = Course.ascentArc() + 0.2 * (h.cell % 6);
                h.leg = new Leg(Leg.Kind.ASCENT, now, Course.ASCENT_TICKS, b.id, b.id, l.planeA(), 0, l.planeA(), arc, l.altA(), Course.orbitAltitude(b), 0);
                h.owed = Works.liftCost(h, b);
                h.site = null;
            }
            case ASCENT -> {
                h.leg = new Leg(Leg.Kind.ORBIT, l.start() + l.length(), 0, b.id, b.id, l.planeA(), l.phaseB(), l.planeA(), 0, l.altB(), l.altB(), 0);
                if (h.bound != null) { depart(s, h, h.bound); return; }
            }
            case CRUISE -> h.leg = new Leg(Leg.Kind.ORBIT, l.start() + l.length(), 0, l.to(), l.to(), l.planeB(), l.phaseB(), l.planeB(), 0, l.altB(), l.altB(), 0);
            case DESCENT -> {
                ServerLevel to = b.isEarth() ? s.overworld() : cosmos;
                clear(to, h);
                shift(s, h, to, h.site);
                h.leg = Leg.landed(now, b.id, siteOf(h, b), h.min.getY(), true);
                h.site = null;
            }
            default -> { }
        }
        changed(s, h);
    }

    /** Acende e apaga as bocas conforme o empuxo de cada trecho. */
    private void engines(ServerLevel l, Habitat h, long now) {
        Course.Fix f = h.fix(now, l.getDayTime());
        int want = (f.main() > 0.04 ? 1 : 0) | (f.lift() > 0.04 ? 2 : 0);
        if (h.burning == want || !l.hasChunkAt(h.min)) return;
        h.burning = want;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = h.cells.nextSetBit(0); i >= 0; i = h.cells.nextSetBit(i + 1)) {
            if (h.inner.get(i)) continue;
            BlockShift.at(p, h.min, h.size, i);
            var s = l.getBlockState(p);
            if (!s.is(HabitatContent.ENGINE.get())) continue;
            Direction d = s.getValue(dev.spacecraft.habitat.part.EngineBlock.FACING);
            boolean lit = d == h.front.getOpposite() && (want & 1) != 0 || d == Direction.DOWN && (want & 2) != 0;
            l.setBlock(p, s.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, lit), 2 | 16);
        }
    }

    /** Fecha as rampas antes de decolar. */
    private static void closeRamps(ServerLevel l, Habitat h) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = h.cells.nextSetBit(0); i >= 0; i = h.cells.nextSetBit(i + 1)) {
            BlockShift.at(p, h.min, h.size, i);
            var s = l.getBlockState(p);
            if (s.is(HabitatContent.RAMP.get()) && s.getValue(dev.spacecraft.habitat.part.RampBlock.MOVE).down()) dev.spacecraft.habitat.part.RampBlock.set(l, p.immutable(), false);
        }
    }

    /** Com os chunks do local prontos, acerta a altura do pouso pelo chao de verdade. */
    private void settle(MinecraftServer s, Habitat h, ServerLevel to) {
        int top = Integer.MIN_VALUE;
        for (int x = 0; x < h.size.getX(); x++) for (int z = 0; z < h.size.getZ(); z++) {
            BlockPos p = h.site.offset(x, 0, z);
            if (!to.hasChunkAt(p)) return;
            if (x % 2 == 0 && z % 2 == 0) {
                int y = to.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ());
                while (y > to.getMinBuildHeight() && tree(to, p.atY(y - 1))) y--;
                top = Math.max(top, y);
            }
        }
        if (top == h.site.getY()) return;
        h.site = h.site.atY(top);
        Leg l = h.leg;
        h.leg = new Leg(l.kind(), l.start(), l.length(), l.from(), l.to(), l.planeA(), l.phaseA(), l.planeB(), l.phaseB(), l.altA(), top, l.sweep());
        changed(s, h);
    }

    /** Arvore ou mato: os motores queimam, em vez de a nave pousar na copa. Tronco sem folha natural por perto e obra de alguem. */
    private static boolean tree(ServerLevel l, BlockPos p) {
        var s = l.getBlockState(p);
        if (s.is(net.minecraft.tags.BlockTags.LEAVES)) return !s.getOptionalValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT).orElse(false);
        if (!s.is(net.minecraft.tags.BlockTags.LOGS)) return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty();
        for (int y = 0; y < 14; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            var q = l.getBlockState(p.offset(x, y, z));
            if (q.is(net.minecraft.tags.BlockTags.LEAVES) && !q.getOptionalValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT).orElse(false)) return true;
        }
        return false;
    }

    /** Tira as arvores de onde a nave vai ficar e de um pouco em volta. De cima para baixo, para o tronco ainda ver as folhas. */
    private static void clear(ServerLevel l, Habitat h) {
        List<BlockPos> gone = new java.util.ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(h.site.offset(-2, 0, -2), h.site.offset(h.size.getX() + 1, h.size.getY() + 12, h.size.getZ() + 1)))
            if (!l.getBlockState(p).isAir() && tree(l, p)) gone.add(p.immutable());
        for (BlockPos p : gone) l.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
    }

    private void shift(MinecraftServer s, Habitat h, ServerLevel to, BlockPos at) {
        ServerLevel from = s.getLevel(h.dim);
        long t0 = System.nanoTime();
        forEachChunk(h.min, h, c -> from.getChunk(c.x, c.z));
        forEachChunk(at, h, c -> to.getChunk(c.x, c.z));
        long t1 = System.nanoTime();
        var pack = new HabitatNet.Shift(h.id, h.min, at, from != to);
        // quem olha de fora tambem guarda a imagem da nave antes de os blocos sairem
        for (ServerPlayer p : from.players()) if (h.near(p.position(), 160)) PacketDistributor.sendToPlayer(p, pack);
        BlockPos d = at.subtract(h.min);
        BlockShift.move(from, h.min, to, at, h.size, h.cells);
        h.min = at;
        h.dim = to.dimension();
        for (int i = 0; i < h.tanks.size(); i++) h.tanks.set(i, h.tanks.get(i).offset(d));
        Works.rezone(to, h);
        LOG.info("nave habitavel {}: {} blocos levados em {} ms, chunks em {} ms", h.id, h.cells.cardinality(), (System.nanoTime() - t1) / 1_000_000, (t1 - t0) / 1_000_000);
    }

    private static void forEachChunk(BlockPos min, Habitat h, java.util.function.Consumer<ChunkPos> f) {
        for (int x = min.getX() >> 4; x <= min.getX() + h.size.getX() - 1 >> 4; x++)
            for (int z = min.getZ() >> 4; z <= min.getZ() + h.size.getZ() - 1 >> 4; z++) f.accept(new ChunkPos(x, z));
    }

    private static void hold(ServerLevel l, BlockPos min, Habitat h) {
        forEachChunk(min, h, c -> l.getChunkSource().addRegionTicket(HOLD, c, 3, c));
    }

    @SubscribeEvent static void join(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) for (Habitat h : of(p.server).ships.values()) PacketDistributor.sendToPlayer(p, new HabitatNet.Sheet(h));
    }

    // ---------------------------------------------------------------- comandos de teste

    @SubscribeEvent
    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("habitat").requires(s -> s.hasPermission(2))
                .then(Commands.literal("launch").executes(c -> run(c, h -> of(c.getSource().getServer()).launch(c.getSource().getServer(), h, null)))
                        .then(Commands.argument("body", StringArgumentType.word()).executes(c -> run(c, h -> of(c.getSource().getServer()).launch(c.getSource().getServer(), h, StringArgumentType.getString(c, "body"))))))
                .then(Commands.literal("land").executes(c -> run(c, h -> of(c.getSource().getServer()).land(c.getSource().getServer(), h))))
                // pula para uma fracao do trecho atual
                .then(Commands.literal("skip").then(Commands.argument("to", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0, 1)).executes(c -> run(c, h -> {
                    of(c.getSource().getServer()).skip(c.getSource().getServer(), h, com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(c, "to"));
                    return null;
                })))));
    }

    /** So para testes: pula para uma fracao do trecho atual. */
    public void skip(MinecraftServer s, Habitat h, double to) {
        Leg l = h.leg;
        long start = s.overworld().getGameTime() - (long) (l.length() * to);
        h.leg = new Leg(l.kind(), start, l.length(), l.from(), l.to(), l.planeA(), l.phaseA() + (l.kind() == Leg.Kind.ORBIT ? 0 : (start - l.start()) * Course.RATE), l.planeB(), l.phaseB(), l.altA(), l.altB(), l.sweep());
        changed(s, h);
    }

    private static int run(CommandContext<CommandSourceStack> c, java.util.function.Function<Habitat, String> f) {
        Habitats all = of(c.getSource().getServer());
        Habitat h = all.at(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
        String err = h == null ? "none" : f.apply(h);
        if (err != null) { LOG.warn("habitat: {}", err); c.getSource().sendFailure(Component.literal("habitat: " + err)); return 0; }
        return 1;
    }
}
