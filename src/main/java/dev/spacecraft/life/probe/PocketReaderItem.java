package dev.spacecraft.life.probe;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Leitor de bolso: so o que da para sentir no lugar. Gases, minerais e vida pedem o Analisador Planetario. */
public class PocketReaderItem extends Item {
    public PocketReaderItem(Properties p) { super(p); }

    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        Conditions c = Conditions.at(l, p.blockPosition());
        if (c == null) p.displayClientMessage(Component.translatable("gui.spacecraft.scan.nothing"), true);
        else if (l.isClientSide) dev.spacecraft.life.client.ReportBook.glance(c);
        return InteractionResultHolder.sidedSuccess(st, l.isClientSide);
    }
}
