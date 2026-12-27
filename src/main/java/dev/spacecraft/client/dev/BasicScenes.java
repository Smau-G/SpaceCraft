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
        // -Pcena=calor  deserto ao meio-dia, lava de perto e o Nether
        Scenes.ALL.put("calor", () -> (t, mc) -> {
            if (t == 5) {
                for (String c : new String[] {"gamemode spectator", "time set 6000", "gamerule doDaylightCycle false", "tp @s 0 151.5 -7 0 8"}) Scene.command(c);
            }
            if (t == 60) for (String c : new String[] {"fill -20 150 -20 20 150 20 sand", "fill -3 150 -3 3 150 3 lava", "fill -3 149 -3 3 149 3 stone", "fill -6 151 9 6 156 9 oak_planks",
                    "fill -6 153 9 6 153 9 blue_wool", "fillbiome -30 130 -30 30 170 30 desert"}) Scene.command(c);
            if (t == 260) Scene.shot("calor_lava_a");
            if (t == 268) Scene.shot("calor_lava_b");
            if (t == 270) Scene.command("tp @s 0 151.5 -19 180 0");
            if (t == 400) Scene.shot("calor_deserto");
            return t > 405;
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
