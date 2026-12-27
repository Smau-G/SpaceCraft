package teste;

import java.io.File;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

/** Le um roteiro de texto: mundo, cmd, espera, foto, medir, fim, tecla, estado. */
@EventBusSubscriber(modid = "sctest", value = Dist.CLIENT)
public class Roteiro {
    static final String ARQ = System.getProperty("teste.roteiro", "");
    static List<String> linhas; static int i, espera, dim; static boolean abriu;
    static int volta = 1; static final Set<String> OUVIDO = new HashSet<>();
    @SubscribeEvent static void chat(ClientChatReceivedEvent e) { String m = e.getMessage().getString(); int k = m.indexOf("SINAL "); if (k >= 0) OUVIDO.add(m.substring(k + 6).trim()); }
    static final List<String> FOTOS = new ArrayList<>();
    static long ultimo; static List<Double> quadros; static String medida; static String tela = "";

    static volatile long vigia; static Thread render;
    static { var t = new Thread(() -> { long visto = 0;
        while (true) { try { Thread.sleep(40); } catch (InterruptedException x) { return; }
            long u = vigia; if (u != 0 && u != visto && System.nanoTime() - u > 300_000_000L && render != null) { visto = u;
                var b = new StringBuilder("[TRAVOU] pilha do desenho:"); int k = 0;
                for (var q : render.getStackTrace()) if (k++ < 22) b.append("\n[TRAVOU]    ").append(q.getClassName().replace("net.minecraft.", "")).append('.').append(q.getMethodName()).append(':').append(q.getLineNumber());
                System.out.println(b); } } }, "vigia"); t.setDaemon(true); t.start(); }
    static void log(String s) { System.out.println("[TESTE] " + s); }

    @SubscribeEvent static void tick(ClientTickEvent.Post e) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        { String t = mc.screen == null ? "" : mc.screen.getClass().getSimpleName();
        if (!t.equals(tela)) { log("TELA " + (t.isEmpty() ? "(nenhuma)" : t) + (mc.screen == null ? "" : " titulo=" + mc.screen.getTitle().getString())); tela = t; } }
        if (ARQ.isEmpty()) return;
        if (linhas == null) linhas = Files.readAllLines(Path.of(ARQ));
        if (mc.level == null) {
            if (!abriu && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                abriu = true;
                log("menu principal aberto; provisorios=" + Teste.PROVISORIOS.size());
                String[] w = linhas.get(0).split(" ");
                if (w[0].equals("conectar")) {
                    mc.options.renderDistance().set(6); mc.options.pauseOnLostFocus = false; mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
                    net.minecraft.client.gui.screens.ConnectScreen.startConnecting(mc.screen, mc, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString("127.0.0.1"),
                        new net.minecraft.client.multiplayer.ServerData("t", "127.0.0.1", net.minecraft.client.multiplayer.ServerData.Type.OTHER), false, null);
                    i = volta; return;
                }
                mc.options.renderDistance().set(8); mc.options.pauseOnLostFocus = false;
                mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
                var preset = w[1].equals("flat") ? WorldPresets.FLAT : WorldPresets.NORMAL;
                mc.createWorldOpenFlows().createFreshLevel(w[2] + System.currentTimeMillis() % 100000,
                    new LevelSettings(w[2], GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(20261226L, true, false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(preset).value().createWorldDimensions(), mc.screen);
                i = 1;
            }
            return;
        }
        if (mc.player == null || !abriu) return;
        if (espera-- > 0) return;
        espera = 0;
        while (i < linhas.size()) {
            String l = linhas.get(i++).trim();
            if (l.isEmpty() || l.startsWith("#")) continue;
            String[] p = l.split(" ", 2); String a = p.length > 1 ? p[1] : "";
            switch (p[0]) {
                case "espera" -> { espera = Integer.parseInt(a); return; }
                case "reconectar" -> { mc.execute(() -> { mc.level.disconnect(); mc.disconnect(); mc.setScreen(new TitleScreen()); }); log("SAIU"); abriu = false; linhas.set(0, "conectar"); volta = i; return; }
                case "aguarda" -> { if (!OUVIDO.contains(a)) { i--; return; } }
                case "naves" -> { for (var en : mc.level.entitiesForRendering()) if (en instanceof dev.spacecraft.ship.ShipEntity || en instanceof net.minecraft.world.entity.player.Player) log("VE " + a + " " + en.getName().getString() + " " + en.position() + " passageiros=" + en.getPassengers().size() + " montado=" + (en.getVehicle() != null) + (en instanceof dev.spacecraft.ship.ShipEntity sh ? " fase=" + sh.phase() : "")); }
                case "olhar" -> { String[] k = a.split(" "); mc.player.setYRot(Float.parseFloat(k[0])); mc.player.setXRot(Float.parseFloat(k[1])); }
                case "foto" -> { FOTOS.add(a); espera = 2; return; }
                case "cmd" -> cmd(mc, a);
                case "hud" -> mc.options.hideGui = !a.equals("sim");
                case "fov" -> mc.options.fov().set(Integer.parseInt(a));
                case "vista" -> mc.options.renderDistance().set(Integer.parseInt(a));
                case "medir" -> { medida = a; quadros = new ArrayList<>(); }
                case "parar" -> medir();
                case "tecla" -> { String[] k = a.split(" "); for (KeyMapping m : mc.options.keyMappings) if (m.getName().equals(k[0])) { m.setDown(k[1].equals("1")); if (k[1].equals("1")) KeyMapping.click(m.getKey()); } }
                case "estado" -> log("ESTADO " + a + " dim=" + mc.level.dimension().location() + " pos=" + mc.player.position() + " vel=" + mc.player.getDeltaMovement() + " g=" + mc.player.getGravity() + " chao=" + mc.player.onGround() + " vida=" + mc.player.getHealth() + " montado=" + mc.player.getVehicle());
                case "modelo" -> { String[] k = a.split(" "); MODELOS.add(new Mod(k[0], Double.parseDouble(k[1]), Double.parseDouble(k[2]), Double.parseDouble(k[3]), Float.parseFloat(k[4]))); }
                case "fim" -> { log("FIM"); mc.stop(); return; }
                default -> log("?? " + l);
            }
        }
        mc.stop();
    }
    static void cmd(Minecraft mc, String c) {
        var srv = mc.getSingleplayerServer();
        srv.execute(() -> {
            ServerPlayer pl = srv.getPlayerList().getPlayers().get(0);
            CommandSource src = new CommandSource() {
                public void sendSystemMessage(Component m) { log("CMD " + c + " => " + m.getString()); }
                public boolean acceptsSuccess() { return !c.startsWith("fill") && !c.startsWith("setblock"); }
                public boolean acceptsFailure() { return true; }
                public boolean shouldInformAdmins() { return false; }
            };
            srv.getCommands().performPrefixedCommand(new CommandSourceStack(src, pl.position(), pl.getRotationVector(), pl.serverLevel(), 4, "teste", Component.literal("teste"), srv, pl), c);
        });
    }
    static void medir() {
        if (quadros == null || quadros.isEmpty()) return;
        var q = new ArrayList<>(quadros); Collections.sort(q);
        double soma = q.stream().mapToDouble(d -> d).sum();
        log(String.format(Locale.ROOT, "MEDIDA %s quadros=%d media=%.1fms p99=%.1fms pior=%.1fms tick_servidor=%.1fms", medida, q.size(), soma / q.size(), q.get((int) (q.size() * .99)), q.get(q.size() - 1), (Minecraft.getInstance().getSingleplayerServer() == null ? 0 : Minecraft.getInstance().getSingleplayerServer().getAverageTickTimeNanos() / 1e6)));
        quadros = null;
    }
    @SubscribeEvent static void quadro(RenderFrameEvent.Post e) {
        long n = System.nanoTime(); render = Thread.currentThread(); vigia = Minecraft.getInstance().level == null ? 0 : n;
        if (vigia != 0 && ultimo != 0 && n - ultimo > 300_000_000L) log("QUADRO LENTO " + (n - ultimo) / 1000000 + " ms y=" + (Minecraft.getInstance().player == null ? 0 : (int) Minecraft.getInstance().player.getY()));
        if (quadros != null && ultimo != 0) quadros.add((n - ultimo) / 1e6);
        ultimo = n;
        for (String s : FOTOS) Screenshot.grab(new File("."), s + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> log("foto " + s));
        FOTOS.clear();
    }

    record Mod(String nome, double x, double y, double z, float giro) {}
    static final List<Mod> MODELOS = new ArrayList<>();
    static final Map<String, Object[]> CACHE = new HashMap<>();
    static Object[] carrega(String n) throws Exception {
        Object[] r = CACHE.get(n); if (r != null) return r;
        Class<?> c = Class.forName("dev.spacecraft.client.model." + n);
        var part = ((net.minecraft.client.model.geom.builders.LayerDefinition) c.getMethod("createBodyLayer").invoke(null)).bakeRoot();
        r = new Object[]{part, c.getField("TEXTURE").get(null), null};
        try { var g = (net.minecraft.resources.ResourceLocation) c.getField("GLOW").get(null);
            if (Minecraft.getInstance().getResourceManager().getResource(g).isPresent()) r[2] = g; else log("BRILHO FALTA " + g); } catch (NoSuchFieldException x) {}
        CACHE.put(n, r); return r;
    }
    @SubscribeEvent static void desenha(RenderLevelStageEvent e) throws Exception {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || MODELOS.isEmpty()) return;
        var mc = Minecraft.getInstance(); var cam = e.getCamera().getPosition(); var ps = new com.mojang.blaze3d.vertex.PoseStack();
        var buf = mc.renderBuffers().bufferSource(); int ov = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        for (Mod m : MODELOS) {
            Object[] r = carrega(m.nome); var part = (net.minecraft.client.model.geom.ModelPart) r[0];
            ps.pushPose(); ps.translate(m.x - cam.x, m.y - cam.y, m.z - cam.z);
            ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180 - m.giro)); ps.scale(-1, -1, 1); ps.translate(0, -1.501, 0);
            int luz = net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level, net.minecraft.core.BlockPos.containing(m.x, m.y + 1, m.z));
            part.render(ps, buf.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull((net.minecraft.resources.ResourceLocation) r[1])), luz, ov);
            if (r[2] != null) part.render(ps, buf.getBuffer(net.minecraft.client.renderer.RenderType.eyes((net.minecraft.resources.ResourceLocation) r[2])), 15728880, ov);
            ps.popPose();
        }
        buf.endBatch();
    }
}
