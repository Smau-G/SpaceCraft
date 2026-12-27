package dev.spacecraft.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Generated;
import dev.spacecraft.core.Universe;
import dev.spacecraft.world.GenBlocks;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Pinta os blocos dos mundos sorteados com a paleta do planeta onde eles estao. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class GenColors {
    /** Fora de um mundo sorteado (na mao, na Terra, numa nave) valem estas. */
    private static final Map<String, Integer> PLAIN = Map.of("ground", 0xC8B8A0, "under", 0xA89A8C, "rock", 0x8C8890, "plant", 0x6FC08A, "accent", 0xE8A0D0, "glow", 0xFFE08A, "fluid", 0x5AA8E0);
    /** Cores ja lidas do planeta, por papel. */
    private static final Map<Body, Map<String, Integer>> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    static int color(BlockPos p, String role) {
        Body b = p == null ? null : Universe.surfaceAt(p.getX(), p.getZ());
        if (b != null && b.planet == null && b.def != null && role.equals("under")) return 0xFF000000 | rock(b);
        if (b == null || b.planet == null) return 0xFF000000 | PLAIN.getOrDefault(role, 0xFFFFFF);
        return CACHE.computeIfAbsent(b, q -> {
            Map<String, Integer> m = new HashMap<>();
            for (String r : PLAIN.keySet()) { int c = Generated.color(q, r); m.put(r, 0xFF000000 | (c < 0 ? PLAIN.get(r) : c)); }
            return Map.copyOf(m);
        }).getOrDefault(role, -1);
    }

    /** Nos mundos escritos a mao o minerio comum tem a cor da rocha da ficha. */
    private static final Map<Body, Integer> ROCK = new java.util.concurrent.ConcurrentHashMap<>();
    private static int rock(Body b) {
        return ROCK.computeIfAbsent(b, q -> {
            for (var e : q.def.json.getAsJsonArray("blocks")) if (e.getAsJsonObject().get("kind").getAsString().equals("rock"))
                return dev.spacecraft.core.WorldDef.hex(e.getAsJsonObject().getAsJsonArray("colors").get(1).getAsString());
            return PLAIN.get("under");
        });
    }

    @SubscribeEvent static void blocks(RegisterColorHandlersEvent.Block e) {
        GenBlocks.ALL.forEach((id, b) -> {
            String[] roles = Generated.TINTS.get(id).roles();
            e.register((s, l, p, i) -> i < 0 || i >= roles.length ? -1 : color(p, roles[i]), b.get());
        });
        e.register((s, l, p, i) -> i == 0 ? color(p, "under") : -1, GenBlocks.ORES.values().stream().map(b -> (Block) b.get()).toArray(Block[]::new));
    }

    @SubscribeEvent static void items(RegisterColorHandlersEvent.Item e) {
        GenBlocks.ALL.forEach((id, b) -> {
            String[] roles = Generated.TINTS.get(id).roles();
            e.register((s, i) -> i < 0 || i >= roles.length ? -1 : color(null, roles[i]), b.get());
        });
        GenBlocks.ORES.values().forEach(b -> e.register((s, i) -> i == 0 ? color(null, "under") : -1, b.get()));
    }

    @SubscribeEvent static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> GenBlocks.SEAS.values().forEach(s -> {
            RenderType r = s.texture().equals("gen_fluid_still") ? RenderType.translucent() : RenderType.solid();
            ItemBlockRenderTypes.setRenderLayer(s.still().get(), r);
            ItemBlockRenderTypes.setRenderLayer(s.flowing().get(), r);
        }));
    }

    @SubscribeEvent static void fluids(RegisterClientExtensionsEvent e) {
        GenBlocks.SEAS.values().forEach(s -> {
            ResourceLocation still = SpaceCraft.id("block/" + s.texture()), flow = s.texture().equals("gen_fluid_still") ? SpaceCraft.id("block/gen_fluid_flow") : still;
            e.registerFluidType(new IClientFluidTypeExtensions() {
                @Override public ResourceLocation getStillTexture() { return still; }
                @Override public ResourceLocation getFlowingTexture() { return flow; }
                @Override public int getTintColor() { return s.color() != -1 ? s.color() : color(null, "fluid"); }
                @Override public int getTintColor(FluidState f, BlockAndTintGetter l, BlockPos p) { return s.color() != -1 ? s.color() : color(p, "fluid"); }
            }, s.type().get());
        });
    }

    private GenColors() {}
}
