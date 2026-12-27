package art.harness;
import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.renderer.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.*;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import java.nio.file.*;
import java.util.*;

/** Watches ART/queue/*.json. Job: {"commands":[...],"shots":[{"name","pos":[x,y,z],"look":[x,y,z] or "rot":[yaw,pitch],"fov":70,"hud":false,"commands":[...],"wait":20}]}
 * Shots go to ART/shots/NAME.png, then job.json is renamed job.done (or job.err). */
public class Photo {
  static int phase = 0, wait = 0, shot = 0; static Path job; static JsonObject data; static java.util.concurrent.CompletableFuture<Void> reload;
  static boolean creating = false;
  static void init(IEventBus bus) {
    bus.addListener((EntityRenderersEvent.RegisterRenderers ev) -> Harness.PROPS.forEach((id, t) -> ev.registerEntityRenderer(t.get(), c -> new PropRenderer(c, id))));
    bus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent ev) -> ev.enqueueWork(() -> Harness.CUTOUT.forEach((id, r) ->
      ItemBlockRenderTypes.setRenderLayer(Harness.BLOCK_MAP.get(id).get(), r.equals("translucent") ? RenderType.translucent() : RenderType.cutout()))));
    NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre ev) -> { if (over != null && over.has("bare")) ev.setCanceled(true); });
    NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post ev) -> { if (over != null) overlay(ev.getGuiGraphics()); });
    NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post ev) -> { try { tick(); } catch (Exception e) { fail(e); } });
  }
  static JsonObject over;
  /** HUD sample: {"tex":"gui/x","dim":true,"bare":true,"text":[[x,y,"s","AARRGGBB",shadow01,align -1/0/1]],"items":[[id,x,y,"count"]]} in GUI pixels */
  static void overlay(net.minecraft.client.gui.GuiGraphics g) {
    int w = g.guiWidth(), h = g.guiHeight(); var font = Minecraft.getInstance().font;
    if (over.has("dim")) g.fillGradient(0, 0, w, h, 0xC0101010, 0xD0101010);
    g.pose().pushPose(); g.pose().translate(0, 0, 50);
    com.mojang.blaze3d.systems.RenderSystem.enableBlend();
    if (over.has("tex")) g.blit(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("spacecraft", "textures/" + over.get("tex").getAsString() + ".png"), 0, 0, 0, 0, 427, 240, 427, 240);
    if (over.has("items")) for (JsonElement e : over.getAsJsonArray("items")) { JsonArray a = e.getAsJsonArray();
      var st = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(a.get(0).getAsString())));
      g.renderItem(st, a.get(1).getAsInt(), a.get(2).getAsInt()); g.renderItemDecorations(font, st, a.get(1).getAsInt(), a.get(2).getAsInt(), a.size() > 3 ? a.get(3).getAsString() : ""); }
    g.pose().translate(0, 0, 200);
    if (over.has("text")) for (JsonElement e : over.getAsJsonArray("text")) { JsonArray a = e.getAsJsonArray(); String t = a.get(2).getAsString(); int al = a.get(5).getAsInt(), sh = a.get(4).getAsInt();
      int x = a.get(0).getAsInt() - (al == 0 ? font.width(t) / 2 : al > 0 ? font.width(t) : 0), y = a.get(1).getAsInt(), c = (int) Long.parseLong(a.get(3).getAsString(), 16);
      if (sh == 2) { for (int[] o : new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) g.drawString(font, t, x + o[0], y + o[1], 0xFF000000, false); }
      g.drawString(font, t, x, y, c, sh == 1); }
    g.pose().popPose();
  }
  static void fail(Exception e) {
    e.printStackTrace();
    try { if (job != null) { Files.writeString(Path.of(job.toString().replace(".json", ".err")), String.valueOf(e) + "\n" + e.getCause()); Files.deleteIfExists(job); } } catch (Exception x) {}
    job = null; phase = 0;
  }
  static void cmds(JsonArray a) {
    if (a == null) return;
    MinecraftServer s = Minecraft.getInstance().getSingleplayerServer();
    List<String> l = new ArrayList<>(); a.forEach(x -> l.add(x.getAsString()));
    s.execute(() -> { for (String c : l) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withPermission(4), c); });
  }
  static void tick() throws Exception {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null) {
      if (mc.screen instanceof TitleScreen && !creating && mc.getOverlay() == null) {
        creating = true;
        GameRules gr = new GameRules();
        var set = new LevelSettings("art", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, gr, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("art" + System.currentTimeMillis(), set, new WorldOptions(1L, false, false),
          r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
      }
      return;
    }
    if (mc.player == null || mc.getSingleplayerServer() == null) return;
    if (phase == 0) {
      if (mc.player.tickCount < 60) return;
      if (mc.player.tickCount == 60) {
        cmds(JsonParser.parseString("[\"gamerule doDaylightCycle false\",\"gamerule doWeatherCycle false\",\"gamerule doMobSpawning false\",\"gamerule sendCommandFeedback false\",\"time set 2500\"]").getAsJsonArray());
        Files.writeString(Harness.ART.resolve("READY"), "1");
      }
      if (mc.player.tickCount % 10 != 0) return;
      try (var st = Files.list(Harness.ART.resolve("queue"))) { job = st.filter(p -> p.toString().endsWith(".json")).sorted(Comparator.comparingLong(p -> p.toFile().lastModified())).findFirst().orElse(null); }
      if (job == null) return;
      data = JsonParser.parseString(Files.readString(job)).getAsJsonObject();
      PropRenderer.CACHE.clear(); shot = 0;
      reload = mc.reloadResourcePacks(); phase = 1; return;
    }
    if (phase == 1) { if (!reload.isDone() || mc.getOverlay() != null) return; mc.setScreen(null); cmds(data.getAsJsonArray("commands")); wait = 20; phase = 2; return; }
    JsonArray shots = data.getAsJsonArray("shots");
    if (phase == 2) {
      if (wait-- > 0) return;
      if (shot >= shots.size()) { Files.move(job, Path.of(job.toString().replace(".json", ".done")), StandardCopyOption.REPLACE_EXISTING); job = null; phase = 0; return; }
      JsonObject s = shots.get(shot).getAsJsonObject();
      cmds(s.getAsJsonArray("commands"));
      JsonArray p = s.getAsJsonArray("pos"); double x = p.get(0).getAsDouble(), y = p.get(1).getAsDouble(), z = p.get(2).getAsDouble();
      float yaw, pitch;
      if (s.has("look")) { JsonArray l = s.getAsJsonArray("look"); double dx = l.get(0).getAsDouble()-x, dy = l.get(1).getAsDouble()-y, dz = l.get(2).getAsDouble()-z;
        yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)); pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx*dx+dz*dz))); }
      else { yaw = s.getAsJsonArray("rot").get(0).getAsFloat(); pitch = s.getAsJsonArray("rot").get(1).getAsFloat(); }
      // pos is the EYE position; stand in flying mode
      mc.getSingleplayerServer().execute(() -> { var sp = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); sp.getAbilities().flying = true; sp.onUpdateAbilities(); sp.connection.teleport(x, y - sp.getEyeHeight(), z, yaw, pitch); });
      mc.options.fov().set(s.has("fov") ? s.get("fov").getAsInt() : 70);
      mc.options.hideGui = !(s.has("hud") && s.get("hud").getAsBoolean());
      mc.options.bobView().set(false);
      over = s.has("overlay") ? s.getAsJsonObject("overlay") : null;
      if (s.has("screen")) mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)); else mc.setScreen(null);
      wait = s.has("wait") ? s.get("wait").getAsInt() : 25; phase = 3; return;
    }
    if (phase == 3) {
      if (wait-- > 0) return;
      if (!mc.levelRenderer.hasRenderedAllSections() && wait > -200) return;
      try (NativeImage im = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
        im.writeToFile(Harness.ART.resolve("shots").resolve(shots.get(shot).getAsJsonObject().get("name").getAsString() + ".png"));
      }
      shot++; wait = 0; phase = 2;
    }
  }
}
