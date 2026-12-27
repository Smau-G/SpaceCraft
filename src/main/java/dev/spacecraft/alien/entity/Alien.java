package dev.spacecraft.alien.entity;

import dev.spacecraft.alien.Kind;
import dev.spacecraft.alien.ModAliens;
import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.entity.SpaceCreature;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Base de todos os povos: numeros do tipo, molas de animacao comuns e a passada pelo terreno. */
public abstract class Alien extends SpaceCreature {
    /** Estados que o modelo sabe mostrar. Cada povo usa os que precisa. */
    public static final int IDLE = 0, ALERT = 1, STRIKE = 2, SHOOT = 3, CALL = 4, REST = 5, GREET = 6, HURL = 7, STUN = 8;

    /** open: leques, velas, capuz. aim: braco da arma. rest: sentado. */
    public final Ease open = new Ease(0.10F, 0.55F), aim = new Ease(0.16F, 0.8F), rest = new Ease(0.04F, 1), hurtKick = new Ease(0.18F, 0.35F), sway = new Ease(0.05F, 0.35F);
    private Kind kind;

    protected Alien(EntityType<? extends Alien> type, Level level) {
        super(type, level);
        xpReward = kind().xp();
    }

    public final Kind kind() {
        if (kind == null) kind = ModAliens.KINDS.get(EntityType.getKey(getType()).getPath());
        return kind;
    }

    public final boolean is(String suffix) { return kind().id().endsWith(suffix); }

    public static AttributeSupplier.Builder attributes(Kind k) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, k.hp()).add(Attributes.ATTACK_DAMAGE, k.damage()).add(Attributes.ARMOR, k.armor()).add(Attributes.MOVEMENT_SPEED, k.speed())
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, k.steady()).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override
    protected void animate() {
        open.tick(openness());
        aim.tick(state() == SHOOT || state() == STRIKE ? 1 : 0);
        rest.tick(state() == REST ? 1 : 0);
        hurtKick.tick(0);
        if (hurtTime == hurtDuration - 1 && hurtDuration > 0) hurtKick.kick(0.35F);
        // o que pende do corpo fica para tras quando ele anda e balanca quando para
        sway.tick(Mth.clamp((float) moved.horizontalDistance() * 3.2F, 0, 0.9F));
    }

    /** Mostra um estado na hora; so as cenas de teste usam. */
    public final void show(int s) { getNavigation().stop(); setState(s); }

    /** 0 fechado, 1 aberto. */
    protected float openness() { return 0.35F; }

    protected final boolean walkTo(Vec3 at, double speed) { return getNavigation().moveTo(at.x, at.y, at.z, speed); }

    /** Empurrao que respeita o mundo: em gravidade fraca o mesmo golpe nao manda ninguem para o espaco. */
    protected final void fling(LivingEntity e, double x, double y, double z) {
        double k = Mth.clamp(worldGravity(), 0.35, 1);   // troca o empurrao para cima que o proprio dano ja deu
        Vec3 v = e.getDeltaMovement();
        e.setDeltaMovement(v.x + x, Math.max(Math.min(v.y, 0.12), y * k), v.z + z);
        e.hasImpulse = true;
        e.hurtMarked = true;
    }

    protected final boolean inFront(LivingEntity t, double range, float halfAngle) {
        Vec3 d = t.position().subtract(position());
        if (d.horizontalDistance() > range + (getBbWidth() + t.getBbWidth()) / 2 || Math.abs(d.y) > getBbHeight()) return false;
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90;
        return Math.abs(Mth.wrapDegrees(yaw - yBodyRot)) < halfAngle;
    }

    @Override public boolean removeWhenFarAway(double d) { return !isPersistenceRequired(); }
    @Override public int getMaxHeadYRot() { return 70; }
}
