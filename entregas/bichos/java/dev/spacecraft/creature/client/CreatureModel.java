package dev.spacecraft.creature.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.spacecraft.creature.entity.SpaceCreature;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Modelo animado por conta: a cada quadro volta a pose desenhada e soma o movimento. Um osso que nao existe na arte
 * vira um osso vazio, entao trocar o modelo nunca derruba o jogo.
 */
public abstract class CreatureModel<T extends SpaceCreature> extends EntityModel<T> {
    protected final ModelPart root;
    private final List<ModelPart> all;
    private final Map<String, ModelPart> named = new HashMap<>();
    /** Fracao do tick deste quadro. */
    protected float pt;

    protected CreatureModel(ModelPart root, Function<ResourceLocation, RenderType> type) {
        super(type);
        this.root = root;
        this.all = root.getAllParts().toList();
    }

    protected final ModelPart bone(String name) {
        return named.computeIfAbsent(name, n -> root.getAllParts().filter(p -> p.hasChild(n)).findFirst().map(p -> p.getChild(n))
                .orElseGet(() -> new ModelPart(List.of(), Map.of())));
    }

    protected final ModelPart[] bones(String prefix, int from, int to) {
        ModelPart[] r = new ModelPart[to - from + 1];
        for (int i = 0; i < r.length; i++) r[i] = bone(prefix + (from + i));
        return r;
    }

    @Override
    public final void setupAnim(T e, float swing, float swingAmount, float age, float headYaw, float headPitch) {
        for (ModelPart p : all) p.resetPose();
        pt = Mth.clamp(age - e.tickCount, 0, 1);
        pose(e, age, headYaw * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD);
    }

    protected abstract void pose(T e, float age, float headYaw, float headPitch);

    /** Antes (on) e depois (!on) de desenhar o brilho: para acender so uma parte do corpo. */
    protected void lighting(T e, float partial, boolean on) {}

    protected static void scale(ModelPart p, float wide, float tall) { p.xScale = wide; p.zScale = wide; p.yScale = tall; }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int color) { root.render(pose, out, light, overlay, color); }
}
