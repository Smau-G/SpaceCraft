package dev.spacecraft.alien;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import dev.spacecraft.SpaceCraft;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** Trocas de cada tipo, em data/spacecraft/alien_trades/tipo.json. Item que ainda nao existe no mod faz a troca ser pulada. */
public final class Trades {
    private Trades() {}

    public static MerchantOffers pick(ServerLevel level, String kind, RandomSource rnd) {
        MerchantOffers out = new MerchantOffers();
        ResourceLocation file = SpaceCraft.id("alien_trades/" + kind + ".json");
        try (Reader r = level.getServer().getResourceManager().openAsReader(file)) {
            JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
            List<MerchantOffer> all = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("trades")) offer(e.getAsJsonObject()).ifPresent(all::add);
            Collections.shuffle(all, new java.util.Random(rnd.nextLong()));
            for (MerchantOffer m : all.subList(0, Math.min(all.size(), o.get("show").getAsInt()))) out.add(m);
        } catch (java.io.FileNotFoundException e) {
            return out;
        } catch (Exception e) { LogUtils.getLogger().error("trocas de {}", kind, e); }
        return out;
    }

    private static Optional<MerchantOffer> offer(JsonObject o) {
        JsonArray want = o.getAsJsonArray("want");
        Optional<ItemCost> a = item(want.get(0)).map(i -> new ItemCost(i.getItem(), i.getCount())), b = want.size() > 1 ? item(want.get(1)).map(i -> new ItemCost(i.getItem(), i.getCount())) : Optional.empty();
        Optional<ItemStack> give = item(o.get("give"));
        if (a.isEmpty() || give.isEmpty() || want.size() > 1 && b.isEmpty()) return Optional.empty();
        return Optional.of(new MerchantOffer(a.get(), b, give.get(), o.has("uses") ? o.get("uses").getAsInt() : 6, 2, 0.05F));
    }

    /** "id" ou "id*quantidade". Sem prefixo vale spacecraft. */
    private static Optional<ItemStack> item(JsonElement e) {
        String[] s = e.getAsString().split("\\*");
        ResourceLocation id = s[0].indexOf(':') < 0 ? SpaceCraft.id(s[0]) : ResourceLocation.parse(s[0]);
        Optional<Item> i = BuiltInRegistries.ITEM.getOptional(id);
        return i.map(x -> new ItemStack(x, s.length > 1 ? Integer.parseInt(s[1]) : 1));
    }
}
