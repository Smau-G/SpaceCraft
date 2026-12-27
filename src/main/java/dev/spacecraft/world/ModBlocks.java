package dev.spacecraft.world;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.spacecraft.ModSounds;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.WorldDef;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registra tudo que as fichas dos mundos pedem: blocos, familias (tijolo, escada...), minerios e o que eles soltam. */
public final class ModBlocks {
    /** Mundos cujas fichas viram blocos, na ordem de spacecraft/worlds.json; as ferramentas leem o mesmo arquivo. */
    public static final List<String> WORLDS = worlds();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SpaceCraft.ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpaceCraft.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SpaceCraft.ID);

    /** Na ordem das fichas, por id. */
    public static final Map<String, DeferredBlock<? extends Block>> ALL = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> MATERIALS = new LinkedHashMap<>();

    static {
        for (String w : WORLDS) world(WorldDef.get(w).json);
        TABS.register("worlds", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.spacecraft.worlds"))
                .icon(() -> ALL.get("mars_layered_rock").get().asItem().getDefaultInstance())
                .displayItems((p, out) -> { dev.spacecraft.ship.ModShips.SHIPS.values().forEach(out::accept); dev.spacecraft.music.Music.discs().forEach(d -> out.accept(d.get())); ALL.values().forEach(out::accept); GenBlocks.ALL.values().forEach(out::accept); GenBlocks.ORES.values().forEach(out::accept); MATERIALS.values().forEach(out::accept); }).build());
    }

    private static List<String> worlds() {
        try (var in = new java.io.InputStreamReader(ModBlocks.class.getResourceAsStream("/spacecraft/worlds.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            return com.google.gson.JsonParser.parseReader(in).getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList();
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    static void init(IEventBus bus) { GenBlocks.init(bus); BLOCKS.register(bus); ITEMS.register(bus); TABS.register(bus); }

    /** O desenho do bloco tem um lado de cima proprio e deita conforme se coloca, como tronco? Quem diz e o proprio blockstate. */
    private static boolean lies(String id) {
        try (var in = ModBlocks.class.getResourceAsStream("/assets/spacecraft/blockstates/" + id + ".json")) {
            return in != null && new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).contains("\"axis=y\"");
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    private static void world(JsonObject o) {
        for (JsonElement e : o.getAsJsonArray("blocks")) {
            JsonObject b = e.getAsJsonObject();
            String id = b.get("id").getAsString(), kind = b.get("kind").getAsString();
            Supplier<BlockBehaviour.Properties> p = () -> props(b);
            int dust = 0xFF000000 | WorldDef.hex(b.getAsJsonArray("colors").get(0).getAsString());
            var base = add(id, switch (kind) {
                case "falling", "falling_soft" -> () -> new ColoredFallingBlock(new ColorRGBA(dust), p.get());
                case "glass" -> () -> new TransparentBlock(p.get().noOcclusion().isValidSpawn((s, l, q, t) -> false).isRedstoneConductor((s, l, q) -> false)
                        .isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false));
                case "ice" -> () -> new Frozen(p.get().friction(0.96F), id.equals("mars_dry_ice"));
                default -> id.equals("mars_layered_rock") ? () -> new Layered(p.get()) : lies(id) ? () -> new RotatedPillarBlock(p.get()) : () -> new Block(p.get());
            });
            if (b.has("family")) for (JsonElement f : b.getAsJsonArray("family")) {
                switch (f.getAsString()) {
                    case "bricks" -> add(id + "_bricks", () -> new Block(p.get()));
                    case "stairs" -> add(id + "_stairs", () -> new StairBlock(base.get().defaultBlockState(), p.get()));
                    case "slab" -> add(id + "_slab", () -> new SlabBlock(p.get()));
                    case "wall" -> add(id + "_wall", () -> new WallBlock(p.get().forceSolidOn()));
                    case "polished", "cut", "chiseled" -> add(f.getAsString() + "_" + id, () -> new Block(p.get()));
                    default -> { } // cerca, porta, painel, tabuas: esperam desenho proprio
                }
            }
        }
        for (JsonElement e : o.getAsJsonArray("ores")) {
            JsonObject r = e.getAsJsonObject();
            String id = r.get("block").getAsString(), host = r.get("host").getAsString(), drop = r.get("drops").getAsString();
            JsonObject h = find(o, host);
            // minerio que mora fora do chao (cauda de cometa, laco solar) vem de outro lugar que nao o relevo
            if (h == null || id.startsWith("gen_")) continue; // os gen_ sao dos mundos gerados e ja tem dono
            boolean falls = h.get("kind").getAsString().startsWith("falling");
            int dust = 0xFF000000 | WorldDef.hex(h.getAsJsonArray("colors").get(0).getAsString());
            add(id, () -> {
                var p = props(h).strength((float) WorldDef.num(h, "hardness", 1.5) + (falls ? 0.3F : 1.2F), 3);
                if (id.equals("helium3_regolith")) p.lightLevel(s -> 3);
                return falls ? new ColoredFallingBlock(new ColorRGBA(dust), p) : new DropExperienceBlock(UniformInt.of(1, 4), p);
            });
            if (!drop.contains(":")) material(drop, Rarity.COMMON);
        }
        if (o.has("rare")) material(o.getAsJsonObject("rare").get("item").getAsString(), Rarity.RARE);
        // o tesouro raro que fica no chao precisa de um bloco que o guarde
        if (o.get("id").getAsString().equals("moon")) add("lunar_tear_ore", () -> new DropExperienceBlock(UniformInt.of(8, 14),
                BlockBehaviour.Properties.of().strength(3, 6).requiresCorrectToolForDrops().sound(SoundType.GLASS).friction(0.98F).lightLevel(s -> 9)));
        if (o.get("id").getAsString().equals("mars")) add("mars_opal_ore", () -> new DropExperienceBlock(UniformInt.of(5, 10),
                props(find(o, "mars_sandstone")).strength(3, 3).lightLevel(s -> 4)));
    }

    private static JsonObject find(JsonObject o, String id) {
        for (JsonElement e : o.getAsJsonArray("blocks")) if (e.getAsJsonObject().get("id").getAsString().equals(id)) return e.getAsJsonObject();
        return null;
    }

    private static BlockBehaviour.Properties props(JsonObject b) {
        String kind = b.get("kind").getAsString();
        float h = (float) WorldDef.num(b, "hardness", 1.5);
        int light = (int) WorldDef.num(b, "light", 0);
        var p = BlockBehaviour.Properties.of();
        if (light > 0) p.lightLevel(s -> light);
        return switch (kind) {
            case "falling" -> p.strength(h).sound(ModSounds.block("mars_sand")).instrument(NoteBlockInstrument.SNARE);
            case "falling_soft" -> p.strength(h).sound(ModSounds.block("regolith")).instrument(NoteBlockInstrument.SNARE);
            case "soft" -> p.strength(h).sound(b.get("id").getAsString().equals("mars_clay") ? SoundType.PACKED_MUD : ModSounds.block("regolith"));
            case "glass" -> p.strength(h).sound(SoundType.GLASS).instrument(NoteBlockInstrument.HAT);
            case "ice" -> p.strength(h).sound(b.get("id").getAsString().equals("mars_dry_ice") ? ModSounds.block("dry_ice") : SoundType.GLASS).instrument(NoteBlockInstrument.CHIME);
            case "metal" -> p.strength(h, 6).sound(ModSounds.block("hull")).requiresCorrectToolForDrops();
            default -> p.strength(h, 6).sound(b.get("id").getAsString().endsWith("basalt") ? SoundType.BASALT : ModSounds.block("space_rock"))
                    .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops();
        };
    }

    private static <T extends Block> DeferredBlock<T> add(String id, Supplier<T> f) {
        DeferredBlock<T> b = BLOCKS.register(id, f);
        ITEMS.registerSimpleBlockItem(b);
        ALL.put(id, b);
        return b;
    }

    static void material(String id, Rarity rarity) {
        if (!id.contains(":") && !MATERIALS.containsKey(id)) MATERIALS.put(id, ITEMS.registerSimpleItem(id, new Item.Properties().rarity(rarity)));
    }

    /** Rocha em camadas: a faixa de cor segue a altura, entao paredes construidas tambem ficam listradas. */
    public static final class Layered extends Block {
        public static final IntegerProperty LAYER = IntegerProperty.create("layer", 0, 3);
        Layered(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(LAYER, 1)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LAYER); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(LAYER, new int[] {1, 1, 0, 0, 2, 0, 1, 3, 3, 0, 1, 2}[Math.floorMod(c.getClickedPos().getY(), 12)]);
        }
    }

    /** Gelo opaco; o gelo seco vira vapor quando quebra. */
    static final class Frozen extends Block {
        private final boolean vapor;
        Frozen(Properties p, boolean vapor) { super(p); this.vapor = vapor; }
        @Override public BlockState playerWillDestroy(Level l, BlockPos q, BlockState s, Player who) {
            if (vapor && l.isClientSide) for (int i = 0; i < 10; i++) {
                var r = l.random;
                l.addParticle(ParticleTypes.CLOUD, q.getX() + r.nextDouble(), q.getY() + r.nextDouble(), q.getZ() + r.nextDouble(),
                        (r.nextDouble() - 0.5) * 0.05, 0.04 + r.nextDouble() * 0.05, (r.nextDouble() - 0.5) * 0.05);
            }
            return super.playerWillDestroy(l, q, s, who);
        }
    }
}
