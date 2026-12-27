package dev.spacecraft.creature.entity;

import dev.spacecraft.creature.ModCreatures;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.NoteBlockEvent;

/** O Cantor do Abismo repete cinco notas. Quem devolve as cinco num bloco musical e levado ate a concha da Perola. */
public final class ChoirSong extends Habit {
    /** Em cliques do bloco musical: re, la, mi, do, sol. */
    static final int[] SONG = {8, 15, 22, 18, 13};
    private static final int BEAT = 14, EARSHOT = 48, PATIENCE = 160, JOURNEY = 6000;

    private int rest = 100, note = -1, beat, heard, silence, trip;
    @Nullable private Vec3 site;

    ChoirSong(GenCreature e) { super(e); }

    @Override
    boolean tick() {
        if (heard > 0 && --silence <= 0) heard = 0;
        if (note >= 0) { sing(); return true; }
        if (site != null) return guide();
        if (heard > 0) { listen(); return true; }
        if (--rest <= 0) {
            rest = 500 + e.getRandom().nextInt(300);
            if (e.level().getNearestPlayer(e, EARSHOT) != null) { note = 0; beat = 0; }
        }
        return false;
    }

    private void sing() {
        e.still();
        e.setState(GenCreature.SHOW);
        if (beat-- > 0) return;
        if (note == SONG.length) { note = -1; e.setState(GenCreature.IDLE); return; }
        voice(SONG[note++], 3.5F);
        beat = BEAT;
    }

    private void voice(int n, float volume) {
        float pitch = NoteBlock.getPitchFromNote(n);
        e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.NEUTRAL, volume, pitch);
        // uma segunda voz, bem mais fraca, da o corpo grave do canto
        e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.NEUTRAL, volume * 0.35F, pitch);
        if (e.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.NOTE, e.getX(), e.getY() + e.getBbHeight() + 0.5, e.getZ(), 0, n / 24.0, 0, 0, 1);
    }

    private void listen() {
        e.still();
        Player p = e.level().getNearestPlayer(e, EARSHOT);
        if (p != null) e.face(p.getX(), p.getZ(), 2.5F);
    }

    private void hear(int n) {
        if (site != null || note >= 0) return;
        heard = n == SONG[heard] ? heard + 1 : n == SONG[0] ? 1 : 0;
        silence = PATIENCE;
        if (heard == 0) return;
        if (e.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.GLOW, e.getX(), e.getY() + 1, e.getZ(), 6 * heard, 1.6, 0.6, 1.6, 0.02);
        if (heard < SONG.length) return;
        heard = 0;
        trip = JOURNEY;
        note = 0;
        beat = 20;
        site = AbyssShell.nearest((ServerLevel) e.level(), e.position());
    }

    /** Vai na frente, devagar o bastante para ser seguido, e espera quem ficou para tras. */
    private boolean guide() {
        Player p = e.level().getNearestPlayer(e, 64);
        if (--trip <= 0 || p == null && trip < JOURNEY - 400) { site = null; e.setState(GenCreature.IDLE); return false; }
        double dx = site.x - e.getX(), dz = site.z - e.getZ(), flat = Math.sqrt(dx * dx + dz * dz);
        ServerLevel l = (ServerLevel) e.level();
        if (e.tickCount % 3 == 0) l.sendParticles(ParticleTypes.GLOW, e.getX(), e.getY() + 0.4, e.getZ(), 2, 0.9, 0.2, 0.9, 0);
        if (flat < 40 && l.isPositionEntityTicking(BlockPos.containing(site))) {
            AbyssShell shell = AbyssShell.at(l, site);
            if (flat < 7) {
                if (shell != null) shell.answer();
                site = null;
                note = 0;
                beat = 10;
                return true;
            }
        }
        if (p != null && p.distanceTo(e) > 26) { e.setState(GenCreature.IDLE); listen(); return true; }
        if (e.state() != GenCreature.MOVE) e.setState(GenCreature.MOVE);
        // alto no caminho, baixo na chegada
        e.advance(new Vec3(site.x, site.y + 5 + Math.min(14, flat * 0.3), site.z), 0.24);
        return true;
    }

    // ---------------------------------------------------------------- ouvido

    public static void note(NoteBlockEvent.Play ev) {
        if (ev.getLevel() instanceof ServerLevel l) spread(l, ev.getPos(), ev.getVanillaNoteId());
    }

    /** O bloco musical se cala com agua em cima. No mar de Europa ele toca abafado, senao ninguem responderia ao Cantor. */
    public static void strike(PlayerInteractEvent.LeftClickBlock ev) {
        if (ev.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) drowned(ev.getLevel(), ev.getPos(), 0);
    }

    public static void tune(PlayerInteractEvent.RightClickBlock ev) {
        if (!ev.getEntity().isSecondaryUseActive() && ev.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) drowned(ev.getLevel(), ev.getPos(), 1);
    }

    private static void drowned(Level level, BlockPos at, int more) {
        if (!(level instanceof ServerLevel l) || !l.getBlockState(at).is(Blocks.NOTE_BLOCK) || l.getFluidState(at.above()).isEmpty()) return;
        int n = (l.getBlockState(at).getValue(NoteBlock.NOTE) + more) % 25;
        l.playSound(null, at, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.RECORDS, 2, NoteBlock.getPitchFromNote(n));
        l.sendParticles(ParticleTypes.NOTE, at.getX() + 0.5, at.getY() + 1.2, at.getZ() + 0.5, 0, n / 24.0, 0, 0, 1);
        spread(l, at, n);
    }

    private static void spread(ServerLevel l, BlockPos at, int n) {
        List<GenCreature> near = l.getEntities(ModCreatures.GEN.get("leviathan").get(), new AABB(at).inflate(EARSHOT), g -> g.isAlive() && g.habit() instanceof ChoirSong);
        for (GenCreature g : near) ((ChoirSong) g.habit()).hear(n);
    }
}
