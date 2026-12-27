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

    /** Posicoes da tela. O fundo de textures/gui/maquina/<id>.png ja traz tudo desenhado nestes mesmos lugares (telas.py). */
    private boolean wide() { return in > 2 || in == 2 && tanksIn == 0; }
    public int arrowX() { return this == ASSEMBLER ? 128 : wide() ? 122 : 104; }
    public int slotX(int i) {
        if (this == ASSEMBLER) return i < 12 ? 18 + i % 6 * 18 : 162;
        if (this == ROUTE) return 206;
        if (this == STATION) return i == 0 ? 100 : i == 1 ? 82 : 118;
        if (i >= in) return arrowX() + 31;
        return in == 2 && !wide() ? 82 : 82 + i % 2 * 18;
    }

    public int slotY(int i) {
        if (this == ASSEMBLER) return i < 12 ? 84 + i / 6 * 18 : 94;
        if (this == ROUTE) return 56;
        if (this == STATION) return i == 0 ? 24 : 51;
        if (this == COMBUSTION || this == FUSION) return 29;
        if (i >= in) return out == 1 ? 40 : 31 + (i - in) * 18;
        if (in == 1 || in == 2 && wide()) return 40;
        return 31 + (in == 2 ? i : i / 2) * 18;
    }

    public int width() { return this == ROUTE ? 310 : 196; }
    /** Onde comeca o inventario do jogador na tela. */
    public int playerX() { return 18; }
    public int playerY() { return this == ASSEMBLER ? 142 : this == ROUTE ? 140 : 109; }
    /** Canto do tubo de vidro; o liquido fica 3 para dentro e 4 abaixo da tampa. */
    public int tankX(int i) { return this == TANK ? 58 : i < tanksIn ? 56 : 168 - (tanks() - 1 - i) * 22; }
    public int tankWidth() { return this == TANK ? 80 : 20; }
}
