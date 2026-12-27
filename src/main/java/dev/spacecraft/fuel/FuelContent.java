package dev.spacecraft.fuel;

import com.simibubi.create.api.stress.BlockStressValues;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.ship.Fuel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Combustiveis: fluidos, maquinas e receitas. Tudo gira com o Create e anda pelos canos dele. */
public final class FuelContent {
    private static final String ID = SpaceCraft.ID;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ID);
    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_TYPE, ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final Map<String, Supplier<FluidType>> TYPES = new java.util.LinkedHashMap<>();
    private static final List<DeferredHolder<Item, FuelBucket>> BUCKETS = new ArrayList<>();
    static {
        for (String n : new String[]{"crude_oil", "heavy_oil", "diesel", "naphtha", "kerosene", "rp1", "ethanol", "methane", "carbon_dioxide", "ammonia", "hydrazine", "nitrogen_tetroxide",
                "liquid_oxygen", "liquid_hydrogen", "liquid_methane", "liquid_nitrogen", "ethanol_fuel", "hypergolic_fuel", "methalox", "hydrolox", "helium3_fuel"}) {
            boolean gas = n.equals("methane") || n.equals("carbon_dioxide"), cold = n.startsWith("liquid_") || n.endsWith("lox");
            Supplier<FluidType> type = FLUID_TYPES.register(n, () -> new FluidType(FluidType.Properties.create().density(gas ? -100 : n.equals("liquid_hydrogen") ? 71 : 850)
                    .viscosity(n.endsWith("oil") ? 4000 : 1000).temperature(cold ? 100 : 300)));
            TYPES.put(n, type);
            BaseFlowingFluid.Properties[] p = new BaseFlowingFluid.Properties[1];
            DeferredHolder<Fluid, Fluid> still = FLUIDS.register(n, () -> new BaseFlowingFluid.Source(p[0]));
            DeferredHolder<Fluid, Fluid> flow = FLUIDS.register("flowing_" + n, () -> new BaseFlowingFluid.Flowing(p[0]));
            var bucket = ITEMS.register(n + "_bucket", () -> new FuelBucket(still.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
            BUCKETS.add(bucket);
            p[0] = new BaseFlowingFluid.Properties(type, still, flow).bucket(bucket);
            if (n.equals("liquid_methane")) p[0].block(dev.spacecraft.world.GenBlocks.METHANE_SEA);
        }
    }

    /** Balde para carregar combustivel de um tanque a outro. Nao derrama no chao. */
    public static final class FuelBucket extends BucketItem {
        public FuelBucket(Fluid f, Properties p) { super(f, p); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, net.minecraft.world.InteractionHand h) { return InteractionResultHolder.pass(p.getItemInHand(h)); }
    }

    public static final Map<FuelMachine, DeferredBlock<FuelBlock>> MACHINES = new EnumMap<>(FuelMachine.class);
    public static final Map<FuelMachine, Supplier<BlockEntityType<FuelMachineEntity>>> ENTITIES_BY_MACHINE = new EnumMap<>(FuelMachine.class);
    public static final Supplier<BlockEntityType<PortEntity>> PORT = ENTITIES.register("fuel_port",
            () -> BlockEntityType.Builder.of(PortEntity::new, MACHINES.values().stream().map(DeferredBlock::get).toArray(FuelBlock[]::new)).build(null));
    static {
        for (FuelMachine m : FuelMachine.values()) {
            DeferredBlock<FuelBlock> b = BLOCKS.registerBlock(m.id, p -> FuelBlock.create(m, p), BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f, 6)
                    .requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).noOcclusion().pushReaction(PushReaction.BLOCK).isValidSpawn((s, g, q, t) -> false)
                    .isRedstoneConductor((s, g, q) -> false).isSuffocating((s, g, q) -> false).isViewBlocking((s, g, q) -> false));
            ITEMS.register(m.id, () -> new FuelBlockItem(b.get(), new Item.Properties()));
            MACHINES.put(m, b);
            @SuppressWarnings("unchecked") Supplier<BlockEntityType<FuelMachineEntity>>[] self = new Supplier[1];
            self[0] = ENTITIES.register(m.id, () -> BlockEntityType.Builder.of((p, s) -> new FuelMachineEntity(self[0].get(), p, s), b.get()).build(null));
            ENTITIES_BY_MACHINE.put(m, self[0]);
        }
        ITEMS.registerItem("seismograph", p -> new SeismographItem(p.stacksTo(1)));
        ITEMS.registerSimpleItem("solid_propellant");
        ITEMS.registerItem("solid_booster", p -> new Item(p.stacksTo(4).rarity(Rarity.UNCOMMON)));
        ITEMS.registerItem("nuclear_engine", p -> new Item(p.stacksTo(1).rarity(Rarity.RARE)));
        TABS.register("fuel", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.spacecraft.fuel")).icon(() -> new ItemStack(MACHINES.get(FuelMachine.PUMPJACK).get()))
                .displayItems((p, out) -> ITEMS.getEntries().stream().sorted(java.util.Comparator.comparing(i -> i.get() instanceof FuelBucket)).forEach(i -> out.accept(i.get()))).build());
    }

    public static final Supplier<RecipeType<FuelRecipe>> RECIPE = RECIPES.register("fuel_process", () -> RecipeType.simple(SpaceCraft.id("fuel_process")));
    public static final Supplier<RecipeSerializer<FuelRecipe>> SERIALIZER = SERIALIZERS.register("fuel_process", FuelRecipe.Serializer::new);

    public static Fluid fluid(String id) { return BuiltInRegistries.FLUID.get(SpaceCraft.id(id)); }

    public static void init(IEventBus bus) {
        for (DeferredRegister<?> r : new DeferredRegister<?>[]{FLUID_TYPES, FLUIDS, BLOCKS, ITEMS, ENTITIES, RECIPES, SERIALIZERS, TABS}) r.register(bus);
        bus.addListener(FuelContent::capabilities);
        bus.addListener(FuelContent::setup);
        // quanto cada um rende na subida e na viagem, com o querosene valendo 1
        Fuel.YIELD.put("ethanol_fuel", new Fuel.Yield(0.65, 0.6, "rocket_fuel"));
        Fuel.YIELD.put("hypergolic_fuel", new Fuel.Yield(0.9, 0.9, "rocket_fuel"));
        Fuel.YIELD.put("methalox", new Fuel.Yield(1.15, 1.25, "rocket_fuel"));
        Fuel.YIELD.put("hydrolox", new Fuel.Yield(1.1, 1.7, "rocket_fuel"));
        Fuel.YIELD.put("helium3_fuel", new Fuel.Yield(1.2, 1.6, "deuterium_fuel"));
    }

    private static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> MACHINES.forEach((m, b) -> { if (m.impact > 0) BlockStressValues.IMPACTS.register(b.get(), () -> m.impact); }));
    }

    private static void capabilities(RegisterCapabilitiesEvent e) {
        MACHINES.forEach((m, b) -> {
            e.registerBlock(Capabilities.FluidHandler.BLOCK, (l, p, s, be, side) -> {
                FuelMachineEntity x = b.get().entity(l, p, s);
                return x == null ? null : x.port(s.getValue(b.get().part), side);
            }, b.get());
            if (m.slots > 0) e.registerBlock(Capabilities.ItemHandler.BLOCK, (l, p, s, be, side) -> {
                FuelMachineEntity x = b.get().entity(l, p, s);
                return x == null ? null : x.hopper;
            }, b.get());
        });
        for (var b : BUCKETS) e.registerItem(Capabilities.FluidHandler.ITEM, (st, c) -> new FluidBucketWrapper(st), b.get());
    }
}
