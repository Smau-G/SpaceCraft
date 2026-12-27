package art.harness;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
/** Static model on display. */
public class Prop extends Entity {
  public Prop(EntityType<?> t, Level l) { super(t, l); noPhysics = true; setNoGravity(true); }
  protected void defineSynchedData(SynchedEntityData.Builder b) {}
  protected void readAdditionalSaveData(CompoundTag t) {}
  protected void addAdditionalSaveData(CompoundTag t) {}
  public boolean shouldRenderAtSqrDistance(double d) { return true; }
  public net.minecraft.world.phys.AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(32); }
}
