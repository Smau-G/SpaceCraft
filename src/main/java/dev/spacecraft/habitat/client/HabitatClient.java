package dev.spacecraft.habitat.client;

import com.mojang.logging.LogUtils;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.dev.Film;
import dev.spacecraft.client.sky.SkyView;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.habitat.Cells;
import dev.spacecraft.habitat.Course;
import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.HabitatNet;
import dev.spacecraft.habitat.Leg;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.slf4j.Logger;

/** O que o jogador ve da nave habitavel: a viagem nas janelas, a nave por fora e a passagem sem corte entre chao e espaco. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
public final class HabitatClient {
    private static final Logger LOG = LogUtils.getLogger();
    public static final Map<UUID, Habitat> SHIPS = new HashMap<>();

    /** Relogios que andam por quadro; o do servidor so chega uma vez por segundo. */
    private static double gameTime = Double.NaN, dayTime;
    private static long last;
    private static long armedUntil;

    /** Imagem de cada nave, tirada quando os blocos dela mudaram de lugar. */
    private static final Map<UUID, HabitatMesh> MESHES = new HashMap<>();
    /** Nave desenhada no lugar dos blocos enquanto os chunks do lugar novo nao ficam prontos. */
    private static Habitat filled;
    private static long filledSince;

    /** Ha uma passagem entre niveis em curso: sem tela e sem cortar o som. */
    public static boolean armed() { return Util.getMillis() < armedUntil; }

    /** Pousou, mas o lado de fora ainda nao foi montado. */
    static boolean waiting(Habitat h) { return filled == h && !h.leg.kind().aloft(); }

    /** A camera esta numa nave: os blocos em volta sao a propria nave, nada se desfaz no globo pintado. */
    public static boolean inside(Vec3 cam) {
        if (aloft(cam) != null) return true;
        ClientLevel l = Minecraft.getInstance().level;
        for (Habitat h : SHIPS.values()) if (l != null && h.dim == l.dimension() && h.near(cam, 1)) return true;
        return false;
    }

    public static double now() { return gameTime; }

    /** Nave em voo cujos blocos estao na celula deste ponto. */
    public static Habitat aloft(Vec3 p) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null || !Cells.inside(l, p.x, p.z)) return null;
        int cell = Cells.at(p.x, p.z);
        for (Habitat h : SHIPS.values()) if (h.cell == cell) return h;
        return null;
    }

    public static Course.Fix fix(Habitat h) { return h.fix(gameTime, dayTime); }

    /** O ceu visto de dentro (ou de perto) de uma nave em voo; null em qualquer outro lugar. */
    public static SkyView sky(Vec3 cam) {
        Habitat h = aloft(cam);
        if (h == null || Double.isNaN(gameTime)) return null;
        Course.Fix f = fix(h);
        return new SkyView(Habitat.toSpace(f, h.pivot(), cam), f.rot().conjugate(new Quaterniond()), Universe.SOL, f.body(),
                f.body() == null ? Double.POSITIVE_INFINITY : f.altitude(), dayTime, Util.getMillis() / 1000.0, false);
    }

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        @SubscribeEvent static void setup(FMLClientSetupEvent e) {
            HabitatNet.onSheet = h -> { Habitat was = SHIPS.put(h.id, h); Habitat.relink(SHIPS);
                // vai encostar em alguem: pede de novo a imagem das duas, que podem ter mudado por dentro
                if (h.link != null && (was == null || was.link == null)) { stale(h.id); stale(h.link.host()); }
                if (filled != null && filled.id.equals(h.id)) filled = h; };
            HabitatNet.onGauges = g -> {
                Habitat h = SHIPS.get(g.ship());
                if (h == null) return;
                h.readGauges(g.tag());
                if (g.open()) Minecraft.getInstance().setScreen(new HelmScreen(h.id));
            };
            HabitatNet.onGone = SHIPS::remove;
            HabitatNet.onLook = l -> {
                Habitat h = SHIPS.get(l.ship());
                dev.spacecraft.habitat.Replica r = h == null ? null : dev.spacecraft.habitat.Replica.unpack(h, l.blocks());
                if (r == null) return;
                HabitatMesh now = new HabitatMesh(r, h), old = MESHES.put(h.id, now);
                if (old != null) { now.open = old.open; old.close(); }
                else if (!h.leg.kind().aloft() || h.leg.kind() == Leg.Kind.ORBIT || h.leg.kind() == Leg.Kind.CRUISE) now.open = 1;
            };
            HabitatNet.onShift = HabitatClient::shifted;
            ShipFx.init();
            net.createmod.ponder.foundation.PonderIndex.addPlugin(new ShipPonder());
        }

        @SubscribeEvent static void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) {
            e.registerBlockEntityRenderer(dev.spacecraft.habitat.HabitatContent.SOLAR_WING_ENTITY.get(), c -> new ShipFx.Wing());
            e.registerBlockEntityRenderer(dev.spacecraft.habitat.HabitatContent.RAMP_ENTITY.get(), c -> new ShipFx.Ramp());
        }
    }

    private static final Map<UUID, Long> ASKED = new java.util.HashMap<>();
    private static void stale(UUID ship) { ASKED.put(ship, 0L); }

    /** Pede ao servidor a imagem de uma nave que da para ver e que este cliente nao tem. */
    private static void ask(Habitat h, Vec3 cam) {
        Long at = ASKED.get(h.id);
        boolean old = at != null && at == 0;
        if (MESHES.containsKey(h.id) && !old || at != null && Util.getMillis() - at < 5000 || outside(h, cam) == null) return;
        ASKED.put(h.id, Util.getMillis());
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new HabitatNet.Ask(h.id));
    }

    /** Uma escotilha vista no espaco: centro, lado de fora e se esta livre. */
    public record Port(UUID ship, BlockPos hatch, Vec3 at, Vec3 out, boolean free) {}

    /** A escotilha de nave habitavel mais proxima deste ponto do espaco, livre ou nao; null se nenhuma ate range. */
    public static Port port(Vec3 p, double range) {
        Port best = null;
        for (Habitat h : SHIPS.values()) {
            if (!h.leg.kind().aloft() || Double.isNaN(gameTime)) continue;
            Course.Fix f = fix(h);
            for (var k : h.hatches) {
                Vector3d a = dev.spacecraft.habitat.Docking.where(h, f, k), o = dev.spacecraft.habitat.Docking.outward(f, k);
                double d = a.distance(p.x, p.y, p.z);
                if (d > range) continue;
                boolean free = !h.guests.containsKey(k.at()) && SHIPS.values().stream().noneMatch(g -> g.link != null && (g == h && g.link.mine().at().equals(k.at()) || g.link.host().equals(h.id) && g.link.theirs().at().equals(k.at())));
                range = d;
                best = new Port(h.id, k.at(), new Vec3(a.x, a.y, a.z), new Vec3(o.x, o.y, o.z), free);
            }
        }
        return best;
    }

    private static void shifted(HabitatNet.Shift s) {
        Minecraft mc = Minecraft.getInstance();
        Habitat h = SHIPS.get(s.ship());
        if (h == null || mc.level == null) return;
        if (s.otherLevel()) armedUntil = Util.getMillis() + 10_000;
        long t = Util.getNanos();
        HabitatMesh mesh = new HabitatMesh(mc.level, h), old = MESHES.put(h.id, mesh);
        if (old != null) old.close();
        ShipSmoke.remember(mc.level, h);
        if (h.near(mc.player.position(), 1)) { stand = mc.player.position().subtract(Vec3.atLowerCornerOf(h.min)); filled = h; filledSince = Util.getMillis(); }
        h.min = s.to();
        LOG.info("nave guardada: {} blocos em {} ms", mesh.blocks, (Util.getNanos() - t) / 1_000_000);
    }

    @SubscribeEvent static void out(ClientPlayerNetworkEvent.LoggingOut e) {
        SHIPS.clear();
        gameTime = Double.NaN;
        MESHES.values().forEach(HabitatMesh::close);
        MESHES.clear();
        ASKED.clear();
        filled = null;
    }

    @SubscribeEvent static void frame(RenderFrameEvent.Pre e) {
        long t = Util.getNanos();
        double dt = Film.on() ? Film.STEP : Math.min(0.25, (t - last) / 1e9);
        last = t;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        frameTicks = dt * 20;
        double tick = dt * (Film.on() ? 20 : mc.level.tickRateManager().tickrate()), g = mc.level.getGameTime(), d = mc.level.getDayTime();
        if (Double.isNaN(gameTime) || Math.abs(g - gameTime) > 60) { gameTime = g; dayTime = d; return; }
        gameTime += tick;
        gameTime += (g - gameTime) * Math.min(1, dt * 0.5);
        if (Math.abs(d - dayTime) > 100) dayTime = d;
        else {
            if (mc.level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT)) dayTime += tick;
            dayTime += (d - dayTime) * Math.min(1, dt * 0.5);
        }
    }

    /** Depois do ceu desfazer a borda do chao: a nave que passa voando nao se desfaz junto. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST) static void drawFlying(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || mc.level == null || Double.isNaN(gameTime)) return;
        Vec3 cam = e.getCamera().getPosition();
        for (Habitat h : SHIPS.values()) {
            HabitatMesh mesh = MESHES.get(h.id);
            Matrix4f at = mesh == null ? null : outside(h, cam);
            if (at != null) mesh.draw(new Matrix4f(e.getModelViewMatrix()).mul(at), e.getProjectionMatrix(), new Vector3f());
        }
    }

    /** Antes do ceu desfazer a borda do chao, para a nave contar como chao. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST) static void draw(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || Double.isNaN(gameTime)) return;
        Vec3 cam = e.getCamera().getPosition();
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            if (filled != null) {
                HabitatMesh mesh = MESHES.get(filled.id);
                if (mesh == null || ready(mc, filled) || Util.getMillis() - filledSince > 40_000) {
                    LOG.info("chunks do lugar novo prontos em {} ms", Util.getMillis() - filledSince);
                    filled = null;
                } else if (filled.near(cam, 200)) {
                    mesh.draw(e.getModelViewMatrix(), e.getProjectionMatrix(), new Vector3f((float) (filled.min.getX() - cam.x), (float) (filled.min.getY() - cam.y), (float) (filled.min.getZ() - cam.z)));
                }
            }
        }
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            for (Habitat h : SHIPS.values()) {
                Matrix4f at = outside(h, cam);
                HabitatMesh far = at == null ? null : MESHES.get(h.id);
                if (far != null) {
                    var buf = mc.renderBuffers().bufferSource();
                    ShipFx.wings(h, far, at, buf);
                    buf.endBatch();
                }
                if (at == null && h.dim == mc.level.dimension() && h.near(cam, 256))
                    at = new Matrix4f().translation((float) (h.min.getX() - cam.x), (float) (h.min.getY() - cam.y), (float) (h.min.getZ() - cam.z));
                if (at != null) ShipSmoke.fire(h, fix(h), new Matrix4f(e.getModelViewMatrix()).mul(at));
                if (h.dim == mc.level.dimension() && h.near(cam, -0.2)) { ShipSmoke.plasma(h, fix(h), e, cam); ShipSmoke.curtain(h, fix(h), e, cam); }
            }
        }
    }

    /** Centro da nave como se ve daqui de fora: nos blocos dela, ou voando no ceu. */
    static Vec3 seen(Habitat h, Vec3 cam) {
        Matrix4f m = outside(h, cam);
        if (m == null) return Vec3.atLowerCornerOf(h.min).add(h.size.getX() / 2.0, h.size.getY() / 2.0, h.size.getZ() / 2.0);
        Vector3f c = m.transformPosition(new Vector3f(h.size.getX() / 2F, h.size.getY() / 2F, h.size.getZ() / 2F));
        return cam.add(c.x, c.y, c.z);
    }

    /** Onde a pessoa estava na nave quando os blocos mudaram de lugar. */
    private static Vec3 stand;
    static double frameTicks;

    static boolean settled() { return filled == null; }

    /** Leva os blocos da nave (a partir do canto minimo) para onde ela esta voando, em relacao a camera; null se daqui nao se ve. */
    private static Matrix4f outside(Habitat h, Vec3 cam) {
        Minecraft mc = Minecraft.getInstance();
        if (!h.leg.kind().aloft()) return null;
        Habitat here = aloft(cam);
        if (here != null) {
            // de dentro de uma nave: a outra aparece em relacao a esta, em tamanho real
            if (here == h || !here.leg.kind().aloft()) return null;
            Course.Fix a = fix(here), b = fix(h);
            Quaterniond back = new Quaterniond(a.rot()).conjugate();
            Vector3d to = back.transform(new Vector3d(b.pos()).sub(a.pos()));
            if (to.length() > 600) return null;
            Vec3 c = here.pivot().subtract(cam);
            return new Matrix4f().translation((float) (to.x + c.x), (float) (to.y + c.y), (float) (to.z + c.z)).rotate(new org.joml.Quaternionf(back.mul(b.rot())))
                    .translate(-h.size.getX() / 2F, 0, -h.size.getZ() / 2F);
        }
        if (Cells.inside(mc.level, cam.x, cam.z)) return null;
        Course.Fix f = fix(h);
        boolean earth = mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD;
        if (!earth && mc.level.dimension() != dev.spacecraft.world.ModWorld.COSMOS) return null;
        Vector3d at;
        Quaterniond rot = new Quaterniond(f.rot());
        if (!earth && Universe.isSpace(cam.z)) at = f.pos();
        else {
            var b = earth ? Universe.SOL.body("earth") : Universe.surfaceAt(cam.x, cam.z);
            if (b == null || f.body() != b) return null;
            Vector3d s = Frames.toSurface(b, f.pos(), dayTime);
            rot.premul(Frames.toSpace(b, s.x, s.y, s.z, dayTime).rot().conjugate(new Quaterniond()));
            at = s.add(earth ? h.anchor.getX() : b.originX(), 0, earth ? h.anchor.getZ() : b.originZ());
        }
        at.sub(cam.x, cam.y, cam.z);
        if (at.length() > 1200) return null;
        return new Matrix4f().translation((float) at.x, (float) at.y, (float) at.z).rotate(new org.joml.Quaternionf(rot)).translate(-h.size.getX() / 2F, 0, -h.size.getZ() / 2F);
    }

    @SubscribeEvent static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused() || Double.isNaN(gameTime)) return;
        // enquanto o piso nao chega do servidor, ninguem cai
        if (filled != null && stand != null && mc.player != null && !mc.player.isSpectator()) {
            if (!filled.dim.equals(mc.level.dimension()) || mc.level.getBlockState(filled.min.offset(filled.helm)).is(dev.spacecraft.habitat.HabitatContent.HELM.get())) stand = null;
            else { mc.player.setPos(Vec3.atLowerCornerOf(filled.min).add(stand)); mc.player.setDeltaMovement(Vec3.ZERO); mc.player.fallDistance = 0; }
        }
        if (mc.level.getGameTime() % 10 == 0) for (Habitat h : SHIPS.values()) ask(h, mc.gameRenderer.getMainCamera().getPosition());
        for (Habitat h : SHIPS.values()) ShipSmoke.tick(mc.level, h, fix(h));
    }

    /** Tudo o que da para ver da nave ja foi montado? Partes tapadas pelo casco o jogo nunca monta, entao nao se espera por elas. */
    private static boolean ready(Minecraft mc, Habitat h) {
        if (Util.getMillis() - filledSince < 1500 || !h.dim.equals(mc.level.dimension())) return false;
        BlockPos a = h.min, b = h.min.offset(h.size).offset(-1, -1, -1);
        int far = mc.options.getEffectiveRenderDistance() - 1, cx = mc.player.chunkPosition().x, cz = mc.player.chunkPosition().z;
        for (int x = a.getX() >> 4; x <= b.getX() >> 4; x++) for (int z = a.getZ() >> 4; z <= b.getZ() >> 4; z++)
            if (Math.max(Math.abs(x - cx), Math.abs(z - cz)) <= far && !mc.level.getChunkSource().hasChunk(x, z)) return false;
        return mc.levelRenderer.hasRenderedAllSections() && mc.levelRenderer.isSectionCompiled(mc.player.blockPosition());
    }

    /** O casco treme com os motores. */
    @SubscribeEvent static void shake(ViewportEvent.ComputeCameraAngles e) {
        Vec3 c = e.getCamera().getPosition();
        for (Habitat h : SHIPS.values()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || h.dim != mc.level.dimension() || h.leg.kind() == Leg.Kind.LANDED || !h.near(c, 1)) continue;
            Course.Fix f = fix(h);
            double k = f.lift() * 0.5 + f.main() * (h.leg.kind() == Leg.Kind.ASCENT ? 0.6 : 0.12) + f.heat() * 0.9, t = Util.getMillis() / 1000.0;
            e.setPitch((float) (e.getPitch() + (Math.sin(t * 47) + Math.sin(t * 31.7)) * 0.16 * k));
            e.setYaw((float) (e.getYaw() + (Math.sin(t * 53 + 2) + Math.sin(t * 28.3)) * 0.12 * k));
            e.setRoll((float) (e.getRoll() + (Math.sin(t * 41 + 1) + Math.sin(t * 23.9)) * 0.14 * k));
            return;
        }
    }
}
