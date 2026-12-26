package dev.spacecraft.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.ship.ShipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaterniond;
import org.joml.Quaternionf;

/** Desenha a Pardal: casco, vidro, brilho, piloto e fogo. Trocar o modelo e trocar sparrow.json e as duas texturas. */
public final class ShipDraw {
    private static final ResourceLocation MODEL = SpaceCraft.id("ship/sparrow.json"), SKIN = SpaceCraft.id("textures/entity/sparrow.png"),
            GLOW = SpaceCraft.id("textures/entity/sparrow_glow.png");
    private static BoneModel model;
    /** Libera o RenderPlayerEvent para o piloto desenhado dentro da nave. */
    public static boolean drawingPilot;

    public static void reload() { model = null; }

    /** ps parte do pivo da nave. */
    public static void draw(PoseStack ps, MultiBufferSource buf, Quaterniond rot, ShipPose p, int light, Player pilot) {
        if (model == null) model = BoneModel.load(MODEL);
        BoneModel m = model;
        ps.pushPose();
        ps.mulPose(new Quaternionf(rot));
        float s = p.gearSquash;
        ps.translate(0, -s * 0.28F, 0);
        animate(m, p);
        if (pilot != null) {
            drawingPilot = true;
            ps.pushPose();
            ps.translate(ShipEntity.EYE_X, ShipEntity.EYE_Y - pilot.getEyeHeight() + 0.42F, ShipEntity.EYE_Z + 0.18F);
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(pilot).render(pilot, 180, 1, ps, buf, light);
            ps.popPose();
            drawingPilot = false;
        }
        m.render(ps, buf.getBuffer(RenderType.entityCutout(SKIN)), light, b -> !glass(b));
        if (p.lights) m.render(ps, buf.getBuffer(RenderType.eyes(GLOW)), light, b -> !glass(b));
        m.render(ps, buf.getBuffer(RenderType.entityTranslucentCull(SKIN)), light, ShipDraw::glass);
        Flames.draw(ps, buf, m, p);
        ps.popPose();
    }

    private static boolean glass(BoneModel.Bone b) { return b.name.startsWith("canopy"); }

    private static void animate(BoneModel m, ShipPose p) {
        float in = 1 - smooth(p.gear);
        set(m, "gear_front", in * 98, 0, 0, 0, in * 5, in * 2);
        set(m, "gear_left", 0, 0, in * 96, 0, in * 5, 0);
        set(m, "gear_right", 0, 0, -in * 96, 0, in * 5, 0);
        float up = p.gearSquash * 4.5F;
        for (String g : new String[] {"front", "left", "right"}) set(m, "gear_" + g + "_foot", 0, 0, 0, 0, up, 0);
        set(m, "canopy", (1 - p.canopy) * 62, 0, 0, 0, 0, 0);
        set(m, "flap_left", p.pitch * 24 + p.roll * 20, 0, 0, 0, 0, 0);
        set(m, "flap_right", p.pitch * 24 - p.roll * 20, 0, 0, 0, 0, 0);
        set(m, "nozzle_main_left", -p.pitch * 9, p.yaw * 9, 0, 0, 0, 0);
        set(m, "nozzle_main_right", -p.pitch * 9, p.yaw * 9, 0, 0, 0, 0);
    }

    private static float smooth(float t) { return t * t * (3 - 2 * t); }

    private static void set(BoneModel m, String n, float rx, float ry, float rz, float x, float y, float z) {
        var b = m.bone(n);
        if (b == null) return;
        b.rot.set(rx, ry, rz);
        b.move.set(x, y, z);
    }
}
