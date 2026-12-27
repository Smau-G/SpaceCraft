package dev.spacecraft.hangar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.spacecraft.life.ship.Fuel;
import dev.spacecraft.ship.ShipItem;
import dev.spacecraft.ship.ShipSpec;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** O que as pecas e as avarias fazem com a ficha de uma nave. Tudo vem do proprio json: parts.vaga.peca = {x: fatores, add: somas, perks: habilidades}. */
public final class ShipStats {
    /** Medidas mostradas na oficina, na ordem da tela. */
    public static final List<String> SHOWN = List.of("cruise", "low_speed", "thrust", "turn", "hull", "shield", "fuel", "burn", "cargo");

    static final String HYDROGEN = "liquid_hydrogen";

    private interface Each { void on(JsonObject option); }

    private static void each(JsonObject sheet, String ship, CompoundTag parts, Each f) {
        if (!sheet.has("parts")) return;
        JsonObject all = sheet.getAsJsonObject("parts");
        for (Parts.Slot s : Parts.slots(ship)) {
            JsonObject slot = all.getAsJsonObject(s.id());
            String pick = Parts.chosen(ship, s, parts);
            if (pick.equals("booster") && !Booster.loaded(parts)) continue;
            JsonElement o = slot == null ? null : slot.get(pick);
            if (o != null) f.on(o.getAsJsonObject());
        }
    }

    /** Medida com o efeito das pecas, sem contar avarias. */
    public static double value(String ship, CompoundTag parts, String key, double or) {
        JsonObject j = ShipSpec.of(ship).json();
        double[] v = {j.has(key) ? j.get(key).getAsDouble() : or};
        each(j, ship, parts, o -> { if (o.has("x") && o.getAsJsonObject("x").has(key)) v[0] *= o.getAsJsonObject("x").get(key).getAsDouble(); });
        each(j, ship, parts, o -> { if (o.has("add") && o.getAsJsonObject("add").has(key)) v[0] += o.getAsJsonObject("add").get(key).getAsDouble(); });
        return v[0];
    }

    public static boolean has(String ship, CompoundTag parts, String perk) {
        JsonObject j = ShipSpec.of(ship).json();
        boolean[] yes = {contains(j, perk)};
        each(j, ship, parts, o -> yes[0] |= contains(o, perk));
        return yes[0];
    }

    private static boolean contains(JsonObject o, String perk) {
        if (o.has("perks")) for (JsonElement e : o.getAsJsonArray("perks")) if (e.getAsString().equals(perk)) return true;
        return false;
    }

    /** Ligada em ShipSpec.stats: ficha crua e pecas para a ficha que o voo usa. */
    static ShipSpec apply(ShipSpec s, CompoundTag parts) {
        String id = s.id();
        double hull = value(id, parts, "hull", 100);
        double engine = ShipDamage.system(parts, hull, ShipDamage.System.ENGINE), computer = ShipDamage.system(parts, hull, ShipDamage.System.COMPUTER);
        // sem asa a nave corre menos e curva mal; sem cauda, curva pior ainda
        double wings = Math.pow(0.72, Limb.count(parts, true)), tail = Math.pow(0.75, Limb.count(parts, false));
        JsonObject j = s.json();
        if (hull != (j.has("hull") ? j.get("hull").getAsDouble() : 100)) { j = j.deepCopy(); j.addProperty("hull", hull); }
        ShipSpec r = s.with(s.mass(), value(id, parts, "thrust", 1) / value(id, parts, "weight", 1) * (1 - 0.6 * engine), value(id, parts, "turn", 1) * (1 - 0.55 * computer) * wings * tail,
                value(id, parts, "cruise", 20) * (1 - 0.5 * engine) * wings, value(id, parts, "low_speed", 42) * (1 - 0.45 * engine) * wings,
                value(id, parts, "fuel", 6000), (int) value(id, parts, "cargo", 0));
        return j == s.json() ? r : new ShipSpec(r.id(), r.kind(), r.width(), r.height(), r.pivot(), r.eyeX(), r.eyeY(), r.eyeZ(), r.draft(), r.seats(), r.cargo(), r.mass(), r.thrust(), r.turn(),
                r.cruise(), r.lowSpeed(), r.camera(), r.ignite(), r.ceiling(), r.fuel(), r.sound(), r.main(), r.vertical(), j);
    }

    /** Ligada em Fuel.custom: a mesa de trajetoria e o tanque leem a nave com as pecas dela. O gasto entra pelo cruzeiro. */
    static Fuel.Ship fuel(ItemStack st) {
        String key = BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
        Fuel.Ship base = Fuel.SHIPS.get(key);
        if (base == null || !(st.getItem() instanceof ShipItem)) return null;
        String id = key.substring(key.indexOf(':') + 1);
        if (Parts.slots(id).isEmpty()) return null;
        CompoundTag parts = parts(st);
        return new Fuel.Ship(value(id, parts, "cruise", base.cruise()) / value(id, parts, "burn", 1), (int) value(id, parts, "fuel", base.tank()), fluid(id, parts, base.fluid()));
    }

    /** O motor nuclear so bebe hidrogenio liquido. */
    static String fluid(String ship, CompoundTag parts, String stock) { return has(ship, parts, "nuclear") ? HYDROGEN : stock; }

    public static CompoundTag parts(ItemStack st) {
        var d = st.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag().getCompound(ShipItem.DATA).getCompound("Parts");
    }
}
