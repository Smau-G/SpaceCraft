package dev.spacecraft.life;

import dev.spacecraft.SpaceCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class LifeTags {
    /** Seguram o ar mesmo sem ser cubo inteiro (escotilha). */
    public static final TagKey<Block> AIRTIGHT = block("airtight");
    /** Cubos inteiros por onde o ar passa (folhas, la, esponja). */
    public static final TagKey<Block> LEAKY = block("leaky");
    public static final TagKey<Block> RADIATION_SHIELD = block("radiation_shield");
    /** Chamas: nao ficam acesas sem ar. */
    public static final TagKey<Block> NEEDS_AIR = block("needs_air");
    public static final TagKey<Item> EDIBLE_IN_HELMET = item("edible_in_helmet");
    /** Como peca no Hangar, passam nome, carga e modulos para o resultado: naves e peitos de traje. */
    public static final TagKey<Item> KEEPS_DATA = item("keeps_data");
    /** Vivem sem ar, sem calor e sem pressao. */
    public static final TagKey<EntityType<?>> VACUUM_NATIVE = TagKey.create(Registries.ENTITY_TYPE, SpaceCraft.id("vacuum_native"));

    private static TagKey<Block> block(String n) { return TagKey.create(Registries.BLOCK, SpaceCraft.id(n)); }
    private static TagKey<Item> item(String n) { return TagKey.create(Registries.ITEM, SpaceCraft.id(n)); }
}
