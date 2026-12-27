package dev.spacecraft.fuel.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.fuel.FuelContent;
import dev.spacecraft.fuel.FuelMachine;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class FuelClient {
    @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (FuelMachine m : FuelMachine.values()) e.registerBlockEntityRenderer(FuelContent.ENTITIES_BY_MACHINE.get(m).get(), FuelRenderer::new);
    }

    /** Os modelos parciais do Create precisam existir antes de o jogo carregar os modelos. */
    @SubscribeEvent static void models(FMLConstructModEvent e) { FuelRenderer.load(); }

    @SubscribeEvent static void tutorials(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> net.createmod.ponder.foundation.PonderIndex.addPlugin(new dev.spacecraft.fuel.ponder.FuelPonder()));
    }

    @SubscribeEvent static void fluids(RegisterClientExtensionsEvent e) {
        FuelContent.TYPES.forEach((n, t) -> e.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return SpaceCraft.id("block/fluid/" + n + "_still"); }
            @Override public ResourceLocation getFlowingTexture() { return SpaceCraft.id("block/fluid/" + n + "_flow"); }
        }, t.get()));
    }

    /** Contorno vermelho do espaco que a maquina precisa, como o Create faz. */
    public static void blocked(AABB box) { Outliner.getInstance().showAABB("spacecraft_fuel", box, 40).colored(0xFF5D6C).lineWidth(1 / 16f); }
}
