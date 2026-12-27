package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.VaultCrawler;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class VaultCrawlerModel extends CreatureModel<VaultCrawler> {
    private final ModelPart[] seg = bones("segment_", 1, 14), right = bones("leg_right_", 1, 14), left = bones("leg_left_", 1, 14);
    private final ModelPart head = bone("head"), fangR = bone("fang_right"), fangL = bone("fang_left"), antR = bone("antenna_right"), antL = bone("antenna_left"), tailR = bone("cerci_right"), tailL = bone("cerci_left");

    public VaultCrawlerModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(VaultCrawler e, float age, float headYaw, float headPitch) {
        float walk = e.gait(pt) * 8.5F, move = Mth.clamp(e.pace.get(pt) * 16, 0, 1), side = 1 - 2 * Mth.clamp(e.flip.get(pt), 0, 1), bite = e.bite.get(pt);
        for (int i = 0; i < 14; i++) {
            // a onda de passos corre da cabeca para a cauda
            float a = walk - i * 0.72F, b = a + Mth.PI;
            right[i].yRot += Mth.sin(a) * 0.42F * move;
            left[i].yRot -= Mth.sin(b) * 0.42F * move;
            right[i].zRot += Math.max(0, Mth.cos(a)) * 0.4F * move;
            left[i].zRot -= Math.max(0, Mth.cos(b)) * 0.4F * move;
            if (i > 0) {
                seg[i].yRot += e.body.bend(i, pt) * side + Mth.sin(a * 0.5F) * 0.05F * move;
                seg[i].xRot += Mth.sin(age * 0.07F - i * 0.5F) * 0.012F;
            }
        }
        head.yRot += Mth.sin(age * 0.11F) * 0.18F;
        head.xRot -= bite * 0.5F;
        fangR.yRot += 0.15F * Mth.sin(age * 0.3F) + bite * 0.9F;
        fangL.yRot -= 0.15F * Mth.sin(age * 0.3F) + bite * 0.9F;
        antR.yRot += Mth.sin(age * 0.19F) * 0.3F; antR.xRot += Mth.sin(age * 0.27F) * 0.15F;
        antL.yRot += Mth.sin(age * 0.23F + 1) * 0.3F; antL.xRot += Mth.sin(age * 0.21F + 2) * 0.15F;
        tailR.yRot += Mth.sin(age * 0.13F) * 0.12F; tailL.yRot -= Mth.sin(age * 0.13F) * 0.12F;
    }

    /** Apaga de tras para a frente: cada gomo leva junto os que vem depois dele. */
    @Override
    protected void lighting(VaultCrawler e, float partial, boolean on) {
        int n = on ? Mth.clamp((int) e.lights.get(partial), 0, 14) : 14;
        for (int i = 0; i < 14; i++) seg[i].visible = i < n;
    }
}
