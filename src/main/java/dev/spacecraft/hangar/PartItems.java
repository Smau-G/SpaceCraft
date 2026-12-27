package dev.spacecraft.hangar;

import dev.spacecraft.SpaceCraft;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Um item para cada peca trocavel: uirapuru_wings_delta e assim por diante. */
public final class PartItems {
    public static final class PartItem extends Item {
        public final String ship, slot, option;
        PartItem(String ship, String slot, String option) { super(new Properties().stacksTo(1)); this.ship = ship; this.slot = slot; this.option = option; }
        @Override public void appendHoverText(ItemStack st, TooltipContext c, List<Component> l, TooltipFlag f) {
            l.add(Component.translatable("spacecraft.part." + ship + "." + slot + "." + option + ".desc").withStyle(ChatFormatting.GRAY));
            l.add(Component.translatable(Parts.weapon(slot) ? "spacecraft.part.install_arm" : "spacecraft.part.install").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static final Map<String, DeferredItem<PartItem>> ALL = new LinkedHashMap<>();
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpaceCraft.ID);

    static {
        // arma serve em qualquer nave: um item so para todas
        for (Arm a : Arm.values()) ALL.put("ship_" + a.slot + "_" + a.id(), ITEMS.register("ship_" + a.slot + "_" + a.id(), () -> new PartItem("ship", a.slot, a.id())));
        for (String ship : Parts.ships()) for (Parts.Slot s : Parts.slots(ship)) for (String o : s.options())
            if (!o.equals("none") && !Parts.weapon(s.id())) ALL.put(id(ship, s.id(), o), ITEMS.register(id(ship, s.id(), o), () -> new PartItem(ship, s.id(), o)));
    }

    public static String id(String ship, String slot, String option) { return (Parts.weapon(slot) ? "ship" : ship) + "_" + slot + "_" + option; }
    public static Item get(String ship, String slot, String option) { return ALL.get(id(ship, slot, option)).get(); }

    static void init(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) ALL.values().forEach(e::accept); });
    }
}
