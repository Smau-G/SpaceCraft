package dev.spacecraft.studio;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
/** Nave parada para foto. Cfg em NBT: ship, parts, pose. */
public class StudioShip extends Entity {
  static final EntityDataAccessor<CompoundTag> CFG = SynchedEntityData.defineId(StudioShip.class, EntityDataSerializers.COMPOUND_TAG);
  public StudioShip(EntityType<?> t, Level l) { super(t, l); noPhysics = true; setNoGravity(true); }
  protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(CFG, new CompoundTag()); }
  protected void readAdditionalSaveData(CompoundTag t) { entityData.set(CFG, t.getCompound("Cfg").copy()); }
  protected void addAdditionalSaveData(CompoundTag t) { t.put("Cfg", entityData.get(CFG)); }
  public CompoundTag cfg() { return entityData.get(CFG); }
  public boolean shouldRenderAtSqrDistance(double d) { return true; }
  public net.minecraft.world.phys.AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(40); }
}
