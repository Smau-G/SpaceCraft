package dev.spacecraft.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.spacecraft.client.flight.FlightClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Durante a travessia: sem tela, sem cortar o som, sem zerar a camera. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @WrapWithCondition(method = "setLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;updateScreenAndTick(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private boolean spacecraft$noScreen(Minecraft mc, Screen s) { return !FlightClient.armed(); }
}
