package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.OpalViper;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class OpalViperModel extends CreatureModel<OpalViper> {
    private final ModelPart[] part = bones("body_", 1, 9);
    private final ModelPart neck = bone("neck"), head = bone("head"), jaw = bone("jaw"), tongue = bone("tongue"), rattle = bone("rattle");

    public OpalViperModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(OpalViper e, float age, float headYaw, float headPitch) {
        float coil = Mth.clamp(e.coil.get(pt), 0, 1), rear = e.rear.get(pt), lash = e.lash.get(pt), walk = e.gait(pt) * 5.5F, move = Mth.clamp(e.pace.get(pt) * 12, 0, 1);
        for (int i = 1; i < 9; i++) {
            // solta, segue a propria trilha em onda; parada, fecha em rosca
            float loose = e.body.bend(i, pt) + (Mth.sin(walk - i * 1.05F) * 0.62F) * Math.max(0.35F, move);
            part[i].yRot = Mth.lerp(coil, loose, 0.86F - i * 0.035F);
            part[i].xRot += Mth.sin(age * 0.05F - i) * 0.01F;
        }
        // enrolada, o corpo volta para o meio
        root.x -= coil * 5; root.z += coil * 3;
        part[0].yRot += Mth.sin(walk) * 0.3F * move * (1 - coil);
        neck.xRot += -rear * 0.55F + lash * 0.9F;
        neck.yRot -= part[0].yRot * 0.8F - Mth.sin(age * 0.09F) * 0.1F * rear;
        neck.z -= Math.max(0, lash) * 6;
        head.xRot += rear * 0.5F - lash * 0.8F;
        jaw.xRot += Math.max(0, lash) * 1.4F + Math.max(0, rear) * 0.08F;
        float lick = Math.max(0, Mth.sin(age * 0.16F + e.getId()));
        tongue.z += (1 - (lick > 0.8F ? 1 : 0)) * 3.4F;
        tongue.xRot += lick > 0.8F ? Mth.sin(age * 2.4F) * 0.3F : 0;
        rattle.xRot -= Math.max(0, rear) * 0.7F;
        rattle.yRot += Mth.sin(age * 3.3F) * 0.4F * Math.max(0, rear);
    }

    /** As cores correm da cauda a cabeca: so uma faixa de gomos acende por vez. */
    @Override
    protected void lighting(OpalViper e, float partial, boolean on) {
        float c = e.colours.get(partial);
        if (!on || c < 0.5F) { for (ModelPart p : part) p.skipDraw = false; neck.skipDraw = head.skipDraw = jaw.skipDraw = false; return; }
        float at = 9 - (e.tickCount + partial) * 0.75F % 12;
        for (int i = 0; i < 9; i++) part[i].skipDraw = Math.abs(i - at) > 1.8F;
        boolean front = at > 1;
        neck.skipDraw = head.skipDraw = jaw.skipDraw = front;
    }
}
