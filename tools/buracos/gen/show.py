p='/home/user/mod/src/main/java/dev/spacecraft/client/sky/RiftScenes.java'; s=open(p).read()
s=s.replace('''        Scenes.ALL.put("rift:espaco",''','''        Scenes.ALL.put("rift:maquinas", MachineShow::new);
        Scenes.ALL.put("rift:espaco",''')
i=s.index("    /** Olha para o outro mundo, com ele")
s=s[:i]+'''    /** As maquinas de perto, ao lado de pecas do Create, e as duas estruturas inteiras. */
    private static final class MachineShow implements Scene {
        private static final int Y = 200;
        private record View(String name, double x, double y, double z, double tx, double ty, double tz, String... cmds) {}
        private static final View[] VIEWS = {
                new View("maq_blocos", 4.5, Y + 3.4, 8.5, 4.5, Y + 0.6, 0),
                new View("maq_coracao", 5.2, Y + 2.6, 3.6, 4.4, Y + 1.2, 0),
                new View("maq_incursor", 100 + 27, Y + 9, 23, 100, Y - 1, 0),
                new View("maq_incursor_dentro", 100 + 9, Y - 6, 12, 100, Y + 0.5, 0),
                new View("maq_incursor_cheio", 100 + 12, Y - 5.5, 14.5, 100, Y + 1, 0, "data merge block 100 " + Y + " 0 {charge:70000,fired:1b,whole:1b,drives:8,hearts:12}"),
                new View("maq_incursor_feixe", 100 + 44, Y - 4, 40, 100, Y + 16, 0, "incursao zerar", "incursao comecar", "incursao ir 0.55"),
                new View("maq_teleportador", 200 + 16, Y + 8, 27, 200, Y + 13, 0, "incursao zerar", "data merge block 200 " + Y + " 0 {charge:23000,fired:1b,whole:1b,drives:4}"),
                new View("maq_fantasma", 300 + 14, Y + 4, 20, 300, Y - 7, 0)};
        int i = -1, left = 0;

        @Override public boolean tick(int t, Minecraft mc) {
            if (t == 2) {
                for (String c : new String[] {"gamemode spectator", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "incursao zerar", "time set 3000", "weather clear",
                        "execute in minecraft:overworld run tp @s 100 " + (Y + 5) + " 20"}) Scene.command(c);
            }
            if (t == 120) {
                String on = "execute in minecraft:overworld ";
                Scene.command("fill -3 " + (Y - 1) + " -4 13 " + (Y - 1) + " 5 create:andesite_casing");
                String[] row = {"create:brass_casing", "spacecraft:resonance_drive[facing=south]", "create:rotation_speed_controller", "spacecraft:heart_pedestal", "spacecraft:heart_pedestal", "spacecraft:resonance_coil", "create:depot", "spacecraft:world_siphon", "spacecraft:world_displacer", "spacecraft:cataclysm_incursor"};
                for (int k = 0; k < row.length; k++) Scene.command("setblock " + k + " " + Y + " 0 " + row[k]);
                Scene.command("setblock 1 " + Y + " 1 create:shaft[axis=z]");
                Scene.command("setblock 7 " + (Y + 1) + " 0 create:shaft[axis=y]");
                heart(3, Y, 0, "mars");
                heart(4, Y, 0, "earth");
                Scene.command(on + "positioned 100 " + Y + " 0 run incursao construir incursor");
                Scene.command(on + "positioned 200 " + Y + " 0 run incursao construir teleportador");
                Scene.command(on + "positioned 300 " + Y + " 0 run incursao construir incursor");
                Scene.command("fill 280 " + (Y - 10) + " -20 320 " + (Y + 14) + " 0 air");
                Scene.command("setblock 300 " + Y + " 0 spacecraft:cataclysm_incursor");
                String[] w = {"mars", "moon", "venus", "europa", "earth", "titan", "io", "mercury", "pluto", "ceres", "phobos", "deimos"};
                int k = 0;
                for (var e : dev.spacecraft.rift.machine.Blueprint.INCURSOR.parts().entrySet())
                    if (e.getValue().is(dev.spacecraft.rift.machine.Machines.SOCKET.get())) heart(100 + e.getKey().getX(), Y + e.getKey().getY(), e.getKey().getZ(), w[k++ % 12]);
            }
            if (t < 300) return false;
            if (i >= 0 && i < VIEWS.length) {
                look(VIEWS[i]);
                if (VIEWS[i].name.equals("maq_fantasma") && mc.level.getBlockEntity(new net.minecraft.core.BlockPos(300, Y, 0)) instanceof dev.spacecraft.rift.machine.CoreEntity c) c.hintUntil = mc.level.getGameTime() + 40;
            }
            if (--left > 0) return false;
            if (left == 0 && i >= 0) { Scene.shot(VIEWS[i].name); return false; }
            if (left > -6) return false;
            if (++i >= VIEWS.length) return true;
            for (String c : VIEWS[i].cmds) Scene.command(c);
            look(VIEWS[i]);
            left = 170;
            return false;
        }

        private static void heart(int x, int y, int z, String world) {
            Scene.command("data merge block " + x + " " + y + " " + z + " {heart:{id:\\"spacecraft:world_heart\\",count:1,components:{\\"spacecraft:world\\":\\"" + world + "\\"}}}");
        }

        private static void look(View v) {
            var p = Minecraft.getInstance().player;
            double dx = v.tx + 0.5 - v.x, dy = v.ty + 0.5 - v.y, dz = v.tz + 0.5 - v.z;
            p.setPos(v.x, v.y - p.getEyeHeight(), v.z);
            p.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz))); p.yRotO = p.getYRot();
            p.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))); p.xRotO = p.getXRot();
        }
    }

'''+s[i:]
open(p,'w').write(s)
