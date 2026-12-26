package dev.spacecraft.client.dev;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BasicScenes {
    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        Scenes.ALL.put("abrir", () -> (t, mc) -> {
            if (t == 60) Scene.shot("abrir");
            return t > 70;
        });
        // -Pcena=chao:moon  fotos do chao em varias horas do dia
        for (Body b : Universe.SOL.bodies) if (b.landable() && !b.isEarth()) Scenes.ALL.put("chao:" + b.id, () -> new Ground(b));
    }

    record Ground(Body b) implements Scene {
        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 5) {
                Scene.command("gamemode spectator");
                int y = dev.spacecraft.core.Surface.of(b).height(0, 0) + 12;
                Scene.command("execute in spacecraft:cosmos run tp @s " + (int) b.originX() + " " + y + " " + (int) b.originZ() + " 0 15");
            }
            int[] frac = {15, 45, 60};
            for (int i = 0; i < 3; i++) {
                if (t == 260 + i * 40) Scene.command("time set " + (long) (b.dayTicks() * frac[i] / 100.0));
                if (t == 295 + i * 40) Scene.shot(b.id + "_" + i);
            }
            return t > 400;
        }
    }
}
