package dev.spacecraft.rift;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import dev.spacecraft.SpaceCraft;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Buracos negros, buracos de minhoca e incursoes. */
@EventBusSubscriber(modid = SpaceCraft.ID)
public final class Rift {
    /** Copia do lado do cliente do que o servidor mandou, para contas que rodam nos dois lados. */
    static volatile double clientProgress, serverProgress;

    public static void clientProgress(double p) { clientProgress = p; }

    /** No cliente: ha um mundo a caminho. */
    public static boolean coming() { return clientProgress > 0; }

    private Rift() {}

    public static void init(IEventBus bus) {
        bus.addListener(RiftNet::register);
        dev.spacecraft.rift.machine.Machines.init(bus);
    }

    /** Multiplica o peso de tudo que cai no Overworld. */
    public static double weight(Level level) {
        if (level.dimension() != Level.OVERWORLD) return 1;
        double p = level.isClientSide ? clientProgress : serverProgress;
        return p <= 0 ? 1 : Approach.weight(p);
    }

    @SubscribeEvent static void tick(ServerTickEvent.Post e) {
        Incursion i = Incursion.get(e.getServer());
        i.tick(e.getServer());
        serverProgress = i.phase() == Incursion.Phase.APPROACH || i.phase() == Incursion.Phase.CONTACT ? i.progress() : 0;
    }

    @SubscribeEvent static void join(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, Incursion.get(p.server).state());
    }

    @SubscribeEvent static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("incursao").requires(s -> s.hasPermission(3))
                .then(Commands.literal("comecar").executes(c -> Incursion.get(c.getSource().getServer()).start(c.getSource().getServer().overworld()) ? 1 : 0))
                .then(Commands.literal("parar").executes(c -> { Incursion.get(c.getSource().getServer()).stop(c.getSource().getServer()); return 1; }))
                .then(Commands.literal("construir").then(Commands.argument("planta", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(new String[] {"incursor", "teleportador"}, b)).executes(c -> {
                    var plan = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "planta").equals("incursor") ? dev.spacecraft.rift.machine.Blueprint.INCURSOR : dev.spacecraft.rift.machine.Blueprint.GATE;
                    plan.build(c.getSource().getLevel(), net.minecraft.core.BlockPos.containing(c.getSource().getPosition()));
                    return 1;
                })))
                .then(Commands.literal("zerar").executes(c -> { Incursion.get(c.getSource().getServer()).reset(c.getSource().getServer()); return 1; }))
                .then(Commands.literal("ir").then(Commands.argument("parte", DoubleArgumentType.doubleArg(0, 1)).executes(c -> {
                    Incursion.get(c.getSource().getServer()).jump(c.getSource().getServer(), DoubleArgumentType.getDouble(c, "parte"));
                    return 1;
                })))
                .then(Commands.literal("tranco").executes(c -> { Incursion.get(c.getSource().getServer()).pulse(c.getSource().getServer(), 1); return 1; })));
    }
}
