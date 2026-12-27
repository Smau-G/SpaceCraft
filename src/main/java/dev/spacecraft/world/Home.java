package dev.spacecraft.world;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.StarSystem;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import dev.spacecraft.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3d;

/** O que muda no universo de um mundo salvo: qual planeta e a casa de todos, quais foram destruidos e quem saiu do lugar. */
@EventBusSubscriber(modid = SpaceCraft.ID)
public final class Home extends SavedData {
    private static final SavedData.Factory<Home> FACTORY = new SavedData.Factory<>(Home::new, Home::read);

    private String home = "earth";
    private final Set<String> destroyed = new HashSet<>();
    private final Map<String, Vector3d> shifts = new HashMap<>();
    /** Sistemas gerados onde alguem ja foi, na ordem: a posicao na lista e o lugar deles no cosmos e nunca muda. */
    private final List<String> visited = new ArrayList<>();
    /** Dos de cima, os que alguem pisou ou onde deixou algo: estes nunca perdem o lugar. */
    private final Set<String> kept = new HashSet<>();

    private static Home of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "spacecraft_universe"); }

    /** Corpo onde nasce quem nao tem cama. */
    public static Body get(MinecraftServer s) { Body b = Universe.body(of(s).home); return b == null ? Universe.SOL.body("earth") : b; }
    public static void set(MinecraftServer s, String id) {
        if (Universe.body(id) == null) throw new IllegalArgumentException("corpo desconhecido: " + id);
        of(s).home = id;
        of(s).setDirty();
    }

    /** Destruido: ninguem mais pousa nem renasce la. Os blocos ficam no disco, so nao ha como chegar. */
    public static boolean destroyed(MinecraftServer s, String id) { return of(s).destroyed.contains(id); }
    public static void destroy(MinecraftServer s, String id) { of(s).destroyed.add(id); of(s).setDirty(); send(s); }
    public static void restore(MinecraftServer s, String id) { of(s).destroyed.remove(id); of(s).setDirty(); send(s); }

    /** Tira um corpo do lugar, com as luas dele, para todos verem. Zero devolve. Chame no maximo uma vez por segundo. */
    public static void shift(MinecraftServer s, String id, Vector3d by) {
        if (by.lengthSquared() == 0) of(s).shifts.remove(id); else of(s).shifts.put(id, new Vector3d(by));
        of(s).setDirty();
        Universe.arrange(of(s).shifts);
        send(s);
    }

    /**
     * Da um lugar no cosmos a um sistema gerado (ou devolve o que ja tem) e conta para todos. Com os lugares todos dados, o mais
     * antigo por onde so se passou voando cede o seu: nao ha nada la que nao volte igual pela semente. null: todos tem dono.
     */
    public static StarSystem open(MinecraftServer s, String id) {
        StarSystem known = Universe.system(id);
        if (known != null) return known;
        Home h = of(s);
        if (h.visited.size() < Universe.GENERATED_ROOM) h.visited.add(id);
        else {
            Set<String> busy = new HashSet<>(h.kept);
            for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.level().dimension() == ModWorld.COSMOS) busy.add(systemOf(p.getX(), p.getZ()).id);
            int free = -1;
            for (int i = 0; i < h.visited.size() && free < 0; i++) if (!busy.contains(h.visited.get(i))) free = i;
            if (free < 0) return null;
            h.visited.set(free, id);
        }
        of(s).setDirty();
        Universe.generate(s.overworld().getSeed(), of(s).visited);
        Universe.arrange(of(s).shifts);
        send(s);
        return Universe.system(id);
    }

    private static StarSystem systemOf(double x, double z) {
        if (Universe.isSpace(z)) return Universe.systemAt(x, z);
        Body b = Universe.surfaceAt(x, z);
        return b == null ? Universe.SOL : b.system;
    }

    /** Aqui ficou alguma coisa de alguem. */
    private static void keep(net.minecraft.world.level.LevelAccessor l, double x, double z) {
        if (!(l instanceof ServerLevel s) || s.dimension() != ModWorld.COSMOS) return;
        StarSystem q = systemOf(x, z);
        if (q.model != null && of(s.getServer()).kept.add(q.id)) of(s.getServer()).setDirty();
    }

    @SubscribeEvent static void placed(net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent e) { keep(e.getLevel(), e.getPos().getX(), e.getPos().getZ()); }
    @SubscribeEvent static void left(net.neoforged.neoforge.event.entity.EntityMountEvent e) { if (e.isDismounting() && e.getEntityMounting() instanceof ServerPlayer p) keep(p.level(), p.getX(), p.getZ()); }
    @SubscribeEvent static void walked(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 0 && !Universe.isSpace(p.getZ())) keep(p.level(), p.getX(), p.getZ());
    }

    private static Net.Cosmos packet(MinecraftServer s) { return new Net.Cosmos(Map.copyOf(of(s).shifts), Set.copyOf(of(s).destroyed), s.overworld().getSeed(), List.copyOf(of(s).visited)); }
    private static void send(MinecraftServer s) { PacketDistributor.sendToAllPlayers(packet(s)); }

    /** O universo e estatico e sobrevive a troca de mundo salvo: cada mundo comeca do seu proprio estado. */
    @SubscribeEvent static void started(ServerStartedEvent e) {
        Universe.generate(e.getServer().overworld().getSeed(), of(e.getServer()).visited);
        Universe.arrange(of(e.getServer()).shifts);
    }

    @SubscribeEvent static void joined(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        PacketDistributor.sendToPlayer(p, packet(p.server));
        // quem entra pela primeira vez, ou dormia no mundo que acabou, acorda na casa nova
        if (p.level().dimension() == Level.OVERWORLD && destroyed(p.server, "earth") && !get(p.server).isEarth()) {
            Vec3 v = ground(p.server);
            p.teleportTo(p.server.getLevel(ModWorld.COSMOS), v.x, v.y, v.z, 0, 0);
        }
    }

    /** Depois das regras de morte de cada mundo: so mexe em quem ia para o Overworld e nao tem mais Overworld. */
    @SubscribeEvent(priority = EventPriority.LOWEST) static void respawn(PlayerRespawnPositionEvent e) {
        if (e.isFromEndFight() || !(e.getEntity() instanceof ServerPlayer p) || get(p.server).isEarth()) return;
        DimensionTransition t = e.getDimensionTransition();
        boolean bed = p.getRespawnPosition() != null && !t.missingRespawnBlock() && p.getRespawnDimension() == t.newLevel().dimension();
        if (t.newLevel().dimension() != Level.OVERWORLD || bed && !destroyed(p.server, "earth")) return;
        e.setDimensionTransition(new DimensionTransition(p.server.getLevel(ModWorld.COSMOS), ground(p.server), Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
    }

    /** Chao firme e seco perto da origem do planeta casa. */
    public static Vec3 ground(MinecraftServer s) {
        Body b = get(s);
        ServerLevel l = s.getLevel(ModWorld.COSMOS);
        for (int i = 0; i < 64; i++) {
            double a = i * 2.4, r = i * 9;
            int x = (int) (b.originX() + Math.cos(a) * r), z = (int) (b.originZ() + Math.sin(a) * r);
            l.getChunk(x >> 4, z >> 4);
            BlockPos p = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (l.getFluidState(p.below()).isEmpty() && l.getBlockState(p).isAir() && l.getBlockState(p.above()).isAir()) return Vec3.atBottomCenterOf(p);
        }
        return new Vec3(b.originX(), Surface.of(b).height(0, 0) + 1, b.originZ());
    }

    private static Home read(CompoundTag t, HolderLookup.Provider r) {
        Home h = new Home();
        if (t.contains("Home")) h.home = t.getString("Home");
        for (Tag d : t.getList("Destroyed", Tag.TAG_STRING)) h.destroyed.add(d.getAsString());
        for (Tag d : t.getList("Visited", Tag.TAG_STRING)) h.visited.add(d.getAsString());
        for (Tag d : t.getList("Kept", Tag.TAG_STRING)) h.kept.add(d.getAsString());
        CompoundTag m = t.getCompound("Shifts");
        for (String id : m.getAllKeys()) { CompoundTag v = m.getCompound(id); h.shifts.put(id, new Vector3d(v.getDouble("x"), v.getDouble("y"), v.getDouble("z"))); }
        return h;
    }

    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        t.putString("Home", home);
        ListTag d = new ListTag();
        destroyed.forEach(id -> d.add(StringTag.valueOf(id)));
        t.put("Destroyed", d);
        ListTag w = new ListTag();
        visited.forEach(id -> w.add(StringTag.valueOf(id)));
        t.put("Visited", w);
        ListTag k = new ListTag();
        kept.forEach(id -> k.add(StringTag.valueOf(id)));
        t.put("Kept", k);
        CompoundTag m = new CompoundTag();
        shifts.forEach((id, v) -> { CompoundTag c = new CompoundTag(); c.putDouble("x", v.x); c.putDouble("y", v.y); c.putDouble("z", v.z); m.put(id, c); });
        t.put("Shifts", m);
        return t;
    }
}
