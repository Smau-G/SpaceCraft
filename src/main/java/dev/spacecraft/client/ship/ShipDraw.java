package dev.spacecraft.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.ship.ShipSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaterniond;
import org.joml.Quaternionf;

/** O que toda nave tem: giro em volta do pivo, piloto, fogo dos bocais da ficha e brasa da reentrada. */
public final class ShipDraw {
    /** Libera o RenderPlayerEvent para o piloto desenhado dentro da nave. */
    public static boolean drawingPilot;

    /** ps parte do pivo da nave, com os eixos do mundo. */
    public static void draw(ShipSpec spec, CompoundTag parts, PoseStack ps, MultiBufferSource buf, Quaterniond rot, ShipPose p, int light, Player pilot) {
        ps.pushPose();
        ps.mulPose(new Quaternionf(rot));
        ps.translate(0, -p.gearSquash * 0.28F, 0);
        if (pilot != null) {
            drawingPilot = true;
            ps.pushPose();
            ps.translate(spec.eyeX(), spec.eyeY() - pilot.getEyeHeight(), spec.eyeZ() + 0.1);
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(pilot).render(pilot, 180, 1, ps, buf, light);
            ps.popPose();
            drawingPilot = false;
        }
        ShipModel.of(spec.id()).draw(ps, buf, light, p, parts);
        Flames.nozzles(ps, buf, spec, p);
        ps.pushPose();
        float k = (float) (spec.width() / 4.4);
        ps.scale(k, k, k);
        Flames.plasma(ps, buf, p);
        ps.popPose();
        ps.popPose();
    }
}
