package dev.spacecraft.creature.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.entity.CanyonRay;
import dev.spacecraft.creature.entity.CloudWhale;
import dev.spacecraft.creature.entity.DuneMaw;
import dev.spacecraft.creature.entity.DustHopper;
import dev.spacecraft.creature.entity.TubeStalker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CreatureClient {
    private static ModelLayerLocation layer(String id) { return new ModelLayerLocation(SpaceCraft.id(id), "main"); }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        // a forma de cada bicho vem das classes geradas pela arte; aqui so entra o movimento
        e.registerLayerDefinition(layer("dust_hopper"), dev.spacecraft.client.model.DustHopperModel::createBodyLayer);
        e.registerLayerDefinition(layer("tube_stalker"), dev.spacecraft.client.model.TubeStalkerModel::createBodyLayer);
        e.registerLayerDefinition(layer("shade_wisp"), dev.spacecraft.client.model.ShadeWispModel::createBodyLayer);
        e.registerLayerDefinition(layer("rust_strider"), dev.spacecraft.client.model.RustStriderModel::createBodyLayer);
        e.registerLayerDefinition(layer("canyon_ray"), dev.spacecraft.client.model.CanyonRayModel::createBodyLayer);
        e.registerLayerDefinition(layer("dune_maw"), dev.spacecraft.client.model.DuneMawModel::createBodyLayer);
        e.registerLayerDefinition(layer("ember_crab"), dev.spacecraft.client.model.EmberCrabModel::createBodyLayer);
        e.registerLayerDefinition(layer("cloud_whale"), dev.spacecraft.client.model.CloudWhaleModel::createBodyLayer);
        e.registerLayerDefinition(layer("pressure_golem"), dev.spacecraft.client.model.PressureGolemModel::createBodyLayer);
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModCreatures.DUST_HOPPER.get(), c -> new CreatureRenderer<>(c, new DustHopperModel(c.bakeLayer(layer("dust_hopper"))), 0.35F, "dust_hopper", (m, p) -> 1) {
            @Override protected float getShadowRadius(DustHopper m) { return m.isHidden() ? 0 : super.getShadowRadius(m); }
        });
        e.registerEntityRenderer(ModCreatures.TUBE_STALKER.get(), Stalker::new);
        e.registerEntityRenderer(ModCreatures.SHADE_WISP.get(), c -> new CreatureRenderer<>(c, new ShadeWispModel(c.bakeLayer(layer("shade_wisp"))), 0, "shade_wisp",
                (m, p) -> 0.45F + 0.55F * m.fury.get(p) + 0.12F * Mth.sin((m.tickCount + p) * 0.15F)));
        e.registerEntityRenderer(ModCreatures.RUST_STRIDER.get(), c -> new CreatureRenderer<>(c, new RustStriderModel(c.bakeLayer(layer("rust_strider"))), 0.7F, "rust_strider", (m, p) -> 1));
        e.registerEntityRenderer(ModCreatures.CANYON_RAY.get(), Ray::new);
        e.registerEntityRenderer(ModCreatures.DUNE_MAW.get(), Maw::new);
        // as juntas respiram como carvao soprado e acendem de vez quando ele se fecha
        e.registerEntityRenderer(ModCreatures.EMBER_CRAB.get(), c -> new CreatureRenderer<>(c, new EmberCrabModel(c.bakeLayer(layer("ember_crab"))), 0.6F, "ember_crab",
                (m, p) -> 0.35F + 0.1F * Mth.sin((m.tickCount + p) * 0.08F + m.getId()) + 0.6F * m.heat.get(p)));
        e.registerEntityRenderer(ModCreatures.PRESSURE_GOLEM.get(), c -> new CreatureRenderer<>(c, new PressureGolemModel(c.bakeLayer(layer("pressure_golem"))), 1.1F, "pressure_golem",
                (m, p) -> Mth.clamp(0.7F + 0.5F * m.arms.get(p) - 0.45F * m.crack.get(p), 0.1F, 1)));
        e.registerEntityRenderer(ModCreatures.CLOUD_WHALE.get(), Whale::new);
    }

    /** Vira de cabeca para baixo em volta do proprio centro ao agarrar o teto. */
    private static final class Stalker extends CreatureRenderer<TubeStalker> {
        Stalker(EntityRendererProvider.Context c) {
            super(c, new TubeStalkerModel(c.bakeLayer(layer("tube_stalker"))), 0.8F, "tube_stalker", (m, p) -> {
                float g = m.glow.get(p);
                return m.state() == TubeStalker.CHARGE ? g * (0.8F + 0.2F * Mth.sin((m.tickCount + p) * 1.6F)) : g;
            });
        }
        @Override protected void setupRotations(TubeStalker e, PoseStack s, float bob, float yaw, float pt, float scale) {
            super.setupRotations(e, s, bob, yaw, pt, scale);
            float h = e.getBbHeight() / 2;
            s.translate(0, h, 0);
            s.mulPose(Axis.ZP.rotation(e.flip.get(pt) * Mth.PI));
            s.translate(0, -h, 0);
        }
        @Override protected float getFlipDegrees(TubeStalker e) { return 180; }
    }

    /** Inclina nas curvas, aponta para onde sobe ou desce e deita na parede para dormir. */
    private static final class Ray extends CreatureRenderer<CanyonRay> {
        Ray(EntityRendererProvider.Context c) { super(c, new CanyonRayModel(c.bakeLayer(layer("canyon_ray"))), 0.9F, "canyon_ray", (m, p) -> 1); }
        @Override protected void setupRotations(CanyonRay e, PoseStack s, float bob, float yaw, float pt, float scale) {
            float on = Mth.clamp(e.perch.get(pt), 0, 1.1F);
            Direction w = e.wall();
            s.translate(w.getStepX() * on, on * 0.2, w.getStepZ() * on);
            super.setupRotations(e, s, bob, yaw, pt, scale);
            s.translate(0, 0.2, 0);
            s.mulPose(Axis.ZP.rotation(-e.roll.get(pt)));
            s.mulPose(Axis.XP.rotation(e.pitch.get(pt) + on * Mth.HALF_PI));
            s.translate(0, -0.2, 0);
        }
    }

    private static final class Whale extends CreatureRenderer<CloudWhale> {
        Whale(EntityRendererProvider.Context c) { super(c, new CloudWhaleModel(c.bakeLayer(layer("cloud_whale"))), 0, "cloud_whale", (m, p) -> 0.25F + 0.75F * m.song.get(p)); }
        @Override protected void setupRotations(CloudWhale e, PoseStack s, float bob, float yaw, float pt, float scale) {
            super.setupRotations(e, s, bob, yaw, pt, scale);
            s.translate(0, 2.7, 0);
            s.mulPose(Axis.ZP.rotation(-e.roll.get(pt)));
            s.mulPose(Axis.XP.rotation(e.pitch.get(pt)));
            s.translate(0, -2.7, 0);
        }
    }

    /** Alem do bicho, desenha a areia que ele levanta por onde passa. */
    private static final class Maw extends CreatureRenderer<DuneMaw> {
        Maw(EntityRendererProvider.Context c) { super(c, new DuneMawModel(c.bakeLayer(layer("dune_maw"))), 1.2F, "dune_maw", (m, p) -> 1); }
        @Override protected float getShadowRadius(DuneMaw m) { return super.getShadowRadius(m) * Mth.clamp(m.rise.value(), 0, 1); }

        @Override public void render(DuneMaw e, float yaw, float pt, PoseStack s, MultiBufferSource out, int light) {
            if (e.rise.get(pt) > 0.02F || e.deathTime > 0) super.render(e, yaw, pt, s, out, light);
            Vec3 at = e.getPosition(pt);
            var blocks = Minecraft.getInstance().getBlockRenderer();
            for (DuneMaw.Mound m : e.trail) {
                float t = (m.age + pt) / DuneMaw.MOUND_LIFE, up = t < 0.14F ? Mth.sin(t / 0.14F * Mth.HALF_PI) : 1 - Mth.square((t - 0.14F) / 0.86F);
                if (up <= 0) continue;
                s.pushPose();
                s.translate(m.pos.x - at.x, m.pos.y - at.y, m.pos.z - at.z);
                s.mulPose(Axis.YP.rotationDegrees(m.yaw));
                s.mulPose(Axis.XP.rotationDegrees(14 * up));
                s.scale(m.size, m.size, m.size);
                s.translate(-0.5, -1 + 0.42 * up, -0.5);
                blocks.renderSingleBlock(m.sand, s, out, LevelRenderer.getLightColor(e.level(), BlockPos.containing(m.pos.x, m.pos.y + 0.5, m.pos.z)), OverlayTexture.NO_OVERLAY);
                s.popPose();
            }
        }
    }
}
