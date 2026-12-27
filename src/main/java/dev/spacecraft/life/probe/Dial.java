package dev.spacecraft.life.probe;

import com.simibubi.create.foundation.utility.CreateLang;
import dev.spacecraft.life.env.AirZone;
import dev.spacecraft.life.env.Air;
import dev.spacecraft.life.env.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** Os quatro instrumentos de ponteiro. Dentro de uma sala vedada, pressao e temperatura sao as da sala. */
public enum Dial {
    BAROMETER("barometer") {
        @Override double read(Climate c, AirZone room) { return room != null ? room.pressure : c.pressure(); }
        /** Escala de dez em dez: vacuo no comeco, Terra no meio, Venus no fim. */
        @Override public float needle(double v) { return v <= 0.001 ? 0 : (float) Mth.clamp(0.5 + Math.log10(v) / 4, 0.03, 1); }
        @Override public MutableComponent text(double v) { return number(v).append(unit()); }
    },
    THERMOMETER("thermometer") {
        @Override double read(Climate c, AirZone room) { return room != null && !Double.isNaN(room.temperature) ? room.temperature : c.temperature(); }
        @Override public float needle(double v) { return (float) (v < 21 ? Math.max(0, 0.5 * (v + 230) / 251) : Math.min(1, 0.5 + 0.5 * (v - 21) / 450)); }
        @Override public MutableComponent text(double v) { return Component.literal(String.valueOf(Math.round(v))).append(unit()); }
    },
    GRAVIMETER("gravimeter") {
        @Override double read(Climate c, AirZone room) { return c.gravity(); }
        @Override public float needle(double v) { return (float) Math.min(1, v / 2); }
        @Override public MutableComponent text(double v) { return number(v).append(unit()); }
    },
    RADIOMETER("radiometer") {
        @Override double read(Climate c, AirZone room) { return c.radiation(); }
        @Override public float needle(double v) { return (float) Math.min(1, v / 3); }
        @Override public MutableComponent text(double v) { return Component.translatable("gui.spacecraft.radiation." + Mth.clamp((int) Math.ceil(v - 0.05), 0, 3)); }
    };

    public final String id;
    Dial(String id) { this.id = id; }

    abstract double read(Climate c, AirZone room);
    /** 0 a 1 no mostrador. */
    public abstract float needle(double v);
    public abstract MutableComponent text(double v);

    MutableComponent unit() { return Component.translatable("gui.spacecraft.unit." + id); }

    public double read(Level l, BlockPos p) {
        AirZone room = Air.zonesAt(l, p).stream().findFirst().orElse(null);
        for (var d : net.minecraft.core.Direction.values()) if (room == null) room = Air.zonesAt(l, p.relative(d)).stream().findFirst().orElse(null);
        return read(Climate.at(l, p), room != null && room.state() == AirZone.State.SEALED ? room : null);
    }

    static MutableComponent number(double v) { return Component.literal(CreateLang.number(v < 0.1 ? Math.round(v * 1000) / 1000.0 : v < 10 ? Math.round(v * 100) / 100.0 : Math.round(v)).string()); }
}
