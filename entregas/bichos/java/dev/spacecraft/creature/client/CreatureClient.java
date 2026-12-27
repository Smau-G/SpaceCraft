package dev.spacecraft.creature.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.ModCreatures;
import dev.spacecraft.creature.entity.CanyonRay;
import dev.spacecraft.creature.entity.CloudWhale;
import dev.spacecraft.creature.entity.CliffGoat;
import dev.spacecraft.creature.entity.DuneMaw;
import dev.spacecraft.creature.entity.DustFox;
import dev.spacecraft.creature.entity.DustHopper;
import dev.spacecraft.creature.entity.IceScarab;
import dev.spacecraft.creature.entity.RegolithMole;
import dev.spacecraft.creature.entity.TubeStalker;
import dev.spacecraft.creature.entity.VaultCrawler;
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
        e.registerLayerDefinition(layer("glass_lark"), dev.spacecraft.client.model.GlassLarkModel::createBodyLayer);
        e.registerLayerDefinition(layer("crater_grazer"), dev.spacecraft.client.model.CraterGrazerModel::createBodyLayer);
        e.registerLayerDefinition(layer("regolith_mole"), dev.spacecraft.client.model.RegolithMoleModel::createBodyLayer);
        e.registerLayerDefinition(layer("tide_mimic"), dev.spacecraft.client.model.TideMimicModel::createBodyLayer);
        e.registerLayerDefinition(layer("earthshine_moth"), dev.spacecraft.client.model.EarthshineMothModel::createBodyLayer);
        e.registerLayerDefinition(layer("vault_crawler"), dev.spacecraft.client.model.VaultCrawlerModel::createBodyLayer);
        e.registerLayerDefinition(layer("ice_scarab"), dev.spacecraft.client.model.IceScarabModel::createBodyLayer);
        e.registerLayerDefinition(layer("sail_crab"), dev.spacecraft.client.model.SailCrabModel::createBodyLayer);
        e.registerLayerDefinition(layer("dust_fox"), dev.spacecraft.client.model.DustFoxModel::createBodyLayer);
        e.registerLayerDefinition(layer("cliff_goat"), dev.spacecraft.client.model.CliffGoatModel::createBodyLayer);
        e.registerLayerDefinition(layer("frost_shrimp"), dev.spacecraft.client.model.FrostShrimpModel::createBodyLayer);
        e.registerLayerDefinition(layer("olympus_tusker"), dev.spacecraft.client.model.OlympusTuskerModel::createBodyLayer);
        e.registerLayerDefinition(layer("lake_ghost"), dev.spacecraft.client.model.LakeGhostModel::createBodyLayer);
        e.registerLayerDefinition(layer("opal_viper"), dev.spacecraft.client.model.OpalViperModel::createBodyLayer);
        e.registerLayerDefinition(layer("storm_crow"), dev.spacecraft.client.model.StormCrowModel::createBodyLayer);
    }

    @SubscribeEvent
    static void shapes(net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) GenLook::reload);
    }

    /** O ovo leva as cores da especie. */
    @SubscribeEvent
    static void eggs(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item e) {
        e.register((stack, i) -> {
            var k = dev.spacecraft.creature.GenEgg.kind(stack);
            return 0xFF000000 | (k == null ? i == 0 ? 0x9A8E7A : 0x5A5048 : i == 0 ? k.colors().main() : k.colors().second());
        }, ModCreatures.GEN_EGG.get());
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        ModCreatures.GEN.values().forEach(t -> e.registerEntityRenderer(t.get(), GenRenderer::new));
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
        e.registerEntityRenderer(ModCreatures.GLASS_LARK.get(), c -> new CreatureRenderer<>(c, new GlassLarkModel(c.bakeLayer(layer("glass_lark"))), 0.25F, "glass_lark", (m, p) -> 0.35F + 0.65F * Mth.clamp(m.blades.get(p), 0, 1)));
        e.registerEntityRenderer(ModCreatures.CRATER_GRAZER.get(), c -> new CreatureRenderer<>(c, new CraterGrazerModel(c.bakeLayer(layer("crater_grazer"))), 0.9F, "crater_grazer", (m, p) -> m.warm.get(p) * (0.9F + 0.1F * Mth.sin((m.tickCount + p) * 0.07F))));
        e.registerEntityRenderer(ModCreatures.REGOLITH_MOLE.get(), Mole::new);
        e.registerEntityRenderer(ModCreatures.TIDE_MIMIC.get(), c -> new CreatureRenderer<>(c, new TideMimicModel(c.bakeLayer(layer("tide_mimic"))), 1, "tide_mimic", (m, p) -> m.eye.get(p) * (0.85F + 0.15F * Mth.sin((m.tickCount + p) * 0.4F))));
        e.registerEntityRenderer(ModCreatures.EARTHSHINE_MOTH.get(), c -> new CreatureRenderer<>(c, new EarthshineMothModel(c.bakeLayer(layer("earthshine_moth"))), 0.3F, "earthshine_moth", (m, p) -> m.lit.get(p)));
        e.registerEntityRenderer(ModCreatures.VAULT_CRAWLER.get(), Crawler::new);
        e.registerEntityRenderer(ModCreatures.ICE_SCARAB.get(), Scarab::new);
        e.registerEntityRenderer(ModCreatures.SAIL_CRAB.get(), c -> new CreatureRenderer<>(c, new SailCrabModel(c.bakeLayer(layer("sail_crab"))), 0.3F, "sail_crab", (m, p) -> 0.6F));
        e.registerEntityRenderer(ModCreatures.DUST_FOX.get(), Fox::new);
        e.registerEntityRenderer(ModCreatures.CLIFF_GOAT.get(), Goat::new);
        e.registerEntityRenderer(ModCreatures.FROST_SHRIMP.get(), c -> new CreatureRenderer<>(c, new FrostShrimpModel(c.bakeLayer(layer("frost_shrimp"))), 0.15F, "frost_shrimp", (m, p) -> 0.6F * m.size.get(p)));
        e.registerEntityRenderer(ModCreatures.OLYMPUS_TUSKER.get(), c -> new CreatureRenderer<>(c, new OlympusTuskerModel(c.bakeLayer(layer("olympus_tusker"))), 1.9F, "olympus_tusker", (m, p) -> 0.45F + 0.5F * Mth.clamp(m.lean.get(p) + m.clash.get(p), 0, 1)));
        e.registerEntityRenderer(ModCreatures.LAKE_GHOST.get(), c -> new CreatureRenderer<>(c, new LakeGhostModel(c.bakeLayer(layer("lake_ghost"))), 0, "lake_ghost", (m, p) -> m.seen.get(p) * (0.75F + 0.25F * Mth.sin((m.tickCount + p) * 0.08F + m.getId()))));
        e.registerEntityRenderer(ModCreatures.OPAL_VIPER.get(), c -> new CreatureRenderer<>(c, new OpalViperModel(c.bakeLayer(layer("opal_viper"))), 0.4F, "opal_viper", (m, p) -> m.colours.get(p)));
        e.registerEntityRenderer(ModCreatures.STORM_CROW.get(), c -> new CreatureRenderer<>(c, new StormCrowModel(c.bakeLayer(layer("storm_crow"))), 0.3F, "storm_crow", (m, p) -> 1));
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

    /** So o que esta fora do po e desenhado. */
    private static final class Mole extends CreatureRenderer<RegolithMole> {
        Mole(EntityRendererProvider.Context c) { super(c, new RegolithMoleModel(c.bakeLayer(layer("regolith_mole"))), 0.4F, "regolith_mole", (m, p) -> 0.8F); }
        @Override protected float getShadowRadius(RegolithMole m) { return super.getShadowRadius(m) * Mth.clamp(m.up.value(), 0, 1); }
        @Override public void render(RegolithMole e, float yaw, float pt, PoseStack s, MultiBufferSource out, int light) { if (e.up.get(pt) > 0.02F || e.deathTime > 0) super.render(e, yaw, pt, s, out, light); }
    }

    private static final class Crawler extends CreatureRenderer<VaultCrawler> {
        Crawler(EntityRendererProvider.Context c) { super(c, new VaultCrawlerModel(c.bakeLayer(layer("vault_crawler"))), 0.4F, "vault_crawler", (m, p) -> 0.85F + 0.15F * Mth.sin((m.tickCount + p) * 0.12F)); }
        @Override protected void setupRotations(VaultCrawler e, PoseStack s, float bob, float yaw, float pt, float scale) {
            super.setupRotations(e, s, bob, yaw, pt, scale);
            float h = e.getBbHeight() / 2;
            s.translate(0, h, 0);
            s.mulPose(Axis.ZP.rotation(e.flip.get(pt) * Mth.PI));
            s.translate(0, -h, 0);
        }
        @Override protected float getFlipDegrees(VaultCrawler e) { return 180; }
    }

    /** A bola de gelo rola atras dele: dois cubos cruzados, que de longe leem como redonda. */
    private static final class Scarab extends CreatureRenderer<IceScarab> {
        Scarab(EntityRendererProvider.Context c) { super(c, new IceScarabModel(c.bakeLayer(layer("ice_scarab"))), 0.35F, "ice_scarab", (m, p) -> 0.5F + 0.4F * m.shell.get(p) * Mth.abs(Mth.sin((m.tickCount + p) * 0.6F))); }
        @Override public void render(IceScarab e, float yaw, float pt, PoseStack s, MultiBufferSource out, int light) {
            super.render(e, yaw, pt, s, out, light);
            float size = e.ball.get(pt);
            if (size < 0.05F || e.deathTime > 0) return;
            float turn = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot), side = size * 0.72F;
            s.pushPose();
            s.mulPose(Axis.YP.rotationDegrees(-turn));
            s.translate(0, size * 0.5F, -0.3F - size * 0.5F);
            s.mulPose(Axis.XP.rotation(-e.gait(pt) / (size * 0.5F)));
            var blocks = Minecraft.getInstance().getBlockRenderer();
            for (int i = 0; i < 3; i++) {
                s.pushPose();
                if (i == 1) s.mulPose(Axis.XP.rotation(Mth.PI / 4));
                if (i == 2) s.mulPose(Axis.ZP.rotation(Mth.PI / 4));
                s.scale(side, side, side);
                s.translate(-0.5, -0.5, -0.5);
                blocks.renderSingleBlock(net.minecraft.world.level.block.Blocks.PACKED_ICE.defaultBlockState(), s, out, light, OverlayTexture.NO_OVERLAY);
                s.popPose();
            }
            s.popPose();
        }
    }

    /** Leva na boca o que roubou. */
    private static final class Fox extends CreatureRenderer<DustFox> {
        Fox(EntityRendererProvider.Context c) {
            super(c, new DustFoxModel(c.bakeLayer(layer("dust_fox"))), 0.4F, "dust_fox", (m, p) -> 0.7F);
            var items = c.getItemInHandRenderer();
            addLayer(new net.minecraft.client.renderer.entity.layers.RenderLayer<>(this) {
                @Override public void render(PoseStack s, MultiBufferSource out, int light, DustFox e, float a, float b, float pt, float age, float yaw, float pitch) {
                    if (e.getMainHandItem().isEmpty()) return;
                    s.pushPose();
                    getParentModel().bone("body").translateAndRotate(s);
                    getParentModel().bone("head").translateAndRotate(s);
                    s.translate(0, 0.12F, -0.36F);
                    s.mulPose(Axis.XP.rotationDegrees(90));
                    items.renderItem(e, e.getMainHandItem(), net.minecraft.world.item.ItemDisplayContext.GROUND, false, s, out, light);
                    s.popPose();
                }
            });
        }
    }

    /** De pe na parede enquanto escala; filhote tem metade do tamanho. */
    private static final class Goat extends CreatureRenderer<CliffGoat> {
        Goat(EntityRendererProvider.Context c) { super(c, new CliffGoatModel(c.bakeLayer(layer("cliff_goat"))), 0.6F, "cliff_goat", (m, p) -> 0.6F); }
        @Override protected void setupRotations(CliffGoat e, PoseStack s, float bob, float yaw, float pt, float scale) {
            super.setupRotations(e, s, bob, yaw, pt, scale);
            float up = e.wall.get(pt), h = e.getBbHeight() * 0.45F;
            s.translate(0, h, 0);
            s.mulPose(Axis.XP.rotation(up * 1.25F));
            s.translate(0, -h, 0);
        }
        @Override protected void scale(CliffGoat e, PoseStack s, float pt) { if (e.isBaby()) s.scale(0.55F, 0.55F, 0.55F); }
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
