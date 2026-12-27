package dev.spacecraft.studio;
import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.hangar.client.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.registries.*;

/** So neste estudio: fotos por fila de pedidos em /home/user/ship/queue. */
public class Studio {
  static final Path DIR = Path.of("/home/user/ship");
  static final DeferredRegister<EntityType<?>> E = DeferredRegister.create(Registries.ENTITY_TYPE, "spacecraft");
  static final DeferredHolder<EntityType<?>, EntityType<StudioShip>> SHIP = E.register("studio_ship", () -> EntityType.Builder.<StudioShip>of(StudioShip::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(20).build("studio_ship"));
  static int phase, wait, shot; static Path job; static JsonObject data; static java.util.concurrent.CompletableFuture<Void> reload; static boolean creating; static int still;
  public static void init(IEventBus bus) {
    E.register(bus);
    bus.addListener((AddPackFindersEvent ev) -> {
      if (ev.getPackType() != PackType.CLIENT_RESOURCES) return;
      var info = new PackLocationInfo("ships_art", Component.literal("art"), PackSource.BUILT_IN, Optional.empty());
      var pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(DIR.resolve("out")), PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, false));
      ev.addRepositorySource(c -> c.accept(pack));
    });
    bus.addListener((EntityRenderersEvent.RegisterRenderers ev) -> ev.registerEntityRenderer(SHIP.get(), R::new));
    NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post ev) -> { if (filming) try { film("frame"); } catch (Exception e) { fail(e); } });
    NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post ev) -> { drones(); Cena.server(); });
    NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre ev) -> Cena.camera(ev.getPartialTick().getGameTimeDeltaPartialTick(true)));
    NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles ev) -> { if (Cena.t >= 0) ev.setRoll((float) Cena.roll); });
    NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post ev) -> { try { chase(); tick(); } catch (Exception e) { fail(e); } });
  }
  static class R extends EntityRenderer<StudioShip> {
    R(EntityRendererProvider.Context c) { super(c); }
    public ResourceLocation getTextureLocation(StudioShip e) { return null; }
    public void render(StudioShip e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
      CompoundTag c = e.cfg(), q = c.getCompound("pose"); if (c.isEmpty()) return;
      ShipPose p = new ShipPose();
      p.mainThrust = q.getFloat("main"); p.verticalThrust = q.getFloat("vertical"); p.gear = q.contains("gear") ? q.getFloat("gear") : 1; p.pitch = q.getFloat("pitch"); p.yaw = q.getFloat("yaw"); p.roll = q.getFloat("roll");
      p.canopy = q.contains("canopy") ? q.getFloat("canopy") : 1; p.heat = q.getFloat("heat"); p.air = q.contains("air") ? q.getFloat("air") : 1; p.lights = !q.contains("lights") || q.getBoolean("lights"); p.seconds = (e.tickCount + pt) / 20;
      ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(180 - e.getYRot())); ps.mulPose(Axis.XP.rotationDegrees(-e.getXRot())); if (q.contains("bank")) ps.mulPose(Axis.ZP.rotationDegrees(q.getFloat("bank")));
      HangarShip.drawAtGround(ps, buf, light, p, c.getString("ship"), c.getCompound("parts"), new Motion.Action(q.getFloat("fire"), q.getFloat("fire"), q.getFloat("aim"), -10 * Math.min(1, q.getFloat("aim")), 0, false));
      ps.popPose();
    }
  }
  static void fail(Exception e) { e.printStackTrace(); try { if (job != null) { Files.writeString(Path.of(job.toString().replace(".json", ".err")), e + "\n" + e.getCause()); Files.deleteIfExists(job); } } catch (Exception x) {} job = null; phase = 0; }
  static void cmds(JsonArray a) {
    if (a == null) return; MinecraftServer s = Minecraft.getInstance().getSingleplayerServer(); List<String> l = new ArrayList<>(); a.forEach(x -> l.add(x.getAsString()));
    s.execute(() -> { for (String c : l) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withPermission(4), c); });
  }
  static dev.spacecraft.ship.ShipEntity near() { Minecraft mc = Minecraft.getInstance(); dev.spacecraft.ship.ShipEntity b = null; for (Entity e : mc.level.entitiesForRendering()) if (e instanceof dev.spacecraft.ship.ShipEntity s && (b == null || s.distanceTo(mc.player) < b.distanceTo(mc.player))) b = s; return b; }
  static boolean natural() { return Files.exists(DIR.resolve("NATURAL")); }
  static void film(String m, Object... a) throws Exception { for (var q : Class.forName("dev.spacecraft.client.dev.Film").getDeclaredMethods()) if (q.getName().equals(m)) { q.setAccessible(true); q.invoke(null, a); } }
  static boolean filming, track; static KeyMapping tap; static int taps;
  // nave de treino: voa em circulo e, se pedido, atira em quem estiver perto. drone nave raio altura velocidade arma|- partes
  record Drone(dev.spacecraft.ship.ShipEntity s, double r, double y, double v, dev.spacecraft.hangar.Arm arm, double cx, double cz, int[] t) {}
  static final List<Drone> DRONES = new ArrayList<>();
  static void drone(MinecraftServer sv, String[] w) {
    try {
      var l = (net.minecraft.server.level.ServerLevel) sv.getPlayerList().getPlayers().get(0).level(); var e = dev.spacecraft.ship.ModShips.TYPES.get(w[1]).get().create(l);
      if (w.length > 6) e.setParts(net.minecraft.nbt.TagParser.parseTag(w[6]));
      String[] rr = w[2].split(";"); double r = Double.parseDouble(rr[0]), y = Double.parseDouble(w[3]);
      double cx = rr.length > 1 ? Double.parseDouble(rr[1]) : 0, cz = rr.length > 2 ? Double.parseDouble(rr[2]) : -130;  e.setPos(cx + r, y, cz); l.addFreshEntity(e);
      var m = EntityType.PILLAGER.create(l); m.setNoAi(true); m.setSilent(true); m.setPersistenceRequired(); m.setPos(e.position()); l.addFreshEntity(m); m.startRiding(e, true);
      DRONES.add(new Drone(e, r, y, Double.parseDouble(w[4]), w[5].equals("-") ? null : dev.spacecraft.hangar.Arm.valueOf(w[5].toUpperCase()), cx, cz, new int[1]));
    } catch (Exception x) { x.printStackTrace(); }
  }
  static void drones() {
    DRONES.removeIf(d -> d.s.isRemoved());
    for (Drone d : DRONES) {
      var s = d.s; if (dev.spacecraft.hangar.ShipDamage.grounded(s)) { s.setPhase(dev.spacecraft.ship.ShipEntity.Phase.FLIGHT); s.setEngine(0, 0, 0); var v = s.getDeltaMovement().scale(0.995).add(0, -0.03, 0); s.setDeltaMovement(v); s.move(MoverType.SELF, v); if (s.onGround()) s.setDeltaMovement(v.scale(0.85)); continue; }
      double a = d.t[0]++ * d.v / 20 / Math.max(1, d.r);
      var n = new net.minecraft.world.phys.Vec3(d.cx + Math.cos(a) * d.r, d.y + Math.sin(a * 2) * 6, d.cz + Math.sin(a) * d.r); s.setDeltaMovement(n.subtract(s.position())); s.setPos(n); s.setPhase(dev.spacecraft.ship.ShipEntity.Phase.FLIGHT); s.setEngine(d.v > 1 ? 0.9F : 0, 0.2F, 0);
      if (d.v > 1) s.setRot(new org.joml.Quaternionf().rotateY((float) (Math.PI - a)).rotateZ(0.5F));
      var p = s.level().getNearestPlayer(s, 300);
      if (d.arm != null && p != null && p.getVehicle() == null) { dev.spacecraft.ship.ShipEntity b = null; for (Drone o : DRONES) if (o != d && (b == null || o.s.distanceTo(s) < b.distanceTo(s))) b = o.s;
        if (b != null) { var dir = b.position().add(0, b.spec().pivot(), 0).subtract(s.position().add(0, s.spec().pivot(), 0)).normalize(); double yw = Math.atan2(-dir.x, -dir.z); s.setRot(new org.joml.Quaternionf().rotateY((float) yw).rotateX((float) Math.asin(dir.y)).rotateZ((float) Math.sin(d.t[0] * 0.06) * 0.25F)); dev.spacecraft.hangar.ShipArms.fire(s, s.getFirstPassenger(), d.arm, dir, b); } }
      if (d.arm != null && p != null && p.getVehicle() instanceof dev.spacecraft.ship.ShipEntity q) { var dir = q.position().add(0, q.spec().pivot(), 0).subtract(s.position()).normalize(); if (d.v <= 1) s.setRot(new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0, 0, -1), dir.toVector3f())); dev.spacecraft.hangar.ShipArms.fire(s, s.getFirstPassenger(), d.arm, dir, q); }
    }
  }
  static void chase() {
    if (tap != null) { tap.setDown(taps == 0 || taps == 3); if (++taps > 5) { tap.setDown(false); tap = null; } }
    var f = dev.spacecraft.client.flight.FlightClient.get(); Minecraft mc = Minecraft.getInstance(); if (!track || f == null) return;
    dev.spacecraft.ship.ShipEntity b = null; for (Entity e : mc.level.entitiesForRendering()) if (e instanceof dev.spacecraft.ship.ShipEntity s && s != mc.player.getVehicle() && (b == null || s.distanceTo(mc.player) < b.distanceTo(mc.player))) b = s;
    if (b == null) return; var d = b.position().add(b.getDeltaMovement().scale(3)).subtract(f.pos.x, f.pos.y, f.pos.z).normalize();
    f.aim.slerp(new org.joml.Quaterniond().rotationY(Math.atan2(-d.x, -d.z)).rotateX(Math.asin(d.y)), 0.25);
  }
  /** ride | press chave | release chave | screen | close | film nome | cut | log | mouse dx dy | click x y | set campo valor */
  static void act(String a) throws Exception {
    Minecraft mc = Minecraft.getInstance(); String[] w = a.split(" ");
    switch (w[0]) {
      case "ride" -> { int id = near().getId(); var s = mc.getSingleplayerServer(); s.execute(() -> { var p = s.getPlayerList().getPlayers().get(0); p.startRiding(p.serverLevel().getEntity(id)); }); }
      case "press", "release" -> { var o = mc.options; KeyMapping k = switch (w[1]) { case "jump" -> o.keyJump; case "up" -> o.keyUp; case "down" -> o.keyDown; case "left" -> o.keyLeft; case "right" -> o.keyRight; case "shift" -> o.keyShift; case "sprint" -> o.keySprint; default -> o.keyAttack; }; k.setDown(w[0].equals("press")); }
      case "missile" -> KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_R));
      case "drone" -> { var sv = mc.getSingleplayerServer(); sv.execute(() -> drone(sv, w)); }
      case "check" -> { var sv = mc.getSingleplayerServer(); sv.execute(() -> dev.spacecraft.hangar.Checks.run(sv.getPlayerList().getPlayers().get(0))); }
      case "cena" -> { var sv = mc.getSingleplayerServer(); mc.options.hideGui = true; sv.execute(() -> { try { Cena.start(sv.getPlayerList().getPlayers().get(0).serverLevel(), w[1]); } catch (Exception e) { e.printStackTrace(); } }); if (w.length < 3) { film("start", w[1]); filming = true; } }
      case "acha" -> { var sv = mc.getSingleplayerServer(); sv.execute(() -> { var pl = sv.getPlayerList().getPlayers().get(0); var q = pl.serverLevel().findClosestBiome3d(h -> h.unwrapKey().get().location().getPath().contains(w[1]), pl.blockPosition(), 6400, 64, 64); try { Files.writeString(DIR.resolve("log.txt"), w[1] + " " + (q == null ? "nada" : q.getFirst().toShortString()) + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND); } catch (Exception e) { e.printStackTrace(); } }); }
      case "track" -> track = w[1].equals("on");
      case "gas" -> dev.spacecraft.client.flight.FlightClient.get().throttle = Double.parseDouble(w[1]);
      case "tap" -> { KeyMapping k = w[1].equals("right") ? mc.options.keyRight : mc.options.keyLeft; tap = k; taps = 0; }
      case "key" -> KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(w[1].charAt(0)));
      case "zoom" -> mc.options.keyUse.setDown(w[1].equals("on"));
      case "use" -> { var n = near(); mc.gameMode.interact(mc.player, n, net.minecraft.world.InteractionHand.MAIN_HAND); }
      case "screen" -> mc.setScreen(new WorkshopScreen(near()));
      case "bag" -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
      case "close" -> mc.setScreen(null);
      case "click" -> { double x = Double.parseDouble(w[1]), y = Double.parseDouble(w[2]); mc.screen.mouseClicked(x, y, 0); mc.screen.mouseReleased(x, y, 0); }
      case "mouse" -> dev.spacecraft.client.flight.FlightClient.get().mouse(Double.parseDouble(w[1]), Double.parseDouble(w[2]));
      case "first" -> mc.options.setCameraType(CameraType.FIRST_PERSON);
      case "third" -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      case "film" -> { film("start", w[1]); filming = true; }
      case "cut" -> { filming = false; film("stop"); }
      case "log" -> { var s = near(); var f = dev.spacecraft.client.flight.FlightClient.get(); Files.writeString(DIR.resolve("log.txt"), String.format(Locale.ROOT, "%s %s pos %.1f %.1f %.1f vel %s hull %.0f/%.0f dead %s shield %.2f fuel %d ride %s parts %s%n", w.length > 1 ? w[1] : "", s == null ? "-" : s.shipId() + " " + s.phase(), s == null ? 0 : s.getX(), s == null ? 0 : s.getY(), s == null ? 0 : s.getZ(), f == null ? "-" : String.format(Locale.ROOT, "%.1f", f.vel.length()), s == null ? 0 : s.hull(), s == null ? 0 : s.maxHull(), s != null && dev.spacecraft.hangar.ShipDamage.disabled(s), s == null ? 0 : dev.spacecraft.hangar.ShipDamage.shield(s), s == null ? 0 : s.fuel(), mc.player.getVehicle() != null, s == null ? "" : s.parts()), StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
    }
  }
  static void tick() throws Exception {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null) {
      if (mc.screen instanceof TitleScreen && !creating && mc.getOverlay() == null) {
        creating = true; mc.options.renderDistance().set(12); mc.options.pauseOnLostFocus = false; mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
        // o mundo de montanhas fica guardado entre uma partida e outra, ja gerado
        if (natural() && Files.exists(Path.of("saves/natural/level.dat"))) { mc.createWorldOpenFlows().openWorld("natural", () -> {}); return; }
        mc.createWorldOpenFlows().createFreshLevel(natural() ? "natural" : "art" + System.currentTimeMillis(), new LevelSettings("art", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(natural() ? 4417L : 1L, natural(), false),
          r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(natural() ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
      }
      return;
    }
    if (mc.player == null || mc.getSingleplayerServer() == null) return;
    if (phase == 0) {
      if (mc.player.tickCount < 60) return;
      if (mc.player.tickCount == 60) { cmds(JsonParser.parseString("[\"gamerule doDaylightCycle false\",\"gamerule doWeatherCycle false\",\"gamerule doMobSpawning false\",\"gamerule sendCommandFeedback false\",\"time set 2500\",\"gamerule commandModificationBlockLimit 1000000\"]").getAsJsonArray()); Files.writeString(DIR.resolve("READY"), "1"); }
      if (mc.player.tickCount % 5 != 0) return;
      try (var st = Files.list(DIR.resolve("queue"))) { job = st.filter(p -> p.toString().endsWith(".json")).min(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null); }
      if (job == null) return;
      data = JsonParser.parseString(Files.readString(job)).getAsJsonObject(); shot = 0; Paint.clear(); ShipMesh.clear();
      reload = data.has("reload") ? mc.reloadResourcePacks() : java.util.concurrent.CompletableFuture.completedFuture(null); phase = 1; return;
    }
    if (phase == 1) { if (!reload.isDone() || mc.getOverlay() != null) return; mc.setScreen(null); cmds(data.getAsJsonArray("commands")); wait = data.has("settle") ? data.get("settle").getAsInt() : 15; phase = 2; return; }
    JsonArray shots = data.getAsJsonArray("shots");
    if (phase == 2) {
      if (wait-- > 0) return;
      if (shot >= shots.size()) { Files.move(job, Path.of(job.toString().replace(".json", ".done")), StandardCopyOption.REPLACE_EXISTING); job = null; phase = 0; return; }
      JsonObject s = shots.get(shot).getAsJsonObject(); cmds(s.getAsJsonArray("commands")); if (s.has("do")) for (JsonElement a : s.getAsJsonArray("do")) act(a.getAsString());
      if (s.has("free")) { mc.options.hideGui = s.has("hud") && !s.get("hud").getAsBoolean(); wait = s.get("wait").getAsInt(); phase = 3; return; }
      JsonArray p = s.getAsJsonArray("pos"), l = s.getAsJsonArray("look"); double x = p.get(0).getAsDouble(), y = p.get(1).getAsDouble(), z = p.get(2).getAsDouble(), dx = l.get(0).getAsDouble()-x, dy = l.get(1).getAsDouble()-y, dz = l.get(2).getAsDouble()-z;
      float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx*dx+dz*dz)));
      mc.getSingleplayerServer().execute(() -> { var sp = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); sp.getAbilities().flying = true; sp.onUpdateAbilities(); sp.connection.teleport(x, y - sp.getEyeHeight(), z, yaw, pitch); });
      mc.options.fov().set(s.has("fov") ? s.get("fov").getAsInt() : 70); mc.options.hideGui = !(s.has("hud") && s.get("hud").getAsBoolean()); mc.options.bobView().set(false); mc.gui.getChat().clearMessages(false);
      wait = s.has("wait") ? s.get("wait").getAsInt() : 12; phase = 3; return;
    }
    if (wait-- > 0) return;
    if (!shots.get(shot).getAsJsonObject().has("free") && !mc.levelRenderer.hasRenderedAllSections() && wait > -200) return;
    if (shots.get(shot).getAsJsonObject().has("name")) try (NativeImage im = Screenshot.takeScreenshot(mc.getMainRenderTarget())) { im.writeToFile(DIR.resolve("shots").resolve(shots.get(shot).getAsJsonObject().get("name").getAsString() + ".png")); }
    shot++; wait = 0; phase = 2;
  }
}
