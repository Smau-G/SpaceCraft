package dev.spacecraft.alien.entity;

import dev.spacecraft.alien.ModAliens;
import dev.spacecraft.alien.invasion.Invasion;
import dev.spacecraft.creature.Ease;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** A nave-mae: longe, so luzes; perto, um leque de cobre que se abre sobre a base e escuta. Nao se toca nem se salva. */
public class Mothership extends Entity {
    public static final int FAR = 0, HOVER = 1, LEAVE = 2;
    private static final EntityDataAccessor<Byte> MODE = SynchedEntityData.defineId(Mothership.class, EntityDataSerializers.BYTE);

    public final Ease open = new Ease(0.004F, 0.9F), near = new Ease(0.003F, 1);
    private Vec3 anchor = Vec3.ZERO;
    private int since;

    public Mothership(EntityType<? extends Mothership> type, Level level) { super(type, level); noPhysics = true; setNoGravity(true); }

    @Nullable
    public static Mothership over(ServerPlayer p, @Nullable Invasion i) {
        Mothership m = new Mothership(ModAliens.MOTHERSHIP.get(), p.level());
        BlockPos c = i == null ? p.blockPosition() : i.center;
        int y = p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
        // por cima do morro mais alto em volta, para a nave nunca ficar enfiada num paredao
        for (int d = 0; d < 24; d++) y = Math.max(y, p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX() + (int) (Math.cos(d) * d * 2.4), c.getZ() + (int) (Math.sin(d) * d * 2.4)));
        double a = p.getRandom().nextDouble() * Math.PI * 2;
        m.anchor = new Vec3(c.getX() + Math.cos(a) * 34, y + 52, c.getZ() + Math.sin(a) * 34);
        m.setPos(m.spot(0));
        m.setYRot(p.getRandom().nextFloat() * 360);
        return p.level().addFreshEntity(m) ? m : null;
    }

    private Vec3 spot(double nearness) {
        // longe fica alto e a cem blocos; a volta lenta faz as luzes andarem no ceu
        double r = 105 * (1 - nearness), a = tickCount * 0.0016;
        return anchor.add(Math.cos(a) * r, 75 * (1 - nearness), Math.sin(a) * r);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(MODE, (byte) 0); }
    public int mode() { return entityData.get(MODE); }
    public void mode(int m) { if (mode() != m) { entityData.set(MODE, (byte) m); since = 0; } }
    public void leave() { mode(LEAVE); }

    @Override public void tick() {
        super.tick();
        since++;
        near.tick(mode() == HOVER ? 1 : 0);
        open.tick(mode() == HOVER && near.value() > 0.7F ? 1 : 0);
        setYRot(getYRot() + 0.05F);
        if (level().isClientSide) return;
        if (mode() == LEAVE) {
            setPos(position().add(0, Math.min(2.5, since * 0.012), 0));
            if (since > 260) discard();
        } else setPos(position().lerp(spot(Mth.clamp(near.value(), 0, 1)), 0.2));
        if (tickCount > 40 && level().getNearestPlayer(this, 400) == null) discard();
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return true; }
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
}
