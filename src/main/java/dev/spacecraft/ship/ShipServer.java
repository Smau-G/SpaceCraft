package dev.spacecraft.ship;

import com.mojang.logging.LogUtils;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.life.ship.Fuel;
import dev.spacecraft.net.Net;
import dev.spacecraft.world.ModWorld;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Vector3d;
import org.slf4j.Logger;

/** Lado do servidor do voo: confere o que o piloto manda, prepara o destino e faz a troca. */
public final class ShipServer {
    private static final Logger LOG = LogUtils.getLogger();
    /** Mais rapido que qualquer nave de nivel 1, com folga para tranco de rede. */
    private static final double MAX_STEP = 60;
    /** Altura sobre o chao em que o destino comeca a ser gerado. */
    private static final double PREPARE_DOWN = 4500, PREPARE_UP = 500;
    private static final TicketType<ChunkPos> ARRIVAL = TicketType.create("spacecraft_arrival", Comparator.comparingLong(ChunkPos::toLong), 100);

    private static ShipEntity shipOf(ServerPlayer p, int id) {
        return p.getVehicle() instanceof ShipEntity s && s.getId() == id && s.pilot() == p ? s : null;
    }

    public static void state(Net.State m, IPayloadContext c) {
        ServerPlayer p = (ServerPlayer) c.player();
        ShipEntity s = shipOf(p, m.ship());
        if (s == null || !finite(m.pos()) || !finite(m.vel()) || !m.rot().isFinite()) return;
        Vec3 from = s.at();
        double step = from.distanceTo(m.pos());
        // o servidor pode ter engasgado: o passo permitido cresce com o tempo desde o ultimo movimento aceito
        double quiet = Math.min(5, (net.minecraft.Util.getMillis() - s.heard) / 1000.0);
        if (step > Math.max(MAX_STEP, s.spec().highSpeed() * Math.max(0.15, quiet * 1.5)) && !(m.jumped() && plausibleJump(s, m.pos()))) {
            if (Warp.settling(s)) return;
            LOG.warn("Movimento de nave recusado para {}: {} blocos num tick", p.getScoreboardName(), (int) step);
            PacketDistributor.sendToPlayer(p, new Net.Correct(from));
            return;
        }
        s.heard = net.minecraft.Util.getMillis();
        if (s.phase() == ShipEntity.Phase.PARKED && m.phase() == ShipEntity.Phase.IGNITION.ordinal() && s.level().dimension() == Level.OVERWORLD) EarthPainter.send(p);
        if (!m.jumped() && !p.getAbilities().instabuild) {
            Fuel.Ship sheet = s.sheet();
            if (sheet != null) s.burn(Fuel.burn(sheet, s.level(), from, m.pos(), Math.clamp(m.main(), 0, 1), Math.clamp(m.vertical(), 0, 1)) * s.spec().mass());
        }
        if (cruise(s, m)) return;
        s.setPos(m.pos());
        s.setRot(m.rot());
        s.setDeltaMovement(m.vel().scale(0.05));
        s.setPhase(ShipEntity.Phase.values()[Math.floorMod(m.phase(), 4)]);
        s.setEngine(m.main(), m.vertical(), m.gear());
        s.setHeat(m.heat());
        s.positionRider(p);
        p.fallDistance = 0;
        p.serverLevel().getChunkSource().move(p);
        if (s.tickCount % 10 == 0 || m.jumped()) prepare(s);
    }

    /** Acima disto o chao que se ve e o pintado, entao nada precisa carregar embaixo. */
    private static final double CRUISE_Y = 560, CRUISE_SPEED = 110;

    /**
     * Nenhum servidor gera chunks a mil blocos por segundo. Alto e rapido, a entidade fica parada onde estava e so a posicao anda;
     * quando a nave freia ou desce, os chunks do lugar novo sao preparados e ela vai para la de uma vez, sem ninguem ver.
     */
    private static boolean cruise(ShipEntity s, Net.State m) {
        boolean fast = s.level().dimension() == Level.OVERWORLD && m.pos().y > CRUISE_Y && Math.hypot(m.vel().x, m.vel().z) > CRUISE_SPEED && Math.abs(m.pos().x) < 2.99e7 && Math.abs(m.pos().z) < 2.99e7;
        if (!fast && !s.cruising()) return false;
        if (!fast && ((ServerLevel) s.level()).isPositionEntityTicking(BlockPos.containing(m.pos()))) { s.setCruise(null); return false; }
        s.setCruise(m.pos());
        s.setRot(m.rot());
        s.setDeltaMovement(m.vel().scale(0.05));
        s.setPhase(ShipEntity.Phase.FLIGHT);
        s.setEngine(m.main(), m.vertical(), m.gear());
        if (s.tickCount % 10 == 0) { if (!fast) hold((ServerLevel) s.level(), m.pos().x, m.pos().z, 3); prepare(s); }
        return true;
    }

    /** Sair do jogo em voo rapido salva a nave onde ela estava de verdade. */
    public static void loggedOut(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity().getVehicle() instanceof ShipEntity s && s.cruising()) { Vec3 at = s.at(); s.setCruise(null); s.setPos(at); s.positionRider(e.getEntity()); }
    }

    /** Leva a nave para outro ponto do cosmos sem tela. Falso enquanto os chunks de la nao estao prontos: chame de novo no tick seguinte. */
    public static boolean jump(ShipEntity s, Vec3 dest) { return jump(s, dest, true); }

    /** stop: a nave chega parada; sem isso quem avisa o piloto e quem chamou. */
    static boolean jump(ShipEntity s, Vec3 dest, boolean stop) {
        ServerLevel l = (ServerLevel) s.level();
        if (l.dimension() != ModWorld.COSMOS) return false;
        if (!l.isPositionEntityTicking(BlockPos.containing(dest))) { hold(l, dest.x, dest.z, 3); return false; }
        s.setPos(dest);
        for (var e : s.getPassengers()) {
            s.positionRider(e);
            if (e instanceof ServerPlayer p) { l.getChunkSource().move(p); if (stop) PacketDistributor.sendToPlayer(p, new Net.Correct(dest)); }
        }
        return true;
    }

    public static void leave(Net.Leave m, IPayloadContext c) {
        ServerPlayer p = (ServerPlayer) c.player();
        if (!(p.getVehicle() instanceof ShipEntity s) || s.getId() != m.ship() || s.phase() != ShipEntity.Phase.PARKED) return;
        s.swapping = true;
        p.stopRiding();
        s.swapping = false;
    }

    /** So conta batida que combina com a velocidade que o servidor viu. */
    public static void impact(Net.Impact m, IPayloadContext c) {
        ShipEntity s = shipOf((ServerPlayer) c.player(), m.ship());
        if (s == null || !finite(m.normal()) || !(m.speed() > 0) || s.phase() == ShipEntity.Phase.IGNITION) return;
        double most = s.spec().highSpeed() * 1.3;
        ShipHooks.impact.hit(s, Math.min(m.speed(), most), m.normal().normalize());
    }

    private static boolean finite(Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z) && Math.abs(v.x) < 2.999e7 && Math.abs(v.z) < 2.999e7 && Math.abs(v.y) < 1e7;
    }

    private static boolean plausibleJump(ShipEntity s, Vec3 to) {
        if (s.level().dimension() != ModWorld.COSMOS) return false;
        double t = s.level().getDayTime();
        Vec3 now = s.position();
        if (Universe.isSpace(now.z)) {
            Vector3d at = new Vector3d(now.x, now.y, now.z);
            Body b = Universe.nearest(at);
            if (b == null || !b.landable() || b.isEarth()) return false;
            Vector3d e = Frames.toSurface(b, at, t);
            return e.y < b.baseY() + Frames.SWAP_ALTITUDE + 600 && to.distanceTo(new Vec3(b.originX() + e.x, e.y, b.originZ() + e.z)) < 500;
        }
        Body b = Universe.surfaceAt(now.x, now.z);
        if (b == null) return false;
        if (Math.abs(Math.abs(to.x - now.x) - b.circumference()) < 200 && Math.abs(to.z - now.z) < 200) return true;
        if (now.y < b.baseY() + Frames.SWAP_ALTITUDE - 300) return false;
        Vector3d e = Frames.toSpace(b, now.x - b.originX(), now.y, now.z - b.originZ(), t).pos();
        return to.distanceTo(new Vec3(e.x, e.y, e.z)) < 60;
    }

    /** Segura e gera os chunks do outro lado antes da nave chegar la. */
    private static void prepare(ShipEntity s) {
        ServerLevel l = (ServerLevel) s.level();
        double t = l.getDayTime();
        if (l.dimension() == Level.OVERWORLD) {
            if (s.at().y > PREPARE_UP) {
                Vector3d e = Frames.toSpace(earth(), 0, earth().baseY() + Frames.SWAP_ALTITUDE, 0, t).pos();
                hold(l.getServer().getLevel(ModWorld.COSMOS), e.x, e.z, 3);
            }
        } else if (s.inSpace()) {
            Vector3d at = new Vector3d(s.getX(), s.getY() + s.spec().pivot(), s.getZ());
            Body b = Universe.nearest(at);
            if (b == null || !b.landable()) return;
            Vector3d e = Frames.toSurface(b, at, t);
            if (e.y - b.baseY() > PREPARE_DOWN) return;
            if (b.isEarth()) hold(l.getServer().overworld(), s.anchor().getX() + e.x, s.anchor().getZ() + e.z, 4);
            else hold(l, b.originX() + e.x, b.originZ() + e.z, 4);
        }
    }

    static void hold(ServerLevel l, double x, double z, int radius) {
        if (l == null) return;
        ChunkPos c = new ChunkPos(BlockPos.containing(x, 0, z));
        l.getChunkSource().addRegionTicket(ARRIVAL, c, radius, c);
    }

    private static Body earth() { return Universe.SOL.body("earth"); }

    public static void swap(Net.SwapRequest m, IPayloadContext c) {
        ServerPlayer p = (ServerPlayer) c.player();
        ShipEntity s = shipOf(p, m.ship());
        if (s == null) return;
        ServerLevel from = (ServerLevel) s.level(), to;
        double t = from.getDayTime();
        Body earth = earth();
        Vec3 dest;
        BlockPos anchor;
        if (m.toSpace()) {
            to = from.getServer().getLevel(ModWorld.COSMOS);
            if (to == null || from.dimension() != Level.OVERWORLD || s.at().y < earth.baseY() + Frames.SWAP_ALTITUDE - 200) return;
            anchor = new BlockPos(m.anchorX(), 0, m.anchorZ());
            Vector3d e = Frames.toSpace(earth, s.at().x - anchor.getX(), s.at().y + s.spec().pivot(), s.at().z - anchor.getZ(), t).pos();
            dest = new Vec3(e.x, e.y - s.spec().pivot(), e.z);
        } else {
            to = from.getServer().overworld();
            if (!s.inSpace() || dev.spacecraft.world.Home.destroyed(from.getServer(), "earth")) return;
            anchor = s.anchor();
            Vector3d e = Frames.toSurface(earth, new Vector3d(s.getX(), s.getY() + s.spec().pivot(), s.getZ()), t);
            if (e.y > earth.baseY() + Frames.SWAP_ALTITUDE + 200) return;
            dest = new Vec3(anchor.getX() + e.x, e.y - s.spec().pivot(), anchor.getZ() + e.z);
        }
        // so ter o chunk nao basta: ate ele ticar entidades a nave fica invisivel no nivel novo e o piloto a perde
        if (!to.isPositionEntityTicking(BlockPos.containing(dest))) {
            hold(to, dest.x, dest.z, 3);
            return;
        }
        s.setAnchor(anchor);
        s.setCruise(null);
        for (var e : s.getPassengers()) if (e instanceof ServerPlayer q) PacketDistributor.sendToPlayer(q, new Net.Arm(m.toSpace(), anchor.getX(), anchor.getZ()));
        s.swapping = true;
        s.changeDimension(new DimensionTransition(to, dest, Vec3.ZERO, p.getYRot(), p.getXRot(), DimensionTransition.DO_NOTHING));
    }
}
