package dev.spacecraft.ship;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Generated;
import dev.spacecraft.core.StarSystem;
import dev.spacecraft.core.Universe;
import dev.spacecraft.net.Net;
import dev.spacecraft.world.Home;
import dev.spacecraft.world.ModWorld;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Vector3d;

/** Salto de dobra entre estrelas: carrega, entra no tunel e so sai dele quando o destino esta pronto. O tunel e a tela de carregamento que nao parece uma. */
@EventBusSubscriber(modid = SpaceCraft.ID)
public final class Warp {
    public static final int CHARGE = 90, TUNNEL = 170;
    /** Combustivel, alcance em anos-luz e o que gasta. O curto e o do primeiro salto. */
    private static final String CRYSTAL = "dobra_crystal", SHORT = "metallic_hydrogen";
    private static final double SHORT_RANGE = 12;

    private static final class Trip {
        final String system;
        Vec3 dest;
        int age;
        Trip(String system) { this.system = system; }
    }

    private static final Map<ShipEntity, Trip> TRIPS = new HashMap<>();
    private static final Map<ShipEntity, Integer> ARRIVED = new HashMap<>();

    /** Quantos anos-luz a nave salta com um cristal; 0 = nao tem motor de dobra. */
    public static double range(ShipSpec s) { return s.json().has("warp_ly") ? s.json().get("warp_ly").getAsDouble() : 0; }

    public static double distance(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }

    /** Pedidos do piloto que ainda saem do lugar velho logo depois da chegada nao sao trapaca. */
    static boolean settling(ShipEntity s) { return ARRIVED.containsKey(s); }

    public static boolean busy(ShipEntity s) { return TRIPS.containsKey(s); }

    public static void request(Net.WarpAsk m, IPayloadContext c) {
        ServerPlayer p = (ServerPlayer) c.player();
        if (!(p.getVehicle() instanceof ShipEntity s) || s.pilot() != p || !s.inSpace() || busy(s) || s.phase() != ShipEntity.Phase.FLIGHT) return;
        StarSystem from = Universe.systemAt(s.getX(), s.getZ()), known = Universe.system(m.system());
        double[] to;
        if (known != null) to = known.positionLy;
        else {
            var model = Generated.find(m.system());
            if (model == null) return;
            to = model.positionLy();
        }
        if (from == known) return;
        double ly = distance(from.positionLy, to);
        if (!p.getAbilities().instabuild) {
            double range = range(s.spec());
            if (range <= 0) { say(p, "no_drive"); return; }
            Item crystal = item(CRYSTAL), small = item(SHORT);
            if (ly <= SHORT_RANGE && take(p, small) || ly <= range && take(p, crystal)) { }
            else { say(p, ly > range ? "too_far" : "no_fuel"); return; }
        }
        TRIPS.put(s, new Trip(m.system()));
        tell(s, 0, m.system(), Vec3.ZERO);
    }

    private static void say(ServerPlayer p, String key) { p.displayClientMessage(Component.translatable("spacecraft.warp." + key), true); }

    private static Item item(String id) { return BuiltInRegistries.ITEM.get(SpaceCraft.id(id)); }

    private static boolean take(ServerPlayer p, Item i) {
        if (i == Items.AIR) return false;
        var inv = p.getInventory();
        for (int k = 0; k < inv.getContainerSize(); k++) if (inv.getItem(k).is(i)) { inv.getItem(k).shrink(1); return true; }
        return false;
    }

    private static void tell(ShipEntity s, int stage, String system, Vec3 at) {
        for (var e : s.getPassengers()) if (e instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, new Net.Warp(s.getId(), stage, system, at));
    }

    @SubscribeEvent static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != ModWorld.COSMOS) return;
        ARRIVED.entrySet().removeIf(a -> { a.setValue(a.getValue() - 1); return a.getValue() <= 0; });
        for (Iterator<Map.Entry<ShipEntity, Trip>> it = TRIPS.entrySet().iterator(); it.hasNext(); ) {
            var q = it.next();
            ShipEntity s = q.getKey();
            Trip t = q.getValue();
            if (s.isRemoved() || !s.inSpace() || s.pilot() == null) { it.remove(); tell(s, 3, t.system, Vec3.ZERO); continue; }
            t.age++;
            if (t.age == CHARGE) {
                StarSystem to = Universe.system(t.system);
                if (to == null) to = Home.open(l.getServer(), t.system);
                if (to == null) { it.remove(); tell(s, 3, t.system, Vec3.ZERO); continue; }
                t.dest = arrival(to);
                tell(s, 1, t.system, t.dest);
            }
            // os chunks de la vao ficando prontos durante o tunel; jump segura os ingressos
            if (t.age >= CHARGE + 40 && t.age % 10 == 0 && t.age < CHARGE + TUNNEL) ShipServer.hold(l, t.dest.x, t.dest.z, 3);
            if (t.age >= CHARGE + TUNNEL && ShipServer.jump(s, t.dest, false)) {
                ARRIVED.put(s, 60);
                tell(s, 2, t.system, t.dest);
                it.remove();
            }
        }
    }

    @SubscribeEvent static void stopped(ServerStoppedEvent e) { TRIPS.clear(); ARRIVED.clear(); }

    /** O mundo mais acolhedor do sistema: e na frente dele que a dobra acaba. */
    public static Body host(StarSystem s) {
        Body best = null;
        double score = 1e9;
        for (Body b : s.bodies) if (b.landable()) {
            double k = b.isEarth() ? -100 : b.planet != null ? b.planet.surface().danger() * 10 : Math.abs(b.gravity() - 0.8) * 10;
            if (b.kind == Body.Kind.MOON) k += 15;
            if (k < score) { score = k; best = b; }
        }
        return best != null ? best : s.bodies.get(s.bodies.size() - 1);
    }

    /** Do lado de dia, um pouco para o lado, com o mundo inteiro na janela. */
    static Vec3 arrival(StarSystem s) {
        Body best = host(s);
        Vector3d out = new Vector3d(best.pos).sub(s.star().pos);
        if (out.lengthSquared() < 1) out.set(1, 0, 0);
        out.normalize();
        Vector3d side = new Vector3d(out.z, 0, -out.x), p = new Vector3d(best.pos).fma(-best.radius * 3.4 - 160, out).fma(best.radius * 1.6 + 60, side);
        return new Vec3(p.x, best.pos.y + best.radius * 0.5 + 40, p.z);
    }

    private Warp() {}
}
