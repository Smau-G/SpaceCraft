package dev.spacecraft.mixin;

import com.mojang.serialization.Lifecycle;
import dev.spacecraft.SpaceCraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * O jogo avisa "configuracoes experimentais" ao reabrir qualquer mundo com dimensao extra. A nossa faz parte do mod, entao nao conta;
 * dimensao de pacote de dados alheio continua avisando.
 */
@Mixin(WorldDimensions.class)
abstract class WorldDimensionsMixin {
    @Inject(method = "checkStability", at = @At("HEAD"), cancellable = true)
    private static void spacecraft$ours(ResourceKey<LevelStem> key, LevelStem stem, CallbackInfoReturnable<Lifecycle> cir) {
        if (key.location().getNamespace().equals(SpaceCraft.ID)) cir.setReturnValue(Lifecycle.stable());
    }

    /** O total de dimensoes diferente de tres ja bastaria para o aviso; as alheias seguem instaveis pela conta de cada uma, acima. */
    @ModifyVariable(method = "bake", at = @At("STORE"), ordinal = 0)
    private Lifecycle spacecraft$total(Lifecycle all) { return Lifecycle.stable(); }
}
