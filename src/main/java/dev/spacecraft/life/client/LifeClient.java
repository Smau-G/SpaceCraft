package dev.spacecraft.life.client;

import dev.spacecraft.SpaceCraft;
import dev.spacecraft.life.JetPayload;
import dev.spacecraft.life.LifeContent;
import dev.spacecraft.life.MachineViewPayload;
import dev.spacecraft.life.VitalsPayload;
import dev.spacecraft.life.env.Climate;
import dev.spacecraft.life.machine.AssemblerEntity;
import dev.spacecraft.life.machine.MachineEntity;
import dev.spacecraft.life.machine.MachineKind;
import dev.spacecraft.life.suit.Suit;
import dev.spacecraft.life.suit.SuitModule;
import dev.spacecraft.life.suit.SuitItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.neoforged.neoforge.network.PacketDistributor;

public final class LifeClient {
    /** Ultimo resumo do corpo que o servidor mandou. Outras partes do mod (som, ceu) podem ler. */
    public static VitalsPayload vitals = VitalsPayload.SAFE;
    private static int jet;

    public static void vitals(VitalsPayload p) { vitals = p; }

    public static void machine(MachineViewPayload p) {
        var l = Minecraft.getInstance().level;
        if (l != null && l.getBlockEntity(p.pos()) instanceof MachineEntity m) m.view = p.view();
    }

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        @SubscribeEvent static void tutorials(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) { e.enqueueWork(() -> {
            net.createmod.ponder.foundation.PonderIndex.addPlugin(new dev.spacecraft.life.ponder.LifePonder());
            Spin.register();
            // Descricao com Shift e leitura de forca, pelo mesmo caminho dos itens do Create.
            for (var i : LifeContent.ITEMS.getEntries())
                TooltipModifier.REGISTRY.register(i.get(), new ItemDescription.Modifier(i.get(), FontHelper.Palette.STANDARD_CREATE).andThen(TooltipModifier.mapNull(KineticStats.create(i.get()))));
        }); }
        static { Spin.load(); }
        @SubscribeEvent static void screens(RegisterMenuScreensEvent e) { e.register(LifeContent.MACHINE_MENU.get(), MachineScreen::new); }
        @SubscribeEvent static void layers(RegisterGuiLayersEvent e) {
            e.registerBelow(VanillaGuiLayers.HOTBAR, SpaceCraft.id("body_overlay"), SuitHud::overlay);
            e.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, SpaceCraft.id("suit"), SuitHud::panel);
        }
        @SuppressWarnings("unchecked")
        @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerBlockEntityRenderer((BlockEntityType<AssemblerEntity>) (BlockEntityType<?>) LifeContent.MACHINE_ENTITIES.get(MachineKind.ASSEMBLER).get(), AssemblerRenderer::new);
            e.registerBlockEntityRenderer(LifeContent.DIAL_ENTITY.get(), DialRenderer::new);
            e.registerBlockEntityRenderer(LifeContent.SCANNER_ENTITY.get(), Spin.Renderer::new);
            e.registerBlockEntityRenderer(LifeContent.DYNAMO_ENTITY.get(), Spin.Renderer::new);
            e.registerBlockEntityRenderer(LifeContent.MOTOR_ENTITY.get(), Spin.Renderer::new);
            for (MachineKind k : MachineKind.values()) if (Spin.turns(k) && k != MachineKind.ASSEMBLER) e.registerBlockEntityRenderer(LifeContent.MACHINE_ENTITIES.get(k).get(), Spin.Renderer::new);
        }
        @SubscribeEvent static void fluids(RegisterClientExtensionsEvent e) {
            LifeContent.FLUID_TYPE.forEach((n, t) -> e.registerFluidType(new IClientFluidTypeExtensions() {
                @Override public ResourceLocation getStillTexture() { return SpaceCraft.id("block/fluid/" + n + "_still"); }
                @Override public ResourceLocation getFlowingTexture() { return SpaceCraft.id("block/fluid/" + n + "_flow"); }
                @Override public int getTintColor() { return 0xFFFFFFFF; }
            }, t.get()));
        }
    }

    @EventBusSubscriber(modid = SpaceCraft.ID, value = Dist.CLIENT)
    static final class Game {
        private static HumanoidModel<LocalPlayer> sleeve;

        /** Com Shift, os blocos de casco dizem quanto valem como parede de nave. */
        @SubscribeEvent static void wall(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent e) {
            if (!net.minecraft.client.gui.screens.Screen.hasShiftDown() || !(e.getItemStack().getItem() instanceof net.minecraft.world.item.BlockItem b)) return;
            var w = dev.spacecraft.life.ship.Walls.listed(b.getBlock().defaultBlockState());
            if (w != null) e.getToolTip().add(net.minecraft.network.chat.Component.translatable("spacecraft.tooltip.wall", number(w.insulation()), number(w.strength())).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        private static String number(float f) { return java.text.NumberFormat.getInstance(java.util.Locale.forLanguageTag(Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-'))).format(f); }

        /** Em primeira pessoa a mao aparece com a manga e a luva do traje. */
        @SubscribeEvent static void arm(RenderArmEvent e) {
            ItemStack chest = e.getPlayer().getItemBySlot(EquipmentSlot.CHEST);
            if (!(chest.getItem() instanceof SuitItem suit)) return;
            if (sleeve == null) sleeve = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
            boolean right = e.getArm() == HumanoidArm.RIGHT;
            ModelPart part = right ? sleeve.rightArm : sleeve.leftArm;
            part.setPos(right ? -5 : 5, 2, 0);
            part.setRotation(0, 0, right ? 0.1f : -0.1f);
            part.visible = true;
            var tex = SpaceCraft.id("textures/models/armor/" + suit.tier.id + "_layer_1.png");
            part.render(e.getPoseStack(), e.getMultiBufferSource().getBuffer(RenderType.armorCutoutNoCull(tex)), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        }

        @SubscribeEvent static void leave(ClientPlayerNetworkEvent.LoggingOut e) { vitals = VitalsPayload.SAFE; jet = 0; LifeSounds.reset(); }

        /** O movimento do jogador e do cliente: o empurrao acontece aqui e o servidor so cobra a energia. */
        @SubscribeEvent static void tick(ClientTickEvent.Post e) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null || Minecraft.getInstance().isPaused()) return;
            LifeSounds.tick(p);
            int want = 0;
            Suit s = Suit.of(p);
            if (s != null && s.energy() >= 60 && !p.onGround() && !p.getAbilities().flying && !p.isInWater() && !p.isPassenger() && !p.isFallFlying()) {
                double g = Climate.at(p.level(), p.blockPosition()).gravity();
                Vec3 v = p.getDeltaMovement();
                if (s.has(SuitModule.JET)) {
                    // Espera o pulo acabar, para o primeiro toque ainda ser um pulo normal.
                    if (p.input.jumping && (jet > 0 || v.y < 0.08)) want = 1;
                    else if (p.input.shiftKeyDown) want = -1;
                    if (want > 0) p.setDeltaMovement(v.x, Math.min(Math.max(v.y, 0.32), v.y + 0.08 * g + 0.035), v.z);
                    if (want < 0) p.setDeltaMovement(v.x, Math.max(Math.min(v.y, -0.6), v.y - 0.05), v.z);
                }
                // Bota magnetica: em gravidade fraca, cola no chao quem nao pediu para pular.
                if (want == 0 && s.has(SuitModule.MAGNETIC) && g < 0.4 && !p.input.jumping && v.y < 0.1
                        && !p.level().noCollision(p, p.getBoundingBox().move(0, -0.7, 0))) p.setDeltaMovement(v.x, v.y - 0.06, v.z);
            }
            if (want != jet) { jet = want; LifeSounds.jet(want != 0); PacketDistributor.sendToServer(new JetPayload(want)); }
        }
    }
}
