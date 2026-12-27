package dev.spacecraft.client.dev;

import dev.spacecraft.SpaceCraft;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** -Pcena=sons: abre todos os .ogg com o leitor do jogo e toca discos em uma jukebox. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SoundScene implements Scene {
    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) { Scenes.ALL.put("sons", SoundScene::new); }

    private String at;
    private static void log(String s) { System.out.println("[SONS] " + s); }

    /** Um item parado no ar em frente ao jogador, para a foto. */
    private static void show(int slot, String item, String components) {
        Scene.command("execute at @s run summon item_display ^" + (1.5 - slot * .6) + " ^1.7 ^2.2 {brightness:{sky:15,block:15},billboard:\"center\",item_display:\"gui\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[.55f,.55f,.55f]},item:{id:\"" + item + "\",count:1" + components + "}}");
    }

    @Override public boolean tick(int t, Minecraft mc) {
        if (t == 10) {
            int ok = 0, bad = 0;
            for (var e : mc.getResourceManager().listResources("sounds", p -> p.getNamespace().equals("spacecraft") && p.getPath().endsWith(".ogg")).entrySet())
                try (var ogg = new JOrbisAudioStream(e.getValue().open())) { if (ogg.readAll().remaining() > 1000) ok++; else { bad++; log("vazio " + e.getKey()); } } catch (Exception x) { bad++; log("erro " + e.getKey() + " " + x); }
            log("abertos " + ok + " ruins " + bad);
            BlockPos p = mc.player.blockPosition().above(2).east(3); at = p.getX() + " " + p.getY() + " " + p.getZ();
            Scene.command("setblock " + at + " minecraft:jukebox");
        }
        String set = "item replace block " + at + " container.0 with ";
        String[] fixed = {"moon", "venus", "europa"};
        for (int i = 0; i < fixed.length; i++)
            if (t == 60 + 65 * i) { log("disco " + fixed[i] + " " + mc.getSoundManager().getDebugString()); Scene.command(set + "minecraft:air"); Scene.command(set + "spacecraft:music_disc_" + fixed[i]); }
        if (t == 260) Scene.command(set + "minecraft:air");
        if (t == 320) { log("disco gerado"); Scene.command(set + "spacecraft:music_disc_uncharted[spacecraft:uncharted_song={world:\"teste\",name:\"Velmora\",ground:12868155,traits:{seed:42L,pressure:0.3f,wind:0.6f,celsius:20f,gravity:0.8f,danger:0.4f,sea:0b}}]"); }
        if (t == 325) {
            Scene.command("tp @s ~ ~ ~ 0 0");
            String[] discs = {"moon", "mars", "uncharted"};
            for (int i = 0; i < discs.length; i++) show(i, "spacecraft:music_disc_" + discs[i], "");
            int[] grounds = {0xC4593B, 0x4F9A5B, 0x5B7FC4};
            for (int i = 0; i < grounds.length; i++)
                show(3 + i, "spacecraft:music_disc_uncharted", ",components:{\"spacecraft:uncharted_song\":{world:\"teste\",name:\"Velmora\",ground:" + grounds[i] + ",traits:{seed:42L,pressure:0.3f,wind:0.6f,celsius:20f,gravity:0.8f,danger:0.4f,sea:0b}}}");
        }
        if (t == 360) Scene.shot("toca_discos");
        if (t == 330 || t == 900 || t == 1000) log(t + " " + mc.getSoundManager().getDebugString());
        if (t == 920) { log("tira o disco"); Scene.command(set + "minecraft:air"); }
        String[] fx = {"entity.rust_strider.ambient", "entity.dune_maw.emerge", "ship.sparrow.ignition", "ship.sparrow.gear_down", "machine.press", "meteor.impact"};
        if (t >= 1040 && (t - 1040) % 70 == 0 && (t - 1040) / 70 < fx.length) Scene.command("playsound spacecraft:" + fx[(t - 1040) / 70] + " block @s ~2 ~ ~");
        return t > 1500;
    }
}
