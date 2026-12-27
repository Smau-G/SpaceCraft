package dev.spacecraft.life.machine;

import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.life.ship.Fuel;
import dev.spacecraft.life.ship.Vessel;
import dev.spacecraft.world.ModWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3d;

import java.util.List;

/** Mesa de trajetoria: desenha a rota ate outro mundo e recomenda o combustivel para a nave posta nela ou parada por perto. */
public class RouteEntity extends MachineEntity {
    public static final int PREV = 0, NEXT = 1, BACK = 2, PLOT = 3, TIME = 60;
    private String to = "";
    private boolean back = true, plotting;
    private int need = -1, tank, have = -1;
    private ItemStack ship = ItemStack.EMPTY;
    private String loaded = "";
    private double mass = 1;

    public RouteEntity(MachineKind k, BlockPos p, BlockState s) { super(k, p, s); }

    @Override protected boolean accepts(int slot, ItemStack st) { return Fuel.of(st) != null; }

    /** O mundo em que a mesa esta; no espaco, o mais proximo. */
    public static Body origin(Level l, BlockPos p) {
        if (l.dimension() == Level.OVERWORLD) return Universe.SOL.body("earth");
        if (l.dimension() != ModWorld.COSMOS) return null;
        return Universe.isSpace(p.getZ()) ? Universe.nearest(new Vector3d(p.getX(), p.getY(), p.getZ())) : Universe.surfaceAt(p.getX(), p.getZ());
    }

    private static List<Body> targets(Body from) {
        return from.system.bodies.stream().filter(b -> b != from && b.kind != Body.Kind.STAR && b.kind != Body.Kind.BELT).toList();
    }

    @Override protected void work(ServerLevel level) {
        Body from = origin(level, worldPosition);
        lit(plotting || need >= 0);
        if (from == null) { status = "route_unknown"; return; }
        List<Body> all = targets(from);
        if (all.isEmpty()) { status = "route_unknown"; return; }
        if (all.stream().noneMatch(b -> b.id.equals(to))) { to = all.getFirst().id; clear(); }
        if (level.getGameTime() % 10 == 0 || dirty) { dirty = false; find(level); }
        Fuel.Ship sheet = sheet();
        if (sheet == null) { clear(); status = "route_no_ship"; return; }
        tank = sheet.tank();
        if (plotting) {
            if (!energy.use(40)) { status = "no_power"; return; }
            status = "route_plotting";
            if (++progress < TIME) return;
            plotting = false;
            need = Fuel.advise(sheet, from, from.system.body(to), back, mass);
            level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.5f, 0.8f);
            setChanged();
        }
        status = need < 0 ? "route_ready" : "route_done";
    }

    /** A nave do espaco da mesa vale mais que a estacionada. */
    private void find(ServerLevel level) {
        ItemStack was = ship;
        String fuel = loaded;
        have = -1;
        loaded = "";
        ship = items.getStackInSlot(0);
        mass = ship.isEmpty() ? 1 : Fuel.mass.applyAsDouble(ship);
        if (ship.isEmpty()) {
            double best = Double.MAX_VALUE;
            for (Entity e : level.getEntities((Entity) null, new AABB(worldPosition).inflate(24), e -> e instanceof Vessel)) {
                double d = e.distanceToSqr(worldPosition.getCenter());
                if (d < best) { best = d; ship = ((Vessel) e).asItem(); have = ((Vessel) e).fuel(); loaded = ((Vessel) e).fuelId(); mass = ((Vessel) e).mass(); }
            }
        }
        if (!ItemStack.isSameItemSameComponents(was, ship) || !fuel.equals(loaded)) clear();
    }

    private Fuel.Ship sheet() {
        Fuel.Ship s = Fuel.of(ship);
        return s == null ? null : s.with(loaded);
    }

    private void clear() { need = -1; progress = 0; plotting = false; }

    @Override public void button(ServerPlayer p, int id) {
        Body from = origin(level, worldPosition);
        if (from == null) return;
        List<Body> all = targets(from);
        if (id == PREV || id == NEXT) {
            int at = 0;
            for (int i = 0; i < all.size(); i++) if (all.get(i).id.equals(to)) at = i;
            to = all.get(Math.floorMod(at + (id == NEXT ? 1 : -1), all.size())).id;
            clear();
        } else if (id == BACK) { back = !back; clear(); }
        else if (id == PLOT && !plotting && Fuel.of(ship) != null) { clear(); plotting = true; }
        setChanged();
    }

    @Override public CompoundTag gui() {
        CompoundTag t = super.gui();
        Body from = origin(level, worldPosition);
        t.putInt("m", TIME);
        t.putString("from", from == null ? "" : from.id);
        t.putString("to", to);
        t.putBoolean("back", back);
        t.putInt("need", need);
        t.putInt("tank", tank);
        t.putInt("have", have);
        Fuel.Ship sheet = sheet();
        t.putString("ship", sheet == null ? "" : BuiltInRegistries.ITEM.getKey(ship.getItem()).toString());
        t.putString("fuel", sheet == null ? "" : sheet.fluid());
        return t;
    }

    @Override protected void write(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.write(t, r, client); if (client) return;
        t.putString("to", to);
        t.putBoolean("back", back);
    }

    @Override protected void read(CompoundTag t, HolderLookup.Provider r, boolean client) {
        super.read(t, r, client); if (client) return;
        to = t.getString("to");
        back = !t.contains("back") || t.getBoolean("back");
    }
}
