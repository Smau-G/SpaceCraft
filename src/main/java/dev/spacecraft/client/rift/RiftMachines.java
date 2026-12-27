package dev.spacecraft.client.rift;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.WorldDef;
import dev.spacecraft.rift.machine.Machines;
import java.io.IOException;
import java.util.Map;
import net.createmod.catnip.ghostblock.GhostBlocks;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Liga o desenho das maquinas da incursao ao jogo. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class RiftMachines {
    private static ShaderInstance energy;
    private static final Map<String, Integer> TONES = new java.util.concurrent.ConcurrentHashMap<>();

    /** Energia: cor ja multiplicada pela transparencia, sem gravar profundidade. */
    static final RenderType ENERGY = Shards.energy();

    private RiftMachines() {}

    private static final class Shards extends RenderStateShard {
        private Shards() { super("", () -> {}, () -> {}); }
        static RenderType energy() {
            var mix = new TransparencyStateShard("spacecraft_premultiplied", () -> {
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                com.mojang.blaze3d.systems.RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            }, () -> { com.mojang.blaze3d.systems.RenderSystem.disableBlend(); com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc(); });
            return RenderType.create("spacecraft_rift_energy", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
                    RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(() -> energy)).setTransparencyState(mix).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        }
    }

    @SubscribeEvent static void shaders(RegisterShadersEvent e) throws IOException {
        e.registerShader(new ShaderInstance(e.getResourceProvider(), SpaceCraft.id("nucleo"), DefaultVertexFormat.POSITION_TEX_COLOR), s -> energy = s);
    }

    @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(Machines.CORE_ENTITY.get(), CoreRenderer::new);
        e.registerBlockEntityRenderer(Machines.SOCKET_ENTITY.get(), SocketRenderer::new);
        e.registerBlockEntityRenderer(Machines.DRIVE_ENTITY.get(), HalfShaftRenderer<KineticBlockEntity>::new);
        e.registerBlockEntityRenderer(Machines.SIPHON_ENTITY.get(), HalfShaftRenderer::new);
    }

    @SubscribeEvent static void colors(RegisterColorHandlersEvent.Item e) {
        e.register((s, layer) -> layer == 0 ? 0xFF000000 | color(s.get(Machines.WORLD.get())) : -1, Machines.HEART.get());
    }

    /** O tom medio do chao do mundo, para reconhecer o coracao de longe. */
    static int color(String world) {
        return world == null ? 0x9A8F88 : TONES.computeIfAbsent(world, w -> {
            WorldDef d = "earth".equals(w) ? null : WorldDef.get(w);
            return d == null ? 0x5F9A6A : d.palette[d.palette.length * 2 / 3];
        });
    }

    /** O mesmo bloco fantasma que o proprio Create usa para mostrar onde encaixar. */
    public static void ghosts(Map<BlockPos, BlockState> blocks) {
        blocks.forEach((p, s) -> GhostBlocks.getInstance().showGhostState(p, s, 2).at(p).breathingAlpha());
    }
}
