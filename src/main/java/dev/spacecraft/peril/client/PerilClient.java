package dev.spacecraft.peril.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.client.CreatureModel;
import dev.spacecraft.creature.client.CreatureRenderer;
import dev.spacecraft.peril.Bolt;
import dev.spacecraft.peril.HullRipper;
import dev.spacecraft.peril.Peril;
import dev.spacecraft.peril.RaiderSkiff;
import dev.spacecraft.peril.StarEater;
import dev.spacecraft.peril.VoidCreature;
import dev.spacecraft.peril.WreckStowaway;
import dev.spacecraft.ship.ShipEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PerilClient {
    private static ModelLayerLocation layer(String id) { return new ModelLayerLocation(SpaceCraft.id(id), "main"); }

    @SubscribeEvent static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(layer("hull_ripper"), dev.spacecraft.client.model.HullRipperModel::createBodyLayer);
        e.registerLayerDefinition(layer("star_eater"), dev.spacecraft.client.model.StarEaterModel::createBodyLayer);
        e.registerLayerDefinition(layer("wreck_stowaway"), dev.spacecraft.client.model.WreckStowawayModel::createBodyLayer);
        e.registerLayerDefinition(layer("raider"), dev.spacecraft.client.model.RaiderModel::createBodyLayer);
        e.registerLayerDefinition(layer("raider_captain"), dev.spacecraft.client.model.RaiderCaptainModel::createBodyLayer);
        e.registerLayerDefinition(layer("raider_skiff"), dev.spacecraft.client.model.RaiderSkiffModel::createBodyLayer);
        e.registerLayerDefinition(layer("castaway"), dev.spacecraft.client.model.CastawayModel::createBodyLayer);
    }

    @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Peril.HULL_RIPPER.get(), Ripper::new);
        // as falsas estrelas da pele somem quando ele ataca: so sobra o vulto
        e.registerEntityRenderer(Peril.STAR_EATER.get(), c -> new Flyer<>(c, new PerilModels.Eater(c.bakeLayer(layer("star_eater"))), "star_eater", 1.6F, (m, p) -> 1) {
            @Override protected float getFlipDegrees(StarEater m) { return 0; }
        });
        e.registerEntityRenderer(Peril.WRECK_STOWAWAY.get(), c -> new Flyer<>(c, new PerilModels.Stowaway(c.bakeLayer(layer("wreck_stowaway"))), "wreck_stowaway", 0.9F,
                (m, p) -> 0.15F + 0.85F * Mth.clamp(m.bloom.get(p), 0, 1)) {
            @Override protected float tilt(WreckStowaway m, float pt) { return 0; }
        });
        e.registerEntityRenderer(Peril.RAIDER.get(), c -> new Flyer<>(c, new PerilModels.Pirate(c.bakeLayer(layer("raider"))), "raider", 1, (m, p) -> 1) {
            @Override protected float tilt(dev.spacecraft.peril.Raider m, float pt) { return 0; }
        });
        e.registerEntityRenderer(Peril.RAIDER_CAPTAIN.get(), c -> new Flyer<>(c, new PerilModels.Pirate(c.bakeLayer(layer("raider_captain"))), "raider_captain", 1, (m, p) -> 1) {
            @Override protected float tilt(dev.spacecraft.peril.Raider m, float pt) { return 0; }
        });
        e.registerEntityRenderer(Peril.CASTAWAY.get(), c -> new Flyer<>(c, new PerilModels.Lost(c.bakeLayer(layer("castaway"))), "castaway", 1, (m, p) -> 1) {
            @Override protected float tilt(dev.spacecraft.peril.Castaway m, float pt) { return 0; }
        });
        e.registerEntityRenderer(Peril.RAIDER_SKIFF.get(), Skiff::new);
        e.registerEntityRenderer(Peril.BOLT.get(), BoltRenderer::new);
    }

    /** Aponta o corpo inteiro para onde voa e inclina nas curvas, em volta do proprio centro. */
    static class Flyer<T extends VoidCreature> extends CreatureRenderer<T> {
        private final float center;
        Flyer(EntityRendererProvider.Context c, CreatureModel<T> m, String name, float center, Glow<T> glow) { super(c, m, 0, name, glow); this.center = center; }
        protected float tilt(T e, float pt) { return e.pitch(pt); }
        protected float bank(T e, float pt) { return e.roll.get(pt); }
        @Override protected void setupRotations(T e, PoseStack s, float bob, float yaw, float pt, float scale) {
            super.setupRotations(e, s, bob, yaw, pt, scale);
            s.translate(0, center, 0);
            s.mulPose(Axis.XP.rotationDegrees(-tilt(e, pt)));
            s.mulPose(Axis.ZP.rotationDegrees(bank(e, pt)));
            s.translate(0, -center, 0);
        }
        @Override protected int getBlockLightLevel(T e, BlockPos p) { return Math.max(super.getBlockLightLevel(e, p), 2); }
    }

    /** Agarrado, usa a orientacao da nave: gira junto com ela. */
    private static final class Ripper extends Flyer<HullRipper> {
        Ripper(EntityRendererProvider.Context c) { super(c, new PerilModels.Ripper(c.bakeLayer(layer("hull_ripper"))), "hull_ripper", 0.8F, (m, p) -> 0.6F + 0.4F * m.grind.get(p)); }
        @Override protected void setupRotations(HullRipper e, PoseStack s, float bob, float yaw, float pt, float scale) {
            ShipEntity n = e.state() == HullRipper.CLING ? e.ship() : null;
            if (n == null) { super.setupRotations(e, s, bob, yaw, pt, scale); return; }
            Quaternionf q = new Quaternionf(n.rotO).slerp(n.rot(), pt);
            Vector3f up = e.out();
            // de pe sobre o casco e de cara para a cabine
            s.mulPose(q.mul(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), up)));
        }
    }

    private static final class Skiff extends Flyer<RaiderSkiff> {
        private static final ResourceLocation FLAME = SpaceCraft.id("textures/entity/raider_flame.png");
        Skiff(EntityRendererProvider.Context c) { super(c, new PerilModels.Skiff(c.bakeLayer(layer("raider_skiff"))), "raider_skiff", 1.1F, (m, p) -> 1); }
        @Override protected float getFlipDegrees(RaiderSkiff e) { return 0; }
        @Override protected void setupRotations(RaiderSkiff e, PoseStack s, float bob, float yaw, float pt, float scale) {
            super.setupRotations(e, s, bob, yaw, pt, scale);
            if (e.deathTime > 0) { s.mulPose(Axis.ZP.rotationDegrees((e.deathTime + pt) * 9)); s.mulPose(Axis.XP.rotationDegrees((e.deathTime + pt) * 4)); }
            float t = Mth.clamp(e.thrust.get(pt), 0, 1.3F);
            if (t < 0.05F) return;
            // jatos: dois cones de placas cruzadas, com o maior falhando de vez em quando
            float beat = 1 + Mth.sin((e.tickCount + pt) * 2.1F) * 0.12F + ((e.tickCount / 3 + e.getId()) % 23 == 0 ? -0.6F : 0);
            flame = new float[] {t * beat, t * (2 - beat)};
        }
        private float[] flame = {0, 0};
        @Override public void render(RaiderSkiff e, float yaw, float pt, PoseStack s, MultiBufferSource out, int light) {
            super.render(e, yaw, pt, s, out, light);
            s.pushPose();
            setupRotations(e, s, 0, Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot), pt, 1);
            jet(s, out, -1.75F, 1.17F, -2.5F, 0.85F, 3.2F * flame[0]);
            jet(s, out, 1.25F, 1.0F, -1.95F, 0.5F, 2.0F * flame[1]);
            s.popPose();
        }
        /** Frente do modelo e +Z aqui, porque a rotacao do bicho ja virou o corpo. */
        private static void jet(PoseStack s, MultiBufferSource out, float x, float y, float z, float w, float len) {
            if (len <= 0.05F) return;
            var v = out.getBuffer(RenderType.eyes(FLAME));
            s.pushPose();
            s.translate(-x, y, -z);
            for (int i = 0; i < 2; i++) {
                s.mulPose(Axis.ZP.rotationDegrees(45 + i * 45));
                var p = s.last();
                quad(v, p, -w, 0, 0, w, 0, len);
                s.mulPose(Axis.ZP.rotationDegrees(45));
                quad(v, s.last(), -w, 0, 0, w, 0, len);
            }
            s.popPose();
        }
        private static void quad(com.mojang.blaze3d.vertex.VertexConsumer v, PoseStack.Pose p, float x0, float y, float z0, float x1, float y1, float z1) {
            put(v, p, x0, y, z0, 0, 0); put(v, p, x1, y, z0, 1, 0); put(v, p, x1, y1, z1, 1, 1); put(v, p, x0, y1, z1, 0, 1);
            put(v, p, x0, y1, z1, 0, 1); put(v, p, x1, y1, z1, 1, 1); put(v, p, x1, y, z0, 1, 0); put(v, p, x0, y, z0, 0, 0);
        }
        private static void put(com.mojang.blaze3d.vertex.VertexConsumer v, PoseStack.Pose p, float x, float y, float z, float a, float b) {
            v.addVertex(p, x, y, z).setColor(-1).setUv(a, b).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
        }
    }

    private static final class BoltRenderer extends EntityRenderer<Bolt> {
        private static final ResourceLocation TEX = SpaceCraft.id("textures/entity/raider_bolt.png");
        BoltRenderer(EntityRendererProvider.Context c) { super(c); }
        @Override public ResourceLocation getTextureLocation(Bolt b) { return TEX; }
        @Override public void render(Bolt b, float yaw, float pt, PoseStack s, MultiBufferSource out, int light) {
            s.pushPose();
            s.translate(0, 0.12, 0);
            s.mulPose(Axis.YP.rotation(b.yaw()));
            s.mulPose(Axis.XP.rotation(b.pitch()));
            var v = out.getBuffer(RenderType.eyes(TEX));
            for (int i = 0; i < 2; i++) {
                s.mulPose(Axis.ZP.rotationDegrees(90 * i + 45));
                Skiff.quad(v, s.last(), -0.14F, 0, -1.1F, 0.14F, 0, 0.3F);
            }
            s.popPose();
        }
    }
}
