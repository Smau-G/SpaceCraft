package dev.spacecraft.world;

import com.mojang.serialization.MapCodec;
import dev.spacecraft.SpaceCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocos, itens e geracao do cosmos. */
public final class ModWorld {
    public static final ResourceKey<Level> COSMOS = ResourceKey.create(Registries.DIMENSION, SpaceCraft.id("cosmos"));
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, SpaceCraft.ID);

    public static void init(IEventBus bus) {
        GENERATORS.register("cosmos", () -> CosmosGenerator.CODEC);
        GENERATORS.register(bus);
    }
}
