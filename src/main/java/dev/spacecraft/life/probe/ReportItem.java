package dev.spacecraft.life.probe;

import dev.spacecraft.life.LifeContent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Folhas escritas pelo Analisador. Abre no livro do proprio jogo. */
public class ReportItem extends Item {
    public ReportItem(Properties p) { super(p); }

    private static Conditions of(ItemStack st) { String id = st.get(LifeContent.REPORT); return id == null ? null : Conditions.of(id); }

    @Override public Component getName(ItemStack st) {
        Conditions c = of(st);
        return c == null ? super.getName(st) : Component.translatable("item.spacecraft.planet_report.of", c.name());
    }

    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        Conditions c = of(st);
        if (c == null) return InteractionResultHolder.pass(st);
        if (l.isClientSide) dev.spacecraft.life.client.ReportBook.open(c);
        return InteractionResultHolder.sidedSuccess(st, l.isClientSide);
    }
}
