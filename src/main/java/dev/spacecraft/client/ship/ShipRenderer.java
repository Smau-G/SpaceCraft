package dev.spacecraft.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.ship.ShipClientHooks;
import dev.spacecraft.ship.ShipEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaterniond;
import org.joml.Quaternionf;

/** Naves paradas ou pilotadas por outros. A do jogador local sai do FlightEvents. */
public class ShipRenderer extends EntityRenderer<ShipEntity> {
    public ShipRenderer(EntityRendererProvider.Context c) { super(c);  }

    @Override public void render(ShipEntity s, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        if (s.cruising()) return;
        if (ShipClientHooks.isLocal(s)) return;
        shadowRadius = (float) (s.spec().width() * 0.41);
        ShipPose p = new ShipPose();
        var e = s.engine();
        p.mainThrust = Mth.lerp(pt, s.engineO.x, e.x);
        p.verticalThrust = Mth.lerp(pt, s.engineO.y, e.y);
        p.gear = Mth.lerp(pt, s.engineO.z, e.z);
        p.canopy = s.isVehicle() ? 1 : 0;
        p.heat = s.heat();
        p.air = s.inSpace() ? 0 : 1;
        p.seconds = (s.tickCount + pt) / 20;
        p.lights = s.phase() != ShipEntity.Phase.PARKED;
        ps.pushPose();
        ps.translate(0, s.spec().pivot(), 0);
        ShipDraw.draw(s.spec(), s.parts(), ps, buf, new Quaterniond(new Quaternionf(s.rotO).slerp(s.rot(), pt)), p, light, s.pilot());
        ps.popPose();
    }

    @Override public ResourceLocation getTextureLocation(ShipEntity s) { return SpaceCraft.id("textures/entity/sparrow.png"); }
}
