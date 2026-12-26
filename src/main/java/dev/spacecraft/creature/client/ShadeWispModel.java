package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.ShadeWisp;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class ShadeWispModel extends CreatureModel<ShadeWisp> {
    private final ModelPart head = bone("head"), hood = bone("hood_tip"), hood2 = bone("hood_tip_2"), crystals = bone("crystals"), core = bone("crystal_core");
    private final ModelPart[] crystal = bones("crystal_", 1, 4);
    private final ModelPart[][] veil = {strip("veil_front_l"), strip("veil_front_r"), strip("veil_back"), strip("veil_side_l"), strip("veil_side_r")};

    public ShadeWispModel(ModelPart root) { super(root, RenderType::entityTranslucent); }

    private ModelPart[] strip(String n) { return new ModelPart[] {bone(n), bone(n + "_lower")}; }

    @Override
    protected void pose(ShadeWisp e, float age, float headYaw, float headPitch) {
        float t = age * 0.09F + e.getId(), fury = Mth.clamp(e.fury.get(pt), 0, 1);
        float yaw = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot) * Mth.DEG_TO_RAD, vx = e.lagX.get(pt), vz = e.lagZ.get(pt);
        // velocidade vista pelo corpo: frente e esquerda
        float ahead = -Mth.sin(yaw) * vx + Mth.cos(yaw) * vz, side = Mth.cos(yaw) * vx + Mth.sin(yaw) * vz, up = e.lagY.get(pt);
        root.y += Mth.sin(t * 0.8F) * 0.8F;
        float lean = Mth.clamp(ahead * 1.6F, -0.4F, 0.5F), bank = Mth.clamp(side * 1.2F, -0.4F, 0.4F);
        head.yRot += headYaw * 0.6F;
        head.xRot += headPitch * 0.5F + lean * 0.5F + Mth.sin(t * 0.7F) * 0.05F - fury * 0.15F;
        head.zRot += bank * 0.5F;
        hood.xRot += Mth.clamp(ahead * 1.8F - up * 2, -0.5F, 0.7F) + Mth.sin(t * 1.1F) * 0.06F;
        hood2.xRot += Mth.clamp(ahead * 2.4F - up * 3, -0.6F, 0.8F) + Mth.sin(t * 1.1F - 1) * 0.1F;
        crystals.yRot += Mth.lerp(pt, e.spinO, e.spin);
        core.yRot -= Mth.lerp(pt, e.spinO, e.spin) * 1.6F;
        core.y += Mth.sin(t * 1.4F) * 0.6F;
        for (int i = 0; i < 4; i++) {
            float o = i * Mth.HALF_PI;
            crystal[i].y += Mth.sin(t * 1.4F + o) * (1.2F + fury);
            crystal[i].xRot += Mth.sin(t + o) * 0.12F + fury * Mth.sin(age * 0.7F + o) * 0.25F;
        }
        for (int i = 0; i < 5; i++) for (int n = 0; n < 2; n++) {
            float k = 0.7F + 0.7F * n, wave = Mth.sin(t * 1.6F - n * 1.2F + i * 1.3F) * (0.07F + 0.07F * n) * (1 + fury * 0.8F);
            ModelPart v = veil[i][n];
            v.xRot += Mth.clamp(ahead * 2.6F * k, -0.7F, 0.8F);
            v.zRot += Mth.clamp(side * 2.6F * k, -0.7F, 0.7F);
            // caindo o veu abre, subindo ele fecha; atacando ele se arma
            float open = Mth.clamp(-up * 1.8F * k, -0.12F, 0.5F) + fury * (n == 0 ? 0.28F : -0.05F) + wave;
            if (i < 2) v.xRot -= open; else if (i == 2) v.xRot += open; else if (i == 3) v.zRot -= open; else v.zRot += open;
        }
    }
}
