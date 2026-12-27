package dev.spacecraft.mixin;

import dev.spacecraft.world.Gravity;
import dev.spacecraft.world.ModWorld;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Unico lugar onde a gravidade dos mundos entra: vale para tudo que cai, e nada multiplica duas vezes. */
@Mixin(Entity.class)
abstract class EntityGravityMixin {
    @Inject(method = "getGravity", at = @At("RETURN"), cancellable = true)
    private void spacecraft$worldGravity(CallbackInfoReturnable<Double> info) {
        Entity self = (Entity) (Object) this;
        if (self.level().dimension() == ModWorld.COSMOS) info.setReturnValue(info.getReturnValue() * Gravity.at(self));
        else {
            double w = dev.spacecraft.rift.Rift.weight(self.level());
            if (w != 1) info.setReturnValue(info.getReturnValue() * w);
        }
    }
}
