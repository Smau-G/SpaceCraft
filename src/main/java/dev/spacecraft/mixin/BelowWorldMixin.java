package dev.spacecraft.mixin;

import dev.spacecraft.core.Universe;
import dev.spacecraft.world.ModWorld;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No espaco nao existe "embaixo do mundo": a metade sul de cada planeta fica em y negativo. */
@Mixin(Entity.class)
abstract class BelowWorldMixin {
    @Inject(method = "checkBelowWorld", at = @At("HEAD"), cancellable = true)
    private void spacecraft$space(CallbackInfo ci) {
        Entity e = (Entity) (Object) this;
        if (e.level().dimension() == ModWorld.COSMOS && Universe.isSpace(e.getZ())) ci.cancel();
    }
}
