package dev.spacecraft.rift.machine;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class HeartItem extends Item {
    public HeartItem(Properties p) { super(p); }

    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        String w = s.get(Machines.WORLD.get());
        if (w != null) out.add(Machines.worldName(w).withStyle(ChatFormatting.GOLD));
    }
}
