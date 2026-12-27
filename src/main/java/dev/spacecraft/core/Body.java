package dev.spacecraft.core;

import org.joml.Vector3d;

/**
 * Um corpo celeste. Posicao e raio em unidades espaciais (1 u = 1 bloco na regiao de espaco do cosmos).
 * No chao tudo e {@link Frames#SCALE} vezes maior.
 */
public final class Body {
    public enum Kind { STAR, PLANET, MOON, GAS_GIANT, BELT, BLACK_HOLE }

    public final String id;
    public final Kind kind;
    public final StarSystem system;
    public final Body parent;
    /** Muda so por {@link Universe#arrange}. */
    public final Vector3d pos;
    final Vector3d base;
    public final double radius;
    /** Pode ser null: corpo que se ve mas onde ainda nao se pousa. */
    public final WorldDef def;
    /** Celula da superficie no cosmos; -1 quando nao ha chao la (a Terra e o Overworld). */
    public final int cell;
    public final long seed;
    /** Cores para corpos sem ficha, do escuro ao claro. */
    public final int[] palette;
    /** Raio interno e externo dos aneis, em raios do corpo; 0 = sem aneis. */
    public final double ringIn, ringOut;
    /** Nome proprio de quem nao tem ficha; null usa o texto do idioma. */
    public String name;
    /** Tudo que o gerador disse deste corpo; null nos escritos a mao. */
    public dev.spacecraft.universe.Model.Planet planet;

    Body(String id, Kind kind, StarSystem system, Body parent, Vector3d pos, double radius, WorldDef def, int cell, long seed,
         int[] palette, double ringIn, double ringOut) {
        this.id = id; this.kind = kind; this.system = system; this.parent = parent; this.pos = pos; this.base = new Vector3d(pos); this.radius = radius;
        this.def = def; this.cell = cell; this.seed = seed;
        this.palette = def != null ? def.palette : palette;
        this.ringIn = ringIn; this.ringOut = ringOut;
    }

    public boolean isEarth() { return id.equals("earth"); }
    /** A Terra ou a outra Terra de uma incursao: mesmo ar, mesmas nuvens. */
    public boolean earthLike() { return isEarth() || id.equals("earth_twin"); }
    /** Raio no chao, em blocos. */
    public double surfaceRadius() { return radius * Frames.SCALE; }
    /** Volta completa no equador, em blocos. */
    public double circumference() { return 2 * Math.PI * surfaceRadius(); }
    public int baseY() { return def != null ? def.baseY : 63; }
    public int dayTicks() { return def != null ? def.dayTicks : 24000; }
    public double gravity() { return def != null ? def.gravity : 1; }
    public double pressure() { return isEarth() ? 1 : def != null ? def.pressure : 0; }
    public boolean landable() { return isEarth() || def != null && cell >= 0 && (kind == Kind.PLANET || kind == Kind.MOON); }
    /** Centro da regiao de superficie no cosmos. */
    public double originX() { return Universe.cellX(cell); }
    public double originZ() { return Universe.cellZ(cell); }
}
