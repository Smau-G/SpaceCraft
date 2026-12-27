package dev.spacecraft.client.dev;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.flight.FlightClient;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.ship.ShipEntity;
import java.io.PrintWriter;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** -Pcena=voo: Terra, espaco, Lua. -Pcena=volta: Lua, espaco, Terra. -Pcena=nave: fotos da nave parada. Mede cada quadro em run/voo.csv. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
public final class FlightScenes {
    private static PrintWriter log;
    private static long last;
    private static int frames;
    private static String side = "";
    private static int burst;

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        @SubscribeEvent static void setup(FMLClientSetupEvent e) {
            Scenes.ALL.put("voo", () -> new Trip("earth", "moon"));
            Scenes.ALL.put("volta", () -> new Trip("moon", "earth"));
            Scenes.ALL.put("nave", Parked::new);
            Scenes.ALL.put("rapido", Fast::new);
            Scenes.ALL.put("dobra", Jump::new);
            Scenes.ALL.put("firme:chao", () -> new Steady(false));
            Scenes.ALL.put("firme:espaco", () -> new Steady(true));
            Scenes.ALL.put("seco:ar", () -> new Dry(false));
            Scenes.ALL.put("seco:espaco", () -> new Dry(true));
            Scenes.ALL.put("filme:decolagem", () -> new Trip("earth", "moon").film("decolagem"));
            Scenes.ALL.put("filme:lua", () -> new Trip("mars", "moon").near().film("lua"));
            Scenes.ALL.put("filme:marte", () -> new Trip("moon", "mars").near().film("marte"));
            // -Pcena=chegar:moon comeca ja perto do corpo, para testar so a descida
            for (Body b : Universe.SOL.bodies) if (b.landable()) Scenes.ALL.put("chegar:" + b.id, () -> new Trip("mars".equals(b.id) ? "moon" : "mars", b.id).near());
        }
    }

    /** Camera no referencial do espaco: e nela que um pulo apareceria. */
    @SubscribeEvent static void measure(RenderLevelStageEvent e) {
        if (log == null || e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getNanos();
        var v = dev.spacecraft.client.sky.SkyViews.current(e.getCamera(), e.getPartialTick().getGameTimeDeltaPartialTick(true));
        Quaterniond q = v.toLocal().conjugate(new Quaterniond()).mul(new Quaterniond(e.getCamera().rotation()));
        FlightClient f = FlightClient.get();
        String s = mc.level.dimension().location().getPath() + (v.ground() == null ? ":space" : ":" + v.ground().id);
        log.printf(java.util.Locale.ROOT, "%d,%.2f,%s,%s,%.5f,%.5f,%.5f,%.7f,%.7f,%.7f,%.7f,%.2f,%.3f,%s,%b%n", frames++, (now - last) / 1e6, s,
                mc.screen == null ? "-" : mc.screen.getClass().getSimpleName(), v.cam().x, v.cam().y, v.cam().z, q.x, q.y, q.z, q.w, v.altitude(),
                f == null ? -1 : f.vel.length(), f == null ? "-" : f.phase, mc.player.getVehicle() != null);
        last = now;
        if (!s.equals(side)) { if (!side.isEmpty()) burst = 4; side = s; }
        if (burst > 0 && !Film.on()) Scene.shot("troca_" + s.replace(':', '_') + "_" + (4 - burst--));
    }

    static class Script extends FlightClient.Controls { @Override public void read(Minecraft mc) {} }

    record Parked() implements Scene {
        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 5) place(mc, 0);
            if (t == 60) Scene.command("tp @s ~-7 ~1.5 ~-7 -45 14");
            if (t == 75) Scene.shot("nave_frente");
            if (t == 78) Scene.command("tp @s ~14 ~2 ~15 135 18");
            if (t == 93) Scene.shot("nave_tras");
            if (t == 100) mount();
            FlightClient f = FlightClient.get();
            if (t == 130) { mc.options.hideGui = false; Scene.shot("nave_piloto_hud"); }
            if (t == 135) mc.options.setCameraType(CameraType.FIRST_PERSON);
            if (t == 145) Scene.shot("nave_cabine");
            if (t == 148) { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); f.lookYaw = 2.4; }
            return t > 152;
        }
    }

    static void place(Minecraft mc, double unused) {
        Scene.command("gamerule doDaylightCycle true");
        Scene.command("time set 1500");
        Scene.command("kill @e[type=spacecraft:sparrow]");
        Scene.command("fill ~-14 ~ ~-14 ~14 ~14 ~14 air");
        Scene.command("fill ~-14 ~-1 ~-14 ~14 ~-1 ~14 grass_block");
        Scene.command("summon spacecraft:sparrow ~ ~ ~");
    }

    static void mount() { Scene.command("ride @s mount @e[type=spacecraft:sparrow,limit=1,sort=nearest]"); }

    /** Mil e trezentos blocos por segundo no alto do Overworld, depois freia e pousa num lugar novo; a luz da nave e medida na troca para o espaco. */
    static final class Fast implements Scene {
        final Script in = new Script();
        int stage, at;
        double worst;
        long last;
        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 3) { Scene.command("gamemode creative"); Scene.command("time set 5000"); Scene.command("execute in minecraft:overworld run tp @s 0 900 0"); }
            if (t == 4) mc.player.getAbilities().flying = true;
            if (t == 40) { dev.spacecraft.ship.ShipSpec.stats = (q, parts) -> q.with(1, 3, 1, 160, 42, 6000, 0); Scene.command("summon spacecraft:sparrow 0 900 0 {Phase:3b,Main:1f}"); }
            if (t == 60) mount();
            FlightClient f = FlightClient.get();
            if (t < 80) return false;
            if (f == null) { System.out.println("CENA: sem controle em t=" + t); return true; }
            f.controls = in;
            if (t == 80) { f.phase = ShipEntity.Phase.FLIGHT; f.aim.set(new Quaterniond().rotateY(-Math.PI / 2)); at = t; }
            int age = t - at;
            if (stage == 0) {
                f.throttle = 1;
                if (age == 150 || age == 400) Scene.shot("rapido_" + age);
                if (age > 500) { stage = 1; at = t; }
            } else if (stage == 1) {
                f.throttle = f.altitude() > 400 ? 0.02 : 0;
                in.down = true;
                if (age % 100 == 60) Scene.shot("rapido_freando_" + age);
                if (f.phase == ShipEntity.Phase.PARKED) { Scene.shot("rapido_pousou"); return true; }
            }
            if (t % 20 == 0) {
                var ship = mc.player.getVehicle();
                System.out.printf("CENA: t=%d fase=%d %s x=%.0f alt=%.0f vel=%.0f fps=%d esperando=%b entidade=%s cruzeiro=%b%n", t, stage, f.phase, f.pos.x, f.altitude(), f.vel.length(), mc.getFps(), f.waitingGround,
                        ship == null ? null : ship.blockPosition().toShortString(), ship instanceof ShipEntity s && s.cruising());
            }
            return t > 5000;
        }
    }

    /** Reta, curvas secas de mouse e reta de novo: filma e mede se a nave balanca ou passa do ponto. */
    static final class Steady implements Scene {
        final boolean space;
        final Script in = new Script();
        double from = -1, before, over;
        PrintWriter csv;

        Steady(boolean space) { this.space = space; }

        /** Giro do mouse em pixels por segundo no instante s: direita, parado, esquerda, sobe, desce, parado. */
        private static double[] hand(double s) {
            if (s > 4 && s < 5.2) return new double[] { 700, 0 };
            if (s > 8 && s < 10) return new double[] { -800, 0 };
            if (s > 13 && s < 13.8) return new double[] { 0, -350 };
            if (s > 16 && s < 16.8) return new double[] { 0, 350 };
            return new double[2];
        }

        @Override public boolean tick(int t, Minecraft mc) {
            Body moon = Universe.SOL.body("moon");
            Vector3d p = space ? new Vector3d(moon.pos).add(-moon.radius * 1.2, 40, moon.radius + 500) : new Vector3d(moon.originX(), 210, moon.originZ());
            String at = String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f", p.x, p.y, p.z);
            if (t == 3) { Scene.command("gamemode creative"); Scene.command("execute in spacecraft:cosmos run tp @s " + at); }
            if (t == 4) mc.player.getAbilities().flying = true;
            if (t == 100) Scene.command("execute in spacecraft:cosmos run summon spacecraft:sparrow " + at + " {Phase:3b,Main:1f}");
            if (t == 120) mount();
            FlightClient f = FlightClient.get();
            if (t < 140) return false;
            if (f == null) { System.out.println("CENA: sem controle em t=" + t); return true; }
            f.controls = in;
            if (t == 140) { f.phase = ShipEntity.Phase.FLIGHT; f.aim.set(new Quaterniond()); f.throttle = space ? 0.8 : 0.35; }
            if (t < 200) return false;
            if (from < 0) {
                try { csv = new PrintWriter("firme.csv"); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
                mc.options.hideGui = true;
                Scene.command("tick rate 10");
                Film.start(space ? "firme_espaco" : "firme_chao");
                from = before = f.seconds;
            }
            double s = f.seconds - from;
            double[] h = hand(s);
            f.mouse(h[0] * (f.seconds - before), h[1] * (f.seconds - before));
            before = f.seconds;
            Quaterniond off = f.aim.conjugate(new Quaterniond()).mul(f.rot);
            Vector3d nose = off.transform(new Vector3d(0, 0, -1)), side = off.transform(new Vector3d(1, 0, 0));
            csv.printf(java.util.Locale.ROOT, "%.3f,%.3f,%.3f,%.3f,%.4f,%.3f,%.2f%n", s, Math.toDegrees(Math.atan2(nose.x, -nose.z)), Math.toDegrees(Math.asin(Math.clamp(nose.y, -1, 1))),
                    Math.toDegrees(Math.atan2(side.y, side.x)), f.shake, f.pos.y, f.vel.length());
            if (s > 20) { csv.close(); Film.stop(); return true; }
            return false;
        }
    }

    /** Carta estelar, salto ate um sistema famoso e depois ate um gerado. */
    static final class Jump implements Scene {
        final Script in = new Script();
        int leg, at, arrived = -1;
        String to;
        @Override public boolean tick(int t, Minecraft mc) {
            Vector3d p = new Vector3d(Universe.SOL.body("moon").pos).add(0, 0, -900);
            if (t == 3) { Scene.command("gamemode creative"); Scene.command("execute in spacecraft:cosmos run tp @s " + (int) p.x + " " + (int) p.y + " " + (int) p.z); }
            if (t == 4) mc.player.getAbilities().flying = true;
            if (t == 60) Scene.command("execute in spacecraft:cosmos run summon spacecraft:sparrow " + (int) p.x + " " + (int) p.y + " " + (int) p.z + " {Phase:3b}");
            if (t == 80) mount();
            FlightClient f = FlightClient.get();
            if (t < 110) return false;
            if (f == null) { System.out.println("CENA: sem controle em t=" + t); return true; }
            f.controls = in;
            if (at == 0) at = t;
            int age = t - at;
            if (age == 5) mc.setScreen(new dev.spacecraft.client.flight.StarChart());
            if (mc.screen instanceof dev.spacecraft.client.flight.StarChart c) {
                if (age == 130) {
                    Scene.shot("dobra_carta_" + leg + "a");
                    to = leg == 0 ? "trappist_1" : dev.spacecraft.core.Generated.near(Universe.systemAt(f.pos.x, f.pos.z).positionLy, 1, 1).getFirst().id();
                    System.out.println("CENA: escolher " + to + " " + c.choose(to));
                }
                if (age == 140) Scene.shot("dobra_carta_" + leg + "b");
                if (age == 145) { c.onClose(); net.neoforged.neoforge.network.PacketDistributor.sendToServer(new dev.spacecraft.net.Net.WarpAsk(to)); }
            }
            if (age == 220 || age == 243 || age == 249 || age == 255 || age == 262 || age == 300 || age == 380) Scene.shot("dobra_" + leg + "_" + age);
            if (age > 200 && arrived < 0 && Universe.systemAt(f.pos.x, f.pos.z).id.equals(to)) { arrived = t; System.out.println("CENA: chegou em " + to + " depois de " + (age - 145) + " ticks"); }
            if (arrived > 0) {
                int k = t - arrived;
                if (k == 2 || k == 12 || k == 22 || k == 30 || k == 38 || k == 90) Scene.shot("dobra_" + leg + "_chegada_" + k);
                if (k == 200) { System.out.println("CENA: nave " + (mc.player.getVehicle() != null) + " pos " + f.pos + " vel " + f.vel.length()); if (leg++ == 1) return true; at = t; arrived = -1; }
            }
            return age > 1500;
        }
    }

    /** Tanque quase vazio no modo sobrevivencia: no ar a nave cai, no espaco segue no embalo. */
    static final class Dry implements Scene {
        final boolean space;
        final Script in = new Script();
        double before = -1, speed;
        int dryAt = -1;
        Dry(boolean space) { this.space = space; }

        @Override public boolean tick(int t, Minecraft mc) {
            Body moon = Universe.SOL.body("moon");
            Vector3d p = new Vector3d(moon.pos).add(0, 0, -moon.radius - 900);
            String at = String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f", p.x, p.y, p.z);
            if (t == 3) { Scene.command("gamemode creative"); Scene.command(space ? "execute in spacecraft:cosmos run tp @s " + at : "execute in minecraft:overworld run tp @s 0 120 0"); }
            if (t == 40 && !space) Scene.command("execute positioned over motion_blocking run tp @s ~ ~ ~");
            if (t == 60) { if (!space) place(mc, 0); Scene.command("kill @e[type=spacecraft:sparrow]"); }
            if (t == 65) Scene.command(space ? "summon spacecraft:sparrow " + at + " {Phase:3b,Main:1f,Fuel:6d}" : "summon spacecraft:sparrow ~ ~ ~ {Fuel:160d}");
            if (t == 80) { mount(); Scene.command("gamemode survival"); }
            FlightClient f = FlightClient.get();
            if (t < 100) return false;
            if (f == null) { System.out.println("CENA: sem controle em t=" + t); return true; }
            f.controls = in;
            boolean dry = f.fuel <= 0;
            if (space) { if (!dry) f.throttle = 1; } else in.up = true;
            if (dry && dryAt < 0) { dryAt = t; speed = f.vel.length(); System.out.printf("CENA: secou em t=%d alt=%.0f vel=%.1f%n", t, f.altitude(), speed); Scene.shot("seco_" + (space ? "espaco" : "ar")); }
            if (t % 20 == 0) System.out.printf("CENA: t=%d %s comb=%.0f motor=%.2f alt=%.0f agl=%.0f vel=%.1f vy=%.1f vida=%.0f%n", t, f.phase, f.fuel, f.main, f.altitude(), f.agl(), f.vel.length(), f.vel.y, mc.player.getHealth());
            if (dryAt > 0 && t == dryAt + 60) Scene.shot("seco_depois");
            return dryAt > 0 && t > dryAt + 400 || t > 3000;
        }
    }

    static final class Trip implements Scene {
        final Body from, to;
        final Script in = new Script();
        int stage, at, shots;
        boolean overworldSeen;
        double lastAlt = 1e9, spaceAt = 1e9;

        Trip(String a, String b) { from = Universe.SOL.body(a); to = Universe.SOL.body(b); }

        private String film;
        Trip film(String n) { film = n; return this; }
        private boolean near;
        Trip near() { near = true; return this; }

        @Override public boolean tick(int t, Minecraft mc) {
            if (near && t < 100) {
                Vector3d sun = new Vector3d(to.system.star().pos).sub(to.pos).normalize();
                // chega pelo lado do dia, com o Sol meio de lado
                Vector3d p = new Vector3d(sun).rotateY(0.6).mul(to.radius + 260).add(to.pos);
                String at = String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f", p.x, p.y, p.z);
                if (t == 3) { Scene.command("gamemode creative"); Scene.command("execute in spacecraft:cosmos run tp @s " + at); }
                if (t == 30) Scene.command("summon spacecraft:sparrow " + at + " {Phase:3b,Main:1f}");
                if (t == 40) mount();
                if (t == 50) { stage = 3; at(t); FlightClient.get().aim.set(new Quaterniond().lookAlong(new Vector3d(to.pos).sub(p), new Vector3d(0, 1, 0)).conjugate()); }
                return false;
            }
            if (t == 3) {
                if (from.isEarth()) Scene.command("execute in minecraft:overworld run tp @s 0 120 0");
                else Scene.command("execute in spacecraft:cosmos run tp @s " + (int) from.originX() + " 73 " + (int) from.originZ());
                Scene.command("gamemode creative");
            }
            if (t == 40 && from.isEarth()) Scene.command("execute positioned over motion_blocking run tp @s ~ ~ ~");
            if (t == 60) place(mc, 0);
            if (t == 80) mount();
            FlightClient f = FlightClient.get();
            if (t < 100) return false;
            if (film != null && !Film.on() && t == 100) { Scene.command("tick rate 10"); Film.start(film); }
            // no filme da decolagem corta depois de alguns segundos de espaco
            if (film != null && (stage == 3 && !near && f != null && f.seconds > spaceAt + 9 || stage == 100)) { Film.stop(); return true; }
            if (stage < 3 && f != null) spaceAt = f.seconds;
            if (f == null && stage < 90) { System.out.println("CENA: sem controle de voo em t=" + t + " fase " + stage); return t > 140; }
            if (log == null) try { log = new PrintWriter("voo_" + from.id + ".csv"); last = Util.getNanos(); mc.options.hideGui = film != null; } catch (Exception e) { throw new RuntimeException(e); }
            if (f != null) f.controls = in;
            int age = t - at;
            switch (stage) {
                // segura ate acender: com poucos quadros por segundo, um toque de um tick se perde
                case 0 -> { in.up = true; if (f.phase != ShipEntity.Phase.PARKED) next(t, 1); }
                case 1 -> {
                    in.up = false;
                    if (f.phase == ShipEntity.Phase.IGNITION && age == 45) Scene.shot("voo_ignicao");
                    if (f.phase == ShipEntity.Phase.LIFTOFF && shots == 0 && f.agl() > 3) { shots++; Scene.shot("voo_decolagem"); }
                    if (f.phase == ShipEntity.Phase.FLIGHT) next(t, 2);
                }
                case 2 -> {
                    in.up = true;
                    if (age == 25) Scene.shot("voo_subida_1");
                    if (age == 60) Scene.shot("voo_subida_2");
                    if (f.altitude() > 700 && shots == 1) { shots++; Scene.shot("voo_alto"); }
                    if (f.space()) { in.up = false; next(t, 3); }
                }
                case 3 -> {
                    f.throttle = 1;
                    Vector3d want = new Vector3d(to.pos).sub(f.pos.x, f.pos.y, f.pos.z);
                    // contorna o corpo de saida se ele estiver na frente
                    Vector3d away = new Vector3d(f.pos).sub(from.pos);
                    if (away.length() < from.radius * 1.9 && away.dot(want) < 0) want.normalize().add(away.normalize().mul(1.4));
                    steer(f, want);
                    if (age == 60) Scene.shot("voo_espaco_1");
                    if (age % 300 == 200) Scene.shot("voo_espaco_" + age);
                    if (f.ground() == to) { next(t, 4); }
                }
                case 4 -> {
                    in.down = true;
                    if (f.altitude() < 700) f.throttle = 0;
                    if (age == 30) Scene.shot("voo_descida_1");
                    if (age == 90) Scene.shot("voo_descida_2");
                    if (f.heat > 0.5 && shots < 9) { shots = 9; Scene.shot("voo_reentrada"); }
                    if (f.agl() < 12 && f.agl() > 0 && shots < 20) { shots = 20; Scene.shot("voo_pouso"); }
                    if (f.phase == ShipEntity.Phase.PARKED) { in.down = false; next(t, 5); }
                }
                case 5 -> {
                    if (age == 4) Scene.shot("voo_amortecedor");
                    if (age == 60) { Scene.shot("voo_parado"); mc.options.keyShift.setDown(true); }
                    if (age == 66) mc.options.keyShift.setDown(false);
                    if (age == 90) {
                        System.out.println("CENA: desembarcou=" + (mc.player.getVehicle() == null) + " pos=" + mc.player.position() + " chao=" + mc.player.onGround());
                        Scene.command("tp @s ~-6 ~ ~6 -135 8");
                    }
                    if (age == 110) Scene.shot("voo_fora");
                    if (age > 115) stage = 100;
                }
                default -> { }
            }
            if (f != null && t % 40 == 0) System.out.printf("CENA: t=%d fase=%d %s alt=%.0f agl=%.0f vel=%.1f dist=%.0f fps=%d%n", t, stage, f.phase, f.altitude(), f.agl(), f.vel.length(),
                    f.space() ? to.pos.distance(f.pos) - to.radius : -1, mc.getFps());
            if (f != null && f.altitude() > 1100 && t % 10 == 0) {
                var l = com.mojang.blaze3d.systems.RenderSystem.getShaderFogStart();
                System.out.println("CENA: luz " + mc.level.dimension().location().getPath() + " nevoa=" + l + ".." + com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd() + " frente=" + f.rot.transform(new Vector3d(0, 0, -1)) + " cima=" + f.rot.transform(new Vector3d(0, 1, 0)));
            }
            if (f != null && stage == 4 && (t % 40 == 0 || at > t - 12)) debug(mc);
            if (stage == 100 || t > 7000) { log.close(); log = null; return true; }
            return false;
        }

        private static String count(Iterable<net.minecraft.world.entity.Entity> all) {
            StringBuilder b = new StringBuilder();
            for (var e : all) if (e instanceof ShipEntity) b.append(e.getId()).append('@').append(e.blockPosition().toShortString()).append(' ');
            return b.toString();
        }

        private static void debug(Minecraft mc) {
            var server = mc.getSingleplayerServer();
            var c = mc.player.chunkPosition();
            System.out.println("CENA: chunks cliente=" + mc.level.getChunkSource().gatherStats() + " aqui=" + mc.level.getChunkSource().hasChunk(c.x, c.z) + " " + c + " montado=" + mc.player.getVehicle() + " naves=" + count(mc.level.entitiesForRendering()));
            server.execute(() -> {
                var p = server.getPlayerList().getPlayers().get(0);
                System.out.println("CENA: naves no servidor=" + count(p.serverLevel().getAllEntities()) + " passageiros=" + (p.getVehicle() == null ? null : p.getVehicle().getPassengers()));
                var v = p.getVehicle();
                if (v != null) System.out.println("CENA: nave removida=" + v.getRemovalReason() + " noNivel=" + v.isAddedToLevel() + " porId=" + p.serverLevel().getEntity(v.getId()) + " porUuid=" + p.serverLevel().getEntity(v.getUUID())
                        + " entidades=" + p.serverLevel().areEntitiesLoaded(v.chunkPosition().toLong()) + " ticando=" + p.serverLevel().isPositionEntityTicking(v.blockPosition()) + " nivel=" + p.serverLevel().dimension().location() + "/" + v.level().dimension().location());
                System.out.println("CENA: servidor " + p.position() + " veiculo=" + p.getVehicle() + " visao=" + p.getChunkTrackingView() + " pronto="
                        + (p.serverLevel().getChunkSource().getChunkNow(p.chunkPosition().x, p.chunkPosition().z) != null) + " pendente=" + p.connection.chunkSender.isPending(p.chunkPosition().toLong())
                        + " tick=" + server.getAverageTickTimeNanos() / 1e6 + "ms");
            });
        }
        private void at(int t) { at = t; }
        private void next(int t, int s) { System.out.println("CENA: fase " + s + " em t=" + t); stage = s; at = t; }

        private static void steer(FlightClient f, Vector3d dir) {
            Vector3d local = f.aim.conjugate(new Quaterniond()).transform(new Vector3d(dir).normalize());
            f.aim.rotateY(Math.clamp(Math.atan2(-local.x, -local.z), -0.03, 0.03)).rotateX(Math.clamp(Math.atan2(local.y, Math.hypot(local.x, local.z)), -0.03, 0.03)).normalize();
        }
    }
}
