package dev.spacecraft.alien.entity;

import dev.spacecraft.alien.Trades;
import dev.spacecraft.creature.Steps;
import dev.spacecraft.creature.WorldSense;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;

/** Os Numi andam em fila atras do guia, param para conversar e acampam de noite. Trocam coisas, nao dinheiro. */
public class Numi extends Folk {
    private static final String[] LINE = {"guide", "trader", "cook", "porter"};

    @Nullable private Vec3 route;

    public Numi(EntityType<? extends Alien> type, Level level) { super(type, level); }

    @Override
    protected void customServerAiStep() {
        clocks();
        LivingEntity foe = getTarget();
        if (state() == STRIKE) { blow(foe, 10, 24, 2.6, 0.8, 0.4); return; }
        if (foe != null) {
            if (!foe.isAlive() || distanceTo(foe) > 24 || foe instanceof Player p && !Steps.prey(p)) setTarget(null);
            else if (is("porter")) { if (distanceTo(foe) < 3.4) { getNavigation().stop(); setState(STRIKE); sound("strike", 1.5F, 1); } else if (tickCount % 8 == 0) getNavigation().moveTo(foe, 1.7); return; }
            else { if (getNavigation().isDone()) { Vec3 p = DefaultRandomPos.getPosAway(this, 14, 6, foe.position()); if (p != null) walkTo(p, 1.8); } return; }
        }
        if (attend(7, 46)) return;
        if (level().getNearestPlayer(this, 7) instanceof Player p && !p.isSpectator() && !angryAt(p)) { getNavigation().stop(); return; }
        walk();
    }

    private void walk() {
        Numi ahead = ahead();
        boolean night = WorldSense.sun(level(), getX(), getZ()) < -0.1;
        if (ahead == null) {
            if (night) { if (state() != REST) { getNavigation().stop(); setState(REST); light(); } return; }
            if (state() == REST) setState(IDLE);
            if (route == null || position().closerThan(route, 3) || getNavigation().isStuck()) {
                if (route != null && random.nextInt(140) != 0) return;   // descansa um pouco em cada parada
                route = DefaultRandomPos.getPos(this, 30, 8);
                return;
            }
            if (getNavigation().isDone() && !walkTo(route, 0.8)) route = null;
            return;
        }
        double d = distanceTo(ahead), gap = 2.2 + ahead.getBbWidth() / 2 + getBbWidth() / 2;
        if (ahead.state() == REST) {   // roda em volta da luz do guia
            Numi g = leader();
            Vec3 c = g == null ? ahead.position() : g.position();
            int slot = rank();
            Vec3 seat = c.add(Math.cos(slot * 2.1) * 3.4, 0, Math.sin(slot * 2.1) * 3.4);
            if (state() == REST) { face(c.x, c.z, 5); return; }
            if (position().closerThan(seat, 1.6) || stateTime > 400) { getNavigation().stop(); setState(REST); }
            else if (getNavigation().isDone()) walkTo(seat, 0.8);
            return;
        }
        if (state() == REST) setState(IDLE);
        if (d > gap + 0.6) { if (getNavigation().isDone() || tickCount % 12 == 0) getNavigation().moveTo(ahead, d > 9 ? 1.25 : 0.9); }
        else getNavigation().stop();
    }

    @Nullable private BlockPos fire;

    /** O guia acende a fogueira do acampamento e a leva embora de manha. */
    private void light() {
        if (!is("guide")) return;
        Vec3 f = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.8));
        BlockPos p = BlockPos.containing(f);
        if (level().getBlockState(p).canBeReplaced() && level().getFluidState(p).isEmpty() && level().getBlockState(p.below()).isFaceSturdy(level(), p.below(), net.minecraft.core.Direction.UP)) {
            level().setBlockAndUpdate(p, Blocks.CAMPFIRE.defaultBlockState());
            fire = p;
        }
    }

    private void douse() {
        if (fire != null && !level().isClientSide && level().isLoaded(fire) && level().getBlockState(fire).is(Blocks.CAMPFIRE)) level().removeBlock(fire, false);
        fire = null;
    }

    @Override protected void stateChanged(int from, int to) { if (from == REST) douse(); }
    @Override public void remove(RemovalReason r) { if (r.shouldDestroy()) douse(); super.remove(r); }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); if (fire != null) t.putLong("Fire", fire.asLong()); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); if (t.contains("Fire")) fire = BlockPos.of(t.getLong("Fire")); }
    @Override protected int stateToSave() { return state() == REST ? REST : 0; }

    private int rank() { for (int i = 0; i < LINE.length; i++) if (is(LINE[i])) return i; return 0; }
    @Nullable private Numi leader() { return near(Numi.class, 28, o -> o.is("guide")); }

    /** Quem vai na frente na fila: o mais perto da posicao anterior a minha. */
    @Nullable private Numi ahead() {
        if (tickCount % 40 != 1 && lead != null && lead.isAlive() && lead.level() == level() && distanceTo(lead) < 32) return lead;
        lead = null;
        for (int r = rank() - 1; r >= 0 && lead == null; r--) { String k = LINE[r]; lead = near(Numi.class, 28, o -> o.is(k)); }
        return lead;
    }
    @Nullable private Numi lead;
}
