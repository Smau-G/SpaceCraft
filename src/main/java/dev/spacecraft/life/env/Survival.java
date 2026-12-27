package dev.spacecraft.life.env;

import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.Sfx;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.ChatFormatting;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.core.Universe;
import dev.spacecraft.life.JetPayload;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.LifeTags;
import dev.spacecraft.life.VitalsPayload;
import dev.spacecraft.life.suit.Suit;
import dev.spacecraft.life.suit.SuitModule;
import dev.spacecraft.world.ModWorld;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** As regras do corpo: ar, vacuo, frio, calor, radiacao. Tudo no servidor. */
@EventBusSubscriber(modid = SpaceCraft.ID)
public final class Survival {
    public static final ResourceKey<DamageType> VACUUM = damage("vacuum"), COLD = damage("space_cold"), HEAT = damage("space_heat"), RADIATION = damage("radiation");
    private static final ResourceLocation LEGS_STEP = SpaceCraft.id("exo_legs_step"), LEGS_JUMP = SpaceCraft.id("exo_legs_jump"),
            SICK = SpaceCraft.id("radiation_sickness");
    /** Segundos de corpo exposto ao vacuo antes de doer. */
    private static final int VACUUM_GRACE = 60;
    private static final Map<UUID, Integer> JETS = new ConcurrentHashMap<>();
    private static final Map<LivingEntity, Boolean> MOB_AIR = new WeakHashMap<>();

    private static ResourceKey<DamageType> damage(String n) { return ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, SpaceCraft.id(n)); }

    private static DamageSource source(Level l, ResourceKey<DamageType> k) { return l.damageSources().source(k); }

    private static BlockPos head(Entity e) { return BlockPos.containing(e.getX(), e.getEyeY(), e.getZ()); }

    /** So vale a pena calcular no cosmos e no ceu muito alto da Terra. */
    private static boolean wild(Entity e) { return e.level().dimension() == ModWorld.COSMOS || e.getY() > 384 && e.level().dimension() == Level.OVERWORLD; }

    // ---------------------------------------------------------------- ar

    @SubscribeEvent
    static void breathe(LivingBreatheEvent e) {
        LivingEntity who = e.getEntity();
        if (who.level().isClientSide || who.getType().is(LifeTags.VACUUM_NATIVE)) {
            if (who.getType().is(LifeTags.VACUUM_NATIVE)) e.setCanBreathe(true);
            return;
        }
        if (who instanceof Player p) {
            Vitals v = p.getData(LifeContent.VITALS);
            boolean under = !e.canBreathe();
            if (v.air && !under || p.getAbilities().invulnerable) return;
            Suit s = Suit.of(p);
            if (s != null && s.oxygen() > 0) {
                e.setCanBreathe(true);
                return;
            }
            if (under) return;
            e.setCanBreathe(false);
            // No vacuo o ar sai do pulmao: tres vezes mais rapido que embaixo d'agua.
            e.setConsumeAirAmount(v.pressure < 0.05f && !Suit.helmet(p) ? 3 : 1);
        } else if (wild(who) && !who.isInvertedHealAndHarm()) {
            boolean air = who.tickCount % 40 == who.getId() % 40 || !MOB_AIR.containsKey(who)
                    ? remember(who, Air.sheltered(who) || Air.breathable(who.level(), head(who))) : MOB_AIR.get(who);
            if (!air) { e.setCanBreathe(false); e.setConsumeAirAmount(3); }
        }
    }

    private static boolean remember(LivingEntity e, boolean air) { MOB_AIR.put(e, air); return air; }

    // ---------------------------------------------------------------- corpo

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.isAlive()) return;
        if (p.tickCount % 10 == 0) step(p);
        jet(p);
    }

    private static void step(ServerPlayer p) {
        Vitals v = p.getData(LifeContent.VITALS);
        ServerLevel level = p.serverLevel();
        BlockPos at = head(p);
        boolean god = p.getAbilities().invulnerable;
        Suit suit = Suit.of(p);
        v.suited = suit != null;

        boolean wild = wild(p);
        Climate c = Climate.at(level, at);
        AirZone zone = Air.zoneAt(level, at);
        boolean room = zone != null && zone.pressure >= AirZone.BREATHABLE, ship = Air.sheltered(p);
        if (!wild || Double.isNaN(v.around) || v.world != c.body()) v.around = wild ? c.temperature() : 21;
        else v.around += (c.temperature() - v.around) * (1 - Math.pow(0.5, 0.5 / Climate.halfLife(c.body())));
        v.world = c.body();
        v.outside = (float) v.around;
        v.pressure = ship ? 1 : zone != null ? (float) Math.max(zone.pressure, Math.min(1, c.pressure())) : wild ? (float) c.pressure() : 1;
        v.air = !wild || ship || room || c.breathable();
        v.felt = ship ? 21 : room && !Double.isNaN(zone.temperature) ? (float) zone.temperature : v.outside;
        if (p.tickCount % 40 == 0) v.fire = ship || !wild ? 0 : warmth(level, at, v.pressure);
        // O fogo tira do frio, mas so queima quem ja esta quente ou chega perto demais.
        if (v.fire > 0) v.felt = v.felt < 21 ? Math.min(Math.max(21, v.fire - 100), v.felt + v.fire) : v.felt + v.fire * 0.15f;
        sun(p, v, c, wild);
        v.radiation = ship ? 0 : wild ? (float) c.radiation() : 0;

        double lo = -10, hi = 45, shield = 0;
        if (suit != null) {
            lo = suit.cold();
            hi = suit.hot();
            shield = suit.radiation();
            if (!v.air || p.isUnderWater()) {
                // 2 mB por segundo; o reciclador economiza metade.
                if (p.tickCount % (suit.has(SuitModule.RECYCLER) ? 20 : 10) == 0) suit.addOxygen(-1);
                warnOxygen(p, v, suit);
            }
            // Aquecer e resfriar custa energia conforme a distancia de 21 graus.
            double work = Math.abs(v.felt - Climate.COMFORT);
            if (work > 25) suit.addEnergy(-(int) Math.min(400, work * 0.6));
            if (suit.has(SuitModule.SOLAR) && c.sun() > 0.05) suit.addEnergy((int) (c.sun() * 160));
            if (p.tickCount % 20 == 0) legs(p, suit, c.gravity());
        } else if (p.tickCount % 20 == 0) legs(p, null, 1);

        if (!god) {
            heat(p, v, lo, hi);
            radiation(p, v, shield);
            boolean exposed = v.pressure < 0.05f && suit == null;
            v.vacuumTicks = exposed ? v.vacuumTicks + 10 : 0;
            if (v.vacuumTicks > VACUUM_GRACE && p.tickCount % 20 == 0) p.hurt(source(level, VACUUM), 2);
            // Pressao esmagadora (Venus): o traje basico nao foi feito para isso.
            if (v.pressure > 20 && (suit == null || suit.tier().ordinal() < 1 && !suit.has(SuitModule.PRESSURE)) && !ship && !room && p.tickCount % 20 == 0) p.hurt(source(level, VACUUM), 3);
        } else {
            v.heat = 0;
            v.dose = 0;
        }
        if (zone != null) blowOut(p, zone);
        float danger = (float) Math.max(0, v.radiation - shield);
        PacketDistributor.sendToPlayer(p, new VitalsPayload(v.air, v.pressure, v.felt, v.heat, v.dose, v.radiation, danger, v.trend));
    }

    /** Avisa quando o dia vira num mundo em que isso muda tudo, a tempo de voltar para a base. */
    private static void sun(ServerPlayer p, Vitals v, Climate c, boolean wild) {
        double swing = wild ? Climate.swing(c.body()) : 0;
        if (swing < 20) { v.sun = Double.NaN; v.trend = 0; return; }
        double was = v.sun, now = Climate.sunHeight(p.level(), p.blockPosition(), c.body());
        v.sun = now;
        v.trend = (byte) (Climate.sunHeight(p.level(), p.blockPosition(), c.body(), 100) > now ? 1 : -1);
        // Um salto grande e teleporte ou mudanca de hora, nao por do sol.
        if (Double.isNaN(was) || Math.abs(now - was) > 0.05 || swing < 60) return;
        var t = c.body().def.json.getAsJsonObject("temperature");
        String key = was >= 0.2 && now < 0.2 ? "dusk" : was < 0 && now >= 0 ? "dawn" : null;
        if (key == null) return;
        p.sendSystemMessage(Component.translatable("message.spacecraft." + key, t.get(key.equals("dusk") ? "night" : "day").getAsInt()).withStyle(key.equals("dusk") ? ChatFormatting.AQUA : ChatFormatting.GOLD));
        p.playNotifySound(Sfx.of("suit.radio_click"), SoundSource.PLAYERS, 0.8f, 1);
    }

    /** Calor de lava, fogo e fornos a ate 3 blocos. Sem ar so chega a metade, por luz. */
    private static float warmth(ServerLevel l, BlockPos at, float pressure) {
        double sum = 0;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, -3, -3), at.offset(3, 2, 3))) {
            BlockState s = l.getBlockState(q);
            if (s.isAir()) continue;
            boolean lit = s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT);
            double heat = s.getFluidState().is(FluidTags.LAVA) ? 500 : s.is(BlockTags.FIRE) || lit && s.is(BlockTags.CAMPFIRES) ? 400
                    : s.is(Blocks.MAGMA_BLOCK) ? 200 : lit && (s.is(Blocks.FURNACE) || s.is(Blocks.BLAST_FURNACE) || s.is(LifeContent.MACHINES.get(MachineKind.ARC_FURNACE).get())) ? 200 : 0;
            if (heat > 0) sum += heat / Math.max(1, q.distSqr(at));
        }
        return (float) (Math.min(sum, 300) * (pressure < 0.05f ? 0.5 : 1));
    }

    /** Fora da faixa: cerca de 60 segundos de aviso antes do primeiro dano; quanto pior, mais rapido. */
    private static void heat(ServerPlayer p, Vitals v, double lo, double hi) {
        if (v.felt < lo) v.heat = Math.max(-100, v.heat - (float) Math.clamp((lo - v.felt) / 60, 0.25, 4));
        else if (v.felt > hi) v.heat = Math.min(100, v.heat + (float) Math.clamp((v.felt - hi) / 60, 0.25, 4));
        else v.heat = Math.abs(v.heat) <= 2.5f ? 0 : v.heat - Math.signum(v.heat) * 2.5f;
        if (v.heat < -35) p.setTicksFrozen(Math.max(p.getTicksFrozen(), (int) (p.getTicksRequiredToFreeze() * Math.min(1, (-v.heat - 35) / 60))));
        if (p.tickCount % 20 != 0) return;
        if (v.heat <= -100) p.hurt(source(p.level(), COLD), 2);
        if (v.heat >= 100) {
            p.hurt(source(p.level(), HEAT), 3);
            if (v.felt > 200) p.igniteForSeconds(1);
        }
    }

    private static void radiation(ServerPlayer p, Vitals v, double shield) {
        double in = Math.max(0, v.radiation - shield);
        // Por meio segundo: 1 = 33 min ate 100, 2 = 7 min, 3 = 2 min.
        if (in > 0) v.dose = (float) Math.min(100, v.dose + (in > 2 ? 0.42 : in > 1 ? 0.12 : 0.025) * Math.min(1, in));
        else v.dose = Math.max(0, v.dose - 0.02f);
        AttributeInstance max = p.getAttribute(Attributes.MAX_HEALTH);
        if (max != null && p.tickCount % 20 == 0) {
            double lost = v.dose < 60 ? 0 : -Math.floor((v.dose - 50) / 10) * 2;
            AttributeModifier old = max.getModifier(SICK);
            if (old == null ? lost != 0 : old.amount() != lost) {
                max.removeModifier(SICK);
                if (lost != 0) max.addTransientModifier(new AttributeModifier(SICK, lost, AttributeModifier.Operation.ADD_VALUE));
                if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
            }
        }
        if (v.dose >= 30 && p.tickCount % 200 == 0) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 260, 0, true, false));
        if (v.dose >= 100 && p.tickCount % 20 == 0) p.hurt(source(p.level(), RADIATION), 3);
    }

    private static void warnOxygen(ServerPlayer p, Vitals v, Suit s) {
        int pct = s.oxygen() * 100 / s.maxOxygen();
        for (int mark : new int[]{50, 25, 10, 0}) {
            if (pct <= mark && v.lastWarn > mark) {
                p.displayClientMessage(Component.translatable("message.spacecraft.oxygen_" + mark), true);
                p.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.7f, mark <= 10 ? 0.7f : 1.4f);
            }
        }
        v.lastWarn = pct;
    }

    private static void legs(ServerPlayer p, Suit s, double g) {
        boolean on = s != null && s.has(SuitModule.EXO_LEGS) && s.energy() > 0;
        set(p.getAttribute(Attributes.STEP_HEIGHT), LEGS_STEP, on ? 0.5 : 0);
        // Impulso para pular 1,25 bloco em gravidade forte cresce com a raiz de g.
        set(p.getAttribute(Attributes.JUMP_STRENGTH), LEGS_JUMP, on && g > 1.05 ? 0.42 * (Math.sqrt(g) - 1) : 0);
    }

    private static void set(AttributeInstance a, ResourceLocation id, double v) {
        if (a == null) return;
        AttributeModifier old = a.getModifier(id);
        if ((old == null ? 0 : old.amount()) == v) return;
        a.removeModifier(id);
        if (v != 0) a.addTransientModifier(new AttributeModifier(id, v, AttributeModifier.Operation.ADD_VALUE));
    }

    /** O ar fugindo puxa quem esta na sala na direcao do furo. */
    private static void blowOut(ServerPlayer p, AirZone z) {
        if (z.state() != AirZone.State.LEAKING || z.leak() == null || z.pressure < 0.05f || p.getAbilities().flying) return;
        Vec3 d = Vec3.atCenterOf(z.leak()).subtract(p.position());
        double len = d.length();
        if (len > 16 || len < 0.5) return;
        p.push(d.scale(z.pressure * 0.9 / (len * Math.max(2, len))));
        p.hurtMarked = true;
    }

    // ---------------------------------------------------------------- propulsor

    public static void jetInput(ServerPlayer p, JetPayload j) {
        if (j.dir() == 0) JETS.remove(p.getUUID()); else JETS.put(p.getUUID(), Integer.signum(j.dir()));
    }

    private static void jet(ServerPlayer p) {
        Integer dir = JETS.get(p.getUUID());
        if (dir == null) return;
        Suit s = Suit.of(p);
        if (s == null || !s.has(SuitModule.JET) || s.energy() < 60 || p.onGround() && dir < 0) { JETS.remove(p.getUUID()); return; }
        s.addEnergy(-60);
        if (dir > 0) p.fallDistance = Math.max(0, p.fallDistance - 1.5f);
        Vec3 back = Vec3.directionFromRotation(0, p.yBodyRot).scale(-0.3);
        if (p.tickCount % 2 == 0)
            p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX() + back.x, p.getY() + 0.9, p.getZ() + back.z, 0, 0, -dir, 0, 0.25);
    }

    @SubscribeEvent static void quit(PlayerEvent.PlayerLoggedOutEvent e) { JETS.remove(e.getEntity().getUUID()); }

    @SubscribeEvent
    static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!e.isEndConquered()) e.getEntity().setData(LifeContent.VITALS, new Vitals());
    }

    // ---------------------------------------------------------------- mundo sem ar

    @SubscribeEvent
    static void changed(BlockEvent.NeighborNotifyEvent e) {
        if (e.getLevel() instanceof ServerLevel l) Air.touched(l, e.getPos());
    }

    private static boolean airless(Level l, BlockPos p) { return l.dimension() == ModWorld.COSMOS && !Air.breathable(l, p); }

    @SubscribeEvent
    static void place(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !e.getPlacedBlock().is(LifeTags.NEEDS_AIR) || !airless(l, e.getPos())) return;
        e.setCanceled(true);
        l.playSound(null, e.getPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.6f);
        if (e.getEntity() instanceof Player p) p.displayClientMessage(Component.translatable("message.spacecraft.no_flame"), true);
    }

    /** Agua sem pressao ferve; no frio, vira gelo. */
    @SubscribeEvent
    static void bucket(PlayerInteractEvent.RightClickItem e) {
        ItemStack held = e.getItemStack();
        if (!(e.getLevel() instanceof ServerLevel l) || !(held.getItem() instanceof BucketItem b) || b.content != Fluids.WATER) return;
        Player p = e.getEntity();
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = l.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(p.blockInteractionRange())), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos at = hit.getBlockPos().relative(hit.getDirection());
        if (!airless(l, at) || !l.getBlockState(at).canBeReplaced() || !p.mayUseItemAt(at, hit.getDirection(), held)) return;
        Climate c = Climate.at(l, at);
        if (c.pressure() > 0.5 && c.temperature() > 0 && c.temperature() < 100) return;
        if (c.temperature() < 0) l.setBlockAndUpdate(at, Blocks.ICE.defaultBlockState());
        l.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 2.2f);
        l.sendParticles(ParticleTypes.CLOUD, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, 14, 0.3, 0.2, 0.3, 0.06);
        if (!p.getAbilities().instabuild) p.setItemInHand(e.getHand(), ItemUtils.createFilledResult(held, p, new ItemStack(Items.BUCKET)));
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
    }

    @SubscribeEvent
    static void grow(CropGrowEvent.Pre e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != ModWorld.COSMOS) return;
        AirZone z = Air.zoneAt(l, e.getPos());
        double t = z != null && !Double.isNaN(z.temperature) ? z.temperature : Climate.at(l, e.getPos()).temperature();
        if (!Air.breathable(l, e.getPos()) || t < 2 || t > 45) e.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
    }

    /** De capacete, sem ar em volta, so da para comer o que tem bico. */
    @SubscribeEvent
    static void eat(LivingEntityUseItemEvent.Start e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        UseAnim a = e.getItem().getUseAnimation();
        if (a != UseAnim.EAT && a != UseAnim.DRINK || e.getItem().is(LifeTags.EDIBLE_IN_HELMET)) return;
        if (p.getData(LifeContent.VITALS).air || p.getAbilities().invulnerable) return;
        e.setCanceled(true);
        p.displayClientMessage(Component.translatable("message.spacecraft.helmet_food"), true);
    }

    /** Tira calor do corpo (Vulto Frio). */
    public static void stealHeat(Player p, float degrees) {
        Vitals v = p.getData(LifeContent.VITALS);
        v.heat = Math.max(-100, v.heat - degrees);
    }
}
