package dev.spacecraft.hangar;

import dev.spacecraft.ship.ShipEntity;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** O genio da nave suprema: ela comenta o que acontece, do jeito que o dono escolheu na oficina. */
public final class Voice {
    public static final List<String> MOODS = List.of("proud", "coward", "poet", "joker", "mute");
    private static final Set<String> URGENT = Set.of("dead", "critical", "revived", "shield_down");

    public static String mood(net.minecraft.nbt.CompoundTag parts) { String m = parts.getString("voice"); return MOODS.contains(m) ? m : MOODS.get(0); }

    /** So a nave suprema fala. */
    public static boolean speaks(String ship) { return ship.equals("uirapuru"); }

    static void say(ShipEntity s, String event) {
        if (!speaks(s.shipId()) || mood(s.parts()).equals("mute")) return;
        Hangar.State st = Hangar.state(s);
        long now = s.level().getGameTime();
        if (!URGENT.contains(event) && now - st.spoke < 80) return;
        st.spoke = now;
        Component line = Component.translatable("voice.spacecraft." + mood(s.parts()) + "." + event + "." + s.getRandom().nextInt(2));
        Component full = Component.literal("<").append(name(s)).append("> ").append(line).withStyle(ChatFormatting.ITALIC);
        for (var e : s.getPassengers()) if (e instanceof Player p) p.displayClientMessage(full, false);
    }

    static Component name(ShipEntity s) {
        String n = s.parts().getString("name");
        return n.isEmpty() ? s.getType().getDescription() : Component.literal(n);
    }
}
