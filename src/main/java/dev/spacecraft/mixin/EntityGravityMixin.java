package dev.spacecraft.mixin;

import dev.spacecraft.world.Gravity;
import dev.spacecraft.world.ModWorld;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Itens, flechas, areia caindo, barcos: o que nao tem atributo de gravidade. */
@Mixin(Entity.class)
abstract class EntityGravityMixin {
    @Inject(method = "getGravity", at = @At("RETURN"), cancellable = true)
    private void spacecraft$worldGravity(CallbackInfoReturnable<Double> info) {
        Entity self = (Entity) (Object) this;
        if (self.level().dimension() == ModWorld.COSMOS && !(self instanceof LivingEntity)) info.setReturnValue(info.getReturnValue() * Gravity.at(self));
    }
}
