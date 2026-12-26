package dev.spacecraft.music;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class UnchartedDiscItem extends Item {
    public UnchartedDiscItem(Properties properties) { super(properties); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        UnchartedSong song = stack.get(Music.SONG.get());
        if (song != null) lines.add(Component.translatable("item.spacecraft.music_disc_uncharted.from", song.name()).withStyle(ChatFormatting.GRAY));
    }
}
