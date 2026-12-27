package dev.spacecraft.creature.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.ModCreatures;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Veneno da Vibora-Opala no visor: um leite furta-cor que escorre e some nos ultimos segundos. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class VisorFog {
    private static final int[] OPAL = {0xDCEBE6, 0xBFE3F0, 0xD9CFF0, 0xC9F0DA};

    @SubscribeEvent
    static void layer(RegisterGuiLayersEvent e) {
        e.registerBelow(VanillaGuiLayers.HOTBAR, SpaceCraft.id("fogged_visor"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            var fx = mc.player == null ? null : mc.player.getEffect(ModCreatures.FOGGED_VISOR);
            if (fx == null || !mc.options.getCameraType().isFirstPerson()) return;
            float left = fx.isInfiniteDuration() ? 1 : Mth.clamp(fx.getDuration() / 80F, 0, 1), t = mc.player.tickCount + delta.getGameTimeDeltaPartialTick(false);
            int w = g.guiWidth(), h = g.guiHeight(), cell = 8;
            // manchas em celulas grandes, como pixel; mais cheias nas bordas, com um buraco que passeia pelo meio
            float ox = w * (0.5F + 0.16F * Mth.sin(t * 0.021F)), oy = h * (0.5F + 0.14F * Mth.sin(t * 0.027F + 1));
            for (int y = 0; y < h; y += cell) for (int x = 0; x < w; x += cell) {
                float dx = (x - ox) / w, dy = (y - oy) / h, far = Mth.sqrt(dx * dx + dy * dy) * 2;
                float n = Mth.sin(x * 0.043F + t * 0.03F) * Mth.sin(y * 0.051F - t * 0.045F) + 0.5F * Mth.sin((x + y) * 0.09F + t * 0.02F);
                float a = Mth.clamp(0.42F + far * 0.55F + n * 0.16F, 0.15F, 0.93F) * left;
                int c = OPAL[Math.floorMod((int) ((n + 2) * 2.2F + (x + y) / 90F), 4)];
                g.fill(x, y, x + cell, y + cell, (int) (a * 255) << 24 | c);
            }
        });
    }
}
