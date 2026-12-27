package dev.spacecraft.world;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Generated;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlimeBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Os poucos blocos de que sao feitos todos os mundos gerados. O desenho e cinza e a cor vem do planeta onde o bloco esta. */
public final class GenBlocks {
    public static final Map<String, DeferredBlock<? extends Block>> ALL = new LinkedHashMap<>();
    /** Minerio -> cor da rocha embaixo dele. */
    public static final Map<String, DeferredBlock<? extends Block>> ORES = new LinkedHashMap<>();
    public static final Map<String, Sea> SEAS = new LinkedHashMap<>();

    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, SpaceCraft.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, SpaceCraft.ID);

    public record Sea(String id, String texture, DeferredHolder<FluidType, FluidType> type, DeferredHolder<Fluid, BaseFlowingFluid.Source> still, DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing,
                      DeferredBlock<LiquidBlock> block, int color) {}

    static void init(IEventBus bus) {
        for (Generated.Tint t : Generated.TINTS.values()) if (!t.shape().equals("fluid") && !t.shape().equals("overlay")) ALL.put(t.id(), add(t.id(), () -> make(t)));
        for (var o : Generated.catalog().ores) {
            ORES.put(o.id(), add(o.id(), () -> new DropExperienceBlock(UniformInt.of(0, 3), BlockBehaviour.Properties.of().strength(2.6F, 3).requiresCorrectToolForDrops().sound(SoundType.STONE))));
            ModBlocks.material(o.drops(), Rarity.COMMON);
        }
        for (var f : Generated.seas()) sea("gen_sea_" + f.id(), f.id(), f.texture(), f.swim(), -1);
        sea("ceres_brine", "", "gen_fluid_still", true, 0xFFB8C4B0);
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    private static <T extends Block> DeferredBlock<T> add(String id, Supplier<T> f) {
        DeferredBlock<T> b = ModBlocks.BLOCKS.register(id, f);
        ModBlocks.ITEMS.registerSimpleBlockItem(b);
        return b;
    }

    private static Block make(Generated.Tint t) {
        var p = BlockBehaviour.Properties.of();
        if (t.light() > 0) p.lightLevel(s -> t.light());
        switch (t.kind()) {
            case "soft" -> p.strength(0.6F).sound(t.id().equals("gen_snow") ? SoundType.SNOW : t.id().contains("sand") ? SoundType.SAND : t.id().contains("moss") ? SoundType.MOSS : t.id().equals("gen_mud") ? SoundType.MUD : SoundType.GRAVEL);
            case "glass" -> p.strength(0.6F).sound(SoundType.AMETHYST);
            case "ice" -> p.strength(0.8F).friction(0.97F).sound(SoundType.GLASS);
            case "metal" -> p.strength(3, 6).requiresCorrectToolForDrops().sound(SoundType.COPPER);
            case "wood" -> p.strength(1.6F, 3).sound(SoundType.NETHER_WOOD);
            case "plant" -> p.strength(0.7F).sound(SoundType.WART_BLOCK);
            case "slime" -> p.strength(0.2F).sound(SoundType.SLIME_BLOCK);
            default -> p.strength(t.id().equals("gen_deep_rock") ? 2.6F : 1.5F, 6).requiresCorrectToolForDrops().sound(t.id().equals("gen_basalt") ? SoundType.BASALT : t.id().startsWith("gen_bone") ? SoundType.BONE_BLOCK : SoundType.STONE);
        }
        return switch (t.shape()) {
            case "cross", "cross_tall" -> new Plant(p.strength(t.kind().equals("glass") ? 0.3F : 0).noCollission().noOcclusion().sound(t.kind().equals("glass") ? SoundType.AMETHYST_CLUSTER : SoundType.GRASS).pushReaction(PushReaction.DESTROY)
                    .offsetType(t.shape().equals("cross") ? BlockBehaviour.OffsetType.XZ : BlockBehaviour.OffsetType.NONE));
            case "translucent" -> t.kind().equals("slime") ? new SlimeBlock(p.noOcclusion().friction(0.8F)) : new TransparentBlock(p.noOcclusion().isValidSpawn((s, l, q, e) -> false).isRedstoneConductor((s, l, q) -> false).isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false));
            case "cutout" -> new Block(p.noOcclusion().isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false));
            default -> new Block(p);
        };
    }

    /** Planta de um bloco: vive em qualquer chao firme, porque o solo muda de mundo para mundo. */
    static final class Plant extends BushBlock {
        private static final com.mojang.serialization.MapCodec<Plant> CODEC = simpleCodec(Plant::new);
        private static final VoxelShape SHAPE = box(2, 0, 2, 14, 13, 14);
        Plant(Properties p) { super(p); }
        @Override protected com.mojang.serialization.MapCodec<? extends BushBlock> codec() { return CODEC; }
        @Override protected boolean mayPlaceOn(BlockState s, BlockGetter l, BlockPos p) { return s.isFaceSturdy(l, p, net.minecraft.core.Direction.UP) || s.is(this); }
        @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { return mayPlaceOn(l.getBlockState(p.below()), l, p.below()); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { var o = s.getOffset(l, p); return SHAPE.move(o.x, o.y, o.z); }
    }

    /** color: cor fixa, ou -1 para a do planeta em volta. */
    private static void sea(String name, String id, String texture, boolean swim, int color) {
        boolean hot = id.equals("molten_rock"), thick = texture.equals("gen_fluid_thick") || hot;
        var type = TYPES.register(name, () -> new FluidType(FluidType.Properties.create().canSwim(swim).canDrown(true).fallDistanceModifier(thick ? 0.5F : 0).motionScale(thick ? 0.005 : 0.014)
                .density(thick ? 3000 : 1100).viscosity(thick ? 5000 : 1000).temperature(hot ? 1400 : 290).lightLevel(hot ? 15 : id.equals("glow_water") ? 9 : 0)));
        var holder = new Object() { BaseFlowingFluid.Properties props; Sea sea; };
        DeferredHolder<Fluid, BaseFlowingFluid.Source> still = FLUIDS.register(name, () -> new BaseFlowingFluid.Source(holder.props));
        DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flow = FLUIDS.register(name + "_flowing", () -> new BaseFlowingFluid.Flowing(holder.props));
        DeferredBlock<LiquidBlock> block = ModBlocks.BLOCKS.register(name, () -> new Pool((FlowingFluid) still.get(), BlockBehaviour.Properties.of().replaceable().noCollission().strength(100).pushReaction(PushReaction.DESTROY)
                .noLootTable().liquid().sound(SoundType.EMPTY).lightLevel(s -> hot ? 15 : id.equals("glow_water") ? 9 : 0), hot));
        holder.props = new BaseFlowingFluid.Properties(type, still, flow).block(block).slopeFindDistance(thick ? 2 : 4).levelDecreasePerBlock(thick ? 2 : 1).tickRate(thick ? 25 : 5).explosionResistance(100);
        SEAS.put(name, new Sea(name, texture, type, still, flow, block, color));
    }

    /** O mar de Tita: o mesmo metano liquido das maquinas de combustivel, entao da para bombear. */
    public static final DeferredBlock<LiquidBlock> METHANE_SEA = ModBlocks.BLOCKS.register("liquid_methane", () -> new LiquidBlock((FlowingFluid) dev.spacecraft.fuel.FuelContent.fluid("liquid_methane"),
            BlockBehaviour.Properties.of().replaceable().noCollission().strength(100).pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY)));

    private static final class Pool extends LiquidBlock {
        private final boolean hot;
        Pool(FlowingFluid f, Properties p, boolean hot) { super(f, p); this.hot = hot; }
        @Override protected void entityInside(BlockState s, Level l, BlockPos p, Entity e) { if (hot) e.lavaHurt(); else super.entityInside(s, l, p, e); }
    }

    private GenBlocks() {}
}
