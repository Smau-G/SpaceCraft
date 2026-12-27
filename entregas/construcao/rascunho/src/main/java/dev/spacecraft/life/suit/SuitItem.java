package dev.spacecraft.life.suit;

import dev.spacecraft.life.LifeContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class SuitItem extends ArmorItem {
    public final SuitTier tier;

    public SuitItem(SuitTier tier, Holder<ArmorMaterial> material, Type type, Properties p) {
        super(material, type, p.durability(type.getDurability(tier.durability)));
        this.tier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        if (type != Type.CHESTPLATE) {
            out.add(Component.translatable("tooltip.spacecraft.suit_piece").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        int o2 = stack.getOrDefault(LifeContent.OXYGEN, 0), en = stack.getOrDefault(LifeContent.ENERGY, 0);
        out.add(Component.translatable("tooltip.spacecraft.suit_oxygen", o2 / 120, tier.oxygen / 120).withStyle(ChatFormatting.AQUA));
        out.add(Component.translatable("tooltip.spacecraft.suit_energy", en * 100L / tier.energy).withStyle(ChatFormatting.YELLOW));
        out.add(Component.translatable("tooltip.spacecraft.suit_range", tier.cold, tier.hot).withStyle(ChatFormatting.GRAY));
        List<String> mods = stack.getOrDefault(LifeContent.MODULES, List.of());
        out.add(Component.translatable("tooltip.spacecraft.suit_modules", mods.size(), tier.slots).withStyle(ChatFormatting.GRAY));
        for (String m : mods) out.add(Component.literal(" ").append(Component.translatable("item.spacecraft." + m)).withStyle(ChatFormatting.BLUE));
    }
}
