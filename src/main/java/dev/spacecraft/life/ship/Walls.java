package dev.spacecraft.life.ship;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spacecraft.SpaceCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * O que cada bloco vale como parede de nave. A lista fica em data/spacecraft/data_maps/block/hull.json,
 * e um modpack pode mudar por la; bloco fora da lista ganha valor pelo que ele e.
 *
 * @param insulation quanto segura o calor: 0,2 metal nu ou vidro; 0,8 pedra; 3 la
 * @param strength   quanto aguenta batida e tiro: 1 e pedra
 */
public record Walls(float insulation, float strength) {
    private static final Codec<Walls> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.floatRange(0.01F, 100).fieldOf("insulation").forGetter(Walls::insulation),
            Codec.floatRange(0, 100).fieldOf("strength").forGetter(Walls::strength)).apply(i, Walls::new));
    public static final DataMapType<net.minecraft.world.level.block.Block, Walls> MAP =
            DataMapType.builder(SpaceCraft.id("hull"), Registries.BLOCK, CODEC).synced(CODEC, false).build();

    public static void register(RegisterDataMapTypesEvent e) { e.register(MAP); }

    public static Walls of(BlockState s) {
        Walls w = listed(s);
        return w != null ? w : guess(s);
    }

    /** So o que esta na lista; null se nao estiver. */
    public static Walls listed(BlockState s) { return s.getBlockHolder().getData(MAP); }

    private static Walls guess(BlockState s) {
        SoundType t = s.getSoundType();
        float warm = t == SoundType.WOOL ? 3 : t == SoundType.SNOW ? 1.6F : t == SoundType.WOOD || t == SoundType.CHERRY_WOOD || t == SoundType.BAMBOO_WOOD || t == SoundType.NETHER_WOOD ? 1.2F
                : t == SoundType.METAL || t == SoundType.COPPER || t == SoundType.NETHERITE_BLOCK || t == SoundType.GLASS || !s.canOcclude() ? 0.2F : 0.8F;
        return new Walls(warm, (float) Math.clamp(Math.sqrt(s.getBlock().getExplosionResistance() / 6), 0.1, 6));
    }
}
