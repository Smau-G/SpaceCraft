package dev.spacecraft.creature;

import dev.spacecraft.creature.entity.GenCreature;
import dev.spacecraft.creature.gen.GenKind;
import dev.spacecraft.creature.gen.GenKinds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** Um ovo so para todas as especies montadas: a especie vai escrita nele. */
public class GenEgg extends Item {
    public GenEgg(Properties p) { super(p); }

    public static ItemStack of(GenKind k) {
        ItemStack s = new ItemStack(ModCreatures.GEN_EGG.get());
        CompoundTag t = new CompoundTag();
        t.putString("Kind", k.id());
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }

    @Nullable
    public static GenKind kind(ItemStack s) { return GenKinds.get(s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString("Kind")); }

    @Override
    public Component getName(ItemStack s) {
        GenKind k = kind(s);
        return k == null ? super.getName(s) : Component.translatable("item.spacecraft.creature_egg.of", GenCreature.nameOf(k));
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        GenKind k = kind(c.getItemInHand());
        if (k == null) return InteractionResult.PASS;
        if (c.getLevel() instanceof ServerLevel l) {
            BlockPos at = c.getClickedPos().relative(c.getClickedFace());
            if (spawn(l, k, Vec3.atBottomCenterOf(at).add(0, k.medium().equals("air") ? 2 : 0, 0), c.getRotation() + 180) != null) c.getItemInHand().consume(1, c.getPlayer());
        }
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }

    @Nullable
    public static GenCreature spawn(ServerLevel l, GenKind k, Vec3 at, float yaw) {
        GenCreature g = ModCreatures.GEN.get(k.body()).get().create(l);
        if (g == null) return null;
        g.become(k);
        g.moveTo(at.x, at.y, at.z, yaw, 0);
        g.yBodyRot = g.yHeadRot = yaw;
        l.addFreshEntity(g);
        return g;
    }
}
