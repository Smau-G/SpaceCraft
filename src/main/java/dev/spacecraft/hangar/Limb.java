package dev.spacecraft.hangar;

import java.util.Locale;
import net.minecraft.nbt.CompoundTag;

/** Pedacos que um tiro arranca. Guardados em parts.Limbs: 0 inteiro, 1 perdido. Voltam quando o casco e refeito por inteiro. */
public enum Limb {
    WING_R, WING_L, TAIL_R, TAIL_L;

    /** Quanto do casco inteiro um pedaco aguenta antes de se soltar. */
    static final float TOUGH = 0.24F;

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public boolean wing() { return this == WING_R || this == WING_L; }
    public boolean torn(CompoundTag parts) { return parts.contains("Limbs") && parts.getCompound("Limbs").getFloat(id()) >= 1; }

    static int count(CompoundTag parts, boolean wings) {
        int n = 0;
        if (parts.contains("Limbs")) for (Limb l : values()) if (l.wing() == wings && l.torn(parts)) n++;
        return n;
    }
}
