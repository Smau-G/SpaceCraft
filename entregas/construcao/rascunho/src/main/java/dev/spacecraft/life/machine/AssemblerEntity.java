package dev.spacecraft.life.machine;

import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.LifeTags;
import dev.spacecraft.life.recipe.AssemblyRecipe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Monta naves, sondas e satelites por etapas. As pecas entram pelos 12 espacos e somem conforme a etapa precisa. */
public class AssemblerEntity extends MachineEntity {
    public static final int PREV = 0, NEXT = 1, START = 2, CANCEL = 3;
    private ResourceLocation project;
    private int stage;
    private boolean started;
    private int[] given = new int[0];
    /** Tudo que ja entrou, para devolver se cancelar. */
    private final List<ItemStack> spent = new ArrayList<>();
    /** No cliente: 0 a 1, o quanto da nave ja existe. */
    public float built;
    public ItemStack shown = ItemStack.EMPTY;

    public AssemblerEntity(MachineKind k, BlockPos p, BlockState s) { super(k, p, s); }

    public static List<RecipeHolder<AssemblyRecipe>> projects(Level l) {
        List<RecipeHolder<AssemblyRecipe>> out = new ArrayList<>(l.getRecipeManager().getAllRecipesFor(LifeContent.ASSEMBLY_RECIPE.get()));
        out.sort(Comparator.comparingInt((RecipeHolder<AssemblyRecipe> h) -> h.value().tier()).thenComparing(h -> h.id().getPath()));
        return out;
    }

    public static AssemblyRecipe project(Level l, ResourceLocation id) {
        return id != null && l.getRecipeManager().byKey(id).map(RecipeHolder::value).orElse(null) instanceof AssemblyRecipe a ? a : null;
    }

    private AssemblyRecipe recipe() { return project(level, project); }

    @Override protected boolean accepts(int slot, ItemStack st) {
        AssemblyRecipe r = recipe();
        if (level.isClientSide) r = project(level, ResourceLocation.tryParse(view.getString("project")));
        if (r == null) return false;
        for (var s : r.stages()) for (var i : s.items()) if (i.ingredient().test(st)) return true;
        return false;
    }

    @Override protected void work(ServerLevel level) {
        AssemblyRecipe r = recipe();
        if (r == null) {
            if (level.getGameTime() % 20 == 0) {
                var all = projects(level);
                if (!all.isEmpty()) { project = all.get(0).id(); sync(); }
            }
            status = "no_project";
            lit(false);
            return;
        }
        if (!started) { status = "choose"; lit(false); return; }
        AssemblyRecipe.Stage s = r.stages().get(Math.min(stage, r.stages().size() - 1));
        if (given.length != s.items().size()) given = new int[s.items().size()];
        progressMax = s.ticks();
        if (dirty) { dirty = false; feed(s); }
        boolean all = true;
        for (int i = 0; i < given.length; i++) all &= given[i] >= s.items().get(i).count();
        if (!all) { status = "missing_parts"; lit(false); return; }
        if (stage == r.stages().size() - 1 && !items.getStackInSlot(12).isEmpty()) { status = "full"; lit(false); return; }
        if (!energy.use(s.energy())) { status = "no_power"; lit(false); return; }
        status = "working";
        lit(true);
        progress++;
        if (level.getGameTime() % 8 == 0) spark(level);
        if (level.getGameTime() % 40 == 0) level.playSound(null, worldPosition, dev.spacecraft.life.Sfx.of("machine.weld"), SoundSource.BLOCKS, 0.6f, 1);
        if (progress % 40 == 0) sync();
        if (progress >= s.ticks()) {
            progress = 0;
            given = new int[0];
            dirty = true;
            level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 1.4f);
            if (++stage >= r.stages().size()) finish(r);
            sync();
        }
        setChanged();
    }

    private void feed(AssemblyRecipe.Stage s) {
        boolean took = false;
        for (int i = 0; i < given.length; i++) {
            SizedIngredient want = s.items().get(i);
            for (int k = 0; k < 12 && given[i] < want.count(); k++) {
                if (!want.ingredient().test(items.getStackInSlot(k))) continue;
                ItemStack got = items.extractItem(k, want.count() - given[i], false);
                given[i] += got.getCount();
                spent.add(got);
                took = true;
            }
        }
        dirty = false;
        if (took) level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 0.8f);
    }

    private void finish(AssemblyRecipe r) {
        ItemStack out = r.result().copy();
        // A nave antiga vira parte da nova: nome, carga e melhorias passam adiante.
        for (ItemStack st : spent) if (st.is(LifeTags.KEEPS_DATA)) {
            out.applyComponents(st.getComponentsPatch());
            out.remove(net.minecraft.core.component.DataComponents.DAMAGE);
        }
        items.setStackInSlot(12, out);
        spent.clear();
        started = false;
        stage = 0;
        level.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.8f, 1);
        ((ServerLevel) level).sendParticles(ParticleTypes.FIREWORK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.6, worldPosition.getZ() + 0.5, 40, 0.4, 0.4, 0.4, 0.08);
    }

    private void spark(ServerLevel l) {
        double a = l.random.nextDouble() * Math.PI * 2;
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5 + Math.cos(a) * 0.45, worldPosition.getY() + 1.2 + l.random.nextDouble() * 0.7,
                worldPosition.getZ() + 0.5 + Math.sin(a) * 0.45, 3, 0.05, 0.05, 0.05, 0.1);
    }

    @Override public void button(ServerPlayer p, int id) {
        var all = projects(level);
        if (all.isEmpty()) return;
        if ((id == PREV || id == NEXT) && !started) {
            int at = 0;
            for (int i = 0; i < all.size(); i++) if (all.get(i).id().equals(project)) at = i;
            project = all.get(Math.floorMod(at + (id == NEXT ? 1 : -1), all.size())).id();
        } else if (id == START && !started && project != null) {
            started = true;
            stage = 0;
            progress = 0;
            given = new int[0];
            dirty = true;
        } else if (id == CANCEL && started) {
            giveBack();
            started = false;
            stage = 0;
            progress = 0;
        }
        sync();
        setChanged();
    }

    private void giveBack() {
        for (ItemStack st : spent) Block.popResource(level, worldPosition.above(), st);
        spent.clear();
    }

    @Override public void dropExtra() { giveBack(); }

    private void sync() { level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }

    @Override public CompoundTag gui() {
        CompoundTag t = super.gui();
        if (project != null) t.putString("project", project.toString());
        t.putInt("stage", stage);
        t.putBoolean("started", started);
        t.putIntArray("given", given);
        return t;
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag();
        AssemblyRecipe a = recipe();
        if (a != null) {
            t.put("shown", a.result().save(r));
            float in = started ? (stage + (progressMax > 0 ? progress / (float) progressMax : 0)) / a.stages().size() : 0;
            t.putFloat("built", in);
        }
        return t;
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        if (project != null) t.putString("project", project.toString());
        t.putInt("stage", stage);
        t.putBoolean("started", started);
        t.putIntArray("given", given);
        ListTag l = new ListTag();
        for (ItemStack s : spent) l.add(s.save(r));
        t.put("spent", l);
    }

    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        if (t.contains("built")) {
            built = t.getFloat("built");
            shown = ItemStack.parseOptional(r, t.getCompound("shown"));
            return;
        }
        super.loadAdditional(t, r);
        project = t.contains("project") ? ResourceLocation.tryParse(t.getString("project")) : null;
        stage = t.getInt("stage");
        started = t.getBoolean("started");
        given = t.getIntArray("given");
        spent.clear();
        for (Tag s : t.getList("spent", 10)) ItemStack.parse(r, s).ifPresent(spent::add);
    }
}
