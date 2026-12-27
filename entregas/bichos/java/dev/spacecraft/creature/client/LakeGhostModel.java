package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.LakeGhost;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class LakeGhostModel extends CreatureModel<LakeGhost> {
    private final ModelPart body = bone("body"), head = bone("head"), jaw = bone("jaw"), fin = bone("tail_fin"), finR = bone("fin_right"), finL = bone("fin_left");
    private final ModelPart[] tail = bones("tail_", 1, 3);

    public LakeGhostModel(ModelPart root) { super(root, RenderType::entityTranslucent); }

    @Override
    protected void pose(LakeGhost e, float age, float headYaw, float headPitch) {
        float swim = age * 0.12F + e.getId() * 1.9F + e.gait(pt) * 1.5F, turn = Mth.clamp(e.turn.get(pt) * 0.06F, -0.4F, 0.4F);
        body.y -= 3;
        body.zRot += e.bank.get(pt);
        body.xRot -= Mth.clamp(e.climb.get(pt) * 5, -0.4F, 0.4F);
        body.yRot += Mth.sin(swim) * 0.07F;
        head.yRot -= Mth.sin(swim - 0.4F) * 0.08F + turn * 0.5F;
        // nado lento de carpa: a onda cresce para a cauda
        for (int i = 0; i < 3; i++) tail[i].yRot += Mth.sin(swim - 0.9F * (i + 1)) * (0.12F + i * 0.07F) + turn;
        fin.yRot += Mth.sin(swim - 3.6F) * 0.45F + turn;
        jaw.xRot += Math.max(0, Mth.sin(age * 0.14F)) * 0.2F;
        finR.zRot += Mth.sin(age * 0.17F) * 0.25F; finL.zRot -= Mth.sin(age * 0.17F + 0.8F) * 0.25F;
        // desmancha da cauda para a cabeca; ao surgir, faz o contrario
        float seen = e.seen.get(pt);
        fin.visible = seen > 0.75F; tail[2].visible = seen > 0.6F; tail[1].visible = seen > 0.45F; tail[0].visible = seen > 0.3F;
        body.visible = seen > 0.12F;
    }
}
