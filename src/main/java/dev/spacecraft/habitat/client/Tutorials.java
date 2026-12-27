package dev.spacecraft.habitat.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.habitat.HabitatContent;
import java.util.List;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredBlock;

/** -Pcena=hab:tutoriais  fotografa os tutoriais da nave em varios pontos e confere se toda peca tem receita. */
final class Tutorials implements Scene {
    /** Peca, e em que fracao do tutorial fotografar. Cada peca abre no primeiro tutorial que e so dela. */
    private static final List<DeferredBlock<?>> WHAT = List.of(HabitatContent.RAMP, HabitatContent.SUPPORT, HabitatContent.ENGINE);
    private static final double[] WHEN = {0.12, 0.3, 0.42, 0.55, 0.7, 0.85, 0.97};

    @Override public boolean tick(int t, Minecraft mc) {
        if (t == 20) {
            mc.options.languageCode = "pt_br";
            mc.getLanguageManager().setSelected("pt_br");
            mc.reloadResourcePacks();
            var made = mc.level.getRecipeManager().getRecipes().stream().map(r -> r.value().getResultItem(mc.level.registryAccess()).getItem()).toList();
            for (var i : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i);
                if (id.getNamespace().equals(SpaceCraft.ID) && id.getPath().startsWith("ship_")) System.out.println("CENA: receita " + id.getPath() + " " + made.contains(i));
            }
        }
        if (t < 400 || mc.getOverlay() != null) return false;
        int k = (t - 400) / 60, item = k / WHEN.length, shot = k % WHEN.length, age = (t - 400) % 60;
        if (item >= WHAT.size()) return true;
        if (age == 0 && shot == 0) mc.setScreen(PonderUI.of(new ItemStack(WHAT.get(item).get())));
        if (!(mc.screen instanceof PonderUI ui)) return false;
        // corre a cena ate o ponto certo; perto dele deixa andar sozinha para as animacoes assentarem
        if (age == 10) { int end = ui.getActiveScene().getTotalTime(); ui.seekToTime((int) (end * WHEN[shot])); if (shot == 0) System.out.println("CENA: tutorial " + ui.getActiveScene().getId() + " " + end + " ticks"); }
        if (age == 45) Scene.shot("tuto_" + item + "_" + shot);
        return false;
    }
}
