package dev.spacecraft.creature.client;

import dev.spacecraft.creature.entity.TideMimic;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class TideMimicModel extends CreatureModel<TideMimic> {
    private static final String[] AT = {"front_right", "back_left", "front_left", "back_right"};
    private final ModelPart body = bone("body"), cabin = bone("cabin"), hatch = bone("hatch"), eye = bone("eye"), antenna = bone("antenna");
    private final ModelPart[] leg = new ModelPart[4], shin = new ModelPart[4], foot = new ModelPart[4];

    public TideMimicModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        for (int i = 0; i < 4; i++) { leg[i] = bone("leg_" + AT[i]); shin[i] = bone("leg_" + AT[i] + "_lower"); foot[i] = bone("leg_" + AT[i] + "_foot"); }
    }

    @Override
    protected void pose(TideMimic e, float age, float headYaw, float headPitch) {
        float on = Mth.clamp(e.awake.get(pt), 0, 1.15F), fold = e.fold.get(pt), low = Math.max(0, fold), wide = Math.max(0, -fold);
        float walk = e.gait(pt) * 2.6F, move = Mth.clamp(e.pace.get(pt) * 9, 0, 1) * on;
        // as travas soltam uma a uma: a cada estalo o corpo treme
        float wake = e.state() == TideMimic.WAKE ? e.stateAge(pt) : 99, jolt = wake < 30 ? Mth.sin(wake * 2.9F) * 0.05F * Math.max(0, 1 - wake % 7 / 4) : 0;
        body.y += low * 7 - on * 1.5F - wide * 2 + Math.abs(Mth.sin(walk)) * 0.9F * move + Mth.sin(age * 0.07F) * 0.3F * on;
        body.zRot += jolt + Mth.sin(walk) * 0.05F * move;
        body.xRot += jolt * 0.6F + 0.08F * move;
        // acordado, endireita a cabine torta e gira para procurar
        cabin.zRot += on * 0.09F;
        cabin.yRot += on * (Mth.sin(age * 0.045F) * 0.3F * (1 - move) - 0.157F);
        hatch.xRot -= e.hatch.get(pt) * 0.9F;
        eye.y += (1 - Mth.clamp(e.eye.get(pt), 0, 1)) * 5;
        eye.yRot += Mth.sin(age * 0.11F) * 0.5F * on;
        antenna.zRot += Mth.sin(age * 0.4F) * 0.12F * on * (0.3F + move) - e.turn.get(pt) * 0.03F;
        antenna.xRot += e.climb.get(pt) * 0.8F;
        for (int i = 0; i < 4; i++) {
            float s = leg[i].x < 0 ? 1 : -1, a = walk + (i < 2 ? 0 : Mth.PI), lift = Math.max(0, Mth.cos(a)) * move;
            float knee = low * 0.5F + lift * 0.4F - wide * 0.55F - on * 0.1F;
            leg[i].yRot += Mth.sin(a) * 0.42F * move * (leg[i].x < 0 ? 1 : -1);
            leg[i].zRot += s * knee;
            shin[i].zRot -= s * (low * 0.45F + lift * 0.1F - wide * 0.9F - on * 0.1F);
            foot[i].zRot -= s * (low * 0.05F + lift * 0.3F + wide * 0.35F);
        }
        // o pe mais baixo encosta no chao, seja qual for a dobra das pernas
        if (e.onGround()) {
            float low4 = -1e9F;
            for (int i = 0; i < 4; i++) low4 = Math.max(low4, lowest(body, leg[i], shin[i], foot[i]));
            body.y += (24 - low4) * Math.min(1, on);
        }
    }
}
