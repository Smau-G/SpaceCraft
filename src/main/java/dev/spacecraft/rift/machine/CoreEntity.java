package dev.spacecraft.rift.machine;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.spacecraft.rift.Incursion;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Confere a estrutura, junta giro e, quando cheia, faz o que a maquina faz. */
public class CoreEntity extends BlockEntity implements IHaveGoggleInformation {
    /** Tres dias do Minecraft para o incursor e um para cada teleportador, com todos os eixos a 256 giros. */
    public static final int INCURSOR_TICKS = 72_000, GATE_TICKS = 24_000;
    private static final float FULL_SPEED = 256;

    public int charge, drives, hearts;
    public boolean whole, fired;
    /** So no cliente: mostrar a planta fantasma ate este tick do jogo. */
    public long hintUntil;
    /** So no cliente: os blocos fantasma da camada que falta. */
    public Map<BlockPos, BlockState> hint = Map.of();
    /** So no cliente: giro dos aneis. */
    public float spin, spinSpeed, lastSpin;
    /** So no cliente: 0 recolhido, 1 aneis abertos. */
    public float open, lastOpen;

    public CoreEntity(BlockPos p, BlockState s) { super(Machines.CORE_ENTITY.get(), p, s); }

    public Blueprint plan() { return getBlockState().getBlock() instanceof CoreBlock b ? b.plan : Blueprint.INCURSOR; }
    public int full() { return plan() == Blueprint.INCURSOR ? INCURSOR_TICKS : GATE_TICKS; }
    public float part() { return charge / (float) full(); }
    private int drivesNeeded() { return plan() == Blueprint.INCURSOR ? Blueprint.INCURSOR_DRIVES : Blueprint.GATE_DRIVES; }
    /** Ligada e juntando giro agora. */
    public boolean working() { return whole && !fired && drives == drivesNeeded() && (plan() == Blueprint.GATE || hearts == Blueprint.SOCKETS); }

    void tick() {
        if (level.isClientSide) {
            float want = fired ? 34 : whole ? 1.2F + (working() ? 5 + 20 * part() : 0) : 0;
            spinSpeed += (want - spinSpeed) * 0.02F;
            lastSpin = spin;
            lastOpen = open;
            open += ((whole ? 1 : 0) - open) * 0.03F;
            spin += spinSpeed;
            if (level.getGameTime() < hintUntil) hint();
            return;
        }
        ServerLevel l = (ServerLevel) level;
        if (l.getGameTime() % 20 == 0) check(l);
        if (!working()) return;
        if (charge < full()) {
            charge++;
            setChanged();
            if (l.getGameTime() % 40 == 0) l.playSound(null, worldPosition, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 4, 0.5F + 0.4F * part());
        }
    }

    /** A camada mais baixa que ainda tem buraco, e no maximo 220 blocos dela por vez. */
    private void hint() {
        if (level.getGameTime() % 10 == 0 || hint.isEmpty()) {
            hint = new java.util.LinkedHashMap<>();
            int y = Integer.MAX_VALUE;
            for (var e : plan().parts().entrySet()) {
                if (e.getKey().getY() > y || hint.size() >= 220) break;
                BlockPos p = worldPosition.offset(e.getKey());
                if (Blueprint.fits(e.getValue(), level.getBlockState(p))) continue;
                y = e.getKey().getY();
                hint.put(p, e.getValue());
            }
        }
        dev.spacecraft.client.rift.RiftMachines.ghosts(hint);
    }

    private void check(ServerLevel l) {
        boolean w = plan().missing(l, worldPosition).isEmpty();
        int d = 0;
        Set<String> worlds = new HashSet<>();
        for (var e : plan().parts().entrySet()) {
            BlockEntity b = e.getValue().hasBlockEntity() ? l.getBlockEntity(worldPosition.offset(e.getKey())) : null;
            if (b instanceof KineticBlockEntity k && k.getBlockState().getBlock() instanceof DriveBlock && Math.abs(k.getSpeed()) >= FULL_SPEED) d++;
            // doze coracoes de doze mundos diferentes: repetido nao conta
            if (b instanceof SocketBlock.Entity s && s.heart.has(Machines.WORLD.get())) worlds.add(s.heart.get(Machines.WORLD.get()));
        }
        boolean news = w != whole || d != drives || worlds.size() != hearts || charge > 0 && l.getGameTime() % 100 == 0;
        whole = w;
        drives = d;
        hearts = worlds.size();
        if (news) sync();
    }

    void sync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    void use(Player who) {
        if (level.isClientSide) {
            if (!whole) hintUntil = level.getGameTime() + 400;
            return;
        }
        ServerLevel l = (ServerLevel) level;
        Map<Block, Integer> missing = plan().missing(l, worldPosition);
        if (!missing.isEmpty()) {
            who.displayClientMessage(Component.translatable("gui.spacecraft.rift.missing").withStyle(ChatFormatting.GOLD), false);
            missing.forEach((b, n) -> who.displayClientMessage(Component.literal("  " + n + " x ").append(b.getName()), false));
            return;
        }
        if (fired) return;
        if (charge < full()) { status().forEach(c -> who.displayClientMessage(c, false)); return; }
        if (plan() == Blueprint.INCURSOR) startIncursion(l, who);
        else arm(l, who);
    }

    /** So agachado: nao ha volta, entao nao pode ser um clique sem querer. */
    private void startIncursion(ServerLevel l, Player who) {
        if (l.dimension() != Level.OVERWORLD) { who.displayClientMessage(Component.translatable("gui.spacecraft.rift.only_earth"), true); return; }
        if (!who.isShiftKeyDown()) { who.displayClientMessage(Component.translatable("gui.spacecraft.rift.sure").withStyle(ChatFormatting.DARK_RED), true); return; }
        if (hearts < Blueprint.SOCKETS || !Incursion.get(l.getServer()).start(l)) return;
        fired = true;
        for (var e : plan().parts().entrySet()) if (l.getBlockEntity(worldPosition.offset(e.getKey())) instanceof SocketBlock.Entity s) s.set(net.minecraft.world.item.ItemStack.EMPTY);
        l.playSound(null, worldPosition, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 20, 0.5F);
        sync();
    }

    private void arm(ServerLevel l, Player who) {
        String no = Incursion.get(l.getServer()).arm(l, worldPosition);
        if (no != null) { who.displayClientMessage(Component.translatable(no), true); return; }
        fired = true;
        l.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 12, 0.5F);
        sync();
    }

    private List<MutableComponent> status() {
        List<MutableComponent> out = new java.util.ArrayList<>();
        out.add(Component.translatable("gui.spacecraft.rift.charge", String.format("%.1f", part() * 100)).withStyle(ChatFormatting.GOLD));
        out.add(Component.translatable("gui.spacecraft.rift.drives", drives, drivesNeeded(), (int) FULL_SPEED).withStyle(drives == drivesNeeded() ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        if (plan() == Blueprint.INCURSOR) out.add(Component.translatable("gui.spacecraft.rift.hearts", hearts, Blueprint.SOCKETS).withStyle(hearts == Blueprint.SOCKETS ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        return out;
    }

    @Override public boolean addToGoggleTooltip(List<Component> out, boolean sneaking) {
        out.add(Component.literal("    ").append(getBlockState().getBlock().getName()));
        if (!whole) out.add(Component.literal("    ").append(Component.translatable("gui.spacecraft.rift.incomplete").withStyle(ChatFormatting.GRAY)));
        else status().forEach(c -> out.add(Component.literal("    ").append(c)));
        return true;
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        t.putInt("charge", charge); t.putInt("drives", drives); t.putInt("hearts", hearts); t.putBoolean("whole", whole); t.putBoolean("fired", fired);
    }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        charge = t.getInt("charge"); drives = t.getInt("drives"); hearts = t.getInt("hearts"); whole = t.getBoolean("whole"); fired = t.getBoolean("fired");
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
