package dev.spacecraft.hangar;

import dev.spacecraft.life.ship.Fuel;
import dev.spacecraft.ship.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Provas da logica das naves, so no estudio. */
public class Checks {
    static final StringBuilder OUT = new StringBuilder();
    static int bad;
    static void ok(String what, boolean v, Object... seen) { if (!v) bad++; OUT.append(v ? "ok   " : "RUIM ").append(what).append(seen.length > 0 ? "  " + Arrays.toString(seen) : "").append('\n'); }
    static CompoundTag tag(String s) { try { return TagParser.parseTag(s); } catch (Exception e) { throw new RuntimeException(e); } }
    static ShipEntity ship(ServerPlayer p, String id, String parts, double dz) {
        ShipEntity s = ModShips.TYPES.get(id).get().create(p.serverLevel());
        s.setParts(tag(parts)); s.setPos(p.position().add(0, 0, dz)); p.serverLevel().addFreshEntity(s); s.setFuel(100000); return s;
    }
    static int count(ServerPlayer p, Item i) { return p.getInventory().countItem(i); }
    static void edit(ServerPlayer p, ShipEntity s, String parts) {
        IPayloadContext c = (IPayloadContext) java.lang.reflect.Proxy.newProxyInstance(Checks.class.getClassLoader(), new Class[] {IPayloadContext.class}, (o, m, a) -> m.getName().equals("player") ? p : null);
        Workshop.edit(new HangarNet.Edit(s.getId(), tag(parts)), c);
    }
    public static void run(ServerPlayer p) {
        OUT.setLength(0); bad = 0; List<ShipEntity> made = new ArrayList<>();
        try {
            p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent(); p.setPos(0, -60, 0); p.setYRot(180); p.setXRot(0);
            // 1 motor nuclear
            ShipEntity u = ship(p, "uirapuru", "{}", -14); made.add(u);
            ok("tanque de fabrica e antimateria", u.sheet().fluid().equals("antimatter_fuel") && !u.sheet().accepts("liquid_hydrogen"), u.sheet());
            int full = u.fuel(); double plain = u.sheet().cruise() * u.sheet().gain().cruise();
            Item nuc = PartItems.get("uirapuru", "engines", "nuclear"), twin = PartItems.get("uirapuru", "engines", "twin");
            edit(p, u, "{slots:{engines:\"nuclear\"}}");
            ok("sem a peca nada muda", u.sheet().fluid().equals("antimatter_fuel") && u.fuel() == full, u.fuel(), full);
            p.getInventory().add(new ItemStack(nuc));
            edit(p, u, "{slots:{engines:\"nuclear\"}}");
            ok("motor nuclear entrou e o antigo voltou", count(p, nuc) == 0 && count(p, twin) == 1, u.parts());
            ok("bebe so hidrogenio", u.sheet().fluid().equals("liquid_hydrogen") && u.sheet().accepts("liquid_hydrogen") && !u.sheet().accepts("antimatter_fuel") && !u.sheet().accepts("rocket_fuel"), u.sheet());
            ok("tanque esvaziado na troca", u.fuel() == 0, u.fuel());
            ok("alcance maior", u.sheet().cruise() * u.sheet().gain().cruise() > plain * 2, u.sheet().cruise() * u.sheet().gain().cruise() / plain);
            for (var e : Fuel.SHIPS.entrySet()) ok("hidrogenio recusado em " + e.getKey(), !e.getValue().accepts("liquid_hydrogen"));
            // 2 foguetes auxiliares
            Item charge = BuiltInRegistries.ITEM.get(ResourceLocation.parse("spacecraft:solid_booster"));
            ok("item da carga existe", charge != Items.AIR);
            ShipEntity b = ship(p, "uirapuru", "{slots:{belly:\"booster\"}}", 14); made.add(b);
            double empty = b.spec().thrust();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(charge, 2)); p.interactOn(b, InteractionHand.MAIN_HAND);
            ok("carga colocada com a mao", Booster.loaded(b.parts()) && count(p, charge) == 1, b.parts());
            p.interactOn(b, InteractionHand.MAIN_HAND); ok("cheio nao gasta outra", count(p, charge) == 1);
            ok("carregado empurra mais", b.spec().thrust() > empty * 1.3, empty, b.spec().thrust());
            Hangar.State st = new Hangar.State(); b.setPhase(ShipEntity.Phase.FLIGHT); b.setFuel(5000); Booster.tick(b, st); Vec3 home = b.position(); int f0 = b.fuel(), n = 0;
            while (Booster.loaded(b.parts()) && n++ < 3000) { b.setPos(b.position().add(0, 2, 0)); b.burn(1.7); Booster.tick(b, st); }
            ok("subida paga", b.fuel() == f0 && Math.abs(n * 2 - Booster.CLIMB) < 6, f0, b.fuel(), n * 2);
            b.burn(50); Booster.tick(b, st); ok("sem carga volta a gastar", b.fuel() <= f0 - 49, b.fuel());
            b.setPos(home); b.setPhase(ShipEntity.Phase.PARKED);
            p.getInventory().clearContent(); u.discard();
            // 3 armas pela oficina em todas
            for (String id : Parts.ships()) for (Parts.Slot k : Parts.slots(id)) for (String o : k.options()) if (!o.equals("none")) ok("item da peca " + id + " " + k.id() + " " + o, PartItems.get(id, k.id(), o) != null && PartItems.get(id, k.id(), o) != Items.AIR);
            ShipEntity h = ship(p, "hawk", "{}", -12); made.add(h);
            Item rail = PartItems.get("hawk", "gun", "rail"), las = PartItems.get("hawk", "gun", "laser"), swarm = PartItems.get("hawk", "pod", "swarm");
            p.getInventory().add(new ItemStack(rail)); p.getInventory().add(new ItemStack(swarm));
            edit(p, h, "{slots:{gun:\"rail\",pod:\"swarm\"}}");
            ok("armas trocadas", Arm.on("hawk", h.parts(), "gun") == Arm.RAIL && Arm.on("hawk", h.parts(), "pod") == Arm.SWARM && count(p, las) == 1 && count(p, rail) == 0 && count(p, swarm) == 0, h.parts());
            edit(p, h, "{slots:{gun:\"none\",pod:\"none\"}}");
            ok("armas tiradas", Arm.on("hawk", h.parts(), "gun") == null && count(p, rail) == 1 && count(p, swarm) == 1, h.parts());
            // 4 tiro de mao
            ShipEntity c = ship(p, "carcara", "{}", -40); made.add(c);
            var z = EntityType.PILLAGER.create(p.serverLevel()); z.setNoAi(true); z.setPos(c.position()); p.serverLevel().addFreshEntity(z); z.startRiding(c, true); c.positionRider(z);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, z.getBoundingBox().getCenter());
            float hull = c.hull(), life = z.getHealth(); c.hurt(p.damageSources().playerAttack(p), 10);
            ok("tiro de mao fura a nave", c.hull() < hull, hull, c.hull()); ok("e acerta quem esta dentro", z.getHealth() < life, life, z.getHealth());
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, c.position().add(4, 1, 1)); life = z.getHealth(); z.invulnerableTime = 0; c.hurt(p.damageSources().playerAttack(p), 10);
            ok("na asa nao acerta o piloto", z.getHealth() == life, life, z.getHealth());
            // 5 conserto da asa
            c.setParts(tag("{Hull:40f,Limbs:{wing_r:1.2f},Broken:{engine:0.5f}}")); double slow = c.spec().lowSpeed(); ShipDamage.second(c);
            ok("asa continua fora com casco pela metade", c.parts().contains("Limbs")); c.setHull(c.maxHull()); ShipDamage.second(c);
            ok("asa volta com casco cheio", !c.parts().contains("Limbs") && !c.parts().contains("Broken") && c.spec().lowSpeed() > slow, slow, c.spec().lowSpeed());
            // 6 nave guardada e solta de novo
            ItemStack it = c.asItem(); ok("nave no bolso guarda a ficha", !it.isEmpty() && Fuel.of(it) != null, it);
            z.discard();
        } catch (Throwable t) { bad++; var w = new java.io.StringWriter(); t.printStackTrace(new java.io.PrintWriter(w)); OUT.append(w.toString(), 0, Math.min(1500, w.toString().length())); }
        for (ShipEntity s : made) s.discard();
        p.setGameMode(GameType.CREATIVE); p.getInventory().clearContent();
        try { Files.writeString(Path.of("/home/user/ship/checks.txt"), (bad == 0 ? "TUDO OK\n" : bad + " RUINS\n") + OUT); } catch (Exception e) { e.printStackTrace(); }
    }
}
