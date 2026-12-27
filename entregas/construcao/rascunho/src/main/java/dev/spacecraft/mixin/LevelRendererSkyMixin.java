package dev.spacecraft.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.client.sky.SkyHooks;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nuvens e chuva do vanilla somem conforme se sobe; o globo pintado tem as proprias. */
@Mixin(value = LevelRenderer.class, priority = 800)
abstract class LevelRendererSkyMixin {
    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true, require = 0)
    private void spacecraft$clouds(PoseStack pose, Matrix4f view, Matrix4f projection, float partial, double x, double y, double z, CallbackInfo ci) {
        float k = SkyHooks.vanillaClouds();
        if (k <= 0) ci.cancel();
        else if (k < 1) RenderSystem.setShaderColor(1, 1, 1, k);
    }

    @Inject(method = "renderClouds", at = @At("RETURN"), require = 0)
    private void spacecraft$cloudsDone(PoseStack pose, Matrix4f view, Matrix4f projection, float partial, double x, double y, double z, CallbackInfo ci) {
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    @Inject(method = "renderSnowAndRain", at = @At("HEAD"), cancellable = true, require = 0)
    private void spacecraft$rain(LightTexture light, float partial, double x, double y, double z, CallbackInfo ci) {
        if (SkyHooks.vanillaClouds() < 0.5F) ci.cancel();
    }
}
