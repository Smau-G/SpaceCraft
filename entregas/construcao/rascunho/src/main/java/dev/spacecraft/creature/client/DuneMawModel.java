package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.DuneMaw;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class DuneMawModel extends CreatureModel<DuneMaw> {
    private final ModelPart[] seg = bones("segment_", 1, 3), petal = bones("petal_", 1, 4);
    private final ModelPart[] tip = {bone("petal_1_tip"), bone("petal_2_tip"), bone("petal_3_tip"), bone("petal_4_tip")};
    private final ModelPart head = bone("head"), throat = bone("throat");
    private static final float SHUT = -0.36F;

    public DuneMawModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(DuneMaw e, float age, float headYaw, float headPitch) {
        float rise = e.rise.get(pt), gape = e.gape.get(pt), slump = e.slump.get(pt), breath = Mth.sin(age * 0.16F);
        float writhe = (1 - Mth.clamp(slump, 0, 1)) * Math.min(1, rise);
        seg[0].y += (1 - rise) * 54;
        for (int i = 0; i < 3; i++) {
            seg[i].zRot += slump * (i == 0 ? 0.35F : 0.52F) + Mth.sin(age * 0.5F - i * 0.9F) * 0.07F * writhe;
            seg[i].xRot += Mth.cos(age * 0.43F - i * 0.9F) * 0.06F * writhe;
            // incha de baixo para cima, como quem engole
            float gulp = Math.max(0, Mth.sin(age * 0.22F - i * 1.2F)) * 0.05F * slump;
            seg[i].xScale += gulp + breath * 0.012F; seg[i].zScale += gulp + breath * 0.012F;
        }
        head.zRot += slump * 0.25F + Mth.sin(age * 0.5F - 2.7F) * 0.09F * writhe;
        throat.y += Mth.sin(age * 0.35F) * 0.8F * slump;
        for (int i = 0; i < 4; i++) {
            // a arte vem aberta; fechada, as petalas se juntam em bico
            float open = Mth.clamp(gape, -0.1F, 1.25F), shake = Mth.sin(age * 0.6F + i * 1.7F) * 0.06F * open;
            petal[i].xRot = Mth.lerp(open, SHUT, petal[i].xRot * 1.25F) + shake;
            tip[i].xRot = Mth.lerp(open, 0.1F, tip[i].xRot) + shake * 1.5F;
        }
    }
}
