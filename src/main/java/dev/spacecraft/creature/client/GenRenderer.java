package dev.spacecraft.creature.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.creature.entity.GenCreature;
import dev.spacecraft.creature.gen.GenKind;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Um desenhista para todas as especies: troca de modelo e de pele a cada bicho. */
public final class GenRenderer extends MobRenderer<GenCreature, CreatureModel<GenCreature>> {
    private static final ResourceLocation BLANK = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    private static final class Blank extends CreatureModel<GenCreature> {
        Blank() { super(new ModelPart(List.of(), Map.of()), RenderType::entityCutoutNoCull); }
        @Override protected void pose(GenCreature e, float age, float headYaw, float headPitch) {}
    }

    private GenLook look;

    public GenRenderer(EntityRendererProvider.Context c) {
        super(c, new Blank(), 0.4F);
        addLayer(new RenderLayer<>(this) {
            @Override public void render(PoseStack pose, MultiBufferSource out, int light, GenCreature e, float a, float b, float pt, float age, float yaw, float pitch) {
                ResourceLocation lit = look == null ? null : glow(e);
                if (lit == null || e.isInvisible() || e.deathTime > 0) return;
                // respira devagar; armando o golpe, acende de vez
                float g = 0.62F + 0.16F * Mth.sin(age * 0.07F + e.getId()) + 0.45F * e.act.get(pt) + 0.25F * e.show.get(pt) - 0.4F * Mth.clamp(e.hide.get(pt), 0, 1);
                int v = Mth.clamp((int) (g * 255), 0, 255);
                getParentModel().renderToBuffer(pose, out.getBuffer(RenderType.eyes(lit)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | v << 16 | v << 8 | v);
            }
        });
    }

    @Override
    public void render(GenCreature e, float yaw, float pt, PoseStack s, MultiBufferSource out, int light) {
        GenKind k = e.kind();
        look = k == null ? null : GenLook.of(k);
        if (look == null) return;
        model = look.model;
        if (k.body().equals("burrower") && e.hide.get(pt) > 0.97F && e.deathTime == 0) return;
        super.render(e, yaw, pt, s, out, light);
    }

    /** No mar fechado, quem brilha clareia o proprio corpo; a Perola acende a concha por dentro. */
    @Override
    protected int getBlockLightLevel(GenCreature e, net.minecraft.core.BlockPos at) {
        GenKind k = e.kind();
        int own = k == null ? 0 : k.shape().equals("clam") ? (int) (12 * Mth.clamp(e.show.value(), 0, 1) * (e.getMainHandItem().isEmpty() ? 0.4F : 1)) : k.medium().equals("water") && (look == null || look.model != null) ? 7 : 0;
        return Math.max(own, super.getBlockLightLevel(e, at));
    }

    @Override protected float getShadowRadius(GenCreature e) {
        GenKind k = e.kind();
        return k == null ? 0 : (float) Math.min(2.5, k.width() * 0.5) * (1 - Mth.clamp(e.hide.value(), 0, 1) * (k.body().equals("burrower") ? 1 : 0.2F));
    }

    @Override
    protected void setupRotations(GenCreature e, PoseStack s, float bob, float yaw, float pt, float scale) {
        super.setupRotations(e, s, bob, yaw, pt, scale);
        GenKind k = e.kind();
        if (k == null) return;
        if (k.body().equals("burrower")) s.translate(0, -e.hide.get(pt) * k.height() * 1.15, 0);
        if (k.shape().equals("own_under_ice_hunter")) {
            // corre de cabeca para baixo quando tem gelo por cima
            float h = (float) k.height() / 2;
            s.translate(0, h, 0);
            s.mulPose(Axis.ZP.rotation(Mth.PI * Mth.clamp(e.over.get(pt), 0, 1)));
            s.translate(0, -h, 0);
        }
        if (k.medium().equals("air") || k.medium().equals("water")) {
            // deita nas curvas e aponta para onde sobe ou desce
            float h = (float) k.height() / 2, on = k.body().equals("bird") ? e.air.get(pt) : k.body().equals("floater") ? 0.25F : 1;
            s.translate(0, h, 0);
            s.mulPose(Axis.ZP.rotation(-e.roll.get(pt) * on));
            s.mulPose(Axis.XP.rotation(e.pitch.get(pt) * on));
            s.translate(0, -h, 0);
        }
    }

    @Override public ResourceLocation getTextureLocation(GenCreature e) { 
        if (look == null) return BLANK;
        return look.base != null ? look.base : OwnArt.skin(e.kind().shape(), e, false);
    }

    private ResourceLocation glow(GenCreature e) {
        OwnArt.Art own = OwnArt.ALL.get(e.kind().shape());
        return own == null ? look.glow : own.glow() ? OwnArt.skin(e.kind().shape(), e, true) : null;
    }
}
