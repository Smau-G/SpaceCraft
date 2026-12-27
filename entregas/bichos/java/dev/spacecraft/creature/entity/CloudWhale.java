package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.Ease;
import dev.spacecraft.creature.WorldSense;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Baleia das Nuvens: nada devagar no mar de nuvens e canta. O dorso e chao firme e leva quem pousar; ferida, mergulha. */
public class CloudWhale extends SpaceCreature {
    public static final int SWIM = 0, DIVE = 1;
    /** Faixa de altura das nuvens. */
    public static final int LOW = 256, HIGH = 284;
    /** Uma nadada completa, em ticks. */
    public static final float STROKE = 120;

    /** roll e pitch em radianos; song: garganta cheia cantando. */
    public final Ease roll = new Ease(0.03F, 1), pitch = new Ease(0.04F, 1), song = new Ease(0.04F, 1);
    private double heading = Double.NaN, slope, level = 270;
    private float want;
    private int singing;

    public CloudWhale(EntityType<? extends CloudWhale> type, Level level) { super(type, level); setNoGravity(true); xpReward = 12; }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 160).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FLYING_SPEED, 0.12);
    }

    /** Fase da nadada: a mesma nos dois lados e diferente em cada baleia. */
    public float stroke(float partial) { return (tickCount + partial) / STROKE * Mth.TWO_PI + getId(); }

    @Override
    protected void customServerAiStep() {
        if (Double.isNaN(heading)) heading = Math.toRadians(getYRot() + 90);
        if (random.nextInt(260) == 0) want = (random.nextFloat() - 0.5F) * 0.008F;
        if (random.nextInt(500) == 0) level = LOW + random.nextInt(HIGH - LOW);
        double floor = level().getHeight(Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ()) + 14;
        double to = state() == DIVE ? Math.max(floor, LOW - 40) : Math.max(floor, level);
        if (state() == DIVE && stateTime > 400) setState(SWIM);
        // montanha a frente: vira para o lado mais baixo
        double ahead = height(heading, 28);
        if (ahead + 6 > getY()) want = height(heading - 0.7, 28) < height(heading + 0.7, 28) ? -0.014F : 0.014F;
        else if (Math.abs(want) > 0.008F) want = 0;
        heading += want;
        slope += (Mth.clamp((to - getY()) / 24, -0.6, 0.45) - slope) * 0.02;
        // empurra na batida da cauda e desliza no resto; com gente nas costas vai mais manso
        double push = 0.75 + 0.35 * Math.max(0, Math.sin(stroke(0))), speed = getAttributeValue(Attributes.FLYING_SPEED) * push * (state() == DIVE ? 2.4 : 1);
        Vec3 v = new Vec3(Math.cos(heading) * speed, slope * speed, Math.sin(heading) * speed);
        setDeltaMovement(getDeltaMovement().lerp(v, 0.08));
        faceYaw((float) Math.toDegrees(heading) - 90, 2);
    }

    private double height(double a, double far) {
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(getX() + Math.cos(a) * far), Mth.floor(getZ() + Math.sin(a) * far));
    }

    @Override
    public void tick() {
        super.tick();
        carry();
    }

    /** Leva quem esta de pe no dorso. O jogador se move no proprio cliente; os outros, no servidor. */
    private void carry() {
        if (!level().isClientSide) {
            AABB back = getBoundingBox();
            // para o servidor, quem anda no dorso esta no ar: sem isto ele seria expulso por voar
            for (ServerPlayer p : level().getEntitiesOfClass(ServerPlayer.class, new AABB(back.minX - 1, back.maxY - 2, back.minZ - 1, back.maxX + 1, back.maxY + 2, back.maxZ + 1))) {
                p.connection.aboveGroundTickCount = 0;
                p.resetFallDistance();
            }
        }
        if (moved.lengthSqr() < 1e-8) return;
        // quem estava no dorso antes deste passo; medir pela caixa nova derrubaria a pessoa numa subida forte
        AABB b = getBoundingBox().move(moved.scale(-1));
        double top = getBoundingBox().maxY;
        List<Entity> on = level().getEntities(this, new AABB(b.minX, b.maxY - 0.6, b.minZ, b.maxX, b.maxY + 0.8, b.maxZ),
                e -> !e.isPassenger() && !(e instanceof CloudWhale) && (level().isClientSide ? e.isControlledByLocalInstance() : !(e instanceof ServerPlayer)) && e.getY() > b.maxY - 0.7 && e.getDeltaMovement().y < 0.1);
        for (Entity e : on) {
            e.setPos(e.getX() + moved.x, Math.max(e.getY() + moved.y, top), e.getZ() + moved.z);
            e.setOnGround(true);
            e.resetFallDistance();
        }
    }

    /** No servidor o dorso nao barra jogadores: a posicao deles chega atrasada e bater na baleia de agora os jogaria para tras. */
    @Override public boolean canBeCollidedWith() { return isAlive() && level().isClientSide; }
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() {}
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public int getAmbientSoundInterval() { return 500; }
    @Override protected float getSoundVolume() { return 5; }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(true);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hit = super.hurt(s, amount);
        if (hit && !level().isClientSide && isAlive()) setState(DIVE);
        return hit;
    }

    @Override public void playAmbientSound() { super.playAmbientSound(); level().broadcastEntityEvent(this, (byte) 70); }
    @Override public void handleEntityEvent(byte id) { if (id == 70) singing = 90; else super.handleEntityEvent(id); }

    /** Longe demais do jogador para o desenho normal de bichos: e grande, aparece de longe. */
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 220 * 220; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(6, 2, 6); }

    @Override
    protected void animate() {
        roll.tick(Mth.clamp(turn.value() * 0.25F, -0.35F, 0.35F));
        pitch.tick((float) Mth.clamp(moved.y * 3, -0.5, 0.5));
        if (singing > 0) singing--;
        song.tick(singing > 0 ? 1 : 0);
        // gotas de acido escorrem das barbas
        if (random.nextInt(3) == 0) {
            Vec3 f = Vec3.directionFromRotation(0, yBodyRot), r = new Vec3(-f.z, 0, f.x);
            Vec3 at = position().add(f.scale(2 + random.nextDouble() * 4)).add(r.scale((random.nextDouble() - 0.5) * 4));
            level().addParticle(ParticleTypes.FALLING_HONEY, at.x, at.y + 0.2, at.z, 0, 0, 0);
        }
    }
}
