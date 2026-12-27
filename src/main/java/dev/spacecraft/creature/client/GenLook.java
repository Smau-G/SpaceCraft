package dev.spacecraft.creature.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.spacecraft.SpaceCraft;
import dev.spacecraft.creature.gen.GenKind;
import dev.spacecraft.creature.gen.Sculpt;
import dev.spacecraft.creature.gen.Shapes;
import dev.spacecraft.creature.gen.Skin;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** Modelo e pele de uma especie, feitos na hora em outra linha de execucao e jogados fora quando ninguem mais os ve. */
public final class GenLook {
    private record Draft(Sculpt sculpt, Skin skin) {}

    private static final Map<String, GenLook> ALL = new LinkedHashMap<>();
    private static final long KEEP = 120_000;
    @Nullable private static Shapes shapes;
    private static int serial;

    @Nullable private final CompletableFuture<Draft> work;
    private final GenKind kind;
    private long seen;
    @Nullable GenModel model;
    ResourceLocation base, glow;

    private GenLook(GenKind k, Shapes s) {
        kind = k;
        OwnArt.Art own = OwnArt.ALL.get(k.shape());
        if (own != null) {
            work = null;
            model = new GenModel(own.model().get().bakeRoot(), null, k, own.sheer());
            return;
        }
        work = CompletableFuture.supplyAsync(() -> {
            Sculpt c = Sculpt.build(s, k.shape(), k.head(), k.back(), k.width(), k.height(), k.gravity(), k.stands());
            return new Draft(c, Skin.paint(c, k.skin(), k.pattern(), k.colors(), k.seed()));
        }, Util.backgroundExecutor());
    }

    /** Nulo enquanto a pele ainda esta sendo pintada. So na linha do desenho. */
    @Nullable
    public static GenLook of(GenKind k) {
        if (shapes == null) return null;
        GenLook l = ALL.computeIfAbsent(k.id(), i -> new GenLook(k, shapes));
        if (l.kind != k) {
            // mesmo id em outro universo e outro bicho
            l.drop();
            ALL.put(k.id(), l = new GenLook(k, shapes));
        }
        long now = Util.getMillis();
        if (now - l.seen > 1000) { l.seen = now; sweep(now); }
        if (l.model == null) {
            if (!l.work.isDone() || l.work.isCompletedExceptionally()) return null;
            l.finish(k, l.work.join());
        }
        return l;
    }

    private void finish(GenKind k, Draft d) {
        String name = "gen/" + serial++;
        base = upload(name, d.skin.base, d.skin.size);
        if (d.skin.lit) glow = upload(name + "_glow", d.skin.glow, d.skin.size);
        Map<String, ModelPart> parts = new HashMap<>();
        Map<String, ModelPart> top = new LinkedHashMap<>();
        for (Sculpt.Bone b : d.sculpt.bones) if (b.parent == null) top.put(b.name, part(b, d.sculpt.texture, parts));
        ModelPart root = new ModelPart(List.of(), top);
        root.setInitialPose(PartPose.ZERO);
        model = new GenModel(root, parts, k, d.skin.sheer);
    }

    private static ModelPart part(Sculpt.Bone b, int size, Map<String, ModelPart> named) {
        List<ModelPart.Cube> cubes = new ArrayList<>();
        for (Sculpt.Box x : b.boxes) {
            // as folhas so tem um lado pintado, e o jogo o mostra dos dois
            Set<Direction> faces = x.w == 0 ? EnumSet.of(Direction.WEST) : x.h == 0 ? EnumSet.of(Direction.DOWN) : x.d == 0 ? EnumSet.of(Direction.NORTH) : EnumSet.allOf(Direction.class);
            cubes.add(new ModelPart.Cube(x.u, x.v, x.x, x.y, x.z, x.w, x.h, x.d, 0, 0, 0, false, size, size, faces));
        }
        Map<String, ModelPart> kids = new LinkedHashMap<>();
        for (Sculpt.Bone c : b.children) kids.put(c.name, part(c, size, named));
        ModelPart p = new ModelPart(cubes, kids);
        PartPose at = PartPose.offsetAndRotation(b.x, b.y, b.z, b.rx, b.ry, b.rz);
        p.setInitialPose(at);
        p.loadPose(at);
        named.put(b.name, p);
        return p;
    }

    private static ResourceLocation upload(String name, int[] argb, int size) {
        NativeImage im = new NativeImage(size, size, true);
        for (int i = 0; i < argb.length; i++) {
            int c = argb[i];
            if (c != 0) im.setPixelRGBA(i % size, i / size, c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255);
        }
        ResourceLocation id = SpaceCraft.id(name);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(im));
        return id;
    }

    private void drop() {
        var t = Minecraft.getInstance().getTextureManager();
        if (base != null) t.release(base);
        if (glow != null) t.release(glow);
    }

    private static void sweep(long now) {
        for (Iterator<GenLook> i = ALL.values().iterator(); i.hasNext(); ) {
            GenLook l = i.next();
            if (now - l.seen > KEEP) { l.drop(); i.remove(); }
        }
    }

    /** Recarregar recursos (F3+T) refaz todos os bichos. */
    static void reload(ResourceManager m) {
        ALL.values().forEach(GenLook::drop);
        ALL.clear();
        try (Reader r = m.openAsReader(SpaceCraft.id("gen/shapes.txt"))) {
            shapes = Shapes.read(r);
        } catch (IOException e) {
            shapes = null;
            com.mojang.logging.LogUtils.getLogger().error("Formas dos bichos", e);
        }
    }
}
