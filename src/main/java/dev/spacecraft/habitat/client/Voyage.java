package dev.spacecraft.habitat.client;

import dev.spacecraft.client.dev.Film;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import dev.spacecraft.habitat.Habitat;
import dev.spacecraft.habitat.Habitats;
import dev.spacecraft.habitat.Leg;
import dev.spacecraft.habitat.part.RampBlock;
import dev.spacecraft.habitat.part.SupportBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** -Pcena=hab:filme  a viagem inteira em video: rampa, painel, decolagem, orbita, viagem, pouso em Marte. */
final class Voyage implements Scene {
    /** Tomada: preparo no servidor, espera em ticks, duracao em quadros, caminho do olho e do alvo (em blocos da nave), acoes por quadro. */
    private static final class Take {
        final String name; final int wait, frames;
        Runnable prepare = () -> {};
        java.util.function.IntConsumer each = i -> {};
        Supplier<Vec3> base = Voyage::corner;
        Vec3[] eye; Vec3[] aim;
        boolean track, walk;
        Leg.Kind until;

        Take(String name, int wait, int frames, Vec3[] eye, Vec3... aim) { this.name = name; this.wait = wait; this.frames = frames; this.eye = eye; this.aim = aim; }
        Take on(Runnable r) { prepare = r; return this; }
        Take each(java.util.function.IntConsumer r) { each = r; return this; }
        Take from(Supplier<Vec3> b) { base = b; return this; }
        Take track() { track = true; return this; }
        Take walk() { walk = true; return this; }
        Take until(Leg.Kind k) { until = k; return this; }
    }

    private final List<Take> takes = new ArrayList<>();
    private BlockPos home;
    private Vec3 ground, mars;
    private int stage = -1, since, frame, slow;
    private long beat = System.nanoTime();
    private int beats;
    private double rate = 20;

    private static Vec3 v(double x, double y, double z) { return new Vec3(x, y, z); }
    private static Vec3[] path(Vec3... p) { return p; }
    private static Habitat ship() { return HabitatClient.SHIPS.values().stream().findFirst().orElse(null); }
    private static Vec3 corner() { return Vec3.atLowerCornerOf(ship().min); }
    private static MinecraftServer server() { return Minecraft.getInstance().getSingleplayerServer(); }

    /** Faz algo com a nave do lado do servidor. */
    private static void order(java.util.function.BiConsumer<Habitats, Habitat> f) {
        MinecraftServer s = server();
        s.execute(() -> { Habitats all = Habitats.of(s); f.accept(all, all.all().iterator().next()); });
    }
    private static void skip(double to) { order((a, h) -> a.skip(server(), h, to)); }
    private static void ramp(boolean open) { order((a, h) -> RampBlock.set(server().getLevel(h.dim), h.min.offset(2, 1, 24), open)); }

    Voyage() {
        Vec3 mid = v(11.5, 5, 24);
        NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Pre.class, e -> frame());
        takes.add(new Take("lua", 60, 150, path(v(-24, 13, -20), v(-30, 9, 6), v(-24, 6, 34)), mid));
        takes.add(new Take("rampa", 15, 105, path(v(-9, 2.6, 17), v(-7.5, 2.4, 20)), v(3, 2.6, 24.5)).each(i -> { if (i == 10) ramp(true); }));
        takes.add(new Take("entrar", 10, 170, path(v(-9, 1.7, 24.5), v(-3, 2, 24.5), v(3, 2.65, 24.5), v(9.5, 2.65, 25.5)), v(8, 2.4, 24.5), v(10, 2.4, 25), v(14, 2.3, 28), v(17, 1.8, 32)).walk());
        takes.add(new Take("corredor", 10, 130, path(v(11.5, 2.65, 19), v(11.5, 2.65, 6.6)), v(11.5, 2.5, 0), v(11.5, 2.1, 2)).walk());
        takes.add(new Take("painel", 10, 130, path(v(11.5, 2.65, 6.6)), v(11.5, 2.1, 2)).each(i -> {
            Minecraft mc = Minecraft.getInstance();
            if (i == 5) mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(corner().add(11.5, 2, 4.9), Direction.SOUTH, ship().min.offset(11, 1, 4), false));
            if (i == 60 && mc.screen instanceof HelmScreen s) s.choose("mars");
            if (i == 122) mc.setScreen(null);
        }));
        takes.add(new Take("decolagem", 40, 330, path(v(-34, 3, -14), v(-37, 2.5, -6)), mid).from(() -> ground).track()
                .on(() -> { order((a, h) -> { String err = a.launch(server(), h, null); System.out.println("CENA: decolar " + err); a.skip(server(), h, 0.55); }); }));
        takes.add(new Take("subida", 90, 100, path(v(11.5, 2.65, 7.4)), v(11.5, 2.9, 0)).on(() -> skip(0.3)));
        takes.add(new Take("borda", 10, 100, path(v(11.5, 2.65, 7.4)), v(11.5, 2.9, 0)).on(() -> skip(0.62)));
        takes.add(new Take("orbita", 40, 260, path(v(-34, 17, 66), v(-38, 14, 30), v(-24, 9, -14)), mid).on(() -> skip(0.985)).until(Leg.Kind.ORBIT));
        takes.add(new Take("partida", 40, 130, path(v(-16, 13, 84), v(-8, 10, 76)), mid).on(() -> { order((a, h) -> System.out.println("CENA: viajar " + a.launch(server(), h, "mars"))); skip(0.06); }).until(Leg.Kind.CRUISE));
        Block[] shelf = {Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BOOKSHELF, Blocks.LANTERN, Blocks.BOOKSHELF};
        takes.add(new Take("construir", 40, 150, path(v(9.5, 2.65, 21), v(10, 2.65, 20.5)), v(15.5, 2, 16.5)).on(() -> skip(0.3)).each(i -> {
            if (i % 18 == 17 && i / 18 < 6) { int k = i / 18; order((a, h) -> { var l = server().getLevel(h.dim); BlockPos p = h.min.offset(16, 1 + k / 3, 15 + k % 3);
                l.setBlockAndUpdate(p, shelf[k].defaultBlockState()); l.playSound(null, p, shelf[k].defaultBlockState().getSoundType().getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS); }); }
        }));
        takes.add(new Take("chegada", 40, 120, path(v(11.5, 2.65, 9), v(11.5, 2.65, 7)), v(11.5, 2.9, 0)).on(() -> skip(0.9)));
        takes.add(new Take("marte", 40, 130, path(v(-30, 14, -14), v(-34, 12, 4)), mid).on(() -> skip(0.999)).until(Leg.Kind.ORBIT));
        takes.add(new Take("descida", 20, 110, path(v(11.5, 2.65, 7.4)), v(11.5, 2.9, 0)).on(() -> { order((a, h) -> { System.out.println("CENA: pousar " + a.land(server(), h)); mars = Vec3.atLowerCornerOf(h.site); }); skip(0.55); }).until(Leg.Kind.DESCENT));
        takes.add(new Take("pouso", 240, 330, path(v(-36, 4, -10), v(-32, 3.5, -4)), mid).from(() -> mars).track().each(i -> { if (i == 0) skip(0.93); }));
        takes.add(new Take("descer", 30, 200, path(v(9, 2.65, 24.5), v(3, 2.65, 24.5), v(-3, 2, 24.5), v(-10, 1.8, 24.5)), v(-10, 2.2, 24.5), v(-30, 2.5, 22)).on(() -> ramp(true)).walk().until(Leg.Kind.LANDED));
        takes.add(new Take("fim", 10, 170, path(v(-13, 2.6, 18), v(-24, 6, 2), v(-30, 12, -16)), mid));
    }

    private static Vec3 along(Vec3[] p, double t) {
        if (p.length == 1) return p[0];
        double f = Mth.clamp(t, 0, 1) * (p.length - 1);
        int i = Math.min(p.length - 2, (int) f);
        double u = f - i;
        Vec3 a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], d = p[Math.min(p.length - 1, i + 2)];
        return b.scale(2).add(c.subtract(a).scale(u)).add(a.scale(2).subtract(b.scale(5)).add(c.scale(4)).subtract(d).scale(u * u))
                .add(b.scale(3).subtract(a).subtract(c.scale(3)).add(d).scale(u * u * u)).scale(0.5);
    }

    /** Nunca dentro do chao. */
    private static Vec3 dry(Vec3 e) {
        Body b = Universe.surfaceAt(e.x, e.z);
        if (b == null) return e;
        double top = -999;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) top = Math.max(top, Surface.of(b).height((int) Math.floor(e.x - b.originX()) + i, (int) Math.floor(e.z - b.originZ()) + j));
        return new Vec3(e.x, Math.max(e.y, top + 2.6), e.z);
    }

    /** Poe o olho do jogador onde a tomada manda. */
    private void pose(Take k, double t, boolean jump) {
        var p = Minecraft.getInstance().player;
        double s = t * t * (3 - 2 * t);
        Vec3 base = k.base.get(), eye = dry(base.add(along(k.eye, s))), aim = k.track ? HabitatClient.seen(ship(), eye) : base.add(along(k.aim, s));
        if (k.walk) eye = eye.add(0, Math.abs(Math.sin(t * k.frames / 30 * 5.2)) * 0.05, 0);
        Vec3 d = aim.subtract(eye), at = eye.subtract(0, p.getEyeHeight(), 0);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        if (jump) {
            HabitatScenes.onServer(l -> { var sp = l.getServer().getPlayerList().getPlayers().get(0); sp.teleportTo(l.getServer().getLevel(dev.spacecraft.world.ModWorld.COSMOS), at.x, at.y, at.z, yaw, pitch); });
            return;
        }
        p.setPos(at); p.setYRot(yaw); p.setXRot(pitch); p.setYHeadRot(yaw); p.setDeltaMovement(Vec3.ZERO);
        p.xo = p.xOld = at.x; p.yo = p.yOld = at.y; p.zo = p.zOld = at.z; p.yRotO = yaw; p.xRotO = pitch;
    }

    /** Um quadro do filme; acerta o relogio do jogo para 20 ticks por segundo de filme. */
    private void frame() {
        if (stage < 0 || stage >= takes.size() || !Film.on()) return;
        Take k = takes.get(stage);
        if (frame >= k.frames) return;
        pose(k, k.frames < 2 ? 0 : frame / (k.frames - 1.0), false);
        k.each.accept(frame);
        if (frame == k.frames / 2) Scene.shot("filme_" + (stage < 10 ? "0" : "") + stage + "_" + k.name);
        frame++;
        if (++beats == 10) {
            long now = System.nanoTime();
            pace(Mth.clamp(beats / ((now - beat) / 1e9) * 20 / 30, 1, 20));
            beat = now; beats = 0;
        }
    }

    private void pace(double r) {
        if (Math.abs(r - rate) < 0.15 * rate) return;
        rate = r;
        server().execute(() -> server().tickRateManager().setTickRate((float) r));
    }

    @Override public boolean tick(int t, Minecraft mc) {
        if (t < 400) { build(t, mc); return false; }
        if (t == 400) { Film.paused = true; Film.start("nave-habitavel"); mc.player.connection.sendCommand("gamemode spectator"); go(); return false; }
        Take k = takes.get(stage);
        if (Film.on()) {
            if (frame < k.frames) return false;
            Film.paused = true;
            rate = 0; pace(20);
            if (stage + 1 == takes.size()) { Film.paused = false; Film.stop(); return true; }
            go();
            return false;
        }
        since++;
        // so pula para o lugar depois que a ordem do servidor chegou aqui
        if (since < 6 || k.until != null && ship().leg.kind() != k.until && since < 1500) { slow = 0; return false; }
        if (slow++ == 0) { pose(k, 0, true); return false; }
        if (slow > 4) pose(k, 0, false);
        if (slow < k.wait || slow < 300 && !(mc.levelRenderer.hasRenderedAllSections() && HabitatClient.settled())) return false;
        System.out.println("CENA: tomada " + k.name + " " + ship().leg.kind() + " espera=" + since);
        if (k.name.equals("painel")) mc.player.connection.sendCommand("gamemode creative");
        frame = 0; beats = 0; beat = System.nanoTime();
        Film.paused = false;
        return false;
    }

    private void go() {
        stage++; since = slow = 0;
        if (takes.get(stage).name.equals("decolagem")) Minecraft.getInstance().player.connection.sendCommand("gamemode spectator");
        takes.get(stage).prepare.run();
    }

    private void build(int t, Minecraft mc) {
        Body from = Universe.SOL.body("moon");
        if (t == 3) {
            HabitatScenes.cmd("gamemode creative");
            HabitatScenes.cmd("time set 3000");
            int x = (int) from.originX() + 289, z = (int) from.originZ() + 15, y = 0;
            for (int i = 0; i < DemoShip.W; i++) for (int j = 0; j < DemoShip.L; j++) y = Math.max(y, Surface.of(from).height(x + i - from.originX(), z + j - from.originZ()) + 1);
            home = new BlockPos(x, y, z);
            ground = Vec3.atLowerCornerOf(home);
            HabitatScenes.cmd("execute in spacecraft:cosmos run tp @s %d %d %d 0 20", x + 11, y + 18, z - 12);
        }
        BlockPos o = home;
        if (t == 120) HabitatScenes.onServer(l -> DemoShip.build(l, o));
        if (t == 140) HabitatScenes.onServer(l -> DemoShip.fill(l, o));
        if (t == 160) HabitatScenes.cmd("tp @s %d %d %d 180 0", o.getX() + 11, o.getY() + 1, o.getZ() + 6);
        // abre o painel uma vez so para a nave existir
        if (t == 200) mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atLowerCornerOf(o).add(11.5, 2, 4.9), Direction.SOUTH, o.offset(11, 1, 4), false));
        if (t == 230) mc.setScreen(null);
        if (t == 235) HabitatScenes.onServer(l -> { SupportBlock.battery(l, o.offset(11, 1, 46)).receiveEnergy(10_000_000, false); });
        if (t == 330) HabitatScenes.onServer(l -> DemoShip.cow(l, o));
        if (t == 390 && ship() == null) throw new IllegalStateException("casco recusado");
    }
}
