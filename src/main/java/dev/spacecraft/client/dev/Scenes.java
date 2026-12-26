package dev.spacecraft.client.dev;

import dev.spacecraft.SpaceCraft;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** So age quando o jogo abre com -Dspacecraft.cena=nome. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
public final class Scenes {
    public static final Map<String, Supplier<Scene>> ALL = new HashMap<>();
    private static final String NAME = System.getProperty("spacecraft.cena");
    private static final List<String> SHOTS = new ArrayList<>();
    private static Scene scene;
    private static boolean opening;
    private static int t;

    static void shot(String name) { SHOTS.add(name); }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        if (NAME == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null && !opening) {
                opening = true;
                mc.options.renderDistance().set(8);
                mc.options.pauseOnLostFocus = false;
                mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
                String world = "cena";
                if (mc.getLevelSource().levelExists(world)) mc.createWorldOpenFlows().openWorld(world, () -> {});
                else mc.createWorldOpenFlows().createFreshLevel(world,
                        new LevelSettings(world, GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(20261226L, true, false),
                        r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), mc.screen);
            }
            return;
        }
        if (mc.player == null) return;
        if (scene == null) {
            if (mc.screen != null) return;
            scene = ALL.get(NAME).get();
            mc.options.hideGui = true;
            Scene.command("gamerule sendCommandFeedback false");
            Scene.command("gamerule doWeatherCycle false");
            Scene.command("weather clear");
        }
        mc.gui.getChat().clearMessages(false);
        if (scene.tick(t++, mc)) mc.stop();
    }

    @SubscribeEvent
    static void frame(RenderFrameEvent.Post e) {
        Film.frame();
        Minecraft mc = Minecraft.getInstance();
        for (String s : SHOTS) Screenshot.grab(new File("."), s + ".png", mc.getMainRenderTarget(), m -> {});
        SHOTS.clear();
    }
}
