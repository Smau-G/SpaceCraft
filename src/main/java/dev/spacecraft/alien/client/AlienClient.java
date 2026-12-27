package dev.spacecraft.alien.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.alien.Kind;
import dev.spacecraft.alien.ModAliens;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class AlienClient {
    static ModelLayerLocation layer(String id) { return new ModelLayerLocation(SpaceCraft.id(id), "main"); }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (String id : ModAliens.KINDS.keySet()) e.registerLayerDefinition(layer(id), () -> Shapes.load(id));
        for (String id : new String[] {"tarv_pod", "drenn_harpoon", "sarn_arrow"}) e.registerLayerDefinition(layer(id), () -> Shapes.load(id));
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (Kind k : ModAliens.KINDS.values()) e.registerEntityRenderer(ModAliens.type(k.id()), c -> new AlienRenderer(c, model(k, c.bakeLayer(layer(k.id()))), k.width() * 0.55F, k.id()));
        e.registerEntityRenderer(ModAliens.TARV_POD.get(), PodRenderer::new);
        e.registerEntityRenderer(ModAliens.TONE_BOLT.get(), ToneRenderer::new);
        e.registerEntityRenderer(ModAliens.MOTHERSHIP.get(), MothershipRenderer::new);
    }

    private static AlienModel model(Kind k, ModelPart root) {
        return switch (k.people()) {
            case "tarv" -> new TarvModel(root, k.id());
            case "numi" -> new NumiModel(root, k.id());
            case "tchip" -> new TchipModel(root);
            case "pauru" -> new PauruModel(root);
            case "okrun" -> new OkrunModel(root, k.id());
            case "drenn" -> k.id().equals("drenn_hurr") ? new HurrModel(root) : new DrennModel(root);
            case "ixel" -> new IxelModel(root);
            case "bolm" -> new BolmModel(root);
            case "sarn" -> new SarnModel(root, k.id());
            default -> throw new IllegalArgumentException(k.id());
        };
    }

    /** Botao Configurar na lista de mods, com a tela padrao do NeoForge. */
    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        ModList.get().getModContainerById(SpaceCraft.ID).filter(c -> c.getCustomExtension(IConfigScreenFactory.class).isEmpty())
                .ifPresent(c -> c.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new));
    }
}
