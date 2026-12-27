package dev.spacecraft.life.suit;

/** O id e o mesmo do item. */
public enum SuitModule {
    EXO_LEGS("exo_legs"), THERMAL("thermal_module"), RADIATION("radiation_module"), JET("jet_module"),
    SOLAR("solar_module"), RECYCLER("recycler_module"), MAGNETIC("magnetic_module"),
    /** Aguenta pressao esmagadora (Venus). */
    PRESSURE("pressure_module"),
    /** Calor de ate 1300 graus. */
    REFRACTORY("refractory_module"),
    VISOR("light_visor");

    public final String id;
    SuitModule(String id) { this.id = id; }

    public static SuitModule byId(String id) {
        for (SuitModule m : values()) if (m.id.equals(id)) return m;
        return null;
    }
}
