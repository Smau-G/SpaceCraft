package dev.spacecraft.life.dev;

import dev.spacecraft.life.ship.Fuel;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.client.dev.Scene;
import dev.spacecraft.client.dev.Scenes;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Surface;
import dev.spacecraft.core.Universe;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.env.Air;
import dev.spacecraft.life.env.AirZone;
import dev.spacecraft.life.env.Vitals;
import dev.spacecraft.life.machine.AssemblerEntity;
import dev.spacecraft.life.machine.DistributorEntity;
import dev.spacecraft.life.machine.MachineBlock;
import dev.spacecraft.life.machine.MachineEntity;
import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.suit.Suit;
import dev.spacecraft.life.suit.SuitItem;
import dev.spacecraft.world.ModWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** ./gradlew runClient -Pcena=vida : monta uma base na Lua, confere cada sistema e fotografa. O resultado sai no log como [VIDA]. */
@EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class LifeScenes {
    @SubscribeEvent static void setup(FMLClientSetupEvent e) { Scenes.ALL.put("vida", () -> new Run("vida")); Scenes.ALL.put("morte", () -> new Run("morte")); Scenes.ALL.put("create", () -> new Run("create")); Scenes.ALL.put("vitrine", () -> new Run("vitrine")); Scenes.ALL.put("medir", () -> new Run("medir")); Scenes.ALL.put("tutoriais", () -> new Run("tutoriais")); }

    record Step(int delay, Consumer<Run> act) {}

    static final class Run implements Scene {
        final List<Step> steps = new ArrayList<>();
        int i, next = 5, ok, bad, x, y, z;
        ServerLevel l;
        ServerPlayer p;

        void then(int wait, Consumer<Run> act) { steps.add(new Step(wait, act)); }
        /** Roda na thread do servidor. */
        void srv(int wait, Runnable r) { then(wait, s -> Minecraft.getInstance().getSingleplayerServer().submit(r).join()); }
        void shot(int wait, String n) { then(wait, s -> Scene.shot("vida_" + n)); }
        void check(String what, boolean yes, Object info) {
            if (yes) ok++; else bad++;
            org.slf4j.LoggerFactory.getLogger("VIDA").info("[VIDA] {} {} ({})", yes ? "OK   " : "FALHA", what, info);
        }

        BlockPos at(int dx, int dy, int dz) { return new BlockPos(x + dx, y + dy, z + dz); }
        Block block(String id) { return BuiltInRegistries.BLOCK.get(SpaceCraft.id(id)); }
        void set(BlockPos b, BlockState s) { l.setBlock(b, s, 3); }
        void set(int dx, int dy, int dz, String id) { set(at(dx, dy, dz), block(id).defaultBlockState()); }
        MachineEntity put(int dx, int dy, int dz, MachineKind k, Direction f) {
            set(at(dx, dy, dz), LifeContent.MACHINES.get(k).get().defaultBlockState().setValue(MachineBlock.FACING, f));
            return (MachineEntity) l.getBlockEntity(at(dx, dy, dz));
        }
        MachineEntity m(int dx, int dy, int dz) { return (MachineEntity) l.getBlockEntity(at(dx, dy, dz)); }
        ItemStack st(String id, int n) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.contains(":") ? id : "spacecraft:" + id)), n); }
        void tp(double dx, double dy, double dz, float yaw, float pitch) { p.teleportTo(l, x + dx, y + dy, z + dz, yaw, pitch); }
        void wear(boolean on) {
            for (var e : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) p.setItemSlot(e, ItemStack.EMPTY);
            if (!on) return;
            p.setItemSlot(EquipmentSlot.HEAD, st("space_suit_helmet", 1));
            p.setItemSlot(EquipmentSlot.CHEST, LifeContent.charged((SuitItem) LifeContent.item("space_suit_chestplate")));
            p.setItemSlot(EquipmentSlot.LEGS, st("space_suit_leggings", 1));
            p.setItemSlot(EquipmentSlot.FEET, st("space_suit_boots", 1));
        }
        Vitals body() { return p.getData(LifeContent.VITALS); }
        void open(int dx, int dy, int dz) { p.openMenu(m(dx, dy, dz), at(dx, dy, dz)); }

        void click(int id) { Minecraft.getInstance().gameMode.handleInventoryButtonClick(Minecraft.getInstance().player.containerMenu.containerId, id); }
        ServerPlayer now() { return Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0); }
        void die() {
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(Items.DIAMOND, 7));
            p.hurt(p.damageSources().genericKill(), 9999);
        }
        long diamonds() { return l.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12), e -> e.getItem().is(Items.DIAMOND)).size(); }

        /** Voa a rota nos numeros: metade do caminho em mB, com o acelerador dado. */
        double fly(Fuel.Ship s, Body a, Body b, double throttle) {
            double way = a.pos.distance(b.pos) - a.radius - b.radius, step = s.cruise() * throttle / 20, sum = 0;
            for (double d = 0; d < way; d += step) sum += Fuel.burn(s, l, new Vec3(0, 160, -400000), new Vec3(step, 160, -400000), throttle, 0);
            for (Body c : new Body[]{a, b}) sum += (c == a ? 1 : 0) * (900 * c.gravity() + 300 * Math.min(1, c.pressure())) * s.tank() / 6000.0;
            return sum;
        }

        /** Mesa de trajetoria, morte no planeta e morte no espaco. */
        void route() {
            srv(1, () -> {
                Fuel.Ship s = Fuel.SHIPS.get("spacecraft:sparrow");
                Body e = Universe.SOL.body("earth"), m = Universe.SOL.body("moon");
                double calm = fly(s, e, m, 0.5) + fly(s, m, e, 0.5), wild = fly(s, e, m, 1) + fly(s, m, e, 1);
                int tip = Fuel.advise(s, e, m, true);
                check("voo calmo cabe no recomendado", calm < tip, (int) calm + " de " + tip);
                check("pisar fundo passa do recomendado e do tanque", wild > tip && wild > s.tank(), (int) wild + " de " + s.tank());
                tp(-1.5, 0, -1.5, 0, 25);
                put(-1, 0, 0, MachineKind.ROUTE, Direction.NORTH).energy.set(20000);
            });
            shot(20, "30_mesa");
            srv(5, () -> open(-1, 0, 0));
            then(10, s -> check("mesa sem nave avisa", Minecraft.getInstance().player.containerMenu instanceof dev.spacecraft.life.machine.MachineMenu q && q.machine.view.getString("s").equals("route_no_ship"), ""));
            srv(2, () -> m(-1, 0, 0).items.setStackInSlot(0, st("sparrow", 1)));
            then(20, s -> {});
            for (int k = 0; k < 5; k++) then(8, s -> { if (!view().getString("to").equals("earth")) click(1); });
            then(10, s -> click(3));
            shot(35, "31_mesa_calculando");
            then(50, s -> check("mesa recomenda da Lua ate a Terra", view().getInt("need") > 2000 && view().getInt("need") < 6000, view()));
            shot(20, "32_mesa_pronta");
            for (int k = 0; k < 8; k++) then(6, s -> { if (!view().getString("to").equals("jupiter")) click(1); });
            then(10, s -> click(3));
            shot(80, "33_mesa_longe");
            then(3, s -> Minecraft.getInstance().player.closeContainer());
            // morte no planeta
            srv(5, () -> { tp(0.5, 0, -12, 0, 0); die(); });
            srv(10, () -> check("no planeta os itens ficam", diamonds() > 0, diamonds()));
            then(30, s -> Minecraft.getInstance().player.respawn());
            srv(60, () -> {
                p = now();
                check("renasce no mesmo planeta", p.level() == l && Universe.surfaceAt(p.getX(), p.getZ()) == Universe.SOL.body("moon"), p.blockPosition());
                check("cai perto de onde morreu", p.blockPosition().distManhattan(at(0, 0, -12)) < 140, p.blockPosition().distManhattan(at(0, 0, -12)));
                check("tem traje para sair", !p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), p.getItemBySlot(EquipmentSlot.CHEST));
                pod = p.blockPosition();
            });
            shot(5, "34_capsula_dentro");
            srv(260, () -> {
                check("capsula tem ar depois do abrigo inicial", Air.breathable(l, p.blockPosition().above()) && p.getHealth() >= 20, p.getHealth());
                AirZone z = Air.zoneAt(l, p.blockPosition().above());
                check("capsula aquecida", z != null && Math.abs(z.temperature - 21) < 6, z == null ? "sem sala" : z.temperature);
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true; p.onUpdateAbilities();
                int far = 7, up = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pod.getX() + far, pod.getZ() - far);
                p.teleportTo(l, pod.getX() + far + 0.5, Math.max(up, pod.getY()) + 2, pod.getZ() - far + 0.5, 42, 22);
            });
            shot(30, "35_capsula_fora");
            // dia e noite: a hora da Lua anda, a temperatura acompanha
            srv(5, () -> {
                Body b = Universe.SOL.body("moon");
                BlockPos q = p.blockPosition().above(20);
                double lo = 999, hi = -999, start = p.server.overworld().getDayTime();
                long dusk = -1;
                for (int k = 0; k < 192; k++) {
                    p.server.overworld().setDayTime((long) start + k * 1000L);
                    double c = dev.spacecraft.life.env.Climate.at(l, q).temperature();
                    lo = Math.min(lo, c); hi = Math.max(hi, c);
                    double a = dev.spacecraft.life.env.Climate.sunHeight(l, q, b), n = dev.spacecraft.life.env.Climate.sunHeight(l, q, b, 1000);
                    if (dusk < 0 && a > 0.205 && n < 0.2) dusk = (long) start + k * 1000L;
                }
                check("a Lua vai de quase 120 a quase -150", lo < -140 && hi > 100, (int) lo + " a " + (int) hi);
                while (dev.spacecraft.life.env.Climate.sunHeight(l, q, b, 0) >= 0.2015 || dev.spacecraft.life.env.Climate.sunHeight(l, q, b, 200) >= 0.2015) { p.server.overworld().setDayTime(dusk); dusk += 20; if (dusk > start + 400000) break; }
                p.server.overworld().setDayTime(dusk - 100);
            });
            shot(150, "36_anoitecer");
            srv(5, () -> { p.server.overworld().setDayTime(p.server.overworld().getDayTime() + 60000); p.setGameMode(GameType.SURVIVAL); wear(true); });
            srv(2, () -> body().around = Double.NaN);
            srv(80, () -> check("noite da Lua esfria quem esta de traje simples", body().heat < 0 && body().heat > -40, body().heat + " a " + body().felt + " graus"));
            srv(5, () -> {
                // no chao: na gravidade da Lua quem ainda cai passa longe da lava
                int g = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ());
                p.teleportTo(l, p.getBlockX() + 0.5, g, p.getBlockZ() + 0.5, 0, 20);
                l.setBlockAndUpdate(new BlockPos(p.getBlockX(), g, p.getBlockZ() + 2), Blocks.LAVA.defaultBlockState());
            });
            srv(90, () -> check("lava por perto aquece", body().felt > -120, body().felt));
            // segunda morte por perto usa a mesma
            srv(5, () -> { p.teleportTo(l, pod.getX() + 20, pod.getY() + 5, pod.getZ(), 0, 0); for (var e : EquipmentSlot.values()) p.setItemSlot(e, ItemStack.EMPTY); die(); });
            then(30, s -> Minecraft.getInstance().player.respawn());
            srv(40, () -> { p = now(); check("segunda morte volta para a mesma capsula", p.blockPosition().distManhattan(pod) <= 1, p.blockPosition() + " " + pod); });
            // morte no espaco
            srv(5, () -> { Body b = Universe.SOL.body("moon"); p.teleportTo(l, b.pos.x + 400, 200, b.pos.z, 0, 0); });
            srv(20, this::die);
            srv(10, () -> check("no espaco os itens somem", diamonds() == 0, diamonds()));
            then(30, s -> Minecraft.getInstance().player.respawn());
            srv(80, () -> { p = now(); check("do espaco volta para a Terra", p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD && p.getInventory().countItem(Items.DIAMOND) == 0, p.level().dimension().location()); });
            then(5, s -> org.slf4j.LoggerFactory.getLogger("VIDA").info("[VIDA] FIM ok={} falhas={}", ok, bad));
        }
        BlockPos pod;
        net.minecraft.nbt.CompoundTag view() { return ((dev.spacecraft.life.machine.MachineMenu) Minecraft.getInstance().player.containerMenu).machine.view; }

        Run(String what) {
            srv(1, () -> {
                p = Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
                l = p.server.getLevel(ModWorld.COSMOS);
                Body moon = Universe.SOL.body("moon");
                x = (int) moon.originX(); z = (int) moon.originZ(); y = Surface.of(moon).height(0, 0) + 1;
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(l, x + 0.5, y + 1, z + 0.5, 0, 0);
            });
            then(1, s -> { Minecraft.getInstance().options.hideGui = false; Scene.command("time set 40000"); });
            if (what.equals("create")) { create(); return; }
            if (what.equals("vitrine")) { showcase(); return; }
            if (what.equals("medir")) { measure(); return; }
            if (what.equals("tutoriais")) { tutorials(); return; }
            srv(80, this::build);
            srv(60, () -> {
                tp(0.5, 0, -2.5, 0, 8);
                for (int a = 0; a < 2; a++) m(-3, 0, 2).tanks[0].fill(new FluidStack(LifeContent.OXYGEN_FLUID.get(), 8000), FluidAction.EXECUTE);
            });
            if (what.equals("morte")) { route(); return; }
            srv(200, () -> {
                AirZone a = zone();
                check("sala vedada", a.state() == AirZone.State.SEALED, a.state() + " volume " + a.volume());
                check("sala cheia de ar", a.pressure > 0.95, a.pressure);
                check("regulador segura 21 graus", Math.abs(a.temperature - 21) < 4, a.temperature);
                check("da para respirar dentro", Air.breathable(l, at(0, 1, 0)), "");
                check("nao da para respirar fora", !Air.breathable(l, at(0, 1, -12)), "");
                wear(false);
                p.setGameMode(GameType.SURVIVAL);
                p.setHealth(20);
            });
            srv(100, () -> check("vivo sem traje dentro da base", p.getHealth() >= 20 && body().air, p.getHealth()));
            shot(5, "01_sala_vedada");
            srv(10, () -> open(-3, 0, 2));
            shot(15, "02_tela_distribuidor");
            then(5, s -> Minecraft.getInstance().player.closeContainer());
            // furo
            srv(5, () -> { l.destroyBlock(at(4, 1, 0), false); tp(-1.5, 0, 0.5, -90, 5); });
            srv(40, () -> {
                AirZone a = zone();
                check("acha o vazamento", a.state() == AirZone.State.LEAKING && at(4, 1, 0).equals(a.leak()), a.state() + " " + a.leak() + " furo real " + at(4, 1, 0));
                check("ar caindo", a.pressure < 0.95 && a.pressure > 0, a.pressure);
            });
            shot(20, "03_vazamento");
            srv(5, () -> { p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, st("seal_patch", 1)); tp(1.5, 0, 0.5, -90, 5); });
            srv(5, () -> p.gameMode.useItem(p, l, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND));
            srv(60, () -> {
                check("remendo tapa o furo", l.getBlockState(at(4, 1, 0)).is(LifeContent.HULL.get()), l.getBlockState(at(4, 1, 0)));
                check("sala volta a vedar", zone().state() == AirZone.State.SEALED, zone().state());
            });
            // porta aberta continua vedando
            srv(5, () -> { var d = at(0, 0, -4); ((DoorBlock) LifeContent.AIRLOCK.get()).setOpen(null, l, l.getBlockState(d), d, true); l.scheduleTick(d, LifeContent.AIRLOCK.get(), 40); });
            srv(30, () -> check("escotilha aberta nao vaza", zone().state() == AirZone.State.SEALED, ""));
            srv(40, () -> check("escotilha fecha sozinha", !l.getBlockState(at(0, 0, -4)).getValue(DoorBlock.OPEN), l.getBlockState(at(0, 0, -4))));
            // fora, sem traje
            srv(5, () -> { p.setHealth(20); tp(0.5, 0, -12, 0, 0); });
            srv(150, () -> check("vacuo machuca sem traje", p.getHealth() < 20, p.getHealth()));
            shot(1, "04_sem_traje");
            srv(5, () -> { wear(true); p.setHealth(20); p.setAirSupply(300); });
            srv(100, () -> {
                Suit s = Suit.of(p);
                check("traje segura o vacuo", p.getHealth() >= 20, p.getHealth());
                check("traje gasta ar", s.oxygen() < 1200 && s.oxygen() > 1180, s.oxygen());
            });
            shot(5, "05_com_traje");
            srv(5, () -> tp(0.5, 0, -7.5, 180, 0));
            then(1, s -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            shot(20, "051_traje_de_frente");
            then(3, s -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            // cadeia de maquinas
            srv(5, () -> { p.setGameMode(GameType.CREATIVE); machines(); tp(19, 0, -7, 0, 12); });
            srv(440, () -> {
                check("gerador sem ar pede oxigenio", m(10, 0, 0).gui().getString("s").equals("no_oxygen"), m(10, 0, 0).gui().getString("s"));
                check("forno faz silicio", m(14, 0, 0).items.getStackInSlot(4).is(LifeContent.item("silicon")), m(14, 0, 0).items.getStackInSlot(4));
                check("refinaria faz polimero", m(16, 0, 0).items.getStackInSlot(2).is(LifeContent.item("polymer")), m(16, 0, 0).items.getStackInSlot(2));
                check("montador faz circuito", m(18, 0, 0).items.getStackInSlot(4).is(LifeContent.item("basic_circuit")), m(18, 0, 0).items.getStackInSlot(4));
                check("gelo vira agua e agua vira oxigenio pelo cano", m(24, 0, 0).tanks[0].getFluid().is(LifeContent.OXYGEN_FLUID.get()) , m(24, 0, 0).tanks[0].getFluid());
                check("estufa cultiva", m(26, 0, 0).gui().getInt("p") > 0, m(26, 0, 0).gui());
                check("energia chega pelo cabo", m(12, 0, 0).energy.getEnergyStored() > 0, m(12, 0, 0).energy.getEnergyStored());
            });
            shot(5, "06_maquinas");
            int n = 7;
            for (int[] c : new int[][]{{14, 0}, {20, 0}, {22, 0}, {10, 0}, {28, 0}}) {
                srv(5, () -> { tp(c[0] + 0.5, 0, -2, 0, 12); open(c[0], 0, 0); });
                shot(15, "1" + n++ + "_tela");
                then(3, s -> Minecraft.getInstance().player.closeContainer());
            }
            // hangar: o peito antigo passa modulo e ar para o novo
            srv(5, () -> {
                tp(16.5, 0, 4.2, 0, 10);
                var a = (AssemblerEntity) put(16, 0, 8, MachineKind.ASSEMBLER, Direction.NORTH);
                a.energy.set(200000);
                ItemStack old = LifeContent.charged((SuitItem) LifeContent.item("space_suit_chestplate"));
                old.set(LifeContent.MODULES, List.of("jet_module"));
                a.serverTick();
                for (int k = 0; k < 40 && !a.gui().getString("project").endsWith("explorer_suit_chestplate"); k++) a.button(p, AssemblerEntity.NEXT);
                a.items.setStackInSlot(0, old);
                String[] parts = {"carbon_fiber", "thermal_fabric", "advanced_circuit", "battery_cell", "pump"};
                for (int k = 0; k < parts.length; k++) a.items.setStackInSlot(k + 1, st(parts[k], 8));
                a.button(p, AssemblerEntity.START);
            });
            shot(330, "20_hangar");
            srv(5, () -> open(16, 0, 8));
            shot(15, "21_tela_hangar");
            then(3, s -> Minecraft.getInstance().player.closeContainer());
            srv(200, () -> {
                ItemStack out = m(16, 0, 8).items.getStackInSlot(12);
                check("hangar monta o traje explorador", out.is(LifeContent.item("explorer_suit_chestplate")), out);
                check("modulo passa para o traje novo", out.getOrDefault(LifeContent.MODULES, List.of()).contains("jet_module"), out.getComponentsPatch());
            });
            // peso: 200 maquinas e 1000 cabos
            srv(5, () -> {
                for (int a = 0; a < 20; a++) for (int b = 0; b < 60; b++) {
                    if (b % 6 == 5) { put(-30 - a, 6, b, MachineKind.ARC_FURNACE, Direction.NORTH).energy.set(40000); m(-30 - a, 6, b).items.setStackInSlot(0, st("iron_dust", 64)); }
                    else set(at(-30 - a, 6, b), LifeContent.CABLE.get().defaultBlockState());
                }
                put(-29, 6, 0, MachineKind.BATTERY, Direction.NORTH).energy.set(2_000_000);
            });
            srv(200, () -> check("200 maquinas e 1000 cabos sem travar", p.server.getAverageTickTimeNanos() < 25_000_000, p.server.getAverageTickTimeNanos() / 1000 + " us por tick"));
            then(5, s -> org.slf4j.LoggerFactory.getLogger("VIDA").info("[VIDA] FIM ok={} falhas={}", ok, bad));
        }

        AirZone zone() { return ((DistributorEntity) m(-3, 0, 2)).zone(); }

        void build() {
            for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) for (int h = -1; h <= 4; h++) {
                boolean wall = Math.abs(a) == 4 || Math.abs(b) == 4 || h == -1 || h == 4;
                boolean glass = h >= 1 && h <= 2 && (Math.abs(a) == 4 && Math.abs(b) <= 2 && b != 0 || b == 4 && Math.abs(a) <= 2);
                set(at(a, h, b), !wall ? Blocks.AIR.defaultBlockState() : glass ? LifeContent.WINDOW.get().defaultBlockState() : LifeContent.HULL.get().defaultBlockState());
            }
            BlockState d = LifeContent.AIRLOCK.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
            set(at(0, 1, -4), Blocks.AIR.defaultBlockState());
            l.setBlock(at(0, 0, -4), d, 2);
            l.setBlock(at(0, 1, -4), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
            set(0, 3, 0, "led_lamp"); set(-2, 3, 2, "led_lamp"); set(2, 3, 2, "led_lamp");
            put(-3, 0, 2, MachineKind.DISTRIBUTOR, Direction.NORTH);
            put(-1, 0, 2, MachineKind.THERMAL, Direction.NORTH);
            put(1, 0, 2, MachineKind.STATION, Direction.NORTH);
            put(3, 0, 2, MachineKind.BATTERY, Direction.NORTH).energy.set(2_000_000);
            put(-2, 0, 2, MachineKind.HYDROPONICS, Direction.NORTH);
            put(2, 0, 2, MachineKind.HYDROPONICS, Direction.NORTH);
            for (int a = -3; a <= 3; a++) set(a, 0, 3, "power_cable");
        }

        net.minecraft.world.level.block.entity.BlockEntity be(int a, int b, int c) { return l.getBlockEntity(at(a, b, c)); }
        BlockState made(String id, net.minecraft.world.level.block.state.properties.Property<Direction> prop, Direction d) {
            return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState().setValue(prop, d);
        }
        void creative(int a, int b, int c, Direction d, int rpm) {
            set(at(a, b, c), made("create:creative_motor", BlockStateProperties.FACING, d));
            ((com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity) be(a, b, c)).generatedSpeed.setValue(rpm);
        }

        /** Abre cada tutorial do Ponder e fotografa pelo caminho. */
        void tutorials() {
            for (String t : "novos".equals(System.getProperty("spacecraft.tutoriais", "")) ? new String[]{"barometer", "planetary_analyzer"} : new String[]{"barometer", "planetary_analyzer", "dynamo", "traction_motor", "refinery", "oxygen_distributor", "electrolyzer", "trajectory_table", "vehicle_assembler"}) {
                then(10, s -> net.createmod.catnip.gui.ScreenOpener.open(net.createmod.ponder.foundation.ui.PonderUI.of(SpaceCraft.id(t))));
                for (int k = 1; k <= 4; k++) shot(t.equals("oxygen_distributor") ? 115 : 85, "7_" + t + "_" + k);
                then(5, s -> Minecraft.getInstance().setScreen(null));
            }
            then(5, s -> org.slf4j.LoggerFactory.getLogger("VIDA").info("[VIDA] FIM ok={} falhas={}", ok, bad));
        }

        /** A ponte com o Create: dinamo, motor, eixo atras das maquinas, receitas e JEI. */
        /** Mostradores e Analisador, ao lado do velocimetro do Create. */
        void measure() {
            srv(60, () -> {
                for (int a = -9; a <= 9; a++) for (int b = -9; b <= 9; b++) for (int h = -1; h <= 6; h++) set(at(a, h, b), (h >= 0 ? Blocks.AIR : Blocks.SPRUCE_PLANKS).defaultBlockState());
                var gauge = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:speedometer")).defaultBlockState();
                creative(-5, 0, 1, Direction.NORTH, 64);
                set(at(-5, 0, 0), gauge.setValue(BlockStateProperties.FACING, Direction.UP).setValue(com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
                int i = 0;
                for (String d : new String[]{"barometer", "thermometer", "gravimeter", "radiometer"}) set(at(-4 + i++, 0, 0), block(d).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
                set(at(2, 0, 0), block("planetary_analyzer").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
                creative(2, 0, 1, Direction.NORTH, 256);
                set(at(4, 0, 0), block("planetary_analyzer").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                creative(4, 0, -1, Direction.SOUTH, 32);
                p.setItemSlot(EquipmentSlot.HEAD, st("create:goggles", 1));
                ((dev.spacecraft.life.probe.ScannerEntity) be(2, 0, 0)).items.insertItem(0, st("minecraft:paper", 2), false);
                tp(-2, 0, -2.6, 0, 25);
            });
            shot(80, "80_mostradores");
            srv(1, () -> {
                double g = ((dev.spacecraft.life.probe.DialEntity) be(-2, 0, 0)).value, a = ((dev.spacecraft.life.probe.DialEntity) be(-4, 0, 0)).value, t = ((dev.spacecraft.life.probe.DialEntity) be(-3, 0, 0)).value;
                check("mostradores leem a Lua", Math.abs(g - 0.17) < 0.02 && a == 0 && Math.abs(t) > 1, "g " + g + ", ar " + a + ", temperatura " + t);
            });
            srv(2, () -> tp(3, 0.2, -2.8, 0, 25)); shot(20, "81_analisador");
            srv(2, () -> tp(4, 0.6, -1.3, 0, 35)); shot(20, "85_analisador_perto");
            srv(2, () -> tp(2.5, 0.2, -1.8, 0, 40)); shot(150, "82_analisador_oculos");
            srv(2, () -> {
                var e = (dev.spacecraft.life.probe.ScannerEntity) be(2, 0, 0);
                check("analisador escreve o relatorio", e.work >= 1 && "moon".equals(e.items.getStackInSlot(1).get(LifeContent.REPORT.get())), e.work + " " + e.items.getStackInSlot(1));
                check("o de 32 RPM demora mais", ((dev.spacecraft.life.probe.ScannerEntity) be(4, 0, 0)).work < 0.5, ((dev.spacecraft.life.probe.ScannerEntity) be(4, 0, 0)).work);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, e.items.getStackInSlot(1).copy());
            });
            srv(2, () -> tp(4, 0.4, 2.8, 180, 25)); shot(20, "83_analisador_atras");
            for (String w : new String[]{"moon", "venus", "earth"}) for (int q = 0; q < 5; q++) {
                int page = q;
                then(3, x -> { if (page == 0) dev.spacecraft.life.client.ReportBook.open(dev.spacecraft.life.probe.Conditions.of(w)); else ((net.minecraft.client.gui.screens.inventory.BookViewScreen) Minecraft.getInstance().screen).setPage(page); });
                if (w.equals("moon") || q != 3) shot(6, "84_" + w + q);
            }
            then(5, x -> Minecraft.getInstance().setScreen(null));
            then(5, x -> org.slf4j.LoggerFactory.getLogger("VIDA").info("[VIDA] FIM ok={} falhas={}", ok, bad));
        }

        /** Nossas maquinas misturadas com as do Create, para achar o que destoa. */
        void showcase() {
            srv(60, () -> {
                for (int a = -9; a <= 14; a++) for (int b = -12; b <= 10; b++) for (int h = -1; h <= 9; h++)
                    set(at(a, h, b), (h >= 0 ? Blocks.AIR : Blocks.SPRUCE_PLANKS).defaultBlockState());
                var shaft = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:shaft")).defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
                // de frente: motor criativo, eixo, dinamo; motor de tracao, eixo, ventilador; caixa de engrenagens
                creative(-6, 0, 0, Direction.EAST, 32); set(at(-5, 0, 0), shaft);
                set(at(-4, 0, 0), LifeContent.DYNAMO.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
                set(-3, 0, 0, "power_cable");
                set(at(-2, 0, 0), LifeContent.MOTOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
                set(at(-1, 0, 0), shaft); set(at(0, 0, 0), made("create:encased_fan", BlockStateProperties.FACING, Direction.EAST));
                set(at(1, 0, 0), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:gearbox")).defaultBlockState());
                set(at(2, 0, 0), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:mechanical_mixer")).defaultBlockState());
                // costas das maquinas com eixo ao lado do eixo revestido do Create
                MachineKind[] k = {MachineKind.CIRCUITS, MachineKind.REFINERY, MachineKind.COLLECTOR, MachineKind.DISTRIBUTOR};
                for (int i = 0; i < k.length; i++) put(5 + i * 2, 0, 0, k[i], Direction.SOUTH);
                for (int i = 0; i < 3; i++) set(at(6 + i * 2, 0, 0), BuiltInRegistries.BLOCK.get(ResourceLocation.parse(i == 1 ? "create:brass_encased_shaft" : "create:andesite_encased_shaft")).defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
                creative(7, 0, -1, Direction.SOUTH, 48);
                put(-4, 0, 5, MachineKind.ASSEMBLER, Direction.NORTH);
                MachineKind[] all = {MachineKind.ROUTE, MachineKind.MELTER, MachineKind.THERMAL, MachineKind.HYDROPONICS, MachineKind.ARC_FURNACE, MachineKind.ELECTROLYZER, MachineKind.COMBUSTION, MachineKind.FUSION, MachineKind.BATTERY, MachineKind.TANK, MachineKind.STATION, MachineKind.SOLAR};
                for (int i = 0; i < all.length; i++) put(-7 + i, 0, 7, all[i], Direction.NORTH);
                p.setItemSlot(EquipmentSlot.HEAD, st("create:goggles", 1));
                p.getInventory().setItem(8, st("dynamo", 1)); p.getInventory().setItem(1, st("traction_motor", 1)); p.getInventory().setItem(2, st("create:creative_motor", 1)); p.getInventory().setItem(3, st("refinery", 1)); p.getInventory().setItem(4, st("create:gearbox", 1)); p.getInventory().setItem(5, st("create:encased_fan", 1));
                tp(-2.5, 0, -3.2, 0, 24);
            });
            shot(120, "60_fila");
            srv(5, () -> tp(-4.4, 0.1, -2.0, 0, 32)); shot(20, "61_dinamo");
            srv(5, () -> tp(-1.4, 0.1, -2.0, 0, 32)); shot(20, "62_motor");
            srv(5, () -> tp(-3.6, 1.4, 2.2, 160, 45)); shot(20, "63_dinamo_cima");
            srv(5, () -> tp(8.2, 0, -3.4, 0, 20)); shot(20, "64_costas");
            srv(5, () -> tp(5.3, 0, -1.9, 0, 32)); shot(20, "65_costas_perto");
            srv(5, () -> tp(10.8, 0, 3, 150, 20)); shot(20, "66_frente");
            // colocar com a mao encosta no eixo vizinho; a chave gira e recolhe
            srv(5, () -> {
                p.setGameMode(GameType.SURVIVAL);
                creative(-7, 0, -6, Direction.EAST, 32);
                var hit = new net.minecraft.world.phys.BlockHitResult(at(-6, -1, -6).getCenter(), Direction.UP, at(-6, -1, -6), false);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, st("refinery", 1));
                p.gameMode.useItemOn(p, l, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                var s = l.getBlockState(at(-6, 0, -6));
                check("maquina nasce encaixada no eixo vizinho", s.hasProperty(MachineBlock.FACING) && s.getValue(MachineBlock.FACING) == Direction.EAST, s);
            });
            srv(20, () -> {
                check("e ja gira", m(-6, 0, -6).getSpeed() != 0, m(-6, 0, -6).getSpeed());
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, st("create:wrench", 1));
                var top = new net.minecraft.world.phys.BlockHitResult(at(-6, 0, -6).getCenter().add(0, 0.5, 0), Direction.UP, at(-6, 0, -6), false);
                p.gameMode.useItemOn(p, l, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, top);
                check("chave gira a maquina sem abrir a tela", l.getBlockState(at(-6, 0, -6)).getValue(MachineBlock.FACING) == Direction.SOUTH && p.containerMenu == p.inventoryMenu, l.getBlockState(at(-6, 0, -6)));
                m(-6, 0, -6).items.setStackInSlot(0, st("minecraft:coal", 5));
                p.setShiftKeyDown(true);
                p.gameMode.useItemOn(p, l, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, top);
                p.setShiftKeyDown(false);
                check("agachado, a chave recolhe para o inventario", l.getBlockState(at(-6, 0, -6)).isAir() && p.getInventory().countItem(LifeContent.item("refinery")) == 2, p.getInventory().countItem(LifeContent.item("refinery")));
                p.setGameMode(GameType.CREATIVE);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);

            });
            srv(5, () -> tp(-4 + 0.5, 0, -2.2, 0, 36)); shot(40, "67_oculos_dinamo");
            srv(5, () -> tp(-2 + 0.5, 0, -2.2, 0, 36)); shot(40, "68_oculos_motor");
            srv(5, () -> tp(7.5, 0, 2.8, 180, 36)); shot(40, "69_oculos_refinaria");
            srv(5, () -> tp(-3.5, 0.6, 2.2, 0, 25)); shot(30, "70_hangar");
            srv(5, () -> tp(-4.5, 1.2, 4, 0, 28)); shot(20, "73_maquinas_a"); srv(5, () -> tp(1.5, 1.2, 4, 0, 28)); shot(20, "74_maquinas_b");
            then(5, x -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component.empty()) {
                @Override public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float pt) {
                    int k = 0;
                    for (String i : new String[]{"create:turntable", "refinery", "dynamo", "traction_motor"}) {
                        var it = st(i, 1);
                        List<net.minecraft.network.chat.Component> tip = new ArrayList<>(it.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(minecraft.level), minecraft.player, net.minecraft.world.item.TooltipFlag.NORMAL));
                        tip.addAll(1, com.simibubi.create.foundation.item.ItemDescription.create(it.getItem(), net.createmod.catnip.lang.FontHelper.Palette.STANDARD_CREATE).linesOnShift());
                        g.renderComponentTooltip(font, tip, k % 2 * 210, 20 + k / 2 * 170, it);
                        k++;
                    }
                }
            }));
            shot(20, "72_descricoes");
            then(3, x -> Minecraft.getInstance().setScreen(null));
            for (String s : new String[]{"polymer", "basic_circuit", "steel_ingot", "sparrow"}) {
                then(5, x -> dev.spacecraft.life.jei.LifeJei.show(st(s, 1)));
                shot(25, "71_jei_" + s);
                then(3, x -> Minecraft.getInstance().setScreen(null));
            }
            then(5, x -> org.slf4j.LoggerFactory.getLogger("VIDA").info("[VIDA] FIM ok={} falhas={}", ok, bad));
        }

        void create() {
            srv(60, () -> {
                for (int a = -9; a <= 12; a++) for (int b = -12; b <= 8; b++) for (int h = -1; h <= 9; h++)
                    set(at(a, h, b), (h >= 0 ? Blocks.AIR : (a + b) % 4 == 0 && b % 4 == 0 ? LifeContent.LAMP.get() : LifeContent.HULL.get()).defaultBlockState());
                // dinamo girado por um motor, cabo, bateria, motor de tracao e uma prensa do Create
                creative(-7, 0, 0, Direction.EAST, 64);
                set(at(-6, 0, 0), LifeContent.DYNAMO.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
                set(-5, 0, 0, "power_cable");
                put(-4, 0, 0, MachineKind.BATTERY, Direction.NORTH);
                set(-3, 0, 0, "power_cable");
                set(at(-2, 0, 0), LifeContent.MOTOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
                set(at(-1, 0, 0), made("create:encased_fan", BlockStateProperties.FACING, Direction.EAST));
                // maquinas com eixo atras, uma devagar e outra rapida
                MachineKind[] k = {MachineKind.CIRCUITS, MachineKind.REFINERY, MachineKind.COLLECTOR, MachineKind.DISTRIBUTOR};
                for (int i = 0; i < k.length; i++) {
                    put(3 + i * 2, 0, 0, k[i], Direction.NORTH);
                    set(at(3 + i * 2, 0, 1), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:shaft")).defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
                    creative(3 + i * 2, 0, 2, Direction.NORTH, i == 1 ? 128 : 64);
                }
                m(3, 0, 0).items.setStackInSlot(0, st("silicon_wafer", 2)); m(3, 0, 0).items.setStackInSlot(1, st("copper_wire", 8)); m(3, 0, 0).items.setStackInSlot(2, st("create:electron_tube", 8));
                m(5, 0, 0).items.setStackInSlot(0, st("minecraft:coal", 16)); m(5, 0, 0).tanks[0].fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 4000), FluidAction.EXECUTE);
                tp(-3.5, 0, -4.5, 0, 14);
            });
            srv(260, () -> {
                var d = (dev.spacecraft.life.kinetic.DynamoEntity) be(-6, 0, 0); var q = (dev.spacecraft.life.kinetic.MotorEntity) be(-2, 0, 0);
                check("dinamo gira e gera", Math.abs(d.getSpeed()) == 64 && d.rate() == 32, d.getSpeed() + " giros, " + d.rate() + " FE/t");
                check("energia chega na bateria", m(-4, 0, 0).energy.getEnergyStored() > 0 || q.energy.getEnergyStored() > 0, m(-4, 0, 0).energy.getEnergyStored() + " e " + q.energy.getEnergyStored());
                check("motor de tracao gira o ventilador do Create", Math.abs(((com.simibubi.create.content.kinetics.base.KineticBlockEntity) be(-1, 0, 0)).getSpeed()) == 32, ((com.simibubi.create.content.kinetics.base.KineticBlockEntity) be(-1, 0, 0)).getSpeed());
                check("montador roda so com o eixo", m(3, 0, 0).items.getStackInSlot(4).is(LifeContent.item("basic_circuit")), m(3, 0, 0).items.getStackInSlot(4) + " " + m(3, 0, 0).gui());
                check("refinaria a 128 giros anda em dobro", m(5, 0, 0).items.getStackInSlot(2).getCount() >= 4, m(5, 0, 0).items.getStackInSlot(2) + " " + m(5, 0, 0).gui());
                long ours = p.server.getRecipeManager().getRecipes().stream().filter(h -> h.id().getNamespace().equals("spacecraft")).count();
                check("receitas carregadas", ours >= 200, ours);
                for (String t : new String[]{"sequenced_assembly", "mechanical_crafting", "mixing", "pressing", "crushing", "compacting", "cutting"}) {
                    long n = p.server.getRecipeManager().getRecipes().stream().filter(h -> h.id().getNamespace().equals("spacecraft") && BuiltInRegistries.RECIPE_TYPE.getKey(h.value().getType()).toString().equals("create:" + t)).count();
                    check("receitas " + t, n > 0, n);
                }
            });
            shot(5, "40_dinamo_motor");
            srv(5, () -> tp(6.5, 0.5, 5.5, 180, 18));
            shot(30, "41_eixos_atras");
            srv(5, () -> tp(5.5, 0, -4.5, 0, 10));
            shot(30, "42_maquinas_frente");
            srv(5, () -> tp(-5.5, 0, -1.8, 20, 30));
            shot(30, "43_dinamo_perto");
            for (String s : new String[]{"pump", "arc_furnace", "steel_ingot", "basic_circuit", "electrolyzer", "sparrow", "oxygen_distributor"}) {
                then(5, x -> dev.spacecraft.life.jei.LifeJei.show(st(s, 1)));
                shot(25, "5_jei_" + s);
                then(3, x -> Minecraft.getInstance().setScreen(null));
            }
            then(5, x -> org.slf4j.LoggerFactory.getLogger("VIDA").info("[VIDA] FIM ok={} falhas={}", ok, bad));
        }

        void machines() {
            for (int a = 7; a <= 32; a++) for (int b = -14; b <= 12; b++) for (int h = -1; h <= 14; h++)
                set(at(a, h, b), (h >= 0 ? Blocks.AIR : (a + b) % 4 == 0 && b % 4 == 0 ? LifeContent.LAMP.get() : LifeContent.HULL.get()).defaultBlockState());
            MachineKind[] row = {MachineKind.COMBUSTION, MachineKind.THERMAL, MachineKind.ARC_FURNACE, MachineKind.REFINERY, MachineKind.CIRCUITS, MachineKind.MELTER, MachineKind.ELECTROLYZER, MachineKind.TANK, MachineKind.HYDROPONICS, MachineKind.STATION};
            for (int k = 0; k < row.length; k++) { put(10 + k * 2, 0, 0, row[k], Direction.NORTH); }
            for (int a = 10; a <= 28; a++) set(a, 0, 1, "power_cable");
            for (int a = 20; a <= 26; a++) set(a, 1, 0, "gas_pipe");
            put(9, 0, 1, MachineKind.BATTERY, Direction.NORTH).energy.set(2_000_000);
            for (int a = 0; a < 5; a++) put(22 + a, 0, 3, MachineKind.SOLAR, Direction.NORTH);
            m(10, 0, 0).items.setStackInSlot(0, st("minecraft:coal", 8));
            m(14, 0, 0).items.setStackInSlot(0, st("minecraft:quartz", 8)); m(14, 0, 0).items.setStackInSlot(1, st("minecraft:coal", 8));
            m(16, 0, 0).items.setStackInSlot(0, st("minecraft:coal", 8)); m(16, 0, 0).tanks[0].fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 2000), FluidAction.EXECUTE);
            m(18, 0, 0).items.setStackInSlot(0, st("silicon_wafer", 2)); m(18, 0, 0).items.setStackInSlot(1, st("copper_wire", 8)); m(18, 0, 0).items.setStackInSlot(2, st("create:electron_tube", 8));
            m(20, 0, 0).items.setStackInSlot(0, st("minecraft:ice", 16));
            m(26, 0, 0).items.setStackInSlot(0, st("minecraft:wheat_seeds", 8));
            ItemStack chest = LifeContent.charged((SuitItem) LifeContent.item("space_suit_chestplate"));
            chest.set(LifeContent.OXYGEN, 300);
            chest.set(LifeContent.MODULES, List.of("solar_module"));
            m(28, 0, 0).items.setStackInSlot(0, chest);
            m(28, 0, 0).items.setStackInSlot(1, st("jet_module", 1));
        }

        @Override public boolean tick(int t, Minecraft mc) {
            if (--next > 0) return false;
            if (i >= steps.size()) return true;
            try { steps.get(i).act.accept(this); } catch (Throwable e) { check("passo " + i, false, e); org.slf4j.LoggerFactory.getLogger("VIDA").error("[VIDA]", e); }
            i++;
            if (i < steps.size()) next = steps.get(i).delay;
            return false;
        }
    }
}
