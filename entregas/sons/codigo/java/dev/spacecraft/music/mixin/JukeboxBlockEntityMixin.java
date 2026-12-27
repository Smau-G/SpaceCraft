package dev.spacecraft.music.mixin;

import dev.spacecraft.music.Music;
import dev.spacecraft.music.SongPayload;
import dev.spacecraft.music.UnchartedSong;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JukeboxBlockEntity.class)
abstract class JukeboxBlockEntityMixin {
    @Inject(method = "setTheItem", at = @At("HEAD"))
    private void spacecraft$announceSong(ItemStack stack, CallbackInfo info) {
        UnchartedSong song = stack.get(Music.SONG.get());
        BlockEntity self = (BlockEntity) (Object) this;
        if (song != null && self.getLevel() instanceof ServerLevel level)
            PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(self.getBlockPos()), new SongPayload(self.getBlockPos(), song));
    }
}
