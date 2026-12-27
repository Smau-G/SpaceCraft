package dev.spacecraft.alien.entity;

import dev.spacecraft.alien.Trades;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Povos com quem se conversa: cumprimentam, trocam (se houver trocas em alien_trades) e guardam rancor de quem bate num deles. */
public abstract class Folk extends Alien implements Merchant {
    @Nullable protected Player customer;
    @Nullable private MerchantOffers offers;
    @Nullable private UUID grudge;
    private int grudgeTicks, restock;
    protected int chat;

    protected Folk(EntityType<? extends Alien> type, Level level) { super(type, level); }

    @Override protected float openness() { return state() == GREET || customer != null ? 1 : 0; }

    /** Relogios comuns. Chamar primeiro no passo do servidor. */
    protected final void clocks() {
        if (grudgeTicks > 0 && --grudgeTicks == 0) grudge = null;
        if (chat > 0) chat--;
        if (++restock > 24000) { restock = 0; if (offers != null) offers.forEach(MerchantOffer::resetUses); }
    }

    /** Conversa e cumprimento. Verdadeiro se esta ocupado com alguem. */
    protected final boolean attend(double range, int greeting) {
        if (customer != null) {
            getNavigation().stop();
            face(customer.getX(), customer.getZ(), 8);
            getLookControl().setLookAt(customer, 20, 20);
            if (!customer.isAlive() || distanceTo(customer) > 7) customer = null;
            return true;
        }
        if (state() == GREET) {
            Player p = level().getNearestPlayer(this, range + 2);
            if (p != null) { face(p.getX(), p.getZ(), 8); getLookControl().setLookAt(p, 20, 20); }
            if (stateTime > greeting) setState(IDLE);
            return true;
        }
        Player p = level().getNearestPlayer(this, range);
        if (p == null || p.isSpectator() || angryAt(p)) return false;
        getLookControl().setLookAt(p, 20, 20);
        if (chat <= 0 && state() == IDLE) { getNavigation().stop(); chat = 1200; setState(GREET); sound("greet", 1, 1); return true; }
        return false;
    }

    protected boolean angryAt(Player p) { return p.getUUID().equals(grudge); }

    protected final void fleeFrom(LivingEntity foe, double speed) {
        if (getNavigation().isDone()) { Vec3 p = DefaultRandomPos.getPosAway(this, 14, 6, foe.position()); if (p != null) walkTo(p, speed); }
    }

    protected final void wander(int far, double speed) { Vec3 p = DefaultRandomPos.getPos(this, far, 6); if (p != null) walkTo(p, speed); }

    @Nullable protected final <A extends Alien> A near(Class<A> c, double range, Predicate<A> want) {
        List<A> all = level().getEntitiesOfClass(c, getBoundingBox().inflate(range, range / 2, range), o -> o != this && o.isAlive() && want.test(o));
        return all.stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Um golpe simples: dano no tick hit, fim no tick end. */
    protected final void blow(@Nullable LivingEntity t, int hit, int end, double reach, double push, double up) {
        if (t != null && stateTime < hit - 2) face(t.getX(), t.getZ(), 12);
        if (stateTime == hit && t != null && inFront(t, reach, 70)) {
            t.hurt(damageSources().mobAttack(this), (float) attackDamage());
            Vec3 f = Vec3.directionFromRotation(0, yBodyRot);
            fling(t, f.x * push, up, f.z * push);
        }
        if (stateTime > end) setState(IDLE);
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive() || customer != null || getTarget() != null) return super.mobInteract(p, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (angryAt(p)) { refuse(); return InteractionResult.CONSUME; }
        if (getOffers().isEmpty()) return InteractionResult.CONSUME;
        setState(IDLE);
        setTradingPlayer(p);
        sound("greet", 1, 1.1F);
        openTradingScreen(p, getDisplayName(), 1);
        return InteractionResult.CONSUME;
    }

    protected final void refuse() { sound("refuse", 1, 1); particles(ParticleTypes.ANGRY_VILLAGER, 3, getBbHeight()); }
    protected final void particles(net.minecraft.core.particles.ParticleOptions o, int n, double up) { if (level() instanceof ServerLevel l) l.sendParticles(o, getX(), getY() + up, getZ(), n, getBbWidth() * 0.4, 0.25, getBbWidth() * 0.4, 0.02); }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean ok = super.hurt(s, amount);
        if (ok && !level().isClientSide && s.getEntity() instanceof LivingEntity l && !kin(l) && !(l instanceof Player p && p.isCreative()))
            for (Folk n : level().getEntitiesOfClass(Folk.class, getBoundingBox().inflate(28), this::kin)) n.wronged(l);
        return ok;
    }

    protected final boolean kin(LivingEntity o) { return o instanceof Alien a && a.kind().people().equals(kind().people()); }

    /** Alguem bateu num dos seus, visto por este. */
    protected void wronged(LivingEntity by) {
        setTarget(by);
        customer = null;
        if (state() == REST || state() == GREET) setState(IDLE);
        if (by instanceof Player) { grudge = by.getUUID(); grudgeTicks = 24000; }
    }

    @Override public boolean isAlliedTo(net.minecraft.world.entity.Entity e) { return e instanceof LivingEntity l && kin(l) || super.isAlliedTo(e); }

    // ------------------------------------------------------------------ troca

    @Override public void setTradingPlayer(@Nullable Player p) { customer = p; }
    @Nullable @Override public Player getTradingPlayer() { return customer; }
    @Override public MerchantOffers getOffers() { if (offers == null) offers = level() instanceof ServerLevel l ? Trades.pick(l, kind().id(), random) : new MerchantOffers(); return offers; }
    @Override public void overrideOffers(MerchantOffers o) { offers = o; }
    @Override public void notifyTrade(MerchantOffer o) { o.increaseUses(); ambientSoundTime = -getAmbientSoundInterval(); }
    @Override public void notifyTradeUpdated(ItemStack s) {}
    @Override public int getVillagerXp() { return 0; }
    @Override public void overrideXp(int x) {}
    @Override public boolean showProgressBar() { return false; }
    @Override public SoundEvent getNotifyTradeSound() { return SoundEvents.EMPTY; }
    @Override public boolean isClientSide() { return level().isClientSide; }

    @Override public boolean canBeLeashed() { return false; }

    @Override public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        if (offers != null) MerchantOffers.CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), offers).ifSuccess(n -> t.put("Offers", n));
        if (grudge != null) { t.putUUID("Grudge", grudge); t.putInt("GrudgeTicks", grudgeTicks); }
    }
    @Override public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("Offers")) MerchantOffers.CODEC.parse(registryAccess().createSerializationContext(NbtOps.INSTANCE), t.get("Offers")).ifSuccess(o -> offers = o);
        if (t.hasUUID("Grudge")) { grudge = t.getUUID("Grudge"); grudgeTicks = t.getInt("GrudgeTicks"); }
    }
}
