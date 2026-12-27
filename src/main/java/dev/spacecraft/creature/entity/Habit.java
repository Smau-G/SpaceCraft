package dev.spacecraft.creature.entity;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/** O costume de uma especie que faz o que nenhuma outra faz. Corre por cima do cerebro comum de {@link GenCreature}. */
abstract class Habit {
    protected final GenCreature e;

    protected Habit(GenCreature e) { this.e = e; }

    @Nullable
    static Habit of(GenCreature e) {
        return switch (e.kind().id()) {
            case "choir_ray" -> new ChoirSong(e);
            case "abyss_shell" -> new AbyssShell(e);
            case "lode_whale" -> new LodeBack(e);
            case "acid_petal" -> new CleanDrip(e);
            default -> null;
        };
    }

    /** Um tick no servidor; verdadeiro se este costume cuidou do bicho e o cerebro comum deve ficar quieto. */
    boolean tick() { return false; }

    /** Um tick no cliente. */
    void show() {}

    /** Clique com a mao; verdadeiro se serviu para alguma coisa. */
    boolean use(Player p, InteractionHand hand) { return false; }

    /** Verdadeiro se o golpe nao machuca. */
    boolean shrug(DamageSource s) { return false; }

    void save(CompoundTag t) {}
    void load(CompoundTag t) {}
}
