package dev.spacecraft.ship;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class ShipItem extends Item {
    /** Pecas, avarias e combustivel que a nave leva quando vira item, dentro de custom_data. */
    public static final String DATA = "Ship";
    private final String ship;

    public ShipItem(String ship, Properties p) { super(p); this.ship = ship; }

    @Override public InteractionResult useOn(UseOnContext c) {
        Vec3 at = Vec3.atBottomCenterOf(c.getClickedPos().relative(c.getClickedFace()));
        var type = ModShips.TYPES.get(ship).get();
        if (!c.getLevel().noCollision(type.getDimensions().makeBoundingBox(at).deflate(0.05))) {
            if (c.getPlayer() != null && c.getLevel().isClientSide) c.getPlayer().displayClientMessage(Component.translatable("spacecraft.ship.no_room"), true);
            return InteractionResult.FAIL;
        }
        if (c.getLevel() instanceof ServerLevel l) {
            ShipEntity s = type.create(l);
            s.setRot(new Quaternionf().rotationY((float) Math.toRadians(180 - Math.round(c.getRotation() / 45) * 45)));
            s.moveTo(at.x, at.y, at.z, s.getYRot(), 0);
            var data = c.getItemInHand().get(DataComponents.CUSTOM_DATA);
            if (data != null && data.contains(DATA)) s.loadCargo(data.copyTag().getCompound(DATA));
            else s.setFuel((int) s.spec().fuel());
            l.addFreshEntity(s);
            c.getItemInHand().consume(1, c.getPlayer());
        }
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }
}
