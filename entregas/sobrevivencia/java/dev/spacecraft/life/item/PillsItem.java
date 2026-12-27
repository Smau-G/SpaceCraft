package dev.spacecraft.life.item;

import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.env.Vitals;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Tira 40 pontos de radiacao do corpo. */
public class PillsItem extends Item {
    public PillsItem(Properties p) { super(p); }

    @Override public ItemStack finishUsingItem(ItemStack st, Level l, LivingEntity e) {
        if (!l.isClientSide && e instanceof Player p) {
            Vitals v = p.getData(LifeContent.VITALS);
            v.dose = Math.max(0, v.dose - 40);
        }
        return super.finishUsingItem(st, l, e);
    }
}
