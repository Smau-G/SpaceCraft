package dev.spacecraft.hangar;

import dev.spacecraft.life.Sfx;
import dev.spacecraft.life.ship.Vessel;
import dev.spacecraft.ship.ShipEntity;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Avarias. O casco e o mesmo do Vessel, que o soldador conserta; cada pancada estraga tambem o sistema que fica onde ela pegou.
 * Um sistema nunca fica pior do que o casco permite, entao soldar o casco cura os sistemas junto, sem mais nada para avisar.
 * Casco a zero nao destroi a nave: ela apaga e so volta a ligar com um quarto do casco refeito, no lugar onde caiu.
 */
public final class ShipDamage {
    public enum Kind { IMPACT, LASER, BITE, RAM, DRAIN, EMP, HEAT }
    public enum System {
        ENGINE, TANK, COMPUTER, AIR;
        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    /** Parte do casco que precisa estar inteira para uma nave apagada ligar de novo. */
    public static final float REVIVE = 0.25F;

    private ShipDamage() {}

    // ---------------------------------------------------------------- leitura, igual nos dois lados

    /** 0 inteiro, 1 perdido. */
    static double system(CompoundTag parts, double maxHull, System s) {
        double raw = parts.getCompound("Broken").getFloat(s.id());
        if (raw <= 0) return 0;
        double lost = parts.contains("Hull") ? 1 - parts.getFloat("Hull") / maxHull : 0;
        return Math.min(raw, Math.max(0, lost * 1.6));
    }
    public static double system(ShipEntity s, System y) { return system(s.parts(), s.maxHull(), y); }

    /** Nave morta: nao liga, nao atira e cai se estiver no ar. */
    public static boolean disabled(Entity e) {
        if (e instanceof ShipEntity s) return s.parts().getBoolean("Dead") && s.hull() < s.maxHull() * REVIVE;
        return e instanceof Vessel v && v.hull() <= 0;
    }

    /** Carga do escudo, 0 a 1; 0 tambem para quem nao tem escudo. */
    public static float shield(Entity e) {
        if (!(e instanceof ShipEntity s)) return 0;
        double max = maxShield(s);
        return max <= 0 ? 0 : (float) Math.clamp(charge(s, max) / max, 0, 1);
    }
    static double maxShield(ShipEntity s) { return ShipStats.value(s.shipId(), s.parts(), "shield", 0); }
    private static double charge(ShipEntity s, double max) { return s.parts().contains("Shield") ? s.parts().getFloat("Shield") : max; }

    /** Segura o ar da cabine. Com o sistema de ar perdido, so o traje salva. */
    public static boolean airtight(ShipEntity s) { return !disabled(s) && system(s, System.AIR) < 0.7; }

    // ---------------------------------------------------------------- pancadas, so no servidor

    public static void hit(Entity ship, Vec3 at, float damage, Kind kind, @Nullable Entity attacker) {
        if (ship.level().isClientSide || damage <= 0 || ship.isRemoved()) return;
        if (!(ship instanceof ShipEntity s)) {
            // nave feita de blocos: so o casco
            if (ship instanceof Vessel v && kind != Kind.DRAIN) v.setHull(Math.max(0, v.hull() - damage));
            return;
        }
        ServerLevel l = (ServerLevel) s.level();
        CompoundTag t = s.parts().copy();
        String id = s.shipId();
        float max = s.maxHull(), before = s.hull();
        boolean wasDead = disabled(s);

        double shield = maxShield(s);
        if (shield > 0 && kind != Kind.DRAIN && kind != Kind.IMPACT) {
            double c = charge(s, shield), want = kind == Kind.EMP ? damage * 3 : damage, took = Math.min(c, want);
            t.putFloat("Shield", (float) (c - took));
            t.putLong("ShieldAt", l.getGameTime());
            damage *= (float) (1 - took / want);
            if (took > 0) {
                l.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 14, 0.5, 0.5, 0.5, 0.3);
                l.playSound(null, at.x, at.y, at.z, Sfx.of("ship.sparrow.rcs"), SoundSource.NEUTRAL, 0.8F, 1.6F);
                if (c - took <= 0) Voice.say(s, "shield_down");
            }
            if (damage <= 0.01F) { s.setParts(t); return; }
        }

        if (kind == Kind.DRAIN) { s.setFuel((int) Math.max(0, s.fuel() - damage * 40)); Voice.say(s, "drain"); return; }
        Vector3f local = new Quaternionf(s.rot()).conjugate().transform(at.subtract(s.getX(), s.getY() + s.spec().pivot(), s.getZ()).toVector3f());
        double len = s.spec().json().has("length") ? s.spec().json().get("length").getAsDouble() : s.spec().width();
        double along = Math.clamp(local.z / (len / 2), -1, 1);
        if (along < -0.4 && (kind == Kind.IMPACT || kind == Kind.RAM || kind == Kind.BITE)) damage *= (float) ShipStats.value(id, t, "front", 1);

        System y = kind == Kind.EMP ? System.COMPUTER : along > 0.35 ? System.ENGINE : along < -0.35 ? System.COMPUTER : l.random.nextBoolean() ? System.TANK : System.AIR;
        CompoundTag broken = t.getCompound("Broken");
        float was = (float) system(t, max, y), more = damage / max * (1.2F + l.random.nextFloat() * 1.4F);
        if (y == System.COMPUTER && ShipStats.has(id, t, "crest")) more *= 0.5F;
        if (kind == Kind.EMP) more = damage / 40;
        broken.putFloat(y.id(), Math.min(1, was + more));
        t.put("Broken", broken);
        float hull = kind == Kind.EMP ? Math.min(before, max * 0.97F) : Math.max(0, before - damage);
        // o computador queimado precisa de algum dano no casco para existir
        if (kind == Kind.EMP) hull = Math.min(hull, max * (1 - Math.min(1, was + more) / 1.6F * 0.35F));
        t.putFloat("Hull", hull);
        Limb torn = kind == Kind.EMP || kind == Kind.IMPACT && damage < max * 0.3F ? null : wound(s, t, local, len, damage / max);
        // nave morta que continua apanhando nao aguenta: explode de vez
        float wreck = t.getFloat("Wreck") + Math.max(0, damage - before);
        boolean weapon = kind != Kind.EMP && kind != Kind.IMPACT;
        if (hull <= 0) t.putFloat("Wreck", weapon ? wreck : t.getFloat("Wreck"));
        if (hull <= 0) t.putBoolean("Dead", true);
        s.setParts(t);
        if (torn != null) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntity(s, new HangarNet.Torn(s.getId(), (byte) torn.ordinal()));
            sound(l, at, net.minecraft.sounds.SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 4, 0.5F);
            sound(l, at, net.minecraft.sounds.SoundEvents.ANVIL_LAND, 3, 0.5F);
            sound(l, at, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), 4, 1.3F);
        }
        if (weapon && wreck > max * 0.55F) { blow(s, attacker); return; }

        l.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, Math.min(20, 3 + (int) (damage / 6)), 0.4, 0.4, 0.4, 0);
        l.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, Math.min(30, 4 + (int) (damage / 4)), 0.5, 0.5, 0.5, 0.05);
        l.playSound(null, at.x, at.y, at.z, Sfx.of("ship.damage"), SoundSource.NEUTRAL, Math.min(3, 0.7F + damage / 60), 0.9F + l.random.nextFloat() * 0.2F);
        if (!wasDead && disabled(s)) die(s, l);
        else if (hull < max * 0.3F && before >= max * 0.3F) Voice.say(s, "critical");
        else if (was < 0.35F && system(s, y) >= 0.35) Voice.say(s, "broken_" + y.id());
        else if (damage > max * 0.04F) Voice.say(s, "hit");
    }

    static void sound(ServerLevel l, Vec3 at, net.minecraft.sounds.SoundEvent e, float loud, float pitch) { l.playSound(null, at.x, at.y, at.z, e, SoundSource.NEUTRAL, loud, pitch); }

    /** Soma o estrago no pedaco atingido. Devolve o pedaco se ele acabou de se soltar. */
    @Nullable private static Limb wound(ShipEntity s, CompoundTag t, Vector3f local, double len, float part) {
        double side = s.spec().width() * 0.42;
        Limb b = Math.abs(local.x) > side && local.z < len * 0.36 ? local.x > 0 ? Limb.WING_R : Limb.WING_L : local.z > len * 0.3 ? local.x > 0 ? Limb.TAIL_R : Limb.TAIL_L : null;
        if (b == null || b.torn(t)) return null;
        CompoundTag c = t.getCompound("Limbs");
        float now = c.getFloat(b.id()) + part / Limb.TOUGH;
        c.putFloat(b.id(), Math.min(1, now));
        t.put("Limbs", c);
        return now >= 1 ? b : null;
    }

    /** Fim da linha: a nave vira pedacos, e quem estava dentro sai voando. Parte das pecas montadas sobra. */
    static void blow(ShipEntity s, @Nullable Entity by) {
        ServerLevel l = (ServerLevel) s.level();
        Vec3 c = s.position().add(0, s.spec().pivot(), 0);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntity(s, new HangarNet.Torn(s.getId(), HangarNet.Torn.ALL));
        List<Entity> crew = List.copyOf(s.getPassengers());
        s.ejectPassengers();
        Vec3 fly = s.getDeltaMovement();
        for (Entity e : crew) {
            e.hurt(l.damageSources().explosion(s, by), 17);
            e.setDeltaMovement(new Vec3((l.random.nextDouble() - 0.5) * 1.2, 0.9, (l.random.nextDouble() - 0.5) * 1.2).add(fly.scale(0.25)));
            e.hurtMarked = true;
        }
        for (Parts.Slot k : Parts.slots(s.shipId())) {
            String o = Parts.chosen(s.shipId(), k, s.parts());
            if (!o.equals("none") && l.random.nextFloat() < 0.4F) s.spawnAtLocation(new net.minecraft.world.item.ItemStack(PartItems.get(s.shipId(), k.id(), o)));
        }
        sound(l, c, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), 10, 0.5F);
        sound(l, c, net.minecraft.sounds.SoundEvents.DRAGON_FIREBALL_EXPLODE, 8, 0.6F);
        l.explode(s, l.damageSources().explosion(s, by), null, c, (float) Math.min(7, 2 + s.spec().width() * 0.4), false, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
        s.discard();
    }

    /** Sem as duas asas nao ha o que segure a nave no ar; no espaco ela ainda anda. */
    public static boolean grounded(ShipEntity s) { return disabled(s) || !s.inSpace() && Limb.count(s.parts(), true) == 2; }

    private static void die(ShipEntity s, ServerLevel l) {
        l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, s.getX(), s.getY() + s.spec().pivot(), s.getZ(), 2, s.spec().width() / 3, 1, s.spec().width() / 3, 0);
        l.playSound(null, s.getX(), s.getY(), s.getZ(), Sfx.of("machine.power_down"), SoundSource.NEUTRAL, 3, 0.7F);
        for (Entity e : s.getPassengers()) if (e instanceof Player p) p.displayClientMessage(Component.translatable("spacecraft.ship.dead", (int) Math.ceil(s.maxHull() * REVIVE)), false);
        Voice.say(s, "dead");
    }

    /** Ligada em ShipHooks.impact. Ate uns 10 blocos por segundo a nave aguenta; dali em diante a conta cresce depressa. */
    static void crash(ShipEntity s, double speed, Vec3 normal) {
        long now = s.level().getGameTime();
        Hangar.State st = Hangar.state(s);
        if (now - st.crashed < 8 || speed < 10) return;
        st.crashed = now;
        // com a broca girando, a proa come a parede em vez de amassar
        if (speed < 60 && s.engine().x > 0.05F && ShipStats.has(s.shipId(), s.parts(), "drill") && !(normal.y > 0.5)) return;
        double w = s.spec().width() / 2, h = s.spec().pivot();
        Vec3 at = new Vec3(s.getX() - normal.x * w, s.getY() + h - normal.y * h, s.getZ() - normal.z * w);
        // de bico: o lado que bate e a proa
        Vector3f f = s.rot().transform(new Vector3f(0, 0, -1));
        double len = s.spec().json().has("length") ? s.spec().json().get("length").getAsDouble() : w * 2;
        if (f.x * normal.x + f.y * normal.y + f.z * normal.z < -0.5) at = new Vec3(s.getX() + f.x * len / 2, s.getY() + h + f.y * len / 2, s.getZ() + f.z * len / 2);
        float damage = (float) (Math.pow((speed - 9) / 10, 1.6) * 22 * Math.pow(s.maxHull() / 100, 0.45));
        float felt = (float) Math.min(speed * 0.35, damage / s.maxHull() * 26);
        hit(s, at, damage, Kind.IMPACT, null);
        if (speed > 170) { blow(s, null); return; }
        if (speed > 16) for (Entity e : s.getPassengers()) e.hurt(s.damageSources().flyIntoWall(), felt);
        if (speed > 25) ((ServerLevel) s.level()).sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 6, w / 2, 1, w / 2, 0);
    }

    /** Ligada em ShipHooks.hurt. Verdadeiro = golpe tratado aqui. */
    static boolean hurt(ShipEntity s, DamageSource src, float amount) {
        Entity direct = src.getDirectEntity(), by = src.getEntity();
        if (by != null && s.hasPassenger(by)) return true;
        // tiro de mao que o jogo entrega como soco: veio de longe demais para ser soco
        boolean shot = by instanceof Player q && direct == q && s.getBoundingBox().distanceToSqr(q.getEyePosition()) > 49;
        if (by instanceof Player p && direct == p && !shot && !src.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) {
            // quem quebrou longe de casa conserta ali mesmo: nave estragada nao cabe no bolso
            if (!p.getAbilities().instabuild && p.isShiftKeyDown() && !s.isVehicle() && s.hull() < s.maxHull() * 0.5F) {
                p.displayClientMessage(Component.translatable("spacecraft.ship.too_broken"), true);
                return true;
            }
            return false;
        }
        boolean blast = src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
        if (direct == null && !blast) return true;
        Vec3 at = src.getSourcePosition() == null ? s.position().add(0, s.spec().pivot(), 0) : s.getBoundingBox().getCenter().lerp(src.getSourcePosition(), 0.35);
        if (!blast && by instanceof LivingEntity g && g.distanceToSqr(s) > 9) {
            // segue a mira de quem atirou: o furo aparece onde a pessoa mirou, e vidro nao segura bala
            Vec3 eye = g.getEyePosition(), far = eye.add(g.getLookAngle().scale(400));
            at = Hull.clip(s, eye, far, 0.3).orElse(at);
            for (Entity e : s.getPassengers()) if (e.getBoundingBox().inflate(0.35).clip(eye, far).isPresent()) { e.hurt(src, amount * 0.6F); amount *= 0.4F; break; }
        }
        hit(s, at, amount, blast ? Kind.HEAT : shot || src.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE) ? Kind.LASER : Kind.BITE, by);
        return true;
    }

    /** Um passo por segundo no servidor: escudo volta, tanque vaza, avaria curada sai da ficha. */
    static void second(ShipEntity s) {
        CompoundTag p = s.parts();
        double max = maxShield(s);
        if (max > 0 && p.contains("Shield") && !disabled(s) && s.level().getGameTime() - p.getLong("ShieldAt") > 120) {
            CompoundTag t = p.copy();
            double c = p.getFloat("Shield") + max / 40;
            if (c >= max) { t.remove("Shield"); t.remove("ShieldAt"); } else t.putFloat("Shield", (float) c);
            s.setParts(p = t);
        }
        double hole = system(s, System.TANK);
        if (hole > 0.15) s.burn(s.spec().fuel() * hole / 900);
        if ((p.contains("Broken") || p.contains("Limbs")) && s.hull() >= s.maxHull() || p.getBoolean("Dead") && !disabled(s)) {
            CompoundTag t = p.copy();
            if (s.hull() >= s.maxHull()) { t.remove("Broken"); t.remove("Limbs"); }
            t.remove("Wreck");
            boolean back = t.getBoolean("Dead");
            t.remove("Dead");
            s.setParts(t);
            Voice.say(s, back ? "revived" : "repaired");
        }
    }
}
