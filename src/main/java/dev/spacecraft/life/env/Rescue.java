package dev.spacecraft.life.env;

import com.mojang.serialization.Codec;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Body;
import dev.spacecraft.core.Universe;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.machine.DistributorEntity;
import dev.spacecraft.life.machine.MachineBlock;
import dev.spacecraft.life.machine.MachineEntity;
import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.suit.SuitItem;
import dev.spacecraft.world.ModWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

import java.util.HashMap;
import java.util.Map;

/**
 * O que acontece depois da morte longe de casa. No espaco aberto os itens somem e a pessoa volta para a Terra.
 * Em um planeta ela acorda numa capsula de emergencia no mesmo planeta, com ar, calor e um traje gasto para buscar o que caiu.
 */
@EventBusSubscriber(modid = SpaceCraft.ID)
public final class Rescue {
    /** Ultima capsula de cada mundo, por id do corpo. */
    public static final Codec<Map<String, BlockPos>> CODEC = Codec.unboundedMap(Codec.STRING, BlockPos.CODEC).xmap(HashMap::new, m -> m);
    private static final int REUSE = 400;

    private Rescue() {}

    private static boolean lost(net.minecraft.world.entity.Entity e) {
        return e instanceof Player && e.level().dimension() == ModWorld.COSMOS && Universe.isSpace(e.getZ()) && !Air.breathable(e.level(), e.blockPosition());
    }

    @SubscribeEvent static void drops(LivingDropsEvent e) { if (lost(e.getEntity())) e.setCanceled(true); }
    @SubscribeEvent static void xp(LivingExperienceDropEvent e) { if (lost(e.getEntity())) e.setCanceled(true); }

    @SubscribeEvent
    static void where(PlayerRespawnPositionEvent e) {
        if (e.isFromEndFight() || !(e.getEntity() instanceof ServerPlayer p) || p.level().dimension() != ModWorld.COSMOS) return;
        DimensionTransition t = e.getDimensionTransition();
        ServerLevel cosmos = p.serverLevel(), home = p.server.overworld();
        if (Universe.isSpace(p.getZ())) {
            if (t.newLevel() == home) return;
            e.setDimensionTransition(new DimensionTransition(home, p, DimensionTransition.DO_NOTHING));
            e.setCopyOriginalSpawnPosition(true);
            return;
        }
        Body b = Universe.surfaceAt(p.getX(), p.getZ());
        if (b == null) return;
        // Cama numa base deste mesmo mundo: volta para casa.
        if (t.newLevel() == cosmos && !t.missingRespawnBlock() && Universe.surfaceAt(t.pos().x, t.pos().z) == b) return;
        BlockPos pod = pod(cosmos, p, b);
        e.setDimensionTransition(new DimensionTransition(cosmos, Vec3.atBottomCenterOf(pod.south()), Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
        e.setCopyOriginalSpawnPosition(true);
    }

    /** Roda depois de {@link #where}, ja com a pessoa nova no lugar. */
    @SubscribeEvent
    static void awake(PlayerEvent.PlayerRespawnEvent e) {
        if (e.isEndConquered() || !(e.getEntity() instanceof ServerPlayer p) || p.level().dimension() != ModWorld.COSMOS) return;
        p.setData(LifeContent.SHELTER, p.level().getGameTime() + 200);
        Body b = Universe.surfaceAt(p.getX(), p.getZ());
        BlockPos pod = b == null ? null : p.getData(LifeContent.PODS).get(b.id);
        if (pod == null || pod.distSqr(p.blockPosition()) > 16) return;
        suit(p);
        p.getLastDeathLocation().ifPresent(d -> p.sendSystemMessage(Component.translatable("message.spacecraft.pod", d.pos().getX(), d.pos().getY(), d.pos().getZ()).withStyle(ChatFormatting.GOLD)));
    }

    /** Traje da capsula: um quarto da vida util, meio tanque de ar. Nao substitui nada que a pessoa ainda vista. */
    private static void suit(ServerPlayer p) {
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            if (!p.getItemBySlot(s).isEmpty()) return;
        String[] ids = {"space_suit_helmet", "space_suit_chestplate", "space_suit_leggings", "space_suit_boots"};
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            SuitItem it = (SuitItem) LifeContent.item(ids[i]);
            ItemStack st = i == 1 ? LifeContent.charged(it) : new ItemStack(it);
            if (i == 1) {
                st.set(LifeContent.OXYGEN, st.getOrDefault(LifeContent.OXYGEN, 0) / 2);
                st.set(LifeContent.ENERGY, st.getOrDefault(LifeContent.ENERGY, 0) / 2);
            }
            st.setDamageValue(st.getMaxDamage() * 3 / 4);
            p.setItemSlot(slots[i], st);
        }
    }

    /** A capsula mais proxima desta pessoa, se ainda funciona; senao cai uma nova perto de onde ela morreu. */
    private static BlockPos pod(ServerLevel l, ServerPlayer p, Body b) {
        Map<String, BlockPos> mine = new HashMap<>(p.getData(LifeContent.PODS));
        BlockPos old = mine.get(b.id), died = p.blockPosition();
        if (old != null && old.distSqr(died) < REUSE * REUSE && l.getBlockEntity(old.offset(-1, 0, 3)) instanceof DistributorEntity d) {
            supply(l, old, d);
            return old;
        }
        BlockPos at = site(l, died);
        build(l, at);
        mine.put(b.id, at);
        p.setData(LifeContent.PODS, mine);
        return at;
    }

    /** O pedaco de chao mais plano entre alguns sorteados, longe do perigo que matou e perto o bastante para voltar a pe. */
    private static BlockPos site(ServerLevel l, BlockPos died) {
        BlockPos best = null;
        int score = Integer.MAX_VALUE;
        for (int i = 0; i < 14; i++) {
            double a = l.random.nextDouble() * Math.PI * 2, r = 36 + l.random.nextInt(30);
            int x = died.getX() + (int) (Math.cos(a) * r), z = died.getZ() + (int) (Math.sin(a) * r), lo = 999, hi = -999;
            boolean built = false;
            for (int dx = -3; dx <= 3; dx += 3) for (int dz = -2; dz <= 5; dz += 3) {
                l.getChunk(x + dx >> 4, z + dz >> 4);
                int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz);
                lo = Math.min(lo, y); hi = Math.max(hi, y);
                BlockPos top = new BlockPos(x + dx, y - 1, z + dz);
                BlockState s = l.getBlockState(top);
                built |= s.is(LifeContent.HULL.get()) || s.hasBlockEntity() || !s.getFluidState().isEmpty();
            }
            int sc = hi - lo + (built ? 1000 : 0);
            if (sc < score) { score = sc; best = new BlockPos(x, hi, z); }
        }
        return best;
    }

    /** at e o chao logo depois da porta, que fica ao norte. Por dentro 3 x 4 e 3 de altura. */
    public static void build(ServerLevel l, BlockPos at) {
        BlockState hull = LifeContent.HULL.get().defaultBlockState(), glass = LifeContent.WINDOW.get().defaultBlockState();
        for (int x = -2; x <= 2; x++) for (int z = -1; z <= 4; z++) for (int y = -1; y <= 3; y++) {
            boolean sx = Math.abs(x) == 2, sz = z == -1 || z == 4, sy = y == -1 || y == 3;
            BlockPos q = at.offset(x, y, z);
            if (sx && sz) { l.setBlock(q, y == 3 ? Blocks.AIR.defaultBlockState() : hull, 2); continue; }
            BlockState s = !(sx || sz || sy) ? Blocks.AIR.defaultBlockState()
                    : x == 0 && y == 3 && z == 1 ? LifeContent.LAMP.get().defaultBlockState()
                    : y == 1 && (sx && (z == 0 || z == 1) || z == 4 && x == 0) ? glass : hull;
            l.setBlock(q, s, 2);
        }
        // apoio ate o chao, para nao flutuar num barranco
        for (int x = -2; x <= 2; x += 4) for (int z = -1; z <= 4; z += 5) for (int y = -2; y > -12; y--) {
            BlockPos q = at.offset(x, y, z);
            if (!l.getBlockState(q).canBeReplaced()) break;
            l.setBlock(q, hull, 2);
        }
        // saida livre: um degrau de ar na frente da porta
        for (int x = -1; x <= 1; x++) for (int z = -4; z <= -2; z++) for (int y = 0; y <= 2; y++) l.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        BlockState door = LifeContent.AIRLOCK.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        l.setBlock(at.north(), door, 2);
        l.setBlock(at.north().above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
        machine(l, at.offset(0, 0, 3), MachineKind.BATTERY).energy.set(400_000);
        machine(l, at.offset(1, 0, 3), MachineKind.THERMAL);
        l.setBlock(at.offset(1, 0, 2), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), 3);
        supply(l, at, (DistributorEntity) machine(l, at.offset(-1, 0, 3), MachineKind.DISTRIBUTOR));
    }

    private static MachineEntity machine(ServerLevel l, BlockPos p, MachineKind k) {
        l.setBlock(p, LifeContent.MACHINES.get(k).get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH), 3);
        MachineEntity m = (MachineEntity) l.getBlockEntity(p);
        m.energy.set(m.energy.getMaxEnergyStored());
        return m;
    }

    private static void supply(ServerLevel l, BlockPos at, DistributorEntity d) {
        d.tanks[0].fill(new FluidStack(LifeContent.OXYGEN_FLUID.get(), d.tanks[0].getCapacity()), FluidAction.EXECUTE);
        d.energy.set(d.energy.getMaxEnergyStored());
        d.zone().pressure = 1;
        d.zone().temperature = Climate.COMFORT;
        if (!(l.getBlockEntity(at.offset(1, 0, 2)) instanceof BarrelBlockEntity c) || !c.isEmpty()) return;
        c.setItem(11, new ItemStack(LifeContent.item("oxygen_canister"), 3));
        c.setItem(12, new ItemStack(LifeContent.item("space_ration"), 6));
        c.setItem(13, new ItemStack(LifeContent.item("seal_patch"), 4));
        c.setItem(14, new ItemStack(Items.IRON_PICKAXE));
    }
}
