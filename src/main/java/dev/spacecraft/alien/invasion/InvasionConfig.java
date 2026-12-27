package dev.spacecraft.alien.invasion;

import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Opcoes do jogador: forca da invasao e o que acontece com a base. Mudam na tela de mods ou no arquivo spacecraft-invasao.toml. */
public final class InvasionConfig {
    public enum Strength {
        OFF(0, 0, 0), LIGHT(2, 0.6F, 0.6F), NORMAL(3, 1, 1), BRUTAL(5, 1.6F, 1.5F);
        public final int waves; public final float troops, attention;
        Strength(int waves, float troops, float attention) { this.waves = waves; this.troops = troops; this.attention = attention; }
    }
    /** REBUILD: o que caiu volta sozinho quando o jogador vence. */
    public enum Damage { NONE, REBUILD, PERMANENT }

    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<Strength> STRENGTH;
    private static final ModConfigSpec.EnumValue<Damage> DAMAGE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        STRENGTH = b.comment("Forca da invasao Tarv: OFF desliga, LIGHT, NORMAL ou BRUTAL").translation("spacecraft.config.invasion_strength").defineEnum("strength", Strength.NORMAL);
        DAMAGE = b.comment("Dano na base: NONE nao quebra nada, REBUILD quebra e se refaz quando voce vence, PERMANENT fica quebrado. Baus e maquinas nunca quebram.")
                .translation("spacecraft.config.invasion_damage").defineEnum("base_damage", Damage.REBUILD);
        SPEC = b.build();
    }

    private InvasionConfig() {}

    public static void init() { ModLoadingContext.get().getActiveContainer().registerConfig(ModConfig.Type.SERVER, SPEC, "spacecraft-invasao.toml"); }

    public static Strength strength() { return SPEC.isLoaded() ? STRENGTH.get() : Strength.OFF; }
    public static Damage damage() { return SPEC.isLoaded() ? DAMAGE.get() : Damage.NONE; }
    public static void set(Strength s) { STRENGTH.set(s); SPEC.save(); }
    public static void set(Damage d) { DAMAGE.set(d); SPEC.save(); }
}
