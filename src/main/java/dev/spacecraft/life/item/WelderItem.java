package dev.spacecraft.life.item;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.Sfx;
import dev.spacecraft.life.ship.Vessel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Solda placas de reparo no casco de uma nave, no chao ou solto no espaco. */
@EventBusSubscriber(modid = SpaceCraft.ID)
public class WelderItem extends Item {
    public static final float PER_PLATE = 10;

    public WelderItem(Properties p) { super(p); }

    @SubscribeEvent
    static void weld(PlayerInteractEvent.EntityInteract e) {
        ItemStack tool = e.getItemStack();
        Player p = e.getEntity();
        if (!(tool.getItem() instanceof WelderItem) || !(e.getTarget() instanceof Vessel v)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (!(e.getLevel() instanceof ServerLevel l) || p.getCooldowns().isOnCooldown(tool.getItem())) return;
        if (v.hull() >= v.maxHull()) { p.displayClientMessage(Component.translatable("message.spacecraft.hull_ok"), true); return; }
        Item plate = LifeContent.item("repair_plate");
        if (!p.hasInfiniteMaterials()) {
            int slot = p.getInventory().findSlotMatchingItem(new ItemStack(plate));
            if (slot < 0) { p.displayClientMessage(Component.translatable("message.spacecraft.no_plate"), true); return; }
            p.getInventory().removeItem(slot, 1);
            tool.hurtAndBreak(1, p, Player.getSlotForHand(e.getHand()));
        }
        v.setHull(Math.min(v.maxHull(), v.hull() + PER_PLATE));
        p.getCooldowns().addCooldown(tool.getItem(), 30);
        var at = p.getEyePosition().add(p.getLookAngle().scale(1.6));
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 24, 0.15, 0.15, 0.15, 0.25);
        l.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0);
        l.playSound(null, at.x, at.y, at.z, Sfx.of("machine.weld"), SoundSource.PLAYERS, 0.8f, 1);
        p.displayClientMessage(Component.translatable("message.spacecraft.hull", Math.round(v.hull()), Math.round(v.maxHull())), true);
    }
}
