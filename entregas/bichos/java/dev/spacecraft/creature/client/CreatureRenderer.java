package dev.spacecraft.creature.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.entity.SpaceCreature;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Desenha um bicho com entity/nome.png e, se existir, entity/nome_glow.png aceso por cima. */
public class CreatureRenderer<T extends SpaceCreature> extends MobRenderer<T, CreatureModel<T>> {
    @FunctionalInterface public interface Glow<T> { float at(T e, float partial); }

    private final ResourceLocation texture;

    public CreatureRenderer(EntityRendererProvider.Context c, CreatureModel<T> model, float shadow, String name, Glow<T> glow) {
        super(c, model, shadow);
        texture = SpaceCraft.id("textures/entity/" + name + ".png");
        ResourceLocation lit = SpaceCraft.id("textures/entity/" + name + "_glow.png");
        if (c.getResourceManager().getResource(lit).isPresent()) addLayer(new RenderLayer<>(this) {
            @Override public void render(PoseStack pose, MultiBufferSource out, int light, T e, float a, float b, float partial, float age, float yaw, float pitch) {
                int g = Mth.clamp((int) (glow.at(e, partial) * 255), 0, 255);
                if (g <= 2 || e.isInvisible()) return;
                getParentModel().lighting(e, partial, true);
                getParentModel().renderToBuffer(pose, out.getBuffer(RenderType.eyes(lit)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | g << 16 | g << 8 | g);
                getParentModel().lighting(e, partial, false);
            }
        });
    }

    @Override public ResourceLocation getTextureLocation(T e) { return texture; }
}
