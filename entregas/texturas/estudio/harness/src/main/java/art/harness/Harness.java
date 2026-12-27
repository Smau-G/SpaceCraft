package art.harness;

import com.google.gson.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.registries.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Supplier;

/** Reads /home/user/art/registry.json and registers everything listed there. */
@Mod("spacecraft")
public class Harness {
  public static final Path ART = Path.of(System.getProperty("art.dir", "/home/user/art"));
  static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("spacecraft");
  static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("spacecraft");
  static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "spacecraft");
  static final DeferredRegister<ArmorMaterial> ARMOR_MAT = DeferredRegister.create(Registries.ARMOR_MATERIAL, "spacecraft");
  public static final Map<String, Supplier<EntityType<Prop>>> PROPS = new LinkedHashMap<>();
  public static final Map<String, String> CUTOUT = new LinkedHashMap<>();
  public static final Map<String, Supplier<? extends Block>> BLOCK_MAP = new LinkedHashMap<>();

  /** facing + lit block, same shape as a furnace. */
  static class Machine extends HorizontalDirectionalBlock {
    static final com.mojang.serialization.MapCodec<Machine> CODEC = simpleCodec(Machine::new);
    static final BooleanProperty LIT = BlockStateProperties.LIT;
    Machine(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(LIT, false)); }
    protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT); }
    public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
  }

  public Harness(IEventBus bus) throws Exception {
    JsonObject reg = JsonParser.parseString(Files.readString(ART.resolve("registry.json"))).getAsJsonObject();
    for (JsonElement e : reg.getAsJsonArray("blocks")) {
      JsonObject o = e.getAsJsonObject();
      String id = o.get("id").getAsString(), type = o.has("type") ? o.get("type").getAsString() : "cube";
      int light = o.has("light") ? o.get("light").getAsInt() : 0;
      boolean solid = !o.has("solid") || o.get("solid").getAsBoolean();
      BlockBehaviour.Properties p = BlockBehaviour.Properties.of().strength(2f);
      if (!solid) p.noOcclusion();
      Supplier<? extends Block> s = switch (type) {
        case "machine" -> BLOCKS.register(id, () -> new Machine(p.lightLevel(st -> st.getValue(Machine.LIT) ? Math.max(light, 1) : 0)));
        case "pillar" -> BLOCKS.register(id, () -> new RotatedPillarBlock(p.lightLevel(st -> light)));
        case "glass" -> BLOCKS.register(id, () -> new TransparentBlock(p.noOcclusion().lightLevel(st -> light)));
        case "stairs" -> BLOCKS.register(id, () -> new StairBlock(Blocks.STONE.defaultBlockState(), p));
        case "slab" -> BLOCKS.register(id, () -> new SlabBlock(p));
        case "wall" -> BLOCKS.register(id, () -> new WallBlock(p));
        case "cross" -> BLOCKS.register(id, () -> new Block(p.noCollission().noOcclusion().lightLevel(st -> light)));
        default -> BLOCKS.register(id, () -> new Block(p.lightLevel(st -> light)));
      };
      BLOCK_MAP.put(id, s);
      if (o.has("render")) CUTOUT.put(id, o.get("render").getAsString());
      ITEMS.register(id, () -> new BlockItem(s.get(), new Item.Properties()));
    }
    for (JsonElement e : reg.getAsJsonArray("items")) ITEMS.register(e.getAsString(), () -> new Item(new Item.Properties()));
    for (JsonElement e : reg.getAsJsonArray("entities")) {
      String id = e.getAsString();
      PROPS.put(id, ENTITIES.register(id, () -> EntityType.Builder.<Prop>of(Prop::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(16).build(id)));
    }
    if (reg.has("armor")) for (JsonElement e : reg.getAsJsonArray("armor")) {
      String id = e.getAsString();
      Map<ArmorItem.Type, Integer> def = new EnumMap<>(ArmorItem.Type.class); for (var t : ArmorItem.Type.values()) def.put(t, 2);
      var mat = ARMOR_MAT.register(id, () -> new ArmorMaterial(def, 5, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON, () -> net.minecraft.world.item.crafting.Ingredient.EMPTY,
        List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath("spacecraft", id))), 0, 0));
      for (var t : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS})
        ITEMS.register(id + "_" + t.getName(), () -> new ArmorItem(mat, t, new Item.Properties()));
    }
    ARMOR_MAT.register(bus);
    BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus);
    bus.addListener((AddPackFindersEvent ev) -> {
      if (ev.getPackType() != PackType.CLIENT_RESOURCES) return;
      var info = new PackLocationInfo("spacecraft_art", Component.literal("art"), PackSource.BUILT_IN, Optional.empty());
      var pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(ART.resolve("resources")), PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, false));
      ev.addRepositorySource(c -> c.accept(pack));
    });
    if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) Photo.init(bus);
  }
}
