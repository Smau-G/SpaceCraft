package dev.spacecraft.creature.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.entity.DuneMaw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Ronco continuo da areia enquanto a boca nada; o volume segue a velocidade. */
public final class MawDigSound extends AbstractTickableSoundInstance {
    private final DuneMaw maw;

    private MawDigSound(DuneMaw maw) {
        super(ModCreatures.sound("dune_maw.dig"), SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
        this.maw = maw;
        looping = true;
        delay = 0;
        volume = 0;
    }

    @Override
    public void tick() {
        if (maw.isRemoved()) { stop(); return; }
        x = maw.getX(); y = maw.getY(); z = maw.getZ();
        float to = maw.state() == DuneMaw.HUNT ? Mth.clamp(maw.pace.value() * 4.5F, 0, 1.5F) : maw.state() == DuneMaw.RUMBLE ? 1.5F : 0;
        volume = Mth.approach(volume, to, 0.12F);
        pitch = 0.9F + 0.15F * volume;
    }

    @Override public boolean canStartSilent() { return true; }

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
    static final class Starter {
        @SubscribeEvent
        static void join(EntityJoinLevelEvent e) {
            if (e.getLevel().isClientSide && e.getEntity() instanceof DuneMaw m) Minecraft.getInstance().getSoundManager().queueTickingSound(new MawDigSound(m));
        }
    }
}
