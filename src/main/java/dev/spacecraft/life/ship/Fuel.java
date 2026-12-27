package dev.spacecraft.life.ship;

import com.google.gson.JsonParser;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Frames;
import dev.spacecraft.core.Universe;
import dev.spacecraft.world.ModWorld;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Quanto uma nave gasta. A mesa de trajetoria e o voo usam estas mesmas contas, em mB de combustivel.
 * A recomendacao vale para voo calmo; {@link #rush} e o que o piloto paga a mais por pisar fundo, e o jogo nao conta isso a ninguem.
 */
public final class Fuel {
    /** cruise em u/s, tank em mB, fluid e o caminho do fluido em spacecraft:. */
    public record Ship(double cruise, int tank, String fluid) {
        public Yield gain() { return YIELD.get(fluid); }
        public boolean accepts(String other) { return YIELD.containsKey(other) && YIELD.get(other).family().equals(gain().family()); }
        /** A mesma nave com outro combustivel no tanque. */
        public Ship with(String other) { return other == null || !accepts(other) ? this : new Ship(cruise, tank, other); }
        /** Nave maior pesa mais para sair do chao. */
        double weight() { return tank / 6000.0; }
    }

    /** Ficha de cada nave pelo id do item. */
    public static final Map<String, Ship> SHIPS = new LinkedHashMap<>();
    /** 1 e o querosene comum; 2 faz o dobro com o mesmo tanque. lift vale na subida e no pouso, cruise na viagem. family e o combustivel da ficha da nave: ela aceita todos da mesma familia. */
    public record Yield(double lift, double cruise, String family) {}
    /** Rendimento pelo caminho do fluido em spacecraft:. Quem cria o combustivel registra aqui. */
    public static final Map<String, Yield> YIELD = new LinkedHashMap<>();
    /** Quem monta naves sob medida troca isto para ler a ficha da propria nave; devolve null para usar a tabela. */
    public static Function<ItemStack, Ship> custom = st -> null;
    /** Peso da nave com a carga e as pecas; 1 e o Pardal vazio. A mesa e o voo multiplicam o gasto por ele. */
    public static java.util.function.ToDoubleFunction<ItemStack> mass = st -> 1;

    static {
        for (String f : new String[]{"rocket_fuel", "deuterium_fuel", "antimatter_fuel"}) YIELD.put(f, new Yield(1, 1, f));
        try (var in = new InputStreamReader(Fuel.class.getResourceAsStream("/spacecraft/ships.json"), StandardCharsets.UTF_8)) {
            JsonParser.parseReader(in).getAsJsonObject().entrySet().forEach(e -> {
                var o = e.getValue().getAsJsonObject();
                SHIPS.put(e.getKey(), new Ship(o.get("cruise").getAsDouble(), o.get("tank").getAsInt(), o.get("fuel").getAsString()));
            });
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    private Fuel() {}

    /** Ficha da nave deste item, ou null se nao for nave. */
    public static Ship of(ItemStack st) {
        if (st.isEmpty()) return null;
        Ship s = custom.apply(st);
        return s != null ? s : SHIPS.get(BuiltInRegistries.ITEM.getKey(st.getItem()).toString());
    }

    /** Ate meio acelerador o gasto por distancia nao muda; dali ate o fundo sobe para 2,5 vezes. */
    public static double rush(double throttle) { return 1 + 3 * Math.clamp(throttle - 0.5, 0, 0.5); }

    /** Sair do chao ate o espaco. */
    private static double lift(Ship s, Body b) { return (900 * b.gravity() + 300 * Math.min(1, b.pressure())) * s.weight(); }

    /**
     * Gasto de um passo do voo. Nao chame no salto entre o chao e o espaco, que nao e movimento de verdade.
     * @param throttle acelerador principal, 0 a 1
     * @param vertical motores de baixo, 0 a 1
     */
    public static double burn(Ship s, Level level, Vec3 from, Vec3 to, double throttle, double vertical) {
        Vec3 d = to.subtract(from);
        if (level.dimension() == ModWorld.COSMOS && Universe.isSpace(to.z)) return d.length() * 20 / s.cruise * rush(throttle) / s.gain().cruise();
        Body b = level.dimension() == ModWorld.COSMOS ? Universe.surfaceAt(to.x, to.z) : Universe.SOL.body("earth");
        if (b == null) return 0;
        return (Math.max(0, d.y) * lift(s, b) / Frames.SWAP_ALTITUDE + (d.horizontalDistance() * 0.02 * rush(throttle) + Math.min(1, vertical) * 0.25) * s.weight()) / s.gain().lift();
    }

    /** O que a mesa recomenda, com uma folga pequena e honesta para manobras. */
    public static int advise(Ship s, Body from, Body to, boolean back) { return advise(s, from, to, back, 1); }
    public static int advise(Ship s, Body from, Body to, boolean back, double mass) {
        double way = Math.max(0, from.pos.distance(to.pos) - from.radius - to.radius) * 20 / s.cruise / s.gain().cruise();
        double go = leave(s, from) + way + arrive(s, to), total = back ? go + leave(s, to) + way + arrive(s, from) : go;
        return (int) Math.ceil(total * mass * 1.05 / 50) * 50;
    }

    private static double leave(Ship s, Body b) { return b.landable() ? (lift(s, b) + 60 * s.weight()) / s.gain().lift() : 0; }
    private static double arrive(Ship s, Body b) { return b.landable() ? 200 * s.weight() / s.gain().lift() : 0; }
}
