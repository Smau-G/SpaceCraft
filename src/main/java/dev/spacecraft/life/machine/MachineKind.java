package dev.spacecraft.life.machine;

/** Ficha de cada maquina: espacos, tanques e quanta energia guarda. O id e o do bloco. */
public enum MachineKind {
    COMBUSTION("combustion_generator", 1, 0, 1, 0, 40_000),
    SOLAR("solar_panel", 0, 0, 0, 0, 10_000),
    FUSION("fusion_generator", 1, 0, 0, 0, 400_000),
    BATTERY("battery_bank", 1, 0, 0, 0, 2_000_000),
    TANK("fluid_tank", 0, 0, 1, 0, 0),
    CRUSHER("crusher", 1, 2, 0, 0, 20_000),
    ARC_FURNACE("arc_furnace", 4, 1, 0, 0, 40_000),
    PRESS("metal_press", 2, 1, 0, 0, 20_000),
    CIRCUITS("circuit_fabricator", 4, 1, 0, 0, 20_000),
    REFINERY("refinery", 2, 1, 1, 1, 40_000),
    MELTER("ice_melter", 1, 0, 0, 1, 20_000),
    ELECTROLYZER("electrolyzer", 0, 0, 1, 2, 40_000),
    COLLECTOR("atmosphere_collector", 0, 1, 0, 1, 40_000),
    HYDROPONICS("hydroponic_bay", 2, 2, 1, 1, 20_000),
    DISTRIBUTOR("oxygen_distributor", 1, 0, 1, 0, 20_000),
    THERMAL("thermal_regulator", 0, 0, 0, 0, 20_000),
    STATION("suit_station", 2, 1, 1, 0, 100_000),
    ASSEMBLER("vehicle_assembler", 12, 1, 0, 0, 200_000),
    ROUTE("trajectory_table", 1, 0, 0, 0, 20_000);

    public final String id;
    public final int in, out, tanksIn, tanksOut, energy;
    /** Guarda para os outros: nao enche outra que tambem so guarda. */
    public final boolean storage;
    /** Tem encaixe de eixo atras: roda com a rotacao do Create ou com energia. Arco e eletrolise so com energia. */
    public final boolean shaft;

    MachineKind(String id, int in, int out, int tanksIn, int tanksOut, int energy) {
        this.id = id; this.in = in; this.out = out; this.tanksIn = tanksIn; this.tanksOut = tanksOut; this.energy = energy;
        this.storage = id.equals("battery_bank") || id.equals("fluid_tank");
        this.shaft = switch (id) {
            case "circuit_fabricator", "refinery", "ice_melter", "atmosphere_collector", "hydroponic_bay", "oxygen_distributor", "thermal_regulator", "vehicle_assembler" -> true;
            default -> false;
        };
    }

    public boolean generator() { return this == COMBUSTION || this == SOLAR || this == FUSION; }
    /** Trabalha por receitas do tipo spacecraft:machine. */
    public boolean processor() { return ordinal() >= CRUSHER.ordinal() && ordinal() <= HYDROPONICS.ordinal(); }
    public int slots() { return in + out; }
    public int tanks() { return tanksIn + tanksOut; }
    public int tankSize() { return this == TANK ? 16_000 : this == STATION || this == DISTRIBUTOR ? 8_000 : 4_000; }

    /** Posicao de cada espaco na tela. */
    public int slotX(int i) {
        if (this == ASSEMBLER) return i < 12 ? 8 + i % 6 * 18 : 146;
        if (this == ROUTE) return 9;
        if (this == STATION) return i == 0 ? 62 : i == 1 ? 44 : 80;
        if (i >= in) return 116;
        if (in == 1) return processor() ? 62 : 80;
        return 44 + i % 2 * 18;
    }

    public int slotY(int i) {
        if (this == ASSEMBLER) return i < 12 ? 84 + i / 6 * 18 : 93;
        if (this == ROUTE) return 101;
        if (this == STATION) return i == 0 ? 24 : 48;
        if (i >= in) return out == 1 ? 36 : 27 + (i - in) * 18;
        if (in <= 2) return 36;
        return 27 + i / 2 * 18;
    }

    /** Onde comeca o inventario do jogador na tela. */
    public int playerY() { return this == ASSEMBLER ? 136 : this == ROUTE ? 148 : 104; }
    public int tankX(int i) { return i < tanksIn ? 24 : 152 - (tanks() - 1 - i) * 18; }
}
