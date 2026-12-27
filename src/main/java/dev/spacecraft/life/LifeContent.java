package dev.spacecraft.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.env.Vitals;
import dev.spacecraft.life.item.CandleItem;
import dev.spacecraft.life.item.CanisterItem;
import dev.spacecraft.life.item.LeakDetectorItem;
import dev.spacecraft.life.item.PillsItem;
import dev.spacecraft.life.item.SealPatchItem;
import dev.spacecraft.life.item.WelderItem;
import dev.spacecraft.life.machine.*;
import dev.spacecraft.life.recipe.AssemblyRecipe;
import dev.spacecraft.life.recipe.MachineRecipe;
import dev.spacecraft.life.suit.SuitItem;
import dev.spacecraft.life.suit.SuitTier;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import dev.spacecraft.life.probe.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Tudo que esta parte do mod registra. Os ids estao no CATALOGO.md da entrega. */
public final class LifeContent {
    private static final String ID = SpaceCraft.ID;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_TYPE, ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    // ------------------------------------------------ dados

    public static final Supplier<DataComponentType<Integer>> OXYGEN = number("oxygen"), ENERGY = number("energy");
    /** Mundo descrito em um relatorio. */
    public static final Supplier<DataComponentType<String>> REPORT = COMPONENTS.registerComponentType("report", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    public static final Supplier<DataComponentType<List<String>>> MODULES = COMPONENTS.registerComponentType("modules",
            b -> b.persistent(Codec.STRING.listOf()).networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));
    public static final Supplier<AttachmentType<Vitals>> VITALS = ATTACHMENTS.register("vitals",
            () -> AttachmentType.builder(Vitals::new).serialize(Vitals.CODEC).build());
    public static final Supplier<AttachmentType<Map<String, BlockPos>>> PODS = ATTACHMENTS.register("pods",
            () -> AttachmentType.<Map<String, BlockPos>>builder(() -> new java.util.HashMap<>()).serialize(dev.spacecraft.life.env.Rescue.CODEC).copyOnDeath().build());
    public static final Supplier<AttachmentType<Long>> SHELTER = ATTACHMENTS.register("shelter", () -> AttachmentType.builder(() -> 0L).build());

    private static Supplier<DataComponentType<Integer>> number(String n) {
        return COMPONENTS.registerComponentType(n, b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    }

    // ------------------------------------------------ fluidos

    /** Cor de cada fluido, 0xAARRGGBB. */
    public static final Map<String, Integer> FLUID_COLORS = new LinkedHashMap<>();
    public static final Map<String, Supplier<FluidType>> FLUID_TYPE = new LinkedHashMap<>();
    public static final Supplier<Fluid> OXYGEN_FLUID = fluid("oxygen", 0xFF8FD8F0), HYDROGEN = fluid("hydrogen", 0xFFE8C8D8),
            ROCKET_FUEL = fluid("rocket_fuel", 0xFFE89030), DEUTERIUM_FUEL = fluid("deuterium_fuel", 0xFF58E0C0),
            ANTIMATTER_FUEL = fluid("antimatter_fuel", 0xFFC060F0);

    private static Supplier<Fluid> fluid(String n, int color) {
        FLUID_COLORS.put(n, color);
        Supplier<FluidType> type = FLUID_TYPES.register(n, () -> new FluidType(FluidType.Properties.create().density(n.equals("oxygen") || n.equals("hydrogen") ? -100 : 800)));
        FLUID_TYPE.put(n, type);
        BaseFlowingFluid.Properties[] p = new BaseFlowingFluid.Properties[1];
        DeferredHolder<Fluid, Fluid> still = FLUIDS.register(n, () -> new BaseFlowingFluid.Source(p[0]));
        DeferredHolder<Fluid, Fluid> flow = FLUIDS.register("flowing_" + n, () -> new BaseFlowingFluid.Flowing(p[0]));
        p[0] = new BaseFlowingFluid.Properties(type, still, flow);
        return still;
    }

    // ------------------------------------------------ blocos

    public static final Map<MachineKind, DeferredBlock<MachineBlock>> MACHINES = new EnumMap<>(MachineKind.class);
    public static final Map<MachineKind, Supplier<BlockEntityType<MachineEntity>>> MACHINE_ENTITIES = new EnumMap<>(MachineKind.class);

    private static BlockBehaviour.Properties metal(float hard) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(hard, 6).requiresCorrectToolForDrops().sound(SoundType.METAL);
    }

    /** Material das maquinas do Create: pedra, cor de podzol no mapa, sem tapar os vizinhos (o furo do eixo precisa de luz). */
    private static BlockBehaviour.Properties create() {
        return BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.STONE).mapColor(MapColor.PODZOL).noOcclusion();
    }

    /** Estas nao sao cubo cheio. */
    private static BlockBehaviour.Properties open(MachineKind k, BlockBehaviour.Properties p) {
        return k == MachineKind.CRUSHER || k == MachineKind.PRESS ? p : p.noOcclusion();
    }

    static {
        for (MachineKind k : MachineKind.values()) {
            DeferredBlock<MachineBlock> b = BLOCKS.registerBlock(k.id, p -> new MachineBlock(k, p),
                    (k.shaft ? create() : open(k, metal(3.5f))).lightLevel(s -> s.getValue(MachineBlock.LIT) && k != MachineKind.SOLAR ? 7 : 0));
            ITEMS.registerSimpleBlockItem(b);
            MACHINES.put(k, b);
            MACHINE_ENTITIES.put(k, ENTITIES.register(k.id, () -> BlockEntityType.Builder.<MachineEntity>of((p, s) -> create(k, p, s), b.get()).build(null)));
        }
    }

    public static MachineEntity create(MachineKind k, BlockPos p, BlockState s) {
        return switch (k) {
            case DISTRIBUTOR -> new DistributorEntity(k, p, s);
            case THERMAL -> new ThermalEntity(k, p, s);
            case STATION -> new StationEntity(k, p, s);
            case ASSEMBLER -> new AssemblerEntity(k, p, s);
            case ROUTE -> new RouteEntity(k, p, s);
            default -> k.processor() ? new ProcessorEntity(k, p, s) : new PowerEntity(k, p, s);
        };
    }

    public static final DeferredBlock<CableBlock> CABLE = block("power_cable", p -> new CableBlock(true, p), metal(0.8f).noOcclusion());
    public static final DeferredBlock<CableBlock> PIPE = block("gas_pipe", p -> new CableBlock(false, p), metal(0.8f).noOcclusion());
    public static final DeferredBlock<Block> HULL = block("hull_plating", Block::new, metal(4));
    public static final DeferredBlock<TransparentBlock> WINDOW = block("hull_window", TransparentBlock::new,
            metal(3).sound(SoundType.GLASS).noOcclusion().isValidSpawn((s, g, p, t) -> false).isSuffocating((s, g, p) -> false)
                    .isViewBlocking((s, g, p) -> false).isRedstoneConductor((s, g, p) -> false));
    public static final DeferredBlock<Block> LAMP = block("led_lamp", Block::new, metal(1.5f).lightLevel(s -> 15));
    static {
        for (String n : new String[]{"bauxite_ore", "deepslate_bauxite_ore"})
            block(n, Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(n.startsWith("deep") ? 4.5f : 3, 3).requiresCorrectToolForDrops()
                    .sound(n.startsWith("deep") ? SoundType.DEEPSLATE : SoundType.STONE));
    }
    public static final DeferredBlock<AirlockDoorBlock> AIRLOCK = BLOCKS.registerBlock("airlock_door", AirlockDoorBlock::new,
            metal(4).noOcclusion().pushReaction(PushReaction.DESTROY));
    static { ITEMS.register("airlock_door", () -> new DoubleHighBlockItem(AIRLOCK.get(), new Item.Properties())); }

    /** Instrumentos: quatro mostradores de ponteiro e o analisador que escreve o relatorio do mundo. */
    public static final Map<Dial, DeferredBlock<DialBlock>> DIALS = new EnumMap<>(Dial.class);
    static { for (Dial d : Dial.values()) DIALS.put(d, block(d.id, p -> new DialBlock(d, p), create())); }
    public static final Supplier<BlockEntityType<DialEntity>> DIAL_ENTITY = ENTITIES.register("dial",
            () -> BlockEntityType.Builder.of(DialEntity::new, DIALS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final DeferredBlock<ScannerBlock> SCANNER = block("planetary_analyzer", ScannerBlock::new, create());
    public static final Supplier<BlockEntityType<ScannerEntity>> SCANNER_ENTITY = ENTITIES.register("planetary_analyzer",
            () -> BlockEntityType.Builder.of(ScannerEntity::new, SCANNER.get()).build(null));
    private static final DeferredRegister<DisplaySource> DISPLAYS = DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, ID);
    public static final Supplier<DisplaySource> DIAL_SOURCE = DISPLAYS.register("dial", DialSource::new);

    /** A ponte com o Create. */
    public static final DeferredBlock<dev.spacecraft.life.kinetic.RotorBlock>
            DYNAMO = block("dynamo", p -> new dev.spacecraft.life.kinetic.RotorBlock(false, p), create()),
            MOTOR = block("traction_motor", p -> new dev.spacecraft.life.kinetic.RotorBlock(true, p), create().forceSolidOn());
    public static final Supplier<BlockEntityType<dev.spacecraft.life.kinetic.DynamoEntity>> DYNAMO_ENTITY = ENTITIES.register("dynamo",
            () -> BlockEntityType.Builder.of(dev.spacecraft.life.kinetic.DynamoEntity::new, LifeContent.DYNAMO.get()).build(null));
    public static final Supplier<BlockEntityType<dev.spacecraft.life.kinetic.MotorEntity>> MOTOR_ENTITY = ENTITIES.register("traction_motor",
            () -> BlockEntityType.Builder.of(dev.spacecraft.life.kinetic.MotorEntity::new, LifeContent.MOTOR.get()).build(null));

    private static <B extends Block> DeferredBlock<B> block(String n, Function<BlockBehaviour.Properties, B> f, BlockBehaviour.Properties p) {
        DeferredBlock<B> b = BLOCKS.registerBlock(n, f, p);
        ITEMS.registerSimpleBlockItem(b);
        return b;
    }

    // ------------------------------------------------ itens

    private static final List<Item> WORLD = new ArrayList<>();
    private static final String[] METALS = {"aluminum", "steel", "titanium", "cobalt", "tungsten", "chromium", "nickel", "platinum", "iridium"};
    private static final String[] ALLOYS = {"aerospace_alloy", "superalloy", "iridium_alloy"};
    private static final String[] PARTS = {
            "copper_wire", "silicon", "silicon_wafer", "basic_circuit", "battery_cell", "electric_motor", "pressure_valve", "pump", "solar_cell",
            "polymer", "pressure_fabric", "oxygen_filter", "rocket_nozzle", "combustion_chamber", "fuel_tank_part", "gyroscope", "flight_computer", "parachute",
            "advanced_circuit", "thermal_fabric", "heat_shield_tile", "landing_gear", "radar_dish", "aerospace_frame",
            "carbon_fiber", "ion_thruster", "radiation_shielding", "navigation_core",
            "quantum_circuit", "fusion_core", "life_support_core", "antimatter_cell", "warp_coil", "singularity_core"};
    private static final String[] MODULE_ITEMS = {"exo_legs", "thermal_module", "radiation_module", "jet_module", "solar_module", "recycler_module", "magnetic_module"};

    /** Pecas a meio caminho na montagem em sequencia do Create. O gerador de dados usa a mesma lista. */
    private static final String[] SEQUENCED = {"electric_motor", "pressure_valve", "pump", "gyroscope", "battery_cell", "solar_cell", "oxygen_filter",
            "flight_computer", "combustion_chamber", "heat_shield_tile", "aerospace_frame", "ion_thruster", "radiation_shielding", "navigation_core"};
    /** O Create ja faz: ficam so para quem as tinha no mundo. */
    private static final java.util.Set<MachineKind> RETIRED = java.util.EnumSet.of(MachineKind.CRUSHER, MachineKind.PRESS);
    private static final java.util.Set<String> HIDDEN = java.util.Set.of("iron_plate", "copper_plate", "gold_plate", "copper_dust", "gold_dust");

    static {
        for (String p : SEQUENCED) ITEMS.registerItem("incomplete_" + p, com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem::new);
        for (String m : METALS) for (String f : new String[]{"_ingot", "_plate", "_dust"}) if (!(m + f).equals("steel_dust")) plain(m + f);
        for (String m : new String[]{"iron", "copper", "gold"}) { plain(m + "_plate"); plain(m + "_dust"); }
        for (String m : ALLOYS) { plain(m + "_ingot"); plain(m + "_plate"); }
        for (String p : PARTS) plain(p);
        for (String m : MODULE_ITEMS) ITEMS.registerItem(m, p -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
        plain("algae");
        food("nutrient_paste", 6, 0.6f);
        food("space_ration", 9, 0.9f);
        ITEMS.registerItem("oxygen_canister", p -> new CanisterItem(p.stacksTo(16)));
        ITEMS.registerItem("oxygen_candle", p -> new CandleItem(p.stacksTo(16)));
        ITEMS.registerItem("ship_welder", p -> new WelderItem(p.durability(256)));
        ITEMS.registerItem("repair_plate", Item::new);
        ITEMS.registerItem("condition_scanner", p -> new PocketReaderItem(p.stacksTo(1)));
        ITEMS.registerItem("planet_report", p -> new ReportItem(p.stacksTo(1)));
        ITEMS.registerItem("seal_patch", SealPatchItem::new);
        ITEMS.registerItem("leak_detector", p -> new LeakDetectorItem(p.stacksTo(1)));
        ITEMS.registerItem("anti_radiation_pills", p -> new PillsItem(p.stacksTo(16).food(new FoodProperties.Builder().alwaysEdible().fast().build())));
        for (SuitTier t : SuitTier.values()) {
            DeferredHolder<ArmorMaterial, ArmorMaterial> mat = MATERIALS.register(t.id, () -> material(t));
            for (ArmorItem.Type a : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS})
                ITEMS.registerItem(t.id + "_" + a.getName(), p -> new SuitItem(t, mat, a, p));
        }
    }

    private static DeferredItem<Item> plain(String id) { return ITEMS.registerSimpleItem(id); }
    private static void food(String id, int n, float sat) {
        ITEMS.registerSimpleItem(id, new Item.Properties().food(new FoodProperties.Builder().nutrition(n).saturationModifier(sat).build()));
    }

    private static ArmorMaterial material(SuitTier t) {
        Map<ArmorItem.Type, Integer> def = new EnumMap<>(ArmorItem.Type.class);
        def.put(ArmorItem.Type.HELMET, t.defense[0]);
        def.put(ArmorItem.Type.CHESTPLATE, t.defense[1]);
        def.put(ArmorItem.Type.LEGGINGS, t.defense[2]);
        def.put(ArmorItem.Type.BOOTS, t.defense[3]);
        def.put(ArmorItem.Type.BODY, t.defense[1]);
        return new ArmorMaterial(def, 10, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(item(t.repair)),
                List.of(new ArmorMaterial.Layer(SpaceCraft.id(t.id))), t.toughness, 0);
    }

    private static JsonArray worldItems() {
        try (var in = LifeContent.class.getResourceAsStream("/spacecraft/world_items.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Item do mod pelo id. */
    public static Item item(String id) { return BuiltInRegistries.ITEM.get(SpaceCraft.id(id)); }

    // ------------------------------------------------ telas e receitas

    public static final Supplier<MenuType<MachineMenu>> MACHINE_MENU = MENUS.register("machine",
            () -> IMenuTypeExtension.create((id, inv, buf) -> new MachineMenu(id, inv, buf.readBlockPos())));
    public static final Supplier<RecipeType<MachineRecipe>> MACHINE_RECIPE = RECIPES.register("machine", () -> RecipeType.simple(SpaceCraft.id("machine")));
    public static final Supplier<RecipeType<AssemblyRecipe>> ASSEMBLY_RECIPE = RECIPES.register("assembly", () -> RecipeType.simple(SpaceCraft.id("assembly")));
    public static final Supplier<RecipeSerializer<MachineRecipe>> MACHINE_SERIALIZER = SERIALIZERS.register("machine", MachineRecipe.Serializer::new);
    public static final Supplier<RecipeSerializer<AssemblyRecipe>> ASSEMBLY_SERIALIZER = SERIALIZERS.register("assembly", AssemblyRecipe.Serializer::new);

    static {
        TABS.register("survival", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.spacecraft.survival"))
                .icon(() -> new ItemStack(item("space_suit_helmet"))).displayItems((p, out) -> {
                    for (var i : ITEMS.getEntries()) {
                        String id = i.getId().getPath();
                        if (id.startsWith("incomplete_") || id.equals("planet_report") || HIDDEN.contains(id) || RETIRED.stream().anyMatch(k -> k.id.equals(id))) continue;
                        out.accept(i.get());
                        if (i.get() instanceof SuitItem s && s.getType() == ArmorItem.Type.CHESTPLATE) out.accept(charged(s));
                    }
                    WORLD.forEach(out::accept);
                }).build());
    }

    /** Peito do traje com ar e energia no maximo. */
    public static ItemStack charged(SuitItem s) {
        ItemStack st = new ItemStack(s);
        st.set(OXYGEN, s.tier.oxygen);
        st.set(ENERGY, s.tier.energy);
        return st;
    }

    /** Itens que nascem nos mundos (spacecraft/world_items.json). Entra por ultimo e pula os que outra parte do mod ja registrou. */
    private static void registerWorldItems(RegisterEvent e) {
        if (!e.getRegistryKey().equals(Registries.ITEM)) return;
        for (JsonElement o : worldItems()) {
            JsonObject j = o.getAsJsonObject();
            String w = j.get("id").getAsString();
            if (BuiltInRegistries.ITEM.containsKey(SpaceCraft.id(w)) || BuiltInRegistries.BLOCK.containsKey(SpaceCraft.id(w))) continue;
            Item i = new Item(new Item.Properties().stacksTo(j.get("stack").getAsInt()).rarity(Rarity.valueOf(j.get("rarity").getAsString().toUpperCase(Locale.ROOT))));
            WORLD.add(i);
            Registry.register(BuiltInRegistries.ITEM, SpaceCraft.id(w), i);
        }
    }

    static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, LifeContent::registerWorldItems);
        for (DeferredRegister<?> r : new DeferredRegister<?>[]{COMPONENTS, FLUID_TYPES, FLUIDS, MATERIALS, BLOCKS, ITEMS, ENTITIES, MENUS, RECIPES, SERIALIZERS, ATTACHMENTS, TABS, DISPLAYS}) r.register(bus);
    }
}
