package dev.spacecraft.mixin;

import dev.spacecraft.client.flight.FlightClient;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pilotando, a camera e da nave: precisa de rotacao livre nos tres eixos. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Shadow private float xRot;
    @Shadow private float yRot;

    @Inject(method = "setup", at = @At("TAIL"))
    private void spacecraft$ship(BlockGetter l, Entity e, boolean detached, boolean mirrored, float pt, CallbackInfo ci) {
        FlightClient f = FlightClient.get();
        if (f == null) return;
        rotation.set(f.cameraRotation());
        forwards.set(0, 0, -1).rotate(rotation);
        up.set(0, 1, 0).rotate(rotation);
        left.set(-1, 0, 0).rotate(rotation);
        xRot = (float) Math.toDegrees(-Math.asin(Math.clamp(forwards.y, -1F, 1F)));
        yRot = (float) Math.toDegrees(Math.atan2(-forwards.x, forwards.z));
        ((Camera) (Object) this).setPosition(f.cameraPosition());
    }
}
