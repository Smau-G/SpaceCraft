package dev.spacecraft.peril.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.flight.FlightClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Pilotando, a linha de aviso do jogo fica escondida; o sinal de socorro aparece no mesmo lugar e com a mesma letra dela. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
final class PerilHud {
    private static final int SHOW = 60;
    private static Component text;
    private static long at;

    @SubscribeEvent static void heard(ClientChatReceivedEvent.System e) {
        if (!e.isOverlay() || !(e.getMessage().getContents() instanceof TranslatableContents t) || !t.getKey().equals("spacecraft.wreck.range")) return;
        text = e.getMessage();
        at = Minecraft.getInstance().level.getGameTime();
    }

    @SubscribeEvent static void draw(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (text == null || mc.level == null || FlightClient.get() == null || mc.options.hideGui) return;
        float left = SHOW - (mc.level.getGameTime() - at) - e.getPartialTick().getGameTimeDeltaPartialTick(false);
        int a = (int) (Mth.clamp(left / 15, 0, 1) * 255);
        if (a < 8) return;
        var g = e.getGuiGraphics();
        g.drawCenteredString(mc.font, text, g.guiWidth() / 2, g.guiHeight() - 72, a << 24 | 0xFFFFFF);
    }
}
