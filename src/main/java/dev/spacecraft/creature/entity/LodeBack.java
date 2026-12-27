package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.gen.GenKind;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** O dorso da Baleia-Filao: leva quem sobe nela e da minerio na picareta. A cada pedaco o canto fica mais triste, e ela aprende a nao voltar. */
public final class LodeBack extends Habit {
    private static final String GRIEF = "SpacecraftWhaleGrief";
    /** Pedacos tirados, na vida inteira do jogador, que fazem ela nunca mais voltar. */
    private static final int NEVER = 40, ENOUGH = 8;
    private static final GenKind.Loot[] VEIN = {new GenKind.Loot("raw_nickel", 1, 2, 0.45F), new GenKind.Loot("minecraft:raw_iron", 1, 2, 0.3F),
            new GenKind.Loot("raw_platinum", 1, 1, 0.2F), new GenKind.Loot("pallasite_gem", 1, 1, 0.05F)};

    private int mined, next, gone = -1;

    LodeBack(GenCreature e) { super(e); }

    /** Verdadeiro se, desta vez, ela prefere nao aparecer para este jogador. */
    public static boolean grieves(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(GRIEF) > p.getRandom().nextInt(NEVER);
    }

    @Override
    boolean tick() {
        if (gone < 0) return false;
        if (--gone == 0) { e.discard(); return true; }
        if (e.state() != GenCreature.MOVE) e.setState(GenCreature.MOVE);
        Vec3 f = Vec3.directionFromRotation(0, e.getYRot());
        e.advance(e.position().add(f.x * 20, 14, f.z * 20), 0.3);
        return true;
    }

    @Override
    boolean shrug(DamageSource s) {
        if (!(s.getDirectEntity() instanceof Player p) || !p.getMainHandItem().is(ItemTags.PICKAXES)) return false;
        if (e.tickCount < next || !(e.level() instanceof ServerLevel l)) return true;
        next = e.tickCount + 14;
        mined++;
        float roll = l.random.nextFloat();
        for (GenKind.Loot v : VEIN) if ((roll -= v.chance()) < 0) { e.spawn(v, p.position().add(0, 0.6, 0)); break; }
        Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(1.8));
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState()), at.x, at.y, at.z, 18, 0.25, 0.2, 0.25, 0.05);
        e.playSound(SoundEvents.TUFF_BREAK, 1, 0.8F);
        e.sound("ambient", 2.5F, Math.max(0.5F, 1 - 0.07F * mined));
        p.getMainHandItem().hurtAndBreak(1, p, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        CompoundTag data = p.getPersistentData(), kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        kept.putInt(GRIEF, kept.getInt(GRIEF) + 1);
        data.put(Player.PERSISTED_NBT_TAG, kept);
        if (mined >= ENOUGH && gone < 0) gone = 1200;
        return true;
    }

    /** Quem esta de pe no dorso vai junto. O jogador se move no proprio cliente, entao o empurrao tambem mora la. */
    @Override
    void show() {
        for (Player p : e.level().getEntitiesOfClass(Player.class, e.getBoundingBox().inflate(0, 0.3, 0)))
            if (p.isLocalPlayer() && p.getY() > e.getY() + e.getBbHeight() - 0.4) p.setPos(p.position().add(e.moved));
    }

    @Override boolean use(Player p, InteractionHand hand) { return false; }
    @Override void save(CompoundTag t) { t.putInt("Mined", mined); }
    @Override void load(CompoundTag t) { mined = t.getInt("Mined"); }
}
