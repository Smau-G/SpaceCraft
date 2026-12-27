package dev.spacecraft.ship;

import dev.spacecraft.core.Universe;
import dev.spacecraft.life.ship.Vessel;
import dev.spacecraft.world.ModWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Uma nave qualquer; o que a distingue esta em {@link ShipSpec}. Quem pilota manda na fisica (FlightClient); o servidor confere e repassa aos outros.
 * position() e a sola do trem de pouso; o giro acontece em torno de {@link ShipSpec#pivot} acima dela.
 */
public class ShipEntity extends Entity implements Vessel {
    public enum Phase { PARKED, IGNITION, LIFTOFF, FLIGHT }

    private static final EntityDataAccessor<Quaternionf> ROT = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.QUATERNION);
    /** main, vertical, gear. */
    private static final EntityDataAccessor<Vector3f> ENGINE = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> HEAT = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BYTE);
    /** Ponto do Overworld que fica na longitude 0 da Terra vista do espaco: de onde a nave saiu. */
    private static final EntityDataAccessor<BlockPos> ANCHOR = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BLOCK_POS);

    /** Pecas, pintura e avarias; o conteudo e de quem monta as naves. */
    private static final EntityDataAccessor<CompoundTag> PARTS = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** Voo muito rapido e alto no Overworld: a entidade espera parada num chunk vivo e a nave de verdade esta aqui. Zero = nao esta. */
    private static final EntityDataAccessor<BlockPos> CRUISE = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.FLOAT);

    public final Quaternionf rotO = new Quaternionf();
    public final Vector3f engineO = new Vector3f(0, 0, 1);
    /** Verdadeiro no meio de uma troca de lado, para liberar o desembarque forcado que o jogo faz. */
    public boolean swapping;
    private ShipSpec spec;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;

    public ShipEntity(EntityType<? extends ShipEntity> type, Level level) {
        super(type, level);
        noCulling = true;
        blocksBuilding = true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(ROT, new Quaternionf());
        b.define(ENGINE, new Vector3f(0, 0, 1));
        b.define(HEAT, 0F);
        b.define(PHASE, (byte) 0);
        b.define(ANCHOR, BlockPos.ZERO);
        b.define(PARTS, new CompoundTag());
        b.define(FUEL, 0F);
        b.define(CRUISE, BlockPos.ZERO);
    }

    public String shipId() { return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath(); }
    /** Ficha ja com o efeito das pecas e das avarias. */
    public ShipSpec spec() { return spec != null ? spec : (spec = ShipSpec.stats.apply(ShipSpec.of(shipId()), parts())); }
    /** Nao mexer no que vem daqui: copie, mude e devolva por setParts, senao o cliente nao fica sabendo. */
    public CompoundTag parts() { return entityData.get(PARTS); }
    public void setParts(CompoundTag t) { entityData.set(PARTS, t); spec = null; refreshDimensions(); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> k) {
        super.onSyncedDataUpdated(k);
        if (PARTS.equals(k)) { spec = null; refreshDimensions(); }
    }
    @Override public EntityDimensions getDimensions(Pose p) { return EntityDimensions.scalable((float) spec().width(), (float) spec().height()); }
    /** O servidor guarda com casas: o gasto de um tick e menor que 1 mB. */
    private double tank;
    private double tank() { return level().isClientSide ? entityData.get(FUEL) : tank; }
    private void setTank(double mb) {
        tank = Math.clamp(mb, 0, spec().fuel());
        if (Math.abs(entityData.get(FUEL) - tank) >= 1 || tank == 0) entityData.set(FUEL, (float) tank);
    }
    private Vec3 cruise;
    void setCruise(Vec3 at) { cruise = at; entityData.set(CRUISE, at == null ? BlockPos.ZERO : BlockPos.containing(at)); }
    public boolean cruising() { return !entityData.get(CRUISE).equals(BlockPos.ZERO); }
    /** Onde a nave esta de verdade; difere de position() so em voo muito rapido. */
    /** Relogio do servidor no ultimo movimento aceito do piloto. */
    long heard = net.minecraft.Util.getMillis();

    public Vec3 at() { return !cruising() ? position() : cruise != null ? cruise : Vec3.atBottomCenterOf(entityData.get(CRUISE)); }
    public void burn(double mb) { if (mb > 0) setTank(tank - mb); }
    @Override public int fuel() { return (int) Math.ceil(tank()); }
    @Override public void setFuel(int mb) { setTank(mb); }
    @Override public String fuelId() { return parts().getString("FuelId"); }
    @Override public void setFuelId(String id) { CompoundTag t = parts().copy(); t.putString("FuelId", id); setParts(t); }
    @Override public ItemStack asItem() { return getPickResult(); }
    @Override public float maxHull() { return spec().json().has("hull") ? spec().json().get("hull").getAsFloat() : 100; }
    @Override public float hull() { return parts().contains("Hull") ? parts().getFloat("Hull") : maxHull(); }
    @Override public void setHull(float hull) { CompoundTag t = parts().copy(); t.putFloat("Hull", Math.clamp(hull, 0, maxHull())); setParts(t); }

    public Quaternionf rot() { return entityData.get(ROT); }
    public void setRot(Quaternionf q) {
        Quaternionf n = new Quaternionf(q).normalize();
        entityData.set(ROT, n);
        Vector3f f = n.transform(new Vector3f(0, 0, -1));
        setYRot((float) Math.toDegrees(Math.atan2(-f.x, f.z)));
    }
    public Vector3f engine() { return entityData.get(ENGINE); }
    public void setEngine(float main, float vertical, float gear) { entityData.set(ENGINE, new Vector3f(main, vertical, gear)); }
    public float heat() { return entityData.get(HEAT); }
    public void setHeat(float h) { entityData.set(HEAT, h); }
    public Phase phase() { return Phase.values()[Mth.clamp(entityData.get(PHASE), 0, 3)]; }
    public void setPhase(Phase p) { entityData.set(PHASE, (byte) p.ordinal()); }
    public BlockPos anchor() { return entityData.get(ANCHOR); }
    public void setAnchor(BlockPos p) { entityData.set(ANCHOR, p); }

    public Player pilot() { return getFirstPassenger() instanceof Player p ? p : null; }
    public boolean inSpace() { return level().dimension() == ModWorld.COSMOS && Universe.isSpace(getZ()); }

    @Override public void tick() {
        rotO.set(rot());
        engineO.set(engine());
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0 && !ShipClientHooks.isSteered(this)) {
                setPos(Mth.lerp(1.0 / lerpSteps, getX(), lerpX), Mth.lerp(1.0 / lerpSteps, getY(), lerpY), Mth.lerp(1.0 / lerpSteps, getZ(), lerpZ));
                lerpSteps--;
            }
            groundDust();
        } else {
            if (ShipHooks.airtight.test(this)) for (Entity e : getPassengers()) dev.spacecraft.life.env.Air.addShelter(e);
            if (!isVehicle()) idle();
        }
    }

    /** Sem piloto: desliga e, se estiver no ar sobre um chao carregado, desce sozinha. */
    private void idle() {
        if (phase() != Phase.PARKED) setPhase(Phase.PARKED);
        if (heat() > 0) setHeat(0);
        Vector3f e = engine();
        if (e.x > 0 || e.y > 0 || e.z < 1) setEngine(e.x < 0.02 ? 0 : e.x * 0.8F, e.y < 0.02 ? 0 : e.y * 0.8F, Math.min(1, e.z + 0.05F));
        if (inSpace() || !level().hasChunkAt(blockPosition())) { setDeltaMovement(Vec3.ZERO); return; }
        if (!level().getFluidState(BlockPos.containing(getX(), getY() + spec().draft() - 0.05, getZ())).isEmpty()) { setDeltaMovement(Vec3.ZERO); return; }
        setDeltaMovement(0, Math.max(-0.6, getDeltaMovement().y - 0.03), 0);
        move(MoverType.SELF, getDeltaMovement());
        if (onGround()) setDeltaMovement(Vec3.ZERO);
    }

    /** Anel de poeira sob os motores verticais, com o material do proprio chao. */
    private void groundDust() {
        float v = engine().y;
        if (v < 0.25F || level().isOutsideBuildHeight(getBlockY() - 12)) return;
        int gy = level().getHeight(Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ());
        double agl = getY() - gy;
        if (agl > 18 || agl < -2) return;
        BlockState s = level().getBlockState(new BlockPos(getBlockX(), gy - 1, getBlockZ()));
        if (s.isAir()) return;
        boolean water = !s.getFluidState().isEmpty();
        double force = v * (1 - Math.max(0, agl) / 16);
        // poeira e o chao moido: mesma cor, um pouco mais clara
        int soil = ShipClientHooks.soil.applyAsInt(s);
        int dust = Mth.color(0.28F + 0.8F * (soil >> 16 & 255) / 255F, 0.28F + 0.8F * (soil >> 8 & 255) / 255F, 0.28F + 0.8F * (soil & 255) / 255F) | 0xFF000000;
        boolean air = level().dimension() != ModWorld.COSMOS || Universe.surfaceAt(getX(), getZ()) != null && Universe.surfaceAt(getX(), getZ()).pressure() > 0.001;
        int n = (int) (force * 26);
        for (int i = 0; i < n; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = spec().width() * 0.23 + random.nextDouble() * 2, sp = force * (0.3 + random.nextDouble() * 0.6);
            double px = getX() + Math.cos(a) * r, pz = getZ() + Math.sin(a) * r, vx = Math.cos(a) * sp, vz = Math.sin(a) * sp;
            if (water && i % 2 == 0) level().addParticle(ParticleTypes.SPLASH, px, gy + 0.1, pz, vx, 0.2, vz);
            else if (!water && i % 6 == 0) level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), px, gy + 0.1, pz, vx * 2, 0.3 + random.nextDouble() * 0.4, vz * 2);
            // com ar a nuvem rola e sobe; no vacuo a poeira sai reta e rente ao chao
            else level().addParticle(ColorParticleOption.create(ModShips.JET_DUST.get(), dust), px, gy + 0.3, pz, vx, air ? 0.03 + random.nextDouble() * 0.09 : random.nextDouble() * 0.02, vz);
        }
    }

    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps) {
        if (ShipClientHooks.isSteered(this)) return;
        if (distanceToSqr(x, y, z) > 200 * 200) { setPos(x, y, z); lerpSteps = 0; return; }
        lerpX = x; lerpY = y; lerpZ = z;
        lerpSteps = 3;
    }

    @Override protected void positionRider(Entity e, MoveFunction f) {
        if (!hasPassenger(e)) return;
        ShipSpec k = spec();
        // passageiros atras do piloto, dois por fila
        int i = getPassengers().indexOf(e), row = (i + 1) / 2;
        Vector3f s = rot().transform(new Vector3f((float) k.eyeX() + (i == 0 ? 0 : i % 2 == 1 ? -0.5F : 0.5F), (float) k.eyeY(), (float) k.eyeZ() + row * 1.2F));
        f.accept(e, getX() + s.x, getY() + k.pivot() + s.y - e.getEyeHeight(), getZ() + s.z);
    }

    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) {
        Vector3f side = rot().transform(new Vector3f((float) (-1.2 - spec().width() / 2), 0, -1));
        for (int d = 0; d < 6; d++) {
            float a = d * Mth.PI / 3;
            double x = getX() + side.x * Mth.cos(a) - side.z * Mth.sin(a), z = getZ() + side.x * Mth.sin(a) + side.z * Mth.cos(a);
            for (double dy : new double[] {0, 1, -1, 2, -2}) {
                Vec3 p = new Vec3(x, Math.floor(getY() + 0.01) + dy, z);
                BlockPos below = BlockPos.containing(p.x, p.y - 0.1, p.z);
                if (level().noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(p)) && !level().getBlockState(below).getCollisionShape(level(), below).isEmpty()) return p;
            }
        }
        return new Vec3(getX(), getBoundingBox().maxY, getZ());
    }

    @Override public InteractionResult interact(Player p, InteractionHand hand) {
        if (p.isSecondaryUseActive() || getPassengers().size() >= spec().seats()) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        return p.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide || isRemoved()) return true;
        if (ShipHooks.hurt.hurt(this, src, amount)) return true;
        if (src.getEntity() instanceof Player p && !isVehicle()) {
            if (!p.isShiftKeyDown()) {
                p.displayClientMessage(Component.translatable("spacecraft.ship.pickup_hint"), true);
                return false;
            }
            if (!p.getAbilities().instabuild) spawnAtLocation(getPickResult());
            discard();
            return true;
        }
        return false;
    }

    @Override public ItemStack getPickResult() { 
        ItemStack i = new ItemStack(ModShips.SHIPS.get(shipId()).get());
        CompoundTag all = new CompoundTag();
        all.put(ShipItem.DATA, saveCargo());
        i.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
        return i;
    }
    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < spec().seats(); }

    CompoundTag saveCargo() {
        CompoundTag t = new CompoundTag();
        t.put("Parts", parts().copy());
        t.putDouble("Fuel", tank());
        return t;
    }
    void loadCargo(CompoundTag t) { setParts(t.getCompound("Parts").copy()); setTank(t.getDouble("Fuel")); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith() { return !isVehicle(); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 512 * 512; }
    /** Em voo rapido os chunks chegam depois da nave: ela nao pode parar nem sumir por isso. */
    @Override public boolean isAlwaysTicking() { return getFirstPassenger() instanceof Player; }
    /** No espaco nao existe "embaixo do mundo". */
    @Override protected void onBelowWorld() { if (level().dimension() != ModWorld.COSMOS) super.onBelowWorld(); }

    @Override protected void readAdditionalSaveData(CompoundTag t) {
        if (t.contains("Rot", 9)) {
            var l = t.getList("Rot", 5);
            setRot(new Quaternionf(l.getFloat(0), l.getFloat(1), l.getFloat(2), l.getFloat(3)));
        }
        loadCargo(t);
        setEngine(t.getFloat("Main"), t.getFloat("Vertical"), t.contains("Gear") ? t.getFloat("Gear") : 1);
        entityData.set(PHASE, t.getByte("Phase"));
        setAnchor(new BlockPos(t.getInt("AnchorX"), 0, t.getInt("AnchorZ")));
    }

    @Override protected void addAdditionalSaveData(CompoundTag t) {
        Quaternionf q = rot();
        t.put("Rot", newFloatList(q.x, q.y, q.z, q.w));
        t.merge(saveCargo());
        t.putFloat("Main", engine().x);
        t.putFloat("Vertical", engine().y);
        t.putFloat("Gear", engine().z);
        t.putByte("Phase", (byte) phase().ordinal());
        t.putInt("AnchorX", anchor().getX());
        t.putInt("AnchorZ", anchor().getZ());
    }
}
