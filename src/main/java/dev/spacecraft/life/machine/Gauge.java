package dev.spacecraft.life.machine;

import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.foundation.utility.CreateLang;
import dev.spacecraft.SpaceCraft;
import java.util.List;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Leitura dos oculos, montada com as pecas de texto do Create para sair com o mesmo recuo e as mesmas cores. */
public final class Gauge {
    private Gauge() {}

    private static LangBuilder lang(String key, Object... args) { return new LangBuilder(SpaceCraft.ID).translate("gui.goggles." + key, args); }

    public static void title(List<Component> out, String key) { lang(key).forGoggles(out); }

    /** Nome do que vem na linha de baixo. */
    public static void label(List<Component> out, String key) { lang(key).style(ChatFormatting.GRAY).forGoggles(out); }

    public static void energy(List<Component> out, int have, int max) {
        lang("energy").style(ChatFormatting.GRAY).forGoggles(out);
        CreateLang.number(have).add(lang("fe")).style(ChatFormatting.GOLD).text(ChatFormatting.GRAY, " / ").add(CreateLang.number(max).add(lang("fe")).style(ChatFormatting.DARK_GRAY)).forGoggles(out, 1);
    }

    /** Linha cinza com o nome e, embaixo, o valor em azul com a nota apagada do lado, como a leitura de forca do Create. */
    public static void rate(List<Component> out, String key, double fe, String note) {
        lang(key).style(ChatFormatting.GRAY).forGoggles(out);
        CreateLang.number(fe).add(lang("fet")).style(ChatFormatting.AQUA).space().add(lang(note).style(ChatFormatting.DARK_GRAY)).forGoggles(out, 1);
    }

    public static void line(List<Component> out, Component text, ChatFormatting color) { CreateLang.builder().add(text.copy().withStyle(color)).forGoggles(out, 1); }

    /** Alguem por perto esta com os oculos na cabeca? So entao vale a pena mandar a leitura. */
    public static List<? extends Player> watchers(Level l, BlockPos p) {
        return l.players().stream().filter(w -> w.blockPosition().closerThan(p, 12) && GogglesItem.isWearingGoggles(w)).toList();
    }
}
