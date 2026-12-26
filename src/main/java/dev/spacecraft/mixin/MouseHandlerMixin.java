package dev.spacecraft.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.spacecraft.client.flight.FlightClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @WrapWithCondition(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private boolean spacecraft$steer(LocalPlayer p, double dx, double dy) {
        FlightClient f = FlightClient.get();
        if (f != null) f.mouse(dx, dy);
        return f == null;
    }
}
