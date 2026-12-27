package dev.spacecraft.fuel;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * As maquinas de combustivel. Cada uma ocupa varios blocos do mesmo tipo; a geometria vem de spacecraft/fuel_machines.json,
 * gerado junto com os modelos, com a frente voltada para o norte e as medidas em pixels.
 */
public enum FuelMachine {
    PUMPJACK(0, 2, 8000, 0, 8), DISTILLATION_TOWER(1, 4, 8000, 0, 0), CHEMICAL_REACTOR(2, 2, 8000, 3, 8), CRYOGENIC_PLANT(1, 2, 8000, 0, 16),
    CRYOGENIC_SPHERE(1, 0, 256_000, 0, 0), FUEL_TOWER(2, 1, 16_000, 0, 4), COMBUSTION_ENGINE(1, 0, 4000, 0, 0);

    /** Uma boca de cano: a parte onde fica e a face por onde o cano entra. */
    public record Port(int part, Direction face) {}
    /** Visor de vidro: face, centro na horizontal, base, plano da parede, altura e o tanque que aparece. */
    public record Window(Direction face, float x, float y, float plane, float height, int tank) {}
    public record Gauge(Direction face, float plane, float y, float x, int tank) {}

    public final String id = name().toLowerCase(Locale.ROOT);
    public final int inputs, outputs, capacity, slots;
    /** Esforco do Create por rpm; 0 nao usa rotacao. */
    public final double impact;
    public final Vec3i size;
    public final List<Vec3i> cells = new ArrayList<>();
    public final int controller;
    /** Lado do eixo, com a maquina voltada para o norte; null se nao tiver eixo. */
    public final Direction shaft;
    public final List<Port> in = new ArrayList<>(), out = new ArrayList<>();
    public final List<Window> windows = new ArrayList<>();
    public final List<Gauge> gauges = new ArrayList<>();
    private final List<AABB> boxes = new ArrayList<>();
    private final VoxelShape[][] shapes;

    FuelMachine(int inputs, int outputs, int capacity, int slots, double impact) {
        this.inputs = inputs;
        this.outputs = outputs;
        this.capacity = capacity;
        this.slots = slots;
        this.impact = impact;
        JsonObject o = Geometry.ALL.getAsJsonObject(id);
        size = vec(o.getAsJsonArray("size"));
        o.getAsJsonArray("cells").forEach(c -> cells.add(vec(c.getAsJsonArray())));
        controller = o.get("controller").getAsInt();
        shaft = Direction.byName(o.get("shaft").getAsString());
        o.getAsJsonArray("inputs").forEach(e -> in.add(port(e.getAsJsonObject())));
        o.getAsJsonArray("outputs").forEach(e -> out.add(port(e.getAsJsonObject())));
        o.getAsJsonArray("boxes").forEach(e -> {
            JsonArray b = e.getAsJsonArray();
            boxes.add(new AABB(b.get(0).getAsDouble() / 16, b.get(1).getAsDouble() / 16, b.get(2).getAsDouble() / 16, b.get(3).getAsDouble() / 16, b.get(4).getAsDouble() / 16, b.get(5).getAsDouble() / 16));
        });
        o.getAsJsonArray("windows").forEach(e -> {
            JsonObject w = e.getAsJsonObject();
            windows.add(new Window(Direction.byName(w.get("face").getAsString()), w.get("x").getAsFloat(), w.get("y").getAsFloat(), w.get("plane").getAsFloat(), w.get("height").getAsFloat(), w.get("tank").getAsInt()));
        });
        o.getAsJsonArray("gauges").forEach(e -> {
            JsonObject g = e.getAsJsonObject();
            gauges.add(new Gauge(Direction.byName(g.get("face").getAsString()), g.get("plane").getAsFloat(), g.get("y").getAsFloat(), g.get("x").getAsFloat(), g.get("tank").getAsInt()));
        });
        shapes = new VoxelShape[4][cells.size()];
    }

    private static Vec3i vec(JsonArray a) { return new Vec3i(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()); }
    private static Port port(JsonObject o) { return new Port(o.get("part").getAsInt(), Direction.byName(o.get("face").getAsString())); }

    /** Quanto girar a estrutura, que e descrita voltada para o norte. */
    public static Rotation turn(Direction facing) {
        return switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** A celula do canto (0,0,0) girada serve de origem; daqui sai a posicao de qualquer parte. */
    public BlockPos at(BlockPos known, int knownPart, int part, Direction facing) {
        return known.offset(new BlockPos(cells.get(part).subtract(cells.get(knownPart))).rotate(turn(facing)));
    }

    /** Posicao de uma parte quando o bloco clicado fica no meio da frente, no chao. */
    public BlockPos place(BlockPos clicked, int part, Direction facing) {
        return clicked.offset(new BlockPos(cells.get(part).subtract(new Vec3i(size.getX() / 2, 0, 0))).rotate(turn(facing)));
    }

    /** Entrada (0, 1...) ou saida (100, 101...) desta face, ou -1 se nao ha boca ali. */
    public int portAt(int part, Direction worldSide, Direction facing) {
        for (int i = 0; i < in.size(); i++) if (in.get(i).part == part && turn(facing).rotate(in.get(i).face) == worldSide) return i;
        for (int i = 0; i < out.size(); i++) if (out.get(i).part == part && turn(facing).rotate(out.get(i).face) == worldSide) return 100 + i;
        return -1;
    }

    /** Se esta parte tem boca de cano ou aceita funil. */
    public boolean opens(int part) { return slots > 0 || in.stream().anyMatch(q -> q.part == part) || out.stream().anyMatch(q -> q.part == part); }

    public VoxelShape shape(int part, Direction facing) {
        int f = facing.get2DDataValue();
        if (shapes[f][part] == null) {
            Vec3i c = cells.get(part);
            VoxelShape s = Shapes.empty();
            for (AABB b : boxes) {
                double x0 = Math.max(0, b.minX - c.getX()), y0 = Math.max(0, b.minY - c.getY()), z0 = Math.max(0, b.minZ - c.getZ());
                double x1 = Math.min(1, b.maxX - c.getX()), y1 = Math.min(1, b.maxY - c.getY()), z1 = Math.min(1, b.maxZ - c.getZ());
                if (x1 - x0 < 1e-3 || y1 - y0 < 1e-3 || z1 - z0 < 1e-3) continue;
                s = Shapes.joinUnoptimized(s, switch (facing) {
                    case EAST -> Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1);
                    case SOUTH -> Shapes.box(1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0);
                    case WEST -> Shapes.box(z0, y0, 1 - x1, z1, y1, 1 - x0);
                    default -> Shapes.box(x0, y0, z0, x1, y1, z1);
                }, BooleanOp.OR);
            }
            shapes[f][part] = s.optimize();
        }
        return shapes[f][part];
    }

    private static final class Geometry {
        static final JsonObject ALL;
        static {
            try (var in = new InputStreamReader(FuelMachine.class.getResourceAsStream("/spacecraft/fuel_machines.json"), StandardCharsets.UTF_8)) {
                ALL = JsonParser.parseReader(in).getAsJsonObject();
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
    }
}
