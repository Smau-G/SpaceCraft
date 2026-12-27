package teste;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registra um bloco simples para cada blockstate entregue que o mod ainda nao registra. */
@Mod("sctest")
public class Teste {
    static final List<String> PROVISORIOS = new ArrayList<>();
    public Teste(IEventBus bus) { bus.addListener(EventPriority.LOWEST, Teste::reg); }

    static List<String> nomes() {
        List<String> r = new ArrayList<>();
        try (var s = Files.list(ModList.get().getModFileById("spacecraft").getFile().findResource("assets", "spacecraft", "blockstates"))) {
            s.forEach(p -> r.add(p.getFileName().toString().replace(".json", "")));
        } catch (IOException e) { System.out.println("[TESTE] sem blockstates: " + e); }
        Collections.sort(r);
        return r;
    }
    static Block bloco(String n, BlockBehaviour.Properties p) {
        if (n.endsWith("_slab")) return new SlabBlock(p);
        if (n.endsWith("_stairs")) return new StairBlock(Blocks.STONE.defaultBlockState(), p);
        if (n.endsWith("_wall")) return new WallBlock(p);
        if (n.contains("glass") || n.contains("window")) return new TransparentBlock(p.noOcclusion());
        if (MAQ.contains(n)) return new Maquina(p.lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 9 : 0));
        return new Block(p.noOcclusion());
    }
    static final Set<String> MAQ = new HashSet<>();
    static class Maquina extends Block {
        Maquina(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.LIT); }
    }
    static List<String> lista(String... dir) {
        List<String> r = new ArrayList<>();
        try (var s = Files.list(ModList.get().getModFileById("spacecraft").getFile().findResource(dir))) {
            s.forEach(q -> r.add(q.getFileName().toString().replace(".json", "")));
        } catch (IOException e) { System.out.println("[TESTE] sem " + String.join("/", dir)); }
        Collections.sort(r); return r;
    }
    static void reg(RegisterEvent e) {
        if (e.getRegistryKey() == Registries.SOUND_EVENT) try {
            var o = com.google.gson.JsonParser.parseString(Files.readString(ModList.get().getModFileById("spacecraft").getFile().findResource("assets", "spacecraft", "sounds.json"))).getAsJsonObject();
            int c = 0;
            for (String k : o.keySet()) { var id = ResourceLocation.fromNamespaceAndPath("spacecraft", k);
                if (!BuiltInRegistries.SOUND_EVENT.containsKey(id)) { c++; e.register(Registries.SOUND_EVENT, id, () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id)); } }
            System.out.println("[TESTE] sons sem registro no mod: " + c + " de " + o.size());
        } catch (IOException x) { System.out.println("[TESTE] sem sounds.json"); }
        if (e.getRegistryKey() == Registries.BLOCK) for (String n : nomes()) {
            var id = ResourceLocation.fromNamespaceAndPath("spacecraft", n);
            try { if (Files.readString(ModList.get().getModFileById("spacecraft").getFile().findResource("assets", "spacecraft", "blockstates", n + ".json")).contains("lit=")) MAQ.add(n); } catch (IOException x) {}
            if (BuiltInRegistries.BLOCK.containsKey(id)) continue;
            PROVISORIOS.add(n);
            var p = BlockBehaviour.Properties.of().strength(1);
            e.register(Registries.BLOCK, id, () -> bloco(n, p));
        }
        if (e.getRegistryKey() == Registries.ITEM) for (String n : PROVISORIOS) {
            var id = ResourceLocation.fromNamespaceAndPath("spacecraft", n);
            if (!BuiltInRegistries.ITEM.containsKey(id)) e.register(Registries.ITEM, id, () -> new BlockItem(BuiltInRegistries.BLOCK.get(id), new Item.Properties()));
        }
        if (e.getRegistryKey() == Registries.ITEM) System.out.println("[TESTE] blocos so com textura, sem codigo: " + PROVISORIOS);
        if (e.getRegistryKey() == Registries.ITEM) for (String n : lista("assets", "spacecraft", "models", "item")) {
            var id = ResourceLocation.fromNamespaceAndPath("spacecraft", n);
            if (!BuiltInRegistries.ITEM.containsKey(id)) e.register(Registries.ITEM, id, () -> new Item(new Item.Properties()));
        }
    }
}
