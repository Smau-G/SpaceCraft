package dev.spacecraft.life.ship;

import net.minecraft.world.item.ItemStack;

/** O que uma nave pousada mostra para as maquinas: tanque para abastecer e casco para consertar. A entidade da nave implementa. */
public interface Vessel {
    /** O item desta nave, com as pecas dela. */
    ItemStack asItem();
    /** Caminho do fluido que esta no tanque; vazio usa o combustivel padrao da nave. */
    default String fuelId() { return ""; }
    /** So e chamado com o tanque vazio. */
    default void setFuelId(String id) {}
    /** Ficha com o combustivel que esta no tanque; null se o item nao for nave. */
    default Fuel.Ship sheet() {
        Fuel.Ship s = Fuel.of(asItem());
        return s == null ? null : s.with(fuelId());
    }

    /** Peso com carga e pecas; ver {@link Fuel#mass}. */
    default double mass() { return Fuel.mass.applyAsDouble(asItem()); }

    /** Combustivel no tanque, em mB. */
    int fuel();
    void setFuel(int mb);

    float hull();
    float maxHull();
    void setHull(float hull);
}
