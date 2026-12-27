package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.EarthshineMoth;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class EarthshineMothModel extends CreatureModel<EarthshineMoth> {
    private final ModelPart body = bone("body"), abdomen = bone("abdomen"), head = bone("head"), antR = bone("antenna_right"), antL = bone("antenna_left");
    private final ModelPart wingR = bone("wing_right"), wingL = bone("wing_left"), hindR = bone("hindwing_right"), hindL = bone("hindwing_left");

    public EarthshineMothModel(ModelPart root) { super(root, RenderType::entityCutoutNoCull); }

    @Override
    protected void pose(EarthshineMoth e, float age, float headYaw, float headPitch) {
        float fly = Mth.clamp(e.fly.get(pt), 0, 1);
        // pousadas, todas abrem e fecham juntas a cada 3 s: o tempo vem do mundo, nao de cada uma
        float beat = ((e.level().getGameTime() % 60) + pt) / 60, still = Mth.sin(beat * Mth.PI);
        float rest = 0.95F * (1 - still * still) - 0.12F, flap = Mth.sin(age * 1.15F + e.getId()) * 0.85F + 0.15F;
        float a = Mth.lerp(fly, rest, flap), lag = Mth.lerp(fly, rest * 0.9F, Mth.sin(age * 1.15F + e.getId() - 0.6F) * 0.75F + 0.1F);
        wingR.zRot += a; wingL.zRot -= a;
        hindR.zRot += lag; hindL.zRot -= lag;
        wingR.yRot += fly * Mth.cos(age * 1.15F + e.getId()) * 0.18F;
        wingL.yRot -= fly * Mth.cos(age * 1.15F + e.getId()) * 0.18F;
        body.y += (1 - fly) * 3.2F - fly * Mth.sin(age * 1.15F + e.getId()) * 0.8F;
        body.xRot -= fly * 0.3F + e.climb.get(pt) * 0.8F;
        body.zRot += e.bank.get(pt) * fly;
        abdomen.xRot += fly * 0.35F + Mth.sin(age * 0.1F) * 0.05F;
        antR.xRot += Mth.sin(age * 0.17F) * 0.12F; antL.xRot += Mth.sin(age * 0.17F + 1.3F) * 0.12F;
        head.yRot += headYaw * 0.3F;
    }
}
