package dev.spacecraft.alien.entity;

import dev.spacecraft.creature.Steps;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Catadores de sucata: juntam o que esta no chao, consertam o que esta quebrado e, se voce der as costas, levam uma coisa da mochila. */
public class Tchip extends Folk {
    /** Quem sabe consertar uma nave registra aqui; recebe o mecanico e a nave e responde se ainda faltava conserto. */
    public static final List<BiPredicate<Tchip, Entity>> REPAIRS = new ArrayList<>();

    private ItemStack loot = ItemStack.EMPTY;
    private int cool = 200, away;
    @Nullable private Entity job;

    public Tchip(EntityType<? extends Alien> type, Level level) { super(type, level); }

    public ItemStack loot() { return loot; }
    public String debug() { return "saque " + loot + " espera " + cool + " fuga " + away; }

    /** Orelhas em pe quando tem algo interessante por perto. */
    @Override protected float openness() { return state() == IDLE && getTarget() == null ? customer != null ? 1 : 0.4F : 1; }

    @Override
    protected void customServerAiStep() {
        clocks();
        if (cool > 0) cool--;
        LivingEntity foe = getTarget();
        if (state() == STRIKE) { blow(foe, 9, 20, 2.2, 0.9, 0.35); return; }
        if (state() == HURL) { if (stateTime == 6) snatch(); if (stateTime > 12) setState(IDLE); return; }
        if (foe != null) {
            if (!foe.isAlive() || distanceTo(foe) > 28 || foe instanceof Player p && !Steps.prey(p)) setTarget(null);
            else if (is("boss")) { if (distanceTo(foe) < 3 && cool <= 0) { cool = 22; getNavigation().stop(); setState(STRIKE); sound("strike", 1.2F, 1); } else if (tickCount % 8 == 0) getNavigation().moveTo(foe, 1.3); return; }
            else { setState(IDLE); fleeFrom(foe, 1.7); return; }
        }
        if (!loot.isEmpty() && away > 0) {   // correu com o que pegou; depois de um tempo acalma e fica exibindo
            away--;
            Player p = level().getNearestPlayer(this, 22);
            if (p != null) fleeFrom(p, 1.7); else away = Math.min(away, 40);
            return;
        }
        if (is("mechanic") && mend()) return;
        if (is("thief") && loot.isEmpty() && cool <= 0 && prowl()) return;
        if (is("scavenger") && gather()) return;
        if (attend(6, 40)) return;
        if (getNavigation().isDone() && random.nextInt(70) == 0) wander(11, is("thief") ? 0.9 : 0.7);
    }

    /** Vem por tras, na ponta do pe. Se a vitima olhar, ele disfarca. */
    private boolean prowl() {
        Player p = nearestPrey(18);
        if (p == null || angryAt(p) || pocket(p) < 0) return false;
        double look = p.getViewVector(1).dot(position().subtract(p.getEyePosition()).normalize());
        if (look > 0.5) { if (state() != ALERT) { getNavigation().stop(); setState(ALERT); } getLookControl().setLookAt(getX() + Math.sin(tickCount * 0.1), getY() + 5, getZ() + Math.cos(tickCount * 0.1)); return true; }
        if (state() == ALERT) setState(IDLE);
        if (distanceTo(p) < 1.7) { getNavigation().stop(); face(p.getX(), p.getZ(), 40); setState(HURL); return true; }
        Vec3 back = p.position().subtract(p.getViewVector(1).multiply(1, 0, 1).normalize().scale(1.3));
        if (distanceTo(p) < 4.5) { getNavigation().stop(); getMoveControl().setWantedPosition(back.x, back.y, back.z, 0.75); }   // o caminho por blocos para cedo demais: o fim e em linha reta
        else if (tickCount % 5 == 0) walkTo(back, distanceTo(p) > 7 ? 1.2 : 0.75);
        return true;
    }

    /** So mexe na parte de dentro da mochila: nunca na barra rapida, na armadura ou na outra mao. */
    private int pocket(Player p) {
        Inventory v = p.getInventory();
        List<Integer> full = new ArrayList<>();
        for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++) if (!v.getItem(i).isEmpty()) full.add(i);
        return full.isEmpty() ? -1 : full.get(random.nextInt(full.size()));
    }

    private void snatch() {
        Player p = nearestPrey(2.6);
        int slot = p == null ? -1 : pocket(p);
        cool = 2400;
        if (slot < 0) return;
        ItemStack all = p.getInventory().getItem(slot);
        loot = all.split(Math.min(all.getCount(), 8));
        p.getInventory().setChanged();
        away = 260;
        setPersistenceRequired();   // nunca some levando coisa dos outros
        setItemInHand(InteractionHand.OFF_HAND, loot);
        level().playSound(null, blockPosition(), SoundEvents.ITEM_PICKUP, getSoundSource(), 0.7F, 0.7F);
        sound("laugh", 1, 1);
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("alien.spacecraft.tchip.stole", loot.getHoverName()), true);
    }

    private void giveBack() {
        if (loot.isEmpty()) return;
        spawnAtLocation(loot);
        loot = ItemStack.EMPTY;
        setItemInHand(InteractionHand.OFF_HAND, loot);
        away = 0;
        cool = 6000;
    }

    /** Anda ate um item caido, examina e guarda. */
    private boolean gather() {
        if (tickCount % 10 != 0 && job == null) return false;
        if (!(job instanceof ItemEntity) || job.isRemoved()) {
            job = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(12, 4, 12), i -> !i.hasPickUpDelay() && i.getAge() > 100).stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (state() == ALERT) setState(IDLE);
        }
        if (!(job instanceof ItemEntity i)) return false;
        if (distanceTo(i) > 1.5) { if (getNavigation().isDone() || tickCount % 10 == 0) if (!getNavigation().moveTo(i, 1.15)) job = null; return true; }
        getNavigation().stop();
        if (state() != ALERT) { setState(ALERT); return true; }
        if (stateTime == 18) {
            particlesOf(i.getItem());
            level().playSound(null, blockPosition(), SoundEvents.BUNDLE_INSERT, getSoundSource(), 0.8F, 1);
            if (loot.isEmpty()) { loot = i.getItem().copy(); setPersistenceRequired(); i.discard(); }
            else if (ItemStack.isSameItemSameComponents(loot, i.getItem()) && loot.getCount() + i.getItem().getCount() <= loot.getMaxStackSize()) { loot.grow(i.getItem().getCount()); i.discard(); }
            else { spawnAtLocation(loot).setPickUpDelay(20); loot = i.getItem().copy(); i.discard(); }   // troca o que tem pelo achado mais novo
        }
        if (stateTime > 26) { job = null; setState(IDLE); }
        return true;
    }

    private void particlesOf(ItemStack s) { if (level() instanceof net.minecraft.server.level.ServerLevel l) l.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, s), getX(), getY() + 0.7, getZ(), 6, 0.2, 0.1, 0.2, 0.04); }

    /** Vai ate a nave estragada mais perto e bate chave ate ficar pronta. */
    private boolean mend() {
        if (job == null || job.isRemoved()) {
            if (state() == CALL && stateTime > 40) setState(IDLE);
            if (tickCount % 40 != 0 || REPAIRS.isEmpty()) return state() == CALL;
            job = null;
            for (Entity e : level().getEntities(this, getBoundingBox().inflate(20, 8, 20))) if (!(e instanceof LivingEntity) && fix(e)) { job = e; break; }
            return false;
        }
        double reach = 2 + job.getBbWidth() / 2;
        if (distanceTo(job) > reach) { if (state() == CALL) setState(IDLE); if (tickCount % 10 == 0 && !getNavigation().moveTo(job, 1)) job = null; return true; }
        getNavigation().stop();
        face(job.getX(), job.getZ(), 12);
        if (state() != CALL) setState(CALL);
        if (stateTime % 14 == 9) { clang(); if (stateTime % 28 == 9 && !fix(job)) { job = null; setState(IDLE); sound("greet", 1, 1.2F); } }
        return true;
    }

    private boolean fix(Entity e) { for (var r : REPAIRS) if (r.test(this, e)) return true; return false; }

    private void clang() {
        level().playSound(null, blockPosition(), SoundEvents.ANVIL_PLACE, getSoundSource(), 0.25F, 1.7F + random.nextFloat() * 0.2F);
        Vec3 f = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.1));
        ((net.minecraft.server.level.ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, f.x, getY() + 0.7, f.z, 7, 0.1, 0.1, 0.1, 0.12);
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand);
        if (is("mechanic") && hand == InteractionHand.MAIN_HAND && held.isDamaged() && !angryAt(p)) {   // conserta por um lingote de ferro a cada quarto
            if (level().isClientSide) return InteractionResult.SUCCESS;
            int slot = p.getInventory().findSlotMatchingItem(new ItemStack(Items.IRON_INGOT));
            if (slot < 0 && !p.hasInfiniteMaterials()) { p.displayClientMessage(net.minecraft.network.chat.Component.translatable("alien.spacecraft.tchip.iron"), true); refuse(); return InteractionResult.CONSUME; }
            if (!p.hasInfiniteMaterials()) p.getInventory().getItem(slot).shrink(1);
            held.setDamageValue(Math.max(0, held.getDamageValue() - Math.max(1, held.getMaxDamage() / 4)));
            face(p.getX(), p.getZ(), 90);
            setState(CALL);
            clang();
            return InteractionResult.CONSUME;
        }
        if (!loot.isEmpty() && (held.is(Items.GOLD_NUGGET) || held.is(Items.COPPER_INGOT)) && hand == InteractionHand.MAIN_HAND) {   // troca o que pegou por algo que brilha
            if (level().isClientSide) return InteractionResult.SUCCESS;
            held.consume(1, p);
            setState(GREET);
            giveBack();
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(p, hand);
    }

    @Override public boolean hurt(DamageSource s, float amount) { boolean ok = super.hurt(s, amount); if (ok && !level().isClientSide && is("thief")) giveBack(); return ok; }
    @Override protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel l, DamageSource s, boolean byPlayer) { super.dropCustomDeathLoot(l, s, byPlayer); giveBack(); }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); if (!loot.isEmpty()) t.put("Loot", loot.save(registryAccess())); t.putInt("Cool", cool); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); loot = ItemStack.parseOptional(registryAccess(), t.getCompound("Loot")); if (t.contains("Cool")) cool = t.getInt("Cool"); }
}
